# Sổ Công Nợ AI 8.0-Assistant

Nền 7.4-OCR-Fix, versionCode 14, tệp sổ phiên bản 4. Không cần khóa AI hoặc dịch vụ bên ngoài cho các tính năng mới. Dữ liệu demo và tài khoản mẫu chỉ phục vụ học tập. Hãy sao lưu sổ trước khi thử gói debug được ký trên máy khác.

## Hỏi sổ bằng tiếng Việt

Vào **AI hôm nay**, chọn phạm vi **Việc của tôi** hoặc **Toàn cửa hàng** theo quyền. Mở **Hỏi sổ bằng tiếng Việt** và nhập câu hỏi ngắn có hoặc không có dấu. Có bảy chủ đề để chọn trực tiếp.

| Câu hỏi | Phạm vi phép tính |
| --- | --- |
| Tổng dư nợ | Tổng còn lại của mọi đơn thuộc phạm vi |
| Ai đang trễ hạn? | Số tiền trễ ít nhất một ngày |
| Đến hạn hôm nay | Khoản có hạn đúng hôm nay |
| 7 ngày tới | Từ ngày mai đến hôm nay + 7, tách khỏi hôm nay |
| Đã thu hôm nay | Phiếu có ngày thu hôm nay, loại phiếu đã hủy |
| Ai vượt hạn mức? | Phần vượt trần của từng khách, cộng các phần dương |
| Nợ rủi ro cao | Dư nợ nhóm HIGH, bỏ hồ sơ chưa đủ lịch sử |

Trợ lý trả tổng tiền, số khách và tối đa ba hồ sơ có giá trị lớn nhất. Chạm **Đối chiếu hồ sơ** để kiểm tra đơn gốc. Không hỗ trợ tên riêng trong câu hỏi, khoảng ngày tùy ý hay yêu cầu ghi sổ. Phạm vi của trợ lý theo bộ lọc AI. Thẻ tổng quan cũ tính cả hôm nay và 7 ngày kế tiếp.

[LedgerAssistant.kt](../app/src/main/java/com/example/doan24_thu7/ai/LedgerAssistant.kt) dùng TF-IDF nhị phân trên từ và cặp từ liền nhau của các câu mẫu. So sánh cosin với từng mẫu, lấy giá trị cao nhất từng nhóm. Ngưỡng nhận là 0,52 và khoảng cách với nhóm thứ hai từ 0,10. Khi có từ lạ hoặc không đủ chắc chắn, chọn chủ đề bằng nút. Các ngưỡng mang tính thực nghiệm. Tiền lấy từ sổ, không do mô hình sinh. Hệ thống tính cùng lần phân tích với bảng việc hôm nay và vô hiệu kết quả cũ khi đổi ngày, đổi tài khoản, thay phạm vi hoặc cập nhật sổ.

## Điểm tín nhiệm và rà soát chứng từ

- Mở **Tín nhiệm → Giải thích điểm AI** để xem từng tích giữa đặc trưng và hệ số, sắp giảm dần. Tổng năm tích cộng hệ số chặn bằng z trước hàm logistic. Mô hình dùng dữ liệu tổng hợp. Các số này không phải tỷ lệ phần trăm và không chứng minh nguyên nhân.
- **Quét OCR** hiển thị vị trí hai dòng giống nhau sau khi chuẩn hóa tên, số lượng và giá. Có thể giữ cả hai dòng nếu hóa đơn thực sự có hai mặt hàng giống nhau. Chênh lệch tổng tiền ghi rõ thiếu hay thừa bao nhiêu. Bước xác nhận cuối vẫn bắt buộc.

## Thiết bị và bản mô phỏng

Firmware cùng phiên bản bổ sung cảnh báo trước 1–3 ngày, chớp theo mức và chỉ phát xung khi thay đổi mức. Xem [đấu nối](../firmware/README.md) và [mã bộ định thời](../firmware/include/AlertPattern.h).

Mở [trang mô phỏng](../tools/alert-demo.html) trong trình duyệt sau khi tải mã nguồn. Đây là mô phỏng một đơn, cách ly với sổ thật. Chọn hôm nay, quá hạn, tạm tắt còi, thu một phần, thu hết rồi hủy lần thu cuối. So sánh phản hồi giữa 7.4 và 8.0. Trang chỉ mô tả tiếng còi bằng chữ.

## Biên dịch và giới hạn

Dùng JDK 25, Android SDK 37.0, Gradle 9.6.0 và Build Tools 36.0.0. Trên Windows chạy `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`. Thêm tùy chọn `-PpreviewInstall=true` để tạo gói cài riêng `com.example.doan24_thu7.preview` có thể dùng cạnh bản cũ trên cùng điện thoại. Để thử ESP32 dùng `pio run -d firmware`. Giữ thông tin kết nối thật ngoài Git. [Kết quả và phần cần thử tiếp](KIEM_THU_V8.md).
