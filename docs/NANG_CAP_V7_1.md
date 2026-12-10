# Sổ Công Nợ AI 7.1 — nâng cấp đúng nền 7.0 ngày 05/12

Version name `7.1-OCR-VietQR`, version code **9**, JSON schema **4**. Bản này kế thừa trực tiếp toàn bộ nguồn 7.0 ngày 05/12/2026, bổ sung luồng OCR ảnh thật và VietQR đã yêu cầu ngày 10/12. Nhánh 4.4 trước đó xuất phát từ 4.3; dùng 7.1 thay thế để có đủ chức năng 7.0.

## Các chức năng 7.0 được giữ

- Danh mục SKU, đơn vị, giá, tên gọi khác; nhập/xuất CSV có xem trước và xác nhận.
- Chọn hàng từ danh mục, trợ lý mặt hàng theo tên/SKU và lịch sử.
- Hồ sơ công ty, MST/email, người phụ trách và lọc danh sách.
- Thu tiền có xác nhận, hủy khoản thu có lý do, giữ phiếu đã hủy và nhật ký.
- Phiếu thu PDF/CSV, đối chiếu từng khách, báo cáo công nợ/thu tiền/tuổi nợ.
- Bản sổ trước lần ghi, phục hồi sổ hỏng có xem trước, giữ bản lỗi.
- Tín nhiệm AI, hạn mức, việc hôm nay, nhắc nợ, thông báo điện thoại theo lịch.
- Mô phỏng thiết bị và kết nối ESP32 LAN có ACK, firmware từ bản 7.0.

## OCR ảnh thật

Vào **Đơn hàng → Tạo đơn từ ảnh / camera (OCR)** hoặc **Tổng quan → Quét OCR**. Bấm **Chọn ảnh** / **Chụp ảnh**; app đọc ảnh trên thiết bị. Chữ in dùng Tự động/Hóa đơn/Chữ in nhanh; chứng từ viết tay có chế độ Viết tay tiếng Việt.

Kết quả OCR được ghép theo hàng để giữ cột tên hàng, số lượng, giá. Parser hỗ trợ thêm STT, một số đơn vị và dòng ngăn bằng khoảng trắng. Nút mẫu đã được bỏ khỏi luồng chính; ảnh mẫu vẫn nằm trong bộ kiểm thử.

1. Rà soát ảnh gốc và kết quả; bấm **Xem / sửa văn bản OCR** khi cần chỉnh chữ.
2. Chọn đúng khách theo tên/SĐT. Nếu chưa có hồ sơ, quản lý bấm **+ Thêm khách hàng từ chứng từ**. Lưu xong, app quay lại OCR và chọn khách vừa tạo.
3. Đánh dấu đã đối chiếu và bấm **Điền vào đơn để kiểm tra**.
4. Sửa từng dòng hàng, đã trả, hạn trả. Danh mục và trợ lý mặt hàng 7.0 vẫn dùng được ở màn này.
5. Đánh dấu đã kiểm tra và **Xác nhận và lưu đơn**. OCR và bước điền bản nháp không tự ghi nợ.

Nếu chỉ đọc được tổng tiền, dòng tổng được ghi rõ cần kiểm tra. Người dùng phải đối chiếu số và chữ; OCR không bảo đảm đúng mọi ảnh hoặc chữ viết tay.

## VietQR cho khách cũ/mới

Từ danh sách khách chọn **VietQR thanh toán**, hoặc mở hồ sơ → **Mở VietQR của khách hàng**.

- Khách có nợ: QR mặc định là tổng dư nợ hiện tại; có thể sửa số tiền trả một phần.
- Khách chưa có nợ: QR không ấn định số tiền, người trả tự nhập trong app ngân hàng.
- Mỗi khách có nội dung theo ID riêng; tài khoản nhận là **tài khoản cửa hàng**, không phải tài khoản của khách.
- Có **Chia sẻ VietQR** và **Lưu ảnh VietQR**.

Ảnh người dùng cung cấp giải mã ra MB, BIN `970422`, tài khoản `0946574655`; tên trên ảnh là `NGUYEN KIM TRUNG`. App chỉ tự cấu hình tài khoản này nếu sổ chưa có ngân hàng; cấu hình đã nhập được giữ nguyên. Quản lý có thể dùng nút **Dùng MB · 0946574655 · NGUYEN KIM TRUNG** trong Cài đặt hoặc nhập ngân hàng khác.

Kiểm tra đúng tên người nhận do ứng dụng ngân hàng hiển thị trước khi chuyển. QR không tự xác nhận tiền về và không đổi dư nợ. Ghi nhận khoản thu là bước riêng sau khi đã đối chiếu tiền vào. Với sổ minh họa, app nêu rõ QR vẫn chuyển tiền thật.

## Cập nhật và tương thích

Cài APK 7.1 đè lên bản 7.0, không gỡ app trước. Đã kiểm tra nâng cấp thực tế trên giả lập với sổ schema 4 có hai mặt hàng danh mục, hồ sơ công ty, người phụ trách và một phiếu đã hủy: khách/đơn/khoản thu/danh mục được giữ nguyên. Khi thêm ngân hàng vào sổ đang trống cấu hình, bản lưu trước vẫn giữ đúng sổ trước nâng cấp.

App đọc schema 1–4 theo nền 7.0. Đây không phải phép thử mọi sổ thực tế; nên xuất JSON trước khi cập nhật trên điện thoại đang dùng. Tài khoản demo cố định, dữ liệu cục bộ và các giới hạn mô hình AI của bản 7.0 vẫn áp dụng.
