# Nâng cấp Đồ án 24 - phiên bản 5.0 AI

Yêu cầu được đối chiếu theo hai ảnh người dùng cung cấp. Người dùng đã xác nhận dòng cuối ảnh 2 là **mặt hàng bằng AI**. Bản gốc 4.1 được giữ nguyên; đây là dự án nâng cấp độc lập.

## Đối chiếu yêu cầu

| Yêu cầu | Thực hiện và nơi sử dụng |
|---|---|
| Kết nối ESP32 qua Wi-Fi, theo dõi trạng thái | Tổng quan → Thiết bị ESP32. Mô phỏng trực tuyến/ngoại tuyến trong app; chưa có kết nối phần cứng. |
| Đặt hạn thanh toán, theo dõi quá hạn | Tạo/sửa đơn → hạn trả; cảnh báo cập nhật theo ngày khi app mở. |
| LED và buzzer khi đến hạn | `DeviceEngine` lấy dữ liệu thật của sổ, bật LED/còi khi còn khoản đến hạn hoặc quá hạn và khách bật IoT. |
| OLED hiển thị tên khách và số tiền nợ | OLED mô phỏng luân phiên từng khách; tổng các khoản đến hạn của khách, không cộng khoản chưa đến hạn. |
| Tự tắt cảnh báo khi trả hết | Thanh toán làm cập nhật LED/còi/OLED. Nếu còn khách khác đến hạn, cảnh báo chung tiếp tục bật. |
| Chấm điểm và dự báo trễ hạn, gợi ý hạn mức | Giữ nguyên mô hình và quy trình phê duyệt của bản 4.1. |
| Nhắc nợ kèm VietQR | Giữ nguyên tạo QR cục bộ, bản nháp, sửa/xem/chia sẻ; không tự gửi tin. |
| OCR hóa đơn, chữ viết tay và tự điền đơn | Giữ nguyên các mô hình OCR trên thiết bị và bước xác nhận trước khi lưu. |
| Xuất công nợ theo ngày ra PDF | Tổng quan → Báo cáo → Xuất công nợ theo ngày. Lọc từ/đến ngày theo **hạn thanh toán** hoặc **ngày tạo đơn**; tùy chọn bao gồm đơn tất toán. |
| Màn hình IoT hiển thị công việc AI gợi ý | OLED luân phiên trang nợ và tối đa 10 việc AI của user/phạm vi đang chọn; tự đổi mỗi 5 giây, có nút chuyển trang. |
| Mỗi user có gợi ý AI riêng | Khách có tài khoản phụ trách; AI hôm nay mặc định Việc của tôi. Admin thêm khách chưa phân công và có lựa chọn Toàn cửa hàng. Đánh dấu đã xem gắn với email tài khoản. |
| Admin quản lý đầy đủ hồ sơ khách/công ty | Thêm tên công ty, mã số thuế, email, địa chỉ công ty, ghi chú và người phụ trách. Có kiểm tra email/MST và lưu/khôi phục cùng sổ. Tìm kiếm nhận cả công ty/MST. |
| Thêm mặt hàng bằng AI | Tạo/sửa đơn → Mở trợ lý mặt hàng. Tách tên/số lượng/đơn giá từ mô tả, gợi ý từ lịch sử của đúng khách; duyệt rồi thêm vào bản nháp. |

## Thử nhanh năm mục nâng cấp

1. Đăng nhập `admin1@gmail.com`, mật khẩu `190305`.
2. **Khách hàng → chọn khách → Sửa thông tin**. Nhập công ty, MST/email nếu có và chọn người phụ trách. Lưu hồ sơ. Các trường công ty là tùy chọn, không bịa thông tin của khách cũ.
3. **Trợ lý AI**: xem Việc của tôi; chuyển Toàn cửa hàng. Đăng xuất rồi đăng nhập `nv1@gmail.com`/`nv2@gmail.com` (cùng mật khẩu demo) để thấy tập khách khác nhau. Nhân viên chưa được phân công khách có thể có danh sách đề xuất trống, đây không phải lỗi.
4. **Tạo đơn → Mở trợ lý mặt hàng**. Nhập:

   ```text
   Xi măng | 2 | 90000
   Gạch 100 viên giá 1500
   ```

   Bấm Phân tích mặt hàng → kiểm tra → tích xác nhận → Thêm 2 mặt hàng vào đơn. Tổng tiền phải là **330.000 đ**. Đơn chỉ vào sổ sau khi xác nhận và lưu đơn ở cuối màn hình. Giá lịch sử là tham khảo; trợ lý không tự bịa giá thiếu và không gọi LLM/cloud.
