import asyncio
import threading
import time
import httpx
import pytest
import app as module
from load_control import LoadControl, Busy
from test_app import TOKEN, png, headers


def test_burst_bounds_provider_threads_and_rejects_extra_requests(monkeypatch):
    monkeypatch.setenv('OCR_ACCESS_TOKEN', TOKEN)
    module._requests.clear()
    module.control = LoadControl(workers=2, waiting=2)
    active = 0
    peak = 0
    lock = threading.Lock()
    def provider(_):
        nonlocal active, peak
        with lock:
            active += 1
            peak = max(peak, active)
        time.sleep(.15)
        with lock:
            active -= 1
        return 'Tổng tiền: 1000'
    monkeypatch.setattr(module, 'recognize', provider)
    async def scenario():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=module.app), base_url='http://test') as client:
            results = await asyncio.gather(*[client.post('/v1/ocr',content=png(),headers=headers()) for _ in range(12)])
            assert sum(r.status_code==200 for r in results) == 4
            assert sum(r.status_code==503 for r in results) == 8
            assert all(r.headers.get('retry-after') for r in results if r.status_code==503)
            assert (await client.get('/v1/status',headers=headers())).json()['active'] == 0
    asyncio.run(scenario())
    assert peak == 2
    assert module.control.status()['waiting'] == 0


def test_timeout_keeps_capacity_until_real_provider_finishes(monkeypatch):
    monkeypatch.setenv('OCR_ACCESS_TOKEN',TOKEN)
    monkeypatch.setattr(module,'RESPONSE_TIMEOUT',.03)
    module._requests.clear()
    module.control=LoadControl(workers=1,waiting=0)
    release=threading.Event()
    monkeypatch.setattr(module,'recognize',lambda _: release.wait(2) and 'ok')
    async def scenario():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=module.app),base_url='http://test') as client:
            first=await client.post('/v1/ocr',content=png(),headers=headers())
            assert first.status_code==504
            assert module.control.status()['active']==1
            second=await client.post('/v1/ocr',content=png(),headers=headers())
            assert second.status_code==503
            release.set()
            await asyncio.gather(*module.control.tasks)
            assert module.control.status()['active']==0
            assert module.control.admitted==0
    try:
        asyncio.run(scenario())
    finally:
        release.set()


def test_circuit_breaker_opens_then_allows_only_one_recovery_probe():
    now=[100.0]
    c=LoadControl(clock=lambda:now[0])
    for _ in range(3):
        c.enter();generation=c.start();c.finish(False,generation);c.leave()
    assert c.status()['circuit']=='open'
    with pytest.raises(Busy): c.enter()
    now[0]+=31
    c.enter();probe=c.start()
    c.enter()
    with pytest.raises(Busy): c.start()
    c.leave()
    c.finish(True,probe);c.leave()
    assert c.status()['circuit']=='closed'
    assert c.admitted==0


def test_disconnect_retains_capacity_and_does_not_cancel_provider(monkeypatch):
    monkeypatch.setenv('OCR_ACCESS_TOKEN',TOKEN)
    module._requests.clear();module.control=LoadControl(workers=1,waiting=0)
    started=threading.Event();release=threading.Event()
    def provider(_):
        started.set();release.wait(2);return 'ok'
    monkeypatch.setattr(module,'recognize',provider)
    async def scenario():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=module.app),base_url='http://test') as client:
            job=asyncio.create_task(client.post('/v1/ocr',content=png(),headers=headers()))
            await asyncio.to_thread(started.wait,1)
            job.cancel()
            with pytest.raises(asyncio.CancelledError): await job
            assert module.control.status()['active']==1
            assert (await client.post('/v1/ocr',content=png(),headers=headers())).status_code==503
            release.set();await asyncio.gather(*module.control.tasks)
            assert module.control.admitted==0
    try: asyncio.run(scenario())
    finally: release.set()


def test_queue_deadline_releases_admission(monkeypatch):
    monkeypatch.setenv('OCR_ACCESS_TOKEN',TOKEN)
    monkeypatch.setattr(module,'QUEUE_TIMEOUT',.02)
    module._requests.clear();module.control=LoadControl(workers=1,waiting=1)
    release=threading.Event();started=threading.Event()
    def provider(_):
        started.set();release.wait(2);return 'ok'
    monkeypatch.setattr(module,'recognize',provider)
    async def scenario():
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=module.app),base_url='http://test') as client:
            first=asyncio.create_task(client.post('/v1/ocr',content=png(),headers=headers()))
            await asyncio.to_thread(started.wait,1)
            assert (await client.post('/v1/ocr',content=png(),headers=headers())).status_code==503
            assert module.control.admitted==1
            release.set();assert (await first).status_code==200
    try: asyncio.run(scenario())
    finally: release.set()
