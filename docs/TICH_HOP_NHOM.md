# Hướng dẫn tích hợp với các phần còn lại

**Cập nhật v5:** Snapshot version 2 (đọc được v1), payload AI version 2 có `tasks`, `taskUser`, `online`, `ledOn`, `buzzerOn`. Mô phỏng OLED/giờ yên lặng nằm trong `DeviceEngine.kt` và `DeviceDisplayPanel.kt`. Phần bên dưới là thiết kế nền tảng v4.1; các ví dụ payload v1 được giữ để tham khảo. Quy trình hiện tại: [Nâng cấp v5](NANG_CAP_V5.md).

## Android

Dùng nguyên dự án trong gói bàn giao. MainActivity.kt vẫn giữ các màn hình cơ bản và hệ màu cũ; model, ViewModel và màn hình AI đã tách file. Không chép lại nguyên MainActivity.kt từ tài liệu Word vì sẽ ghi đè luồng AI mới và tạo trùng class.

Các điểm thay đổi quan trọng:

- `Models.kt`: Customer không còn aiScore; lấy điểm qua `vm.assess(customer)`.
- `DebtViewModel.kt`: điều phối đọc/ghi, vai trò, dữ liệu OCR, ledger, cập nhật ngày.
- `OrderFormScreen.kt`: danh sách hàng linh hoạt, khách chọn theo ID, tiền/ngày được kiểm tra và checkbox xác nhận trước lưu.
- `MainActivity.kt`: tạo ViewModel gắn vòng đời, truy cập Trợ lý AI, hiển thị lịch sử thanh toán; nhân viên được tạo đơn đúng mô tả Word.
- Gradle thêm module ocr-engine, ONNX Runtime 1.24.3, OpenCV 4.13.0, ML Kit, ZXing, desugaring Java time, ViewModel Compose, ExifInterface. minSdk 26. Espresso/JUnit Android được nâng để chạy test trên API 37.
- Manifest thêm Internet cho cloud tùy chọn, FileProvider chia sẻ ảnh/camera, chặn HTTP và tắt sao lưu tự động.

## Backend và cơ sở dữ liệu

Giao diện `DebtRepository` gồm load/save DebtSnapshot. Bản hiện tại là một máy, tệp riêng của app; chưa có server hay đồng bộ nhiều thiết bị. Khi chuyển Firebase/Room/API, giữ các bất biến:

```text
order.total = sum(item.qty * item.unitPrice)
0 <= order.paid <= order.total
order.paid = sum(payment.amount for the order)
remaining = max(0, total - paid)
payment.amount > 0
```

Không cập nhật `paid` mà không thêm PaymentRecord. Nếu import từ hệ cũ chỉ biết tổng đã trả, dùng PaymentRecord có `paidOn = null` và ghi rõ số dư chuyển vào. Engine loại đơn thiếu ngày trả khỏi bằng chứng đúng hạn. Bảo toàn mã đơn/khách duy nhất. Transaction phải ghi ledger và số dư cùng nhau, dùng khóa chống trùng cho thao tác thu tiền khi đồng bộ mạng.

Schema snapshot ở `data/SnapshotCodec`, version 1. Nhật ký giữ tối đa 5.000 thao tác; chặn OCR trùng dựa trên nhật ký nên đây không phải cơ chế dedup vô hạn hoặc chống gian lận. Khi nâng thành sản phẩm, tách bảng dấu vân tay/chứng từ và audit theo yêu cầu lưu trữ riêng.

## IoT

Lấy `vm.earlyWarningPayload()` ở thời điểm cần đồng bộ. Ví dụ cấu trúc, số liệu chỉ để mô tả:

```json
{
  "schemaVersion": 1,
  "type": "AI_EARLY_WARNING",
  "assessedOn": "11/11/2026",
  "modelVersion": "synthetic-logistic-v1",
  "simulation": true,
  "customers": [
    {
      "customerId": "KH-014",
      "name": "Nguyễn Văn Hùng",
      "remainingVnd": 8500000,
      "score": 35,
      "lateProbability": 0.65,
      "maxOverdueDays": 12,
      "led": "RED"
    }
  ]
}
```

Các trường score/probability trong ví dụ trên không phải số cố định của ứng dụng. Payload thật được tính từ state khi bấm xuất. Chỉ đưa khách bật IoT, còn nợ và có rủi ro cao hoặc đang quá hạn. LED RED khi đang quá hạn; YELLOW khi cảnh báo sớm do dự báo cao. Nợ bằng 0 bị loại khỏi payload.

Nhóm IoT chịu trách nhiệm chọn Firebase/MQTT/HTTP, xác thực thiết bị, gửi/nhận ACK, retry, đồng bộ nhiều khoản nợ, tín hiệu tắt và cập nhật OLED/buzzer. App hiện không gọi thiết bị thật; nút tạo cảnh báo chỉ thêm mô tả vào hàng đợi mô phỏng. Không coi thao tác đó là xác nhận mạch đã nhận. Nên dùng payload trạng thái đầy đủ kèm revision/TTL để mạch tự loại cảnh báo cũ và lấy snapshot mới sau tất toán.

`simulation` chỉ đổi sau khi nhóm thực sự triển khai và kiểm thử transport. Không dùng xác suất thử nghiệm làm căn cứ duy nhất kích còi; chính sách cảnh báo cần nhóm thống nhất. Quy tắc đến hạn, quiet hours, snooze và nút nhấn vật lý thuộc phần IoT.

## OCR chữ viết tay

Đường chính chạy offline: `VietnameseHandwritingOcr` ghép vùng PP-OCRv6 thành dòng,
cắt lề trắng và suy luận encoder/decoder VietOCR. Các trọng số đã có trong assets.
Không đưa Google credentials vào APK. Với hóa đơn in, dùng `OfflineDocumentOcr`;
ML Kit vẫn là lựa chọn nhanh. Nguồn mô hình và mẫu ảnh ở `THIRD_PARTY_NOTICES.md`.

## Gateway OCR tùy chọn

Gateway nằm ở `ocr-server`. Android gửi JPEG đã giảm kích thước đến `POST {endpoint}/v1/ocr`, xác thực Bearer và nhận `text`. API chỉ trả văn bản, không tự tạo đơn. Nếu nhóm dùng dịch vụ khác, giữ hợp đồng text hoặc viết adapter; không cho dịch vụ ngoài quyết định số tiền tự lưu.

Khi bổ sung bộ nhận diện hóa đơn mới, không xóa bước đối chiếu. Cần tập ảnh được phép sử dụng, bản chép chuẩn, thống kê lỗi trường và số tiền; nên ưu tiên giảm sai số tiền/khách hơn là chỉ tăng tỷ lệ nhận ra ký tự.

## Phân công bàn giao

| Người phụ trách | Phần cần nhận hoặc cấu hình |
|---|---|
| AI | Engine, mô hình minh họa, OCR/parser, QR/tin nhắn, test, giải thích giới hạn |
| Android/nhóm trưởng | Ghép phiên bản, kiểm thử luồng cũ, cấu hình SDK và phát hành theo quy trình của nhóm |
| Backend | Repository đồng bộ nếu cần, xác thực thật, transaction/idempotency, credentials OCR |
| IoT | Transport ESP32, xác thực, ACK, đèn/còi/OLED và vòng đời cảnh báo |

Không cần người làm AI cung cấp bí mật ngân hàng hoặc Google Cloud trong mã nguồn. Nhóm điền cấu hình ở môi trường chạy và kiểm thử trên thiết bị thật trước buổi bảo vệ.