5. **Tổng quan → Báo cáo → Xuất công nợ theo ngày**. Chọn khoảng ngày và tiêu chí lọc → kiểm tra tổng → Lưu báo cáo PDF → chọn nơi lưu của Android. PDF A4 ngang, tiếng Việt, có tổng tiền/đã thu/còn nợ, người xuất, thời điểm xuất và số trang. Bộ lọc bao gồm cả hai ngày đầu/cuối. Admin xuất toàn cửa hàng, nhân viên xuất khách được phân công.
6. **Tổng quan → Thiết bị ESP32**. Xem LED, còi, OLED nợ và gợi ý. Tạm tắt còi giữ LED. Giờ yên lặng mặc định `21:00 - 07:00`; hai giờ giống nhau nghĩa là tắt lịch yên lặng. Mô phỏng mất Wi-Fi → thu nợ → màn hình cũ được giữ và có trạng thái chờ → kết nối lại lấy số dư mới. Khi không còn khoản đến hạn, LED/còi tắt.

## Lưu ý về số liệu và tương thích

- **PDF theo ngày là lọc đơn, không dựng số dư tại ngày quá khứ.** Cột đã thu/còn nợ phản ánh sổ tại lúc bấm xuất. App và PDF đều ghi rõ điều này.
- Đơn tạo từ v5 lưu `createdOn`; sửa đơn không đổi ngày tạo. Đơn v4.1 không có ngày tạo thì giữ `null`, không suy đoán. Báo cáo theo ngày tạo thông báo số đơn cũ thiếu ngày. Lọc theo hạn thanh toán vẫn dùng được cho dữ liệu cũ.
- Snapshot JSON nâng lên version 2 và đọc được version 1. Giữ nguyên tên tệp lưu nội bộ để đọc dữ liệu khi cập nhật app. Bản 4.1 không đọc được snapshot v2: xuất bản sao lưu v4.1 trước khi cài nếu muốn quay lại.
- Cấu hình SSID/IP/giờ yên lặng được lưu cùng sổ. Wi-Fi và trạng thái đèn/còi vẫn là mô phỏng, không dùng địa chỉ IP để gửi mạng thật.
- Mô phỏng và AI cập nhật khi app mở. Chưa có dịch vụ nền luôn chạy khi đóng app, transport ESP32, xác thực server hay đồng bộ nhiều điện thoại.
- Các tài khoản demo cố định và mô hình tín nhiệm từ dữ liệu tổng hợp được giữ theo dự án gốc. Đây là ứng dụng đồ án, không phải hệ thống xác thực/phê duyệt tín dụng thương mại.
- Trợ lý mặt hàng gồm trích xuất có quy tắc và gợi ý theo tần suất mua/giá trong lịch sử. Không tuyên bố đây là mô hình ngôn ngữ sinh văn bản. OCR vẫn dùng các mô hình đã đóng gói.

## Mã nguồn mới

- `CustomerBusinessFields.kt`, phần mở rộng `Customer`, `SnapshotCodec`: hồ sơ và lưu dữ liệu.
- `DeviceEngine.kt`, `DeviceDisplayPanel.kt`: trạng thái cảnh báo, quiet hours, mô phỏng OLED.
- `ai/ItemAssistant.kt`, `ItemAssistantPanel.kt`: tách mô tả, xếp hạng lịch sử, xác nhận mặt hàng.
- `reports/DebtReport.kt`, `reports/DebtPdfWriter.kt`, `DebtReportPanel.kt`: lọc/kiểm tra/tổng hợp và xuất PDF native.
- `DebtViewModel.kt`, `AiTodayScreen.kt`: phạm vi AI, nhật ký theo user, ngày tạo, đồng bộ mô phỏng.
- `UpgradeTest.kt`, `UpgradeDeviceTest.kt`: kiểm thử mới; giữ và chạy lại kiểm thử nền.

Xem kết quả chạy và giới hạn kiểm chứng tại `KIEM_THU_V5.md`.
