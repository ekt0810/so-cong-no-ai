"""Optional OCR gateway: bounded memory/queue, deadlines, breaker and observable load."""
import asyncio
import hmac
import io
import os
import time
from collections import deque
from fastapi import FastAPI, HTTPException, Request
from PIL import Image, UnidentifiedImageError
from load_control import LoadControl, Busy

app = FastAPI(title="DoAn24 Handwriting OCR", docs_url=None, redoc_url=None)
MAX_BYTES = 8 * 1024 * 1024
Image.MAX_IMAGE_PIXELS = 24_000_000
QUEUE_TIMEOUT = 3
RESPONSE_TIMEOUT = 40
UPLOAD_TIMEOUT = 10
control = LoadControl()
_requests = deque()


def recognize(content: bytes) -> str:
    from google.cloud import vision
    client = vision.ImageAnnotatorClient()
    try:
        response = client.document_text_detection(
            image=vision.Image(content=content),
            image_context=vision.ImageContext(language_hints=["vi", "en"]),
            timeout=35, retry=None,
        )
        if response.error.message:
            raise RuntimeError("Cloud OCR failed")
        return response.full_text_annotation.text[:200_000]
    finally:
        client.transport.close()


def authorized(request):
    expected = os.getenv("OCR_ACCESS_TOKEN", "")
    if len(expected) < 24:
        raise HTTPException(503, "Server is not configured", headers={"Retry-After":"30"})
    provided = request.headers.get("authorization", "")
    if not hmac.compare_digest(provided.encode(), ("Bearer " + expected).encode()):
        raise HTTPException(401, "Unauthorized")


@app.get("/health")
def health():
    return {"service": "doan24-ocr", "token_configured": len(os.getenv("OCR_ACCESS_TOKEN", "")) >= 24}


@app.get("/v1/status")
def status(request: Request):
    authorized(request)
    return control.status()


def validate_image(content):
    try:
        with Image.open(io.BytesIO(content)) as image:
            if image.format not in {"JPEG", "PNG"} or image.width * image.height > Image.MAX_IMAGE_PIXELS:
                raise ValueError("Invalid image")
            image.verify()
    except (UnidentifiedImageError, OSError, ValueError, Image.DecompressionBombError):
        raise HTTPException(422, "Invalid image") from None


async def provider_task(content, owner, generation):
    success = False
    try:
        result = await asyncio.to_thread(recognize, content)
        success = True
        return result
    finally:
        owner.finish(success, generation)
        owner.slots.release()
        owner.leave()


@app.post("/v1/ocr")
async def ocr(request: Request):
    authorized(request)
    if request.headers.get("content-type", "").split(";")[0] not in {"image/jpeg", "image/png"}:
        raise HTTPException(415, "Only JPEG and PNG images are accepted")
    length = request.headers.get("content-length")
    if length is not None:
        try:
            if int(length) < 0 or int(length) > MAX_BYTES:
                raise HTTPException(413, "Image exceeds 8 MB")
        except ValueError:
            raise HTTPException(400, "Invalid content length") from None
    now = time.monotonic()
    while _requests and _requests[0] <= now - 60:
        _requests.popleft()
    if len(_requests) >= 20:
        control.count('rate_limited')
        raise HTTPException(429, "Too many requests; retry later", headers={"Retry-After":"60"})
    _requests.append(now)
    owner = control
    try:
        owner.enter()
    except Busy:
        raise HTTPException(503, "OCR capacity unavailable; use on-device OCR", headers={"Retry-After":"30"}) from None
    transferred = False
    acquired = False
    try:
        chunks = bytearray()
        try:
            async with asyncio.timeout(UPLOAD_TIMEOUT):
                async for chunk in request.stream():
                    if len(chunks) + len(chunk) > MAX_BYTES:
                        raise HTTPException(413, "Image exceeds 8 MB")
                    chunks.extend(chunk)
        except TimeoutError:
            raise HTTPException(408, "Upload timed out") from None
        await asyncio.to_thread(validate_image, bytes(chunks))
        try:
            async with asyncio.timeout(QUEUE_TIMEOUT):
                await owner.slots.acquire()
                acquired = True
        except TimeoutError:
            owner.count('queue_timeout')
            raise HTTPException(503, "Queue wait expired; use on-device OCR", headers={"Retry-After":"5"}) from None
        try:
            generation = owner.start()
        except Busy:
            raise HTTPException(503, "OCR provider temporarily paused", headers={"Retry-After":"30"}) from None
        task = asyncio.create_task(provider_task(bytes(chunks), owner, generation))
        transferred = True
        owner.tasks.add(task)
        def done(t):
            owner.tasks.discard(t)
            if not t.cancelled():
                t.exception()  # Consume exceptions from work whose HTTP caller already left.
        task.add_done_callback(done)
        try:
            # Timeout/disconnect does not free capacity while its native/provider thread still runs.
            result = await asyncio.wait_for(asyncio.shield(task), timeout=RESPONSE_TIMEOUT)
        except TimeoutError:
            owner.count('response_timeout')
            raise HTTPException(504, "OCR deadline exceeded; use on-device OCR", headers={"Retry-After":"30"}) from None
        except Exception:
            raise HTTPException(502, "OCR provider unavailable; retry or use on-device OCR", headers={"Retry-After":"30"}) from None
        return {"text": result, "engine": "google-cloud-vision-document", "requires_review": True}
    finally:
        if not transferred:
            if acquired:
                owner.slots.release()
            owner.leave()
