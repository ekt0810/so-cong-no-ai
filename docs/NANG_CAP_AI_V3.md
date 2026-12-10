# Bàn giao nâng cấp AI 3.0

Bản này tiếp tục từ app AI 2.0 của Đồ án 24, giữ năm yêu cầu gốc và cải thiện khả năng tự động, tốc độ, độ ổn định. Tài liệu yêu cầu `DoAn24-V1.docx` và mã gốc không bị chỉnh sửa.

## Các thay đổi nhìn thấy trong app

1. **AI hôm nay** trên Tổng quan/Cảnh báo: tự phân tích sau giao dịch, ưu tiên khách quá hạn, vượt hạn mức, sắp đến hạn hoặc cần bổ sung lịch sử. Có căn cứ, số dư và đường dẫn mở bản nháp/chi tiết. Đánh dấu đã xem không bị nhắc lại cùng việc trong ngày; giao dịch mới làm app đánh giá lại.
2. **Nhắc nợ** tự chọn giọng văn từ tình trạng khách. Người dùng vẫn có thể đổi giọng hoặc sửa nội dung. Số dư và VietQR lấy từ sổ hiện tại. Không tự gửi tin, không có tài khoản ngân hàng giả được điền sẵn.
3. **OCR Tự động** đọc nhanh, kiểm tra độ đầy đủ trường rồi chuyển bộ phân tích bố cục nếu cần. Hai bộ đọc tổng tiền khác nhau sẽ có cảnh báo. Đọc ảnh trùng trong cùng phiên có cache; luôn giữ bước người dùng đối chiếu trước khi tạo/lưu đơn.
4. **Tác vụ OCR** sống cùng ViewModel khi chuyển màn hình hoặc xoay máy. Có nút Dừng, hiển thị trạng thái chạy/chờ/hoàn tất. Đăng xuất hủy việc và không đưa kết quả cũ vào phiên mới.
5. **Khách, đơn, cảnh báo và bộ chọn khách** dùng danh sách dựng theo vùng đang nhìn. Tìm tên không dấu, điện thoại, mã đơn; OCR hiểu `+84` và `0` là cùng số điện thoại Việt Nam hợp lệ. Số điện thoại lạ không tự ghép bằng tên gần giống.
6. **Ghi sổ** chạy nền, ghi nguyên tử, chặn bấm lặp và kiểm tra phiên bản trước commit. Lỗi ghi không báo thu tiền thành công; hai tác vụ không được ghi đè lịch sử của nhau.
7. **APK theo kiến trúc**: bản ARM64 nhỏ hơn đáng kể bản universal; cùng mô hình offline, không cắt tính năng. Android Studio chọn đúng bản cho máy ảo/thiết bị khi Run.

## Cách demo trong lớp

1. Mở project `DoAn24Thu7`, Sync Gradle rồi Run. Đăng nhập `admin1@gmail.com` / `190305`.
2. Tổng quan → **Xem việc AI đề xuất**. Giải thích thứ tự ưu tiên và lý do của một khách. Đây là đề xuất kết hợp mô hình thử nghiệm và quy tắc nghiệp vụ.
3. Mở bản nháp nhắc nợ của khách đó; quan sát giọng văn tự chọn. Nếu muốn QR, tự nhập thông tin nhận tiền hợp lệ trong Cài đặt và kiểm tra lại.
4. Ghi nhận một khoản thanh toán demo; trở lại AI hôm nay. Số dư/gợi ý được cập nhật. Tất toán các đơn thì khách biến mất khỏi việc nhắc nợ.
5. Quét hóa đơn mẫu hoặc chọn ảnh ở chế độ Tự động, xem các trường và cảnh báo. Quét lại cùng ảnh để minh họa cache. Chuyển chế độ Viết tay để thử mẫu chữ viết tay có sẵn.
6. Giải thích trạng thái xử lý AI và chạy bộ `test_overload.py` để chứng minh burst/timeout/circuit. Không cần kết nối Google Cloud để chạy kiểm thử giả lập này.

## Mã nguồn để trình bày khi bảo vệ

| Phần | Tệp chính |
|---|---|
| Điểm và đặc trưng logistic | `ai/CreditEngine.kt`, `ai/CreditModel.kt` |
| Chỉ mục và ưu tiên việc hôm nay | `ai/IntelligenceEngine.kt` |
| Vòng đời, chống kết quả cũ, ghi sổ nền | `DebtViewModel.kt` |
| Cổng giới hạn tác vụ OCR | `ai/AiWorkGate.kt` |
| Tự chọn luồng OCR, cache, kiểm tra bộ nhớ | `ai/SmartOcr.kt` |
| Màn việc ưu tiên và tải hiện tại | `AiTodayScreen.kt` |
| Danh sách tối ưu | `LedgerListScreens.kt`, `CustomerPicker.kt` |
| Bảo vệ gateway | `ocr-server/app.py`, `ocr-server/load_control.py` |
| Kiểm thử quá tải | `AutoIntelligenceTest.kt`, `AutomaticAiDeviceTest.kt`, `ocr-server/test_overload.py` |

Đường dẫn Kotlin tính từ `app/src/main/java/com/example/doan24_thu7/`; bài kiểm thử nằm trong `app/src/test/` và `app/src/androidTest/`.

## Phần đã tự động và phần cần người duyệt

Tự động: phân tích lại, chọn việc ưu tiên, chọn giọng văn, soạn nháp, lập QR theo cấu hình, chọn OCR nhẹ/nặng theo trường và RAM, cache ảnh trùng, bỏ kết quả cũ, giới hạn tải và chuyển OCR local khi cloud lỗi.

Người dùng duyệt: dữ liệu OCR, hồ sơ khách, số tiền thu, tạo đơn, thay hạn mức, người nhận QR và việc gửi/chia sẻ tin. Đây là các bước bảo vệ tính đúng của sổ nợ, không nên bỏ để làm demo trông “tự động” hơn.

Không có tác vụ báo nhắc chạy thường trực khi app đã đóng. Mô hình tín nhiệm chưa được đánh giá trên dữ liệu khách hàng thật; không thể hứa “thông minh nhất” hoặc chính xác tuyệt đối. Bản này cải thiện hệ thống vận hành và tự động hóa, không thay bộ dữ liệu tổng hợp thành dữ liệu thật.

Các hàm ghi dữ liệu trong `DebtViewModel` hiện là `suspend`. Khi nhóm bổ sung nút giao diện, gọi qua `vm.submit { vm.saveOrder() }` (tương tự thu tiền, hạn mức, cấu hình) để giữ cơ chế chống bấm lặp; kiểm thử có thể gọi và chờ trực tiếp trong coroutine. Không bỏ `submit` rồi tự gọi nhiều coroutine ghi cùng lúc.

## Kiểm thử và phương án phát triển

Kết quả thực tế nằm ở `KIEM_THU_V3.md`; cơ chế, cấu hình giới hạn và hướng mở rộng nhiều cửa hàng ở `XU_LY_QUA_TAI.md`. Báo cáo Word `BAO_CAO_AI.docx` vẫn mô tả nền tảng v2; dùng kèm tài liệu nâng cấp này khi trình bày bản 3.0.
