# Kiểm chứng bản 6.0-AI

Thực hiện ngày **05/12/2026** trên Windows, JDK 25, Gradle 9.6.0, SDK 37; giả lập Android 17 / API 37.2 x86_64, trang bộ nhớ 16 KB, màn hình 1080×2400.

| Hạng mục | Kết quả thực tế |
|---|---|
| Unit test | **102/102 đạt**, gồm 19 bài v6 mới |
| Android instrumentation | **45/45 đạt**, gồm 10 bài v6 mới; không bỏ qua bài nào |
| Chụp lại hộp thoại thu tiền | Bài xác nhận/hủy/ghi thu chạy riêng **1/1 đạt**; là bài đã có trong 45, không cộng thêm |
| Android Lint | **0 lỗi, 49 cảnh báo, 1 gợi ý**; cảnh báo gồm phiên bản thư viện, cấu trúc Compose, tài nguyên thừa và đề xuất KTX/TOML |
| Build APK | Thành công; versionCode **7**, versionName **6.0-AI**, minSdk 26, targetSdk 37 |
| Chữ ký APK | ARM64 và universal được `apksigner verify` xác thực, APK debug scheme v2 |
| Firmware ESP32 | PlatformIO `esp32dev` thành công, RAM **45.592 byte**, Flash **788.945 byte** |
| HTTP LAN | Android gọi thật tới mock cục bộ: ACK hợp lệ, bật rồi tắt đầu ra; từ chối sai khóa/sai requestId/sai trạng thái/phản hồi quá lớn |
| Khóa LAN | Kiểm tra giá trị lưu không có khóa plaintext; đọc lại khóa qua Android Keystore và đồng bộ thành công |
| Thông báo | Thực sự đăng thông báo Android từ sổ lưu riêng, hủy khi tắt tùy chọn và khi không còn nợ; chờ hệ thống xử lý đăng/hủy trước khi xác nhận |
| PDF thu tiền | File Android PdfDocument thật, **3 trang / 30 mã đơn khác nhau / tổng 4.500.000 VND**, đọc được bằng pypdf và PdfRenderer |
| CSV từ giao diện | Nút xuất ghi file thật, UTF-8 BOM, 1 khoản **1.000 VND** đúng mã đơn |
| Trực quan | Đã xem danh mục, trợ lý lấy giá SKU, nhật ký, thu tiền, hộp thoại xác nhận và PDF trang đầu/cuối; dấu tiếng Việt rõ, không chồng chữ trong mẫu kiểm tra |

**Tổng số bài khác nhau: 147 = 102 unit + 45 Android.** Chạy lại không cộng thành bài mới. Kiểm thử tự động không đồng nghĩa đã kiểm tra mọi thiết bị hoặc mọi tình huống.

## Tình huống bảo vệ dữ liệu

- Danh mục round-trip qua schema 3; đọc schema 2, cùng các bài tương thích schema 1 kế thừa.
- SKU trùng, sản phẩm sai, số JSON lẻ hoặc tràn số bị từ chối; tổng dòng hàng/sổ thu lệch không được ghi.
- Đổi giá danh mục giữ nguyên giá của đơn lịch sử; mặt hàng ngừng bán không được dùng để tự lấy giá mới.
- Tên gọi trùng nhiều mặt hàng không được chọn giá tùy tiện; giá ghi rõ trong mô tả được ưu tiên và vẫn cần đối chiếu.
- Nhân viên không sửa danh mục; các luồng phân quyền AI/ngân hàng/hạn mức cũ tiếp tục đạt.
- Hủy xác nhận thu không đổi sổ; xác nhận có revision cũ bị chặn, không chuyển khoản thu sang đơn khác.
- Ngày thu thiếu được tách riêng; tuổi nợ chia khoản dư nợ đúng một nhóm; CSV giữ dấu ngoặc/xuống dòng và xử lý chuỗi giống công thức.
- Các bài hồi quy OCR offline/chữ viết tay/VietQR, lưu AtomicFile, đổi tài khoản/khôi phục trong lúc OCR, navigation và cỡ chữ lớn đều đạt.

## Chạy lại

1. Tạo `local.properties` cho SDK của máy. Mở giả lập Android; ba bài LAN dùng gateway host `10.0.2.2`, không chạy nguyên trạng trên điện thoại vật lý.
2. Trong terminal riêng ở gốc dự án: `python tools/mock_esp32.py`. Server chỉ bind loopback `127.0.0.1:8766`, dùng khóa fixture và không ghi khóa vào log.
3. Chạy:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest
```

4. Firmware: `pio run -d firmware`. Không cần Wi-Fi thật để biên dịch; phải điền secrets riêng trước khi nạp.

Bằng chứng ở `docs/evidence/v6/`: XML unit/Android cuối, build log, lint XML, log firmware, PDF/CSV mẫu, tóm tắt JSON và log xác minh APK. Ảnh ở `docs/screenshots/v6/`. Các ảnh được chụp khi chạy giao diện với dữ liệu fixture trên giả lập; không phải ảnh mạch thực.

Trong lần đầu, bộ chụp Compose gặp nhiều root khi hộp thoại mở; đã chuyển ảnh hộp thoại sang screenshot hệ thống. Lượt sau phát hiện kiểm thử đọc trạng thái thông báo quá sớm sau lệnh hủy; đã chờ hệ thống cập nhật. Lượt đầy đủ cuối đạt 45/45. Sau đó bổ sung XML loại khóa LAN/cấu hình nhắc khỏi backup/transfer và build + lint lại thành công; không đổi logic nghiệp vụ đã kiểm thử.

## Phần chưa kiểm chứng

- Điện thoại ARM64 vật lý, Android 8–16, hành vi tiết kiệm pin theo từng hãng, lịch chạy qua đêm/reboot nhiều ngày.
- Mạch ESP32, đấu nối, OLED/còi/LED vật lý, router thực tế và mất điện. Firmware chỉ được biên dịch, giao tiếp app được thử bằng mock.
- Không có backend/cloud đa người dùng, đồng bộ nhiều máy, gửi SMS/email tự động hay xác nhận giao dịch ngân hàng.
- Mô hình tín nhiệm vẫn là mô hình minh họa trên dữ liệu tổng hợp. OCR/AI cần người dùng đối chiếu.
- Tải tối đa 20.000 đơn/50.000 khoản thu và giới hạn 5.000 dòng PDF có kiểm tra đầu vào; chưa benchmark tải cực đại trên thiết bị yếu.
