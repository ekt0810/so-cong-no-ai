# Kiểm chứng 7.3-Roles

Ngày 11/12/2026, Windows/JDK 25/SDK 37, giả lập Android 37.2 x86_64. Nền 7.2, version code 11, schema 4.

## Kết quả cuối

- 149 kiểm thử đơn vị đạt; không lỗi/bỏ qua. Trong đó 10 bài mới về phạm vi, bảo toàn sổ, chuyển phiên, chống trùng OCR và AI đã xem của Người dùng.
- 64 kiểm thử Android đạt, gồm 3 bài mới: chuyển Admin sang Người dùng không giữ khách ngoài phạm vi, trang quyền Người dùng không lộ danh sách tài khoản Admin và trang Admin hiển thị danh sách tài khoản.
- Build APK và AndroidTest thành công. Lint: 0 Error/Fatal; 40 Warning, 1 Hint (cảnh báo nền vẫn còn).
- APK ARM64 xác thực chữ ký v2; chứng thư khớp 7.1/7.2. Chưa thử trên điện thoại ARM64 vật lý.

Bằng chứng: [unit XML](evidence/v7.3/unit/), [Android](evidence/v7.3/android-all.txt), [build](evidence/v7.3/build.txt), [lint XML](evidence/v7.3/lint.xml), [chứng thư](evidence/v7.3/signing-certificate.txt).

## Tình huống phân quyền

Chưa đăng nhập không đọc được khách/đơn/thu tiền/nhật ký qua danh sách công khai. Người dùng chỉ thấy khách được phân công; ID ngoài phạm vi không mở thanh toán/tạo đơn và không ghi sổ. Khách chưa phân công không tự chia cho Người dùng. Người dùng tạo đơn/thu tiền vẫn giữ nguyên khách, đơn và khoản thu ngoài phạm vi trong kho lưu đầy đủ. Đăng xuất/chuyển tài khoản xóa nháp và tính lại danh sách.

Các màn Nhật ký, sửa khách, thiết bị và thao tác quản trị bị chặn tại hàm nghiệp vụ. Chống trùng OCR và dấu đã xem AI vẫn hoạt động bằng nhật ký nội bộ dù Người dùng không xem được nhật ký.

Lượt Android đầu phát hiện lỗi danh sách AI khi dữ liệu cập nhật. Đã chụp readiness cùng report trong composition trước khi dựng LazyColumn, rồi chạy lại toàn bộ 64 bài đạt. Thẻ ESP32 được ẩn với Người dùng; kiểm thử chữ lớn cập nhật theo chính sách mới.

## Gói bàn giao và giới hạn

APK ARM64: 175001866 byte, SHA256 `98a92bb80a08a45f1e2b7713d7eeccb04caf23bcd5bf77f28ba822b22d2de4dc`. Bản Downloads có cùng SHA256.

Đây là APK debug đồ án, tài khoản cố định cục bộ; chưa có máy chủ, quản trị tài khoản trực tuyến hoặc đồng bộ nhiều máy. Người dùng là nhân viên, chưa phải cổng khách hàng. OCR vẫn cần rà soát ảnh gốc; kiểm thử không chứng minh đúng mọi hóa đơn. ESP32 thử với mock LAN, chưa thử mạch vật lý. Không thực hiện giao dịch ngân hàng.
