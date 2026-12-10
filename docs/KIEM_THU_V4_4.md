# Kiểm chứng Sổ Công Nợ AI 4.4

Ngày kiểm tra: 10/12/2026. Môi trường: Android giả lập x86_64, ảnh hệ thống Android 37.2, 1080 × 2400; bản ứng dụng `4.4-OCR-VietQR`, versionCode 8.

## Kết quả

- 75 kiểm thử đơn vị đạt, không lỗi hoặc bỏ qua.
- 14 kiểm thử Android đạt trong cùng lượt chạy cuối: `MainFlowTest`, `OcrQrFlowTest`, `AiUiTest`.
- APK ARM64, các ABI khác và APK universal biên dịch thành công.
- Android Lint không có Error/Fatal. Có 38 cảnh báo; không phải tuyên bố dự án đã sạch mọi cảnh báo.

## Luồng đã chạy

- Nhận ảnh qua hợp đồng thư viện Android, thực hiện OCR trên pixel và ghép đúng khách.
- Nhận ảnh qua hợp đồng camera `TakePicture`, đọc hai mặt hàng, tổng 3.850.000 đ, đã trả 500.000 đ; hủy camera không tạo kết quả hoặc đơn.
- Mô hình PP-OCRv6 đọc ảnh hóa đơn; VietOCR đọc ảnh viết tay đóng gói sẵn trong kiểm thử.
- Thêm khách chưa có từ kết quả OCR, quay lại rà soát và ghép đúng hồ sơ vừa tạo.
- Hai bước xác nhận chặn ghi đơn trước khi kiểm tra; xác nhận cuối mới tạo đơn và dư nợ 100.000 đ trong ca thêm khách mới.
- VietQR cho khách đang nợ giải mã đúng số tiền và tài khoản MB. Sửa số tiền QR không ghi khoản thu hoặc đổi dư nợ.
- Khách mới chưa có đơn có QR không ấn định số tiền. Lưu PNG qua trình chọn tài liệu Android, đọc lại PNG và giải mã thành công.
- Mở tệp sổ cũ chưa có ngân hàng: tự cấu hình MB, giữ nguyên danh sách khách, đơn và khoản thu. Sổ đã có ngân hàng được giữ nguyên cấu hình nhận tiền.
- Đăng nhập, điều hướng và xoay màn hình; màn OCR và phần cài đặt tiếp tục hoạt động.

## Đối chiếu QR

QR gốc từ ảnh người dùng đã giải mã được tài khoản `0946574655`, BIN `970422`, dịch vụ `QRIBFTTA`, CRC hợp lệ. Bộ kiểm thử so trường tài khoản nhận của QR sinh mới với QR gốc. QR hiển thị trên màn hình cũng được giải mã bằng ZXing trong Android và OpenCV bên ngoài ứng dụng.

## Phạm vi kiểm chứng

Camera và thư viện được kiểm thử bằng Android Activity Result, với ảnh đầu vào biết trước; không phải phép thử ống kính trên điện thoại thật. Chưa thực hiện giao dịch ngân hàng, chưa xác minh trực tiếp tên chủ tài khoản với ngân hàng. Không tuyên bố OCR chính xác với mọi chữ viết tay hoặc bố cục hóa đơn. QR là mã chuyển khoản thật nhưng không phải tích hợp tự động xác nhận tiền về.

Xem `docs/evidence/v4.4/` để có nhật ký lượt Android cuối và các báo cáo kiểm thử đơn vị.
