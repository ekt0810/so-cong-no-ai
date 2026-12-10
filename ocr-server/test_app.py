import io
import pytest
from fastapi.testclient import TestClient
from PIL import Image
import app as module

TOKEN = "test-only-token-24-characters-long"

@pytest.fixture
def client(monkeypatch):
    monkeypatch.setenv("OCR_ACCESS_TOKEN", TOKEN)
    module._requests.clear()
    module.control = module.LoadControl()
    return TestClient(module.app)

def headers():
    return {"Authorization": "Bearer " + TOKEN, "Content-Type": "image/png"}

def png():
    buffer = io.BytesIO()
    Image.new("RGB", (200, 100), "white").save(buffer, "PNG")
    return buffer.getvalue()

def test_rejects_unauthorized_without_provider(client, monkeypatch):
    monkeypatch.setattr(module, "recognize", lambda _: pytest.fail("Provider must not be called"))
    assert client.post("/v1/ocr", content=png()).status_code == 401

def test_rejects_invalid_image(client):
    assert client.post("/v1/ocr", content=b"not-an-image", headers=headers()).status_code == 422

def test_rejects_wrong_type(client):
    assert client.post("/v1/ocr", content=png(), headers={**headers(),"Content-Type":"text/plain"}).status_code == 415

def test_returns_reviewable_result(client, monkeypatch):
    monkeypatch.setattr(module, "recognize", lambda _: "Khach hang: Nguyen Van Hung\nTong: 120000")
    result = client.post("/v1/ocr", content=png(), headers=headers())
    assert result.status_code == 200
    assert result.json()["requires_review"] is True
    assert "Nguyen Van Hung" in result.json()["text"]

def test_provider_error_is_redacted(client, monkeypatch):
    def fail(_):
        raise RuntimeError("secret credential and document content")
    monkeypatch.setattr(module, "recognize", fail)
    result = client.post("/v1/ocr", content=png(), headers=headers())
    assert result.status_code == 502
    assert "secret" not in result.text

def test_size_limit(client, monkeypatch):
    monkeypatch.setattr(module, "MAX_BYTES", 10)
    assert client.post("/v1/ocr", content=png(), headers=headers()).status_code == 413

def test_disabled_without_token(client, monkeypatch):
    monkeypatch.delenv("OCR_ACCESS_TOKEN")
    assert client.post("/v1/ocr", content=png(), headers=headers()).status_code == 503

def test_rate_limit(client, monkeypatch):
    monkeypatch.setattr(module, "recognize", lambda _: "")
    for _ in range(20):
        assert client.post("/v1/ocr", content=png(), headers=headers()).status_code == 200
    assert client.post("/v1/ocr", content=png(), headers=headers()).status_code == 429

def test_google_client_contract_and_cleanup(monkeypatch):
    from google.cloud import vision
    from types import SimpleNamespace
    calls = {}
    class Client:
        transport = SimpleNamespace(close=lambda: calls.update(closed=True))
        def document_text_detection(self, **kwargs):
            calls.update(kwargs)
            return SimpleNamespace(error=SimpleNamespace(message=""), full_text_annotation=SimpleNamespace(text="verified response"))
    monkeypatch.setattr(vision, "ImageAnnotatorClient", Client)
    assert module.recognize(png()) == "verified response"
    assert list(calls["image_context"].language_hints) == ["vi", "en"]
    assert calls["closed"] is True
    assert calls["timeout"] == 35
