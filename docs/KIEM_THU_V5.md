# Kiểm chứng phiên bản 5.0 AI

Ngày chạy: **05/12/2026**, máy Windows, JDK 25, Gradle 9.6.0, SDK biên dịch 37. Giả lập Android 17 / API 37.2, x86_64, trang bộ nhớ 16 KB, 1080 × 2400, WHPX.

## Kết quả đã chạy

| Kiểm tra | Kết quả |
|---|---|
| Baseline v4.1 trước khi sửa | 66 bài unit test đạt |
| Biên dịch và đóng gói APK debug v5 | Thành công, versionCode 6 / versionName 5.0-AI |
| Unit test v5 | **83/83 đạt**, gồm 17 bài mới |
| Toàn bộ kiểm thử trên giả lập | **34/34 đạt**, gồm 6 bài giao diện/PDF mới |
| Kiểm thử bổ sung nút lưu PDF qua Android document picker | **1/1 đạt** |
| Chạy trực tiếp bộ UpgradeDeviceTest để lấy file/ảnh thực tế | **7/7 đạt**; trùng 6 bài ở lượt đầy đủ và 1 bài lưu PDF, không cộng thành bài mới |
| Android Lint | **0 lỗi, 45 cảnh báo**; chủ yếu phụ thuộc có bản mới, API đã deprecated và các cảnh báo nền kế thừa |
| PDF nhiều trang | File thật do Android PdfDocument tạo, PdfRenderer mở/render được 3 trang; pypdf xác nhận tiếng Việt, đủ 19 mã đơn, tổng 3.800.000, đã thu 950.000, còn nợ 2.850.000 VND |
| PDF rỗng | Mở được 1 trang và có trạng thái không có đơn phù hợp |
| PDF từ thao tác nút lưu | Ghi được file đích, chữ ký `%PDF-`, PdfRenderer mở được |
| Kiểm tra trực quan | Đã xem ảnh PDF trang đầu/cuối và các màn thêm mặt hàng, công ty, AI nhân viên, OLED, bộ lọc PDF; chữ Việt và bố cục đọc được, không chồng nội dung |

**Tổng số bài khác nhau ở mã nguồn cuối: 118 = 83 unit + 35 Android.** Các lần chạy lại cùng bài không được cộng thêm.

## Các tình huống mới được kiểm tra

- Snapshot v1 không có công ty/ngày tạo đọc được, không bịa ngày hoặc phân công.
- Lưu, xuất và đọc lại công ty/MST/email/địa chỉ/ghi chú/người phụ trách; từ chối trường không hợp lệ.
- Hai tài khoản nhân viên có phạm vi khách riêng; đánh dấu đã xem không làm ẩn việc của tài khoản khác.
- Đổi phạm vi trong khi phân tích không cài kết quả cũ; nhân viên không bật được phạm vi toàn cửa hàng.
- Đến hạn hôm nay/quá hạn bật LED/còi; thanh toán hết tắt cảnh báo; quiet hours/snooze chỉ tắt còi.
- Mất Wi-Fi giữ trạng thái nhận cuối, thu tiền tạo chờ đồng bộ, kết nối lại nhận số dư mới; cấu hình thiết bị được lưu lại.
- Lọc báo cáo gồm hai biên ngày; tiền đúng theo tập đơn; ngày đảo hoặc sai bị chặn; đơn cũ thiếu ngày tạo được thống kê riêng.
- Phân tích mặt hàng đúng tên/số lượng/giá, từ chối thiếu giá và số tiền mơ hồ; gợi ý chỉ dùng lịch sử khách đang chọn.
- Thêm mặt hàng cần duyệt trước; xác nhận/lưu tạo đúng đơn 330.000 VND; không tự ghi vào sổ khi vừa phân tích.
- Ngày tạo đơn lưu lần đầu và không bị đổi khi sửa.
- Giữ luồng OCR thật, chữ viết tay, VietQR, sao lưu/khôi phục, phân quyền, thanh toán, đổi phiên và các kiểm tra giao diện cũ.

## Bằng chứng

- `evidence/v5/TEST-*.xml`: kết quả unit test.
- `evidence/v5/android-full/TEST-DoAn24QA(AVD) - 17.xml`: 34 bài Android.
- `evidence/v5/android-pdf-export/TEST-DoAn24QA(AVD) - 17.xml`: kiểm tra bổ sung nút lưu PDF.
- `evidence/v5/final-checks.log`: build/unit/lint/kiểm thử bổ sung.
- `evidence/v5/artifact-device-tests.log`: 7 bài chạy trực tiếp để lấy ảnh và file PDF.
- `evidence/v5/lint-results-debug.xml`: các cảnh báo còn lại.
- `evidence/v5/v5-report.pdf`, `v5-report-empty.pdf`, `v5-ui-export.pdf`: PDF sinh thực tế trên Android.
- `screenshots/v5/`: ảnh chụp Compose và PDF được render bằng Android.

## Cách chạy lại

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Lệnh thứ hai cần giả lập/điện thoại đang kết nối. Toàn bộ phiên bản cuối có 35 bài Android. Lần chạy đầy đủ được thực hiện trước khi bổ sung bài lưu PDF, sau đó bài mới được chạy riêng; không có thay đổi mã ứng dụng sau lượt đầy đủ.

## Giới hạn kiểm chứng

- Chưa chạy trên điện thoại ARM64 vật lý; APK ARM64 đã được build, còn lượt chạy trực tiếp dùng x86_64.
- ESP32 là **mô phỏng trong app**. Không có kiểm chứng Wi-Fi/mạch/LED/buzzer/OLED vật lý.
- Lượt kiểm tra lưu PDF dùng kết quả trình chọn tệp Android được Espresso giả lập, sau đó ghi/mở file thật. Chưa kiểm tra mọi nhà cung cấp lưu trữ đám mây bên ngoài.
- Chưa kiểm định mô hình tín nhiệm trên dữ liệu khách thật; bộ dữ liệu, tài khoản và tài liệu demo là minh họa.
- Không triển khai cloud, publish, push hoặc gửi tin nhắc nợ ra ngoài.
