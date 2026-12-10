> Tài liệu lịch sử của giao diện 4.0; phần phối hợp trạng thái đã được sửa tiếp trong [bản 4.1](KIEM_THU_V4_1.md). Đối chiếu 70 tệp không thay đổi bên dưới chỉ áp dụng cho thời điểm 4.0.

# Bàn giao giao diện v4 — Sổ Công Nợ AI

Ngày: 19/11/2026. Phiên bản ứng dụng: `4.0-AI`, versionCode `4`.

## Thiết kế đã thay đổi

- Nền sáng, xanh ngọc và xanh đậm; chữ, khoảng cách, thẻ thông tin và biểu mẫu thống nhất.
- Đăng nhập có nhận diện riêng; icon launcher đồng bộ với logo trong ứng dụng.
- Tổng quan: tổng phải thu, hai nhóm công nợ, thao tác nhanh Tạo đơn / Quét OCR / Nhắc nợ / Báo cáo.
- Thanh điều hướng 5 mục; trạng thái chọn đúng cả khi vào màn chi tiết. Tài khoản và Đăng xuất ở biểu tượng người dùng góc phải; cấu hình ở biểu tượng bánh răng.
- Khách hàng và đơn hàng: tìm kiếm, bộ lọc, tên viết tắt, trạng thái dễ phân biệt, thông báo khi không có kết quả; vẫn dùng LazyColumn cho dữ liệu lớn.
- AI hôm nay: công việc theo ưu tiên, căn cứ và nút mở bản nháp. Thông tin bộ xử lý mở rộng được, vẫn giữ đủ trạng thái hàng chờ và giới hạn mô hình.
- Tín nhiệm: vòng điểm, mức rủi ro, căn cứ đánh giá và gợi ý hạn mức; chỉ quản lý được áp dụng qua hộp xác nhận.
- Nhắc nợ và OCR: các tab rõ ràng; ảnh gốc, văn bản nhận diện, chọn khách và hai bước xác nhận vẫn giữ nguyên.
- Báo cáo: thêm thanh tiến độ thu tiền tính từ doanh số và tiền đã trả, không dùng số liệu trang trí.

## Đường vào các tính năng

| Chức năng giữ lại | Cách mở trong v4 |
|---|---|
| Hồ sơ, thêm/sửa/xóa khách, hạn mức | Khách hàng → chọn hồ sơ; chức năng quản lý giữ phân quyền |
| Đơn hàng, thu một phần/tất toán, lịch sử | Đơn hàng → chọn đơn |
| AI tự cập nhật / gợi ý việc cần xử lý | Trợ lý AI ở thanh điều hướng |
| Chấm điểm, dự báo thử nghiệm, hạn mức | Trợ lý AI → Tín nhiệm |
| Nhắc nợ, VietQR, giọng văn tự động, sửa và chia sẻ bản nháp | Tổng quan → Nhắc nợ |
| OCR tự động / hóa đơn / viết tay / chữ in nhanh | Tổng quan → Quét OCR; vuốt ngang các chế độ nếu màn hẹp |
| Kiểm tra OCR và điền đơn | Nhận diện → đối chiếu → chọn khách → xác nhận → sửa đơn → xác nhận lưu |
| Ngân hàng, sao lưu/khôi phục, OCR máy chủ tùy chọn | Bánh răng góc phải → Cài đặt |
| ESP32, chuông, mất Wi-Fi và hàng chờ mô phỏng | Tổng quan → cuộn đến Thiết bị ESP32; hoặc Cảnh báo |
| Cảnh báo sớm và xuất dữ liệu IoT | Tín nhiệm → cuộn đến Kết nối với phần IoT |
| Nhật ký thao tác | Tín nhiệm → cuối trang, với tài khoản quản lý |
| Thống kê | Tổng quan → Báo cáo |
| Đăng xuất | Biểu tượng tài khoản góc phải → Đăng xuất |

## Tương thích và dữ liệu

Không đổi applicationId, tên tệp dữ liệu hoặc định dạng sổ. Cài bằng APK mới (`adb install -r`) giữ dữ liệu của bản cùng chữ ký. Không cần gỡ bản cũ.

Đã đối chiếu byte của **70 tệp** AI, ViewModel, models, repository, OCR engine, mô hình, gateway và ML với gói v3: **0 tệp thay đổi**. Bằng chứng: `evidence/v4/feature-preservation.json`.

AI dự báo tín nhiệm vẫn là mô hình thử nghiệm; IoT vẫn là mô phỏng. Không tự gửi tin, xác nhận tiền về hay thay hạn mức. Không thêm tài khoản ngân hàng mặc định.

## Build và mở dự án

Mã nguồn trong ZIP chứa đầy đủ mô hình offline. Giải nén vào thư mục **không dấu** trên Windows; không dùng thư mục OneDrive có dấu làm đường build.

Trên máy hiện tại, bản build đã dùng ở `C:/Users/trung/Documents/Codex/DoAn24-UI-v4-build`. Có thể mở trực tiếp thư mục này trong Android Studio.

JDK 25 (JBR Android Studio), SDK 37, Gradle Wrapper 9.6.0 và AGP 9.4.1. PowerShell:

```powershell
$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
```

Tài khoản demo: `admin1@gmail.com` hoặc `nv1@gmail.com`; mật khẩu `190305`. Đây là tài khoản cục bộ cho đồ án.

APK ARM64 dành cho điện thoại ARM64; universal cho nhiều kiến trúc. APK debug dùng trình diễn, có mô hình offline nên dung lượng lớn. Các tài liệu v2/v3 vẫn mô tả nền tảng và kết quả tại thời điểm từng phiên bản; xem kết quả kiểm thử v4 trong tệp bàn giao kèm theo.
