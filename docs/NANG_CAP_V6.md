# Bản nâng cấp toàn diện 6.0-AI

Ngày bàn giao: 05/12/2026. Version code 7. Bản này kế thừa toàn bộ yêu cầu chính và năm nâng cấp của v5, bổ sung quy trình quản lý mặt hàng, báo cáo thu tiền, nhắc nền và đường kết nối ESP32 LAN. Mã nguồn gốc trong Downloads không bị chỉnh sửa.

## Các thay đổi chính

| Phần | Hành vi mới |
|---|---|
| Danh mục mặt hàng | Quản lý thêm/sửa SKU, tên, đơn vị, giá, tên gọi khác, trạng thái bán. Nhân viên xem và chọn vào đơn. Giá mới không làm đổi đơn đã lưu. |
| Trợ lý mặt hàng | Nhận SKU/tên gọi trong danh mục khi mô tả thiếu giá; nêu rõ nguồn giá và yêu cầu xác nhận. Vẫn nhận giá viết trực tiếp và gợi ý từ lịch sử khách. |
| Báo cáo công nợ | Bộ lọc khách/công ty, ngày nhanh, PDF tiếng Việt và CSV. Lọc theo hạn trả hoặc ngày tạo. |
| Báo cáo thu tiền | Tính từng khoản thực sự ghi vào sổ theo ngày thanh toán; xuất PDF/CSV. Các khoản cũ thiếu ngày được báo riêng, không đoán ngày. |
| Tuổi nợ | Chưa đến hạn, đến hạn hôm nay, quá hạn 1–7, 8–30, 31–90 và trên 90 ngày. |
| Danh sách | Tìm tên/công ty/MST/email; lọc khách còn nợ, được giao, chưa giao; sắp xếp tên/dư nợ. Đơn đến hạn hôm nay tách khỏi quá hạn. |
| Thu tiền | Hiện khách, mã đơn, số thu, dư nợ sau thu; chỉ ghi khi xác nhận thực nhận. Chặn xác nhận cũ nếu sổ đã đổi. |
| Nhật ký | Quản lý tìm trong tối đa 5.000 thao tác gần nhất, gồm người thực hiện và thời điểm. |
| Thông báo điện thoại | Tùy chọn nhắc hằng ngày khoảng 09:00 giờ Việt Nam, cả khi app không mở. Quản lý: toàn cửa hàng; nhân viên: khách được giao. Tắt/đăng xuất sẽ hủy nhắc. |
| ESP32 LAN | Cấu hình IP/khóa, quyền LAN Android 17, đồng bộ có ACK và firmware đi kèm. Mô phỏng OLED hiện có vẫn dùng được. |
| Bảo toàn sổ | Kiểm tra ID, SKU trùng, số tiền nguyên, giới hạn số, tổng dòng hàng, sổ thanh toán, liên kết khách/đơn trước khi ghi hoặc khôi phục. |

Các yêu cầu gốc giữ nguyên: điểm tín nhiệm/nguy cơ trễ hạn; gợi ý hạn mức; bản nháp nhắc nợ kèm VietQR; OCR hóa đơn/chữ viết tay; điền đơn có bước đối chiếu; ngày đến hạn; LED/còi/OLED; gợi ý riêng từng tài khoản; hồ sơ khách/công ty.

## Kiểm tra nhanh

