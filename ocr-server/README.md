# Máy chủ OCR chữ viết tay — v3

Yêu cầu Python **3.11+**. Bản v3 có hàng chờ hữu hạn, timeout upload/chờ/provider, circuit breaker, `Retry-After` và `/v1/status` cần xác thực. Xem [thiết kế và kiểm thử quá tải](../docs/XU_LY_QUA_TAI.md).

Gateway nhận ảnh JPEG/PNG từ ứng dụng và gọi Google Cloud Vision `DOCUMENT_TEXT_DETECTION` với gợi ý ngôn ngữ `vi`, `en`. Chỉ dùng khi người dùng chọn chức năng máy chủ và đồng ý gửi từng ảnh. Các chế độ OCR chữ in/hóa đơn và viết tay tiếng Việt đóng gói trên thiết bị đều không bắt buộc gateway này. Gateway chỉ nhận diện và trả chữ để rà soát; không lưu khách, đơn hoặc công nợ.

## Cấu hình

Cần dự án Google Cloud đã bật Vision API, billing và thông tin xác thực có quyền gọi API. Dùng Application Default Credentials, workload identity hoặc tài khoản dịch vụ phù hợp. Khóa không đưa vào Git, APK hay ứng dụng Android. Tài liệu: [thiết lập xác thực Vision](https://cloud.google.com/vision/docs/setup), [nhận diện chữ viết tay](https://docs.cloud.google.com/vision/docs/handwriting).

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements-lock.txt
$env:GOOGLE_APPLICATION_CREDENTIALS='C:\duong-dan-rieng\service-account.json'
$env:OCR_ACCESS_TOKEN='thay-bang-token-ngau-nhien-dai-it-nhat-24-ky-tu'
.\.venv\Scripts\python.exe -m uvicorn app:app --host 127.0.0.1 --port 8080 --workers 1
```

Token mẫu trong lệnh chỉ để minh họa cấu hình, phải thay bằng bí mật ngẫu nhiên. Tạo token bằng `python -c "import secrets; print(secrets.token_urlsafe(32))"` trong môi trường quản lý của bạn.

Lệnh trên chạy dịch vụ cục bộ. Để Android truy cập, nhóm cần cấu hình endpoint **HTTPS có chứng chỉ hợp lệ** qua reverse proxy/hạ tầng của mình, chuyển tiếp đến cổng 8080. Gateway không tự cấp chứng chỉ hay tự deploy. Nhập URL gốc (ví dụ `https://ocr.example.edu`) và cùng token tại phần Cài đặt OCR. Không nhập `/v1/ocr` ở cuối; app tự thêm đường dẫn đó. Android chặn HTTP và không tự đi theo redirect khi gửi ảnh.

`GET /health` chỉ kiểm tra dịch vụ và cấu hình token, không chứng minh thông tin xác thực Google hợp lệ. `POST /v1/ocr` yêu cầu `Authorization: Bearer ...`, content type `image/jpeg` hoặc `image/png`, body là bytes của ảnh.

```json
{"text":"Khách hàng: ...", "engine":"google-cloud-vision-document", "requires_review":true}
```

## Giới hạn vận hành

- Body tối đa 8 MiB, ảnh tối đa 24 triệu pixel; mặc định 2 tác vụ Google chạy đồng thời + 4 chờ/đang upload. Không nhận backlog vô hạn.
- Tối đa 20 yêu cầu/phút theo tiến trình. Khi dùng nhiều worker/instance cần đưa rate limit dùng chung ra proxy hoặc Redis.
- Không ghi ảnh hoặc nội dung OCR ra tệp/log ứng dụng. Ảnh được gửi Google để xử lý; cần áp dụng chính sách dữ liệu phù hợp của nhóm.
- Token hiện theo phiên thao tác, chưa có hệ thống token riêng theo người dùng. Với triển khai thật cần xác thực tập trung, giám sát, quota và quản lý bí mật.
- Các ca kiểm thử mock nhà cung cấp không phát sinh phí và không chứng minh chất lượng chữ viết tay. Cần đánh giá trên mẫu chứng từ được phép sử dụng của nhóm.

## Kiểm thử

```powershell
.\.venv\Scripts\python.exe -m pytest -q
```

14 ca kiểm thử bao gồm burst, timeout, client hủy, circuit hồi phục, quyền truy cập, cấu hình thiếu, loại/kích thước ảnh, lỗi nhà cung cấp, giới hạn tần suất và hợp đồng gọi Google client. **Chưa gọi Google Cloud thật trong lần bàn giao** vì chưa có thông tin xác thực của nhóm.
