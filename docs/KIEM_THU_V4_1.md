# Kiểm thử liên chức năng và bản sửa 4.1

Ngày 19/11/2026. VersionName `4.1-AI`, versionCode `5`.

## Các xung đột đã tái hiện và xử lý

1. **Khách của đơn bị thay bởi màn AI:** bản 4.0 dùng chung selectedCustomerId cho việc soạn đơn và duyệt khách ở AI. Nay đơn có orderCustomerId riêng, thông tin hiển thị và khi lưu đều lấy từ khách của đơn. Không cho chuyển khách của đơn đã lưu, để giữ đúng lịch sử thu tiền.
2. **Bản nháp đã xác nhận bị dùng lại:** xóa trạng thái tạm khi đăng xuất, khôi phục hoặc đặt lại demo; trở về Tổng quan sau khi thay dữ liệu. Lưu thành công tiêu thụ lần xác nhận. Lưu lỗi vẫn giữ bản nháp cho người dùng thử lại. Đơn sửa không còn tồn tại được báo lỗi thay vì tạo thành đơn mới.
3. **Tác vụ cũ ghi vào trạng thái mới:** bản sao lưu được gắn với phiên bản sổ tại lúc bắt đầu xem tệp. Nếu có giao dịch mới sau đó, khôi phục bị từ chối để người dùng kiểm tra lại. Kết quả phân tích AI và khôi phục từ phiên đăng nhập trước không được đưa vào phiên mới.
4. **Xung đột giữa OCR và thao tác khác:** dấu kiểm tra trùng đi theo khách thực sự được chọn cho đơn; lưu đơn thủ công không xóa kết quả OCR khác đang chờ kiểm tra. Khôi phục dữ liệu hủy OCR cũ và dọn bản nháp, kể cả khi tác vụ đang chờ bộ xử lý.

Đã viết kiểm thử trước khi sửa: nhóm 10 ca ban đầu tái hiện 8 tình huống thất bại trên 4.0. Nhật ký và XML trước sửa được giữ trong `docs/evidence/v4.1`. Sau sửa, bổ sung tổng cộng 15 ca JVM và 5 ca Android; vẫn chạy toàn bộ kiểm thử cũ.

## Kết quả vừa chạy

| Nhóm | Đạt |
|---|---:|
| Nghiệp vụ / AI / đồng thời / sao lưu, JVM | 66/66 |
| Giao diện và OCR thật trên Pixel 8 giả lập | 28/28 |
| Gateway OCR, giới hạn tải và lỗi dịch vụ | 14/14 |
| Xử lý dữ liệu lịch sử AI | 9/9 |
| **Tổng** | **117/117** |

Build APK và APK instrumentation thành công. Lint: 0 lỗi, 45 cảnh báo về quy ước Compose/API cũ/gợi ý mã. Các cảnh báo Python về API kiểm thử đã cũ không làm thất bại ca kiểm thử.

Đã kiểm tra thêm: OCR → đối chiếu → tạo đơn có trả trước → thu một phần → tất toán → AI bỏ nhắc nợ → đọc lại sổ; VietQR và nội dung nhắc nợ đổi đúng số dư; nhân viên không được sửa ngân hàng/hạn mức/khôi phục/xóa hồ sơ; chống lưu trùng; lỗi lưu không báo thành công; hàng chờ quá tải, hủy tác vụ, chuyển màn và tìm khách khi OCR đang chờ; tái tạo Activity; chữ lớn 130%.

Dữ liệu JSON trên giả lập trước và sau nâng cấp + chạy toàn bộ bộ kiểm thử **giống từng byte**. Kiểm thử thay dữ liệu dùng ViewModel/bộ nhớ hoặc thư mục riêng, không ghi đè sổ đang cài trên máy.

## Phạm vi

Đã chạy trên Pixel 8 giả lập, chưa xác nhận trên mọi điện thoại vật lý. Gateway dùng kiểm thử tự động với dịch vụ thay thế, không gọi Google Cloud thật. ESP32 vẫn là mô phỏng. Mô hình tín nhiệm và giới hạn ứng dụng giữ nguyên tính chất đồ án/thử nghiệm đã mô tả trong tài liệu trước.

## Dùng bản mới

Chọn APK **4.1** trong gói bàn giao này. Cài đè bằng cùng chữ ký, không cần gỡ app cũ. Các gói 4.0 và v3 được giữ làm bản đối chiếu, không phải bản mới nhất.

Mở dự án đã build ở `C:/Users/trung/Documents/Codex/DoAn24-UI-v4-build` bằng Android Studio. Khi giải nén ZIP sang máy khác, dùng đường dẫn không dấu trên Windows. Tài khoản demo `admin1@gmail.com` / `190305`; nhân viên `nv1@gmail.com` / `190305`.
