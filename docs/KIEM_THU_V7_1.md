# Kiểm chứng 7.1-OCR-VietQR

Ngày 10/12/2026. Nền nguồn: **7.0 ngày 05/12**, schema 4. Windows, JDK 25, SDK 37, giả lập Android 37.2 x86_64.

| Kiểm tra | Kết quả |
|---|---|
| Kiểm thử đơn vị | **126/126 đạt**, gồm 119 bài của nền 7.0 và 7 bài OCR/VietQR |
| Toàn bộ kiểm thử Android | **58/58 đạt**, gồm các bộ 7.0 và 6 bài OCR/VietQR mới |
| Android Lint | 0 Error/Fatal; 45 Warning và 1 Hint |
| APK | Build ARM64 và các ABI/universal; version code 9, version name 7.1-OCR-VietQR |
| Cập nhật APK thật | Cài APK 7.0 code 8, nạp sổ schema 4, mở app, cài đè 7.1 code 9 và đối chiếu lại |

## Đối chiếu dữ liệu khi cập nhật

Sổ kiểm chứng có 5 khách, 34 đơn, 34 bản ghi thu, 2 mặt hàng danh mục và 1 phiếu đã hủy; một hồ sơ có thông tin công ty/người phụ trách. Sau cập nhật, mọi trường dữ liệu ngoài ngân hàng được so bằng nội dung JSON và giữ nguyên. Ngân hàng MB được bổ sung vì cấu hình trước đang trống; `debt-previous.json` vẫn bằng đúng sổ trước nâng cấp.

## Phạm vi bộ Android

- OCR nhận ảnh qua thư viện/camera Android, hủy camera, hai dòng mặt hàng, PP-OCRv6 và VietOCR.
- Thêm khách từ chứng từ, ghép lại hồ sơ, hai xác nhận trước khi lưu.
- VietQR có số tiền và QR cho khách chưa có nợ; lưu PNG rồi giải mã; sửa QR không ghi tiền vào sổ.
- Danh mục và trợ lý mặt hàng; CSV có xem trước/xác nhận.
- Hủy khoản thu, phiếu đã hủy, PDF phiếu thu và đối chiếu khách.
- Giữ bản sổ trước, chặn sổ hỏng và phục hồi có xác nhận.
- Báo cáo, thông báo điện thoại, mô phỏng thiết bị và giao thức LAN có ACK với mock.
- Đăng nhập, điều hướng, font lớn, xoay màn hình, phân quyền và các kiểm thử hồi quy.

15 thành phần nghiệp vụ 7.0 liên quan danh mục, hủy/thu tiền, phục hồi, báo cáo, thông báo và LAN đã được đối chiếu byte với commit nền và không bị thay thế bởi code 4.4. Firmware giữ nguyên nền 7.0.

Bằng chứng nằm trong `docs/evidence/v7.1/`: báo cáo unit XML, nhật ký Android đầy đủ, lint và kết quả nâng cấp trực tiếp. Không cộng các lượt chạy lại vào tổng 184 bài khác nhau.

Camera dùng ảnh biết trước qua hợp đồng Android trên giả lập; chưa kiểm chứng mọi ống kính/máy ARM64/mạch ESP32 vật lý. Chưa thực hiện giao dịch ngân hàng thật. OCR và mô hình tín nhiệm có các giới hạn nêu trong tài liệu nguồn.
