# Sổ Công Nợ AI 4.4 — OCR ảnh thật và VietQR

Bản 4.4 nâng cấp từ 4.3, giữ mã ứng dụng `com.example.doan24_thu7`, định dạng sổ và chữ ký debug hiện tại. Cài APK đè lên bản trước để giữ dữ liệu; không gỡ app trước khi cập nhật. Có thể xuất bản sao lưu trong Cài đặt trước khi cài.

## Những gì đã có và được làm rõ

| Yêu cầu | Trước 4.4 | Bản 4.4 |
|---|---|---|
| Chọn / chụp ảnh thật | Đã có trong Trợ lý AI → OCR, cạnh các nút mẫu | Bỏ nút mẫu khỏi giao diện chính; thêm lối vào ngay trong danh sách đơn và màn tạo đơn |
| OCR trên thiết bị | Đã có ML Kit, PP-OCRv6 và VietOCR | Giữ mô hình đóng gói sẵn; ghép vùng chữ theo hàng, hỗ trợ thêm bảng có STT, đơn vị và dòng cách bằng khoảng trắng |
| Rà soát và ghép khách | Đã ghép theo số điện thoại hoặc tên duy nhất | Hiện rõ hồ sơ đã ghép; cho thêm khách từ chứng từ rồi quay lại bước rà soát |
| Xác nhận lưu đơn | Đã có hai bước kiểm tra, lưu cục bộ và chống lặp chứng từ OCR | Đánh dấu bước 2/3 rõ hơn; giữ yêu cầu xác nhận trước khi ghi sổ |
| VietQR | Đã có bộ sinh QR thật, trong nhắc nợ khi khách còn dư nợ và đã cấu hình ngân hàng | Mở trực tiếp từ danh sách/hồ sơ khách; khách mới không có nợ cũng có QR; sửa số tiền, chia sẻ hoặc lưu ảnh PNG |

## Tạo đơn từ ảnh

1. Vào **Đơn hàng → Tạo đơn từ ảnh / camera (OCR)**, hoặc **Tổng quan → Quét OCR**.
2. Bấm **Chọn ảnh** hoặc **Chụp ảnh**. App đọc ảnh thật bằng mô hình trên thiết bị. Chọn chế độ **Viết tay tiếng Việt** nếu chứng từ viết tay; **Tự động** phù hợp để bắt đầu.
3. So sánh ảnh gốc và kết quả. Chọn đúng hồ sơ theo tên/số điện thoại. Nếu chưa có khách, quản lý bấm **+ Thêm khách hàng từ chứng từ**, kiểm tra thông tin và lưu; app quay lại OCR và chọn khách vừa tạo.
4. Có thể mở **Xem / sửa văn bản OCR**, sửa chữ rồi bấm **Phân tích văn bản** nếu cần.
5. Đánh dấu đã đối chiếu rồi bấm **Điền vào đơn để kiểm tra**. Tại bước 3, sửa từng dòng tên hàng, số lượng, đơn giá, tiền đã trả và hạn trả.
6. Đánh dấu đã kiểm tra, bấm **Xác nhận và lưu đơn**. Trước bước này chưa có đơn mới trong sổ. Quét lại cùng nội dung cho cùng khách không được ghi thêm khoản nợ trùng.

OCR có thể đọc sai chữ viết tay, số hoặc bố cục phức tạp. Trường không rõ được để trống hoặc cảnh báo. Nếu chỉ đọc được tổng tiền, app ghi rõ đang tạm dùng một dòng tổng để người dùng tách/sửa lại.

## VietQR thật cho khách cũ và khách mới

Tài khoản nhận tiền trong ảnh người dùng cung cấp đã được giải mã:

- Ngân hàng: **MB / MBBank**, BIN **970422**.
- Tài khoản: **0946574655**.
- Chủ tài khoản theo ảnh: **NGUYEN KIM TRUNG**.

Đây là tài khoản **cửa hàng nhận tiền**. Mọi khách thanh toán vào tài khoản này, với nội dung riêng theo mã khách; không cần thu thập tài khoản ngân hàng của từng khách.

- Vào **Khách hàng → VietQR thanh toán**, hoặc mở hồ sơ → **Mở VietQR của khách hàng**.
- Khách đang có nợ: QR mặc định điền tổng dư nợ hiện tại. Có thể sửa số tiền nếu trả một phần.
- Khách mới / chưa có dư nợ: QR bỏ trường số tiền; người trả tự nhập trong ứng dụng ngân hàng.
- Mỗi mã có nội dung `THU NO KH ...` theo ID khách. Có nút **Chia sẻ VietQR** và **Lưu ảnh VietQR**.
- Nếu cài mới hoặc sổ cũ chưa từng nhập tài khoản nhận tiền, app tự lưu tài khoản MB trên. Tài khoản đã nhập trước đó được giữ nguyên. Muốn dùng MB trong ảnh, vào **Cài đặt → Dùng MB · 0946574655 · NGUYEN KIM TRUNG**.
- Có thể đổi tài khoản nhận tại Cài đặt bằng tài khoản quản lý. Nhân viên sử dụng cấu hình đã lưu.

Kiểm tra tên người nhận do ứng dụng ngân hàng hiển thị trước khi chuyển. Tên trên màn hình app là thông tin từ ảnh/cấu hình; app không gọi dịch vụ xác minh chủ tài khoản. QR không tự thu tiền, không theo dõi biến động ngân hàng và không tự đánh dấu đã thanh toán. Sau khi đối chiếu tiền vào, vào đơn hàng và ghi nhận khoản thu.

## Mã nguồn và xây dựng

Trong thư mục dự án, chạy:

```powershell
.\gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

Mã nguồn giữ các thành phần công nợ, phiếu thu, AI tín nhiệm và firmware ESP32 của bản 4.3. Các mô hình OCR được đóng gói trong APK nên tệp cài có dung lượng lớn.
