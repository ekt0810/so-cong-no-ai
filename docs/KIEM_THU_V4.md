# Kiểm thử bản giao diện v4

Ngày 19/11/2026. APK 4.0-AI, versionCode 4. Thiết bị: Pixel 8, Android emulator.

- Build APK và APK kiểm thử: thành công.
- 51/51 kiểm thử JVM đạt (nghiệp vụ, AI, tự động hóa, sao lưu).
- 23/23 kiểm thử Android đạt: 19 hồi quy AI/OCR + 4 điều hướng, tái tạo Activity và bố cục chữ lớn.
- Tổng cộng: **74/74** ca kiểm thử đạt.
- Android lint: 0 lỗi, 45 cảnh báo (bao gồm quy ước tham số Modifier, API cũ và gợi ý KTX; không chặn build).
- APK ARM64 xác minh chữ ký v2 thành công.
- 70 tệp xử lý AI/dữ liệu/OCR/gateway/ML giống từng byte với bản v3.
- Dữ liệu JSON trên giả lập trước và sau cài nâng cấp + chạy kiểm thử giống từng byte.

## Luồng được xác minh

Đăng nhập/đăng xuất; 5 mục điều hướng; tìm khách và trạng thái không có kết quả; tạo đơn chỉ lưu sau xác nhận; AI hôm nay; phân tích tín nhiệm và hộp xác nhận hạn mức; VietQR được giải mã độc lập; bản nháp sửa được; OCR ML Kit từ ảnh thật; OCR hóa đơn PP-OCRv6 và chữ viết tay VietOCR; đối chiếu OCR rồi điền đơn rồi xác nhận lưu; cache ảnh; hủy tác vụ sau đăng xuất; lưu nền và chặn bấm lặp; khôi phục Activity; truy cập cài đặt, báo cáo và thiết bị; cỡ chữ 130% trong vùng màn rộng 360 dp.

Đã xem trực tiếp ảnh chụp đăng nhập, tổng quan, khách hàng, đơn hàng, AI hôm nay, tín nhiệm, nhắc nợ, OCR, cảnh báo và thống kê. Ảnh gốc ở `docs/screenshots/v4` trong ZIP mã nguồn. Nhật ký kiểm thử và báo cáo XML ở `docs/evidence/v4`.

Lần kiểm thử đầu không vào được Compose do màn giả lập đã ngủ; đã đánh thức thiết bị và chạy lại đầy đủ các nhóm đạt. Không bỏ kiểm tra nghiệp vụ để xử lý lỗi này.

Không chạy lại Python gateway/ML vì 70 tệp xử lý được giữ nguyên. Kết quả 94 ca của v3 là bằng chứng lịch sử riêng, không cộng vào 74 ca vừa chạy cho v4. Chưa kiểm thử trên điện thoại vật lý hoặc thiết bị ESP32 thật.