1. Đăng nhập `admin1@gmail.com`, mật khẩu `190305` (các tài khoản `admin2`, `nv1`, `nv2` cùng miền và mật khẩu).
2. **Tổng quan → Danh mục mặt hàng → Thêm**: SKU `XM01`, tên `Xi măng`, đơn vị `bao`, giá `90000`, tên gọi khác `ximang`.
3. **Tạo đơn → Mở trợ lý mặt hàng**, nhập `XM01 | 2` hoặc `2 bao xi măng`. Phân tích phải ra 180.000 đ và chỉ rõ lấy giá từ danh mục. Kiểm tra, đánh dấu xác nhận rồi thêm vào đơn. Giá viết trực tiếp, ví dụ `Xi măng | 2 | 95000`, được ưu tiên; tên không khớp duy nhất sẽ không tự suy giá.
4. Vào một khoản nợ, nhập số thu. Nút thu sẽ mở bước xác nhận; bấm **Kiểm tra lại** phải giữ nguyên số dư. Chỉ bấm **Đã nhận tiền, ghi vào sổ** khi muốn ghi giao dịch demo.
5. **Tổng quan → Báo cáo**: mở thu tiền, chọn Hôm nay, xuất PDF/CSV; mở tuổi nợ để xem các nhóm; thử công nợ theo khách và ngày.
6. Menu tài khoản hoặc Cài đặt → **Nhật ký thao tác**: tìm `XM01`/mã đơn/tài khoản.
7. **Nhắc nợ & OCR → Cài đặt → Nhắc công nợ trên điện thoại**: bật quyền và dùng nút kiểm tra ngay. Không có nợ đến hạn thì không đăng thông báo.
8. **Thiết bị ESP32**: thử OLED mô phỏng và việc AI. Để dùng mạch thật, làm theo `firmware/README.md`; app chỉ coi LAN đồng bộ khi có ACK khớp.

## Dữ liệu và phạm vi

- Sao lưu JSON schema 3 chứa cả danh mục; đọc schema 1/2 từ bản trước. Bản cũ không đọc được schema 3. Xuất sao lưu trước khi cập nhật; không gỡ app cũ khi chưa giữ dữ liệu.
- Khôi phục có xem trước và xác nhận thay thế; dữ liệu hỏng không ghi đè. Các kết quả chọn tệp/bản nháp của phiên đăng nhập cũ không được áp dụng vào phiên mới.
- Đơn cũ không có ngày tạo được giữ thiếu ngày. Báo cáo công nợ dùng **số dư tại lúc xuất**, không dựng lại số dư lịch sử; báo cáo thu tiền mới lọc theo ngày của từng lần thu.
- PDF bảng dài có ngắt trang và lặp tiêu đề; mỗi ô tối đa bốn dòng, có dấu rút gọn khi quá dài. CSV giữ đầy đủ nội dung và dùng UTF-8 BOM, có xử lý ô giống công thức.
- Trợ lý mặt hàng chạy bằng trích xuất/quy tắc, danh mục và lịch sử trên máy; không gọi LLM/cloud. AI tín nhiệm vẫn là mô hình minh họa huấn luyện bằng dữ liệu tổng hợp.
- Tài khoản là demo cố định, sổ lưu cục bộ trên từng máy; chưa có máy chủ đồng bộ đa điện thoại hay xác thực thương mại. Việc gán khách cá nhân hóa AI/thông báo/báo cáo thu tiền, không biến toàn bộ ứng dụng thành hệ thống cách ly dữ liệu nhiều tổ chức.
- Thông báo dùng lịch không chính xác tuyệt đối; Android tiết kiệm pin có thể trì hoãn. Force-stop từ Cài đặt Android có thể ngừng nhắc tới khi mở lại app. Không tự gửi SMS/email cho khách.
- ESP32 nhận trạng thái khi app ở phía trước; firmware tắt đầu ra sau 120 giây mất cập nhật. Chưa kiểm thử mạch thật/điện thoại ARM64 thật.

## Phần mã mới

Kotlin nằm dưới `app/src/main/java/com/example/doan24_thu7/`: `catalog/`, `CatalogScreen.kt`, `AnalyticsPanels.kt`, `reports/LedgerAnalytics.kt`, `reports/TableExporter.kt`, `AuditScreen.kt`, `PaymentConfirmation.kt`, `notifications/`, `NotificationSettingsPanel.kt`, `iot/Esp32Protocol.kt`, `iot/Esp32Bridge.kt`, `LanDevicePanel.kt`, `data/LedgerValidator.kt`.

Firmware nằm tại `firmware/`. Mock LAN cho kiểm thử giả lập nằm tại `tools/mock_esp32.py`. Kết quả kiểm chứng nằm trong `KIEM_THU_V6.md` và `evidence/v6/`.
