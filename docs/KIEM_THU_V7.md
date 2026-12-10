# Kiểm chứng 7.0-AI

Ngày 05/12/2026; Windows, JDK 25, Gradle 9.6, SDK 37; giả lập Android 17 / API 37.2, x86_64, trang bộ nhớ 16 KB, 1080×2400.

| Kiểm tra | Kết quả |
|---|---|
| Unit test | **119/119 đạt**, thêm 17 bài v7 |
| Bộ Android đầy đủ | **52/52 đạt**, thêm 7 bài v7, không có bài bỏ qua |
| Android Lint | **0 lỗi, 49 cảnh báo, 1 gợi ý** |
| APK debug | Biên dịch ARM64/universal, versionCode 8 / versionName 7.0-AI |
| Chữ ký | ARM64/universal được apksigner verify xác thực |
| Phiếu thu từ nút PDF | File thật qua document picker Android; một trang, khoản thu 2.000.000 VND |
| Phiếu đã hủy | Một trang; 1.500.000 VND, tiêu đề ĐÃ HỦY, đủ lý do/người/thời điểm hủy |
| Đối chiếu khách | Một trang, 7 đơn; tổng 22.000.000, đã thu 13.500.000, còn nợ 8.500.000 VND |
| CSV từ file | Trình chọn tài liệu thực hiện luồng nhập UTF-8 BOM; dừng tại xem trước trước khi xác nhận |
| Phục hồi trên Android | Tạo sổ hợp lệ → ghi bản mới → làm hỏng tệp fixture → chặn ghi thường → giữ tệp lỗi → phục hồi bản trước; UI quản lý xác nhận và mở lại sổ |

**171 bài khác nhau = 119 unit + 52 Android.** Không cộng những lần chạy lại vào tổng. Sau lượt đầy đủ, chỉ tinh chỉnh màn phục hồi: ẩn tổng quan khi chưa đọc được sổ, làm rõ việc giữ bản lỗi. Đã build/lint lại và chạy lại nhóm 7 bài FinalizationDeviceTest trên APK cuối; xem log `final-ui-tests.log`.

## Các lỗi/biên được kiểm tra

- Hủy hai lần, lý do thiếu, revision cũ, nhân viên thao tác và lưu thất bại đều không đổi dư nợ.
- Phiếu gốc giữ số tiền/ngày/người nhập; hủy có dấu vết; sổ mới nạp lại còn dữ liệu hủy.
- Schema 4 giữ metadata hủy; schema 3 thiếu các trường mới vẫn đọc đúng; các bài schema 1/2 kế thừa tiếp tục đạt.
- Trạng thái hủy không nhất quán hoặc tổng tiền đã thu không khớp bị từ chối khi ghi/khôi phục.
- Tiền thu, lịch sử dùng chấm tín nhiệm và chỉ mục AI không tính khoản đã hủy. Hủy tất toán làm dư nợ và LED đến hạn bật lại.
- CSV có BOM, dấu phẩy trong tên, ngoặc kép lồng, xuống dòng trong ô, dấu chấm phẩy, active 0/1 được đọc đúng. Header sai, thiếu ngoặc kép, SKU trùng, giá âm, trạng thái sai, vượt dung lượng bị chặn.
- Nhập CSV xung đột không ghi một phần; cập nhật SKU giữ ID cũ và giá đơn lịch sử. Bản xem trước cũ bị chặn.
- Sổ hỏng không bị ghi đè tự động; xuất bản rỗng bị chặn; không có quyền phục hồi thì không ghi. Thiếu sổ chính nhưng còn bản trước không tự tạo demo thay thế.
- Hồi quy OCR/QR/AI/phân quyền, báo cáo v5/v6, thông báo và giao tiếp LAN với mock đều nằm trong bộ 52 bài đã đạt.

## Kiểm tra trực quan và tệp

Đã xem ảnh thật của phần nhập CSV, hộp thoại hủy, lịch sử sau hủy, hộp thoại phục hồi, phần đối chiếu và các trang PDF. Chữ Việt rõ, đủ nút xác nhận/hủy trong mẫu, số tiền khớp. PDF được PdfRenderer mở/render và pypdf trích chữ/đối chiếu tổng độc lập.

Bằng chứng ở `docs/evidence/v7/`; ảnh ở `docs/screenshots/v7/`. Dữ liệu hỏng dùng trong test nằm trong thư mục fixture riêng của app test, không đụng dữ liệu người dùng.

Chạy lại bằng hướng dẫn README: bật mock `python tools/mock_esp32.py`, mở giả lập Android, chạy `gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`.

## Giới hạn còn lại

Chưa thử máy ARM64/mạch ESP32 vật lý; firmware không thay đổi từ bản v6 đã biên dịch. Không benchmark 20.000 đơn trên điện thoại yếu hoặc thử mất điện thật giữa từng thao tác ghi. Không có cloud đồng bộ, xác thực thương mại, hoàn tiền ngân hàng hay báo cáo kế toán đóng kỳ. Sổ/bản lưu trước vẫn nằm trong thiết bị; cần sao lưu JSON ra ngoài.
