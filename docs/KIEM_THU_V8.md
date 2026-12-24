# Kiểm thử Sổ Công Nợ AI 8.0-Assistant

Ngày 24/12/2026, mã ứng dụng phiên bản 14, định dạng sổ 4. Môi trường Windows x64, Temurin JDK 25, Gradle 9.6.0 và Android SDK 37.0. [Tổng hợp theo lớp kiểm thử](evidence/v8/results.json).

## Các phép kiểm tra

| Nhóm | Kết quả |
| --- | --- |
| JVM | 180/180 ca đạt, 15 lớp, 0 lỗi, 0 bỏ qua |
| Lịch sử giao dịch | Chạy lại 9/9 ca Python thành công |
| Hồi quy logistic | Huấn luyện lại trên bản sao với NumPy 2.3.5. Kết quả JSON khớp tệp đánh giá trong dự án, accuracy 69,4% và recall lớp trễ 45,16% trên dữ liệu tổng hợp |
| ESP32 | PlatformIO, đích esp32dev, RAM 45.600 byte, Flash 789.969 byte |
| Nhịp cảnh báo | Chương trình C++ độc lập biên dịch sang WebAssembly và chạy bằng Node, mã kết thúc 0. Có kiểm tra lặp mức, tắt còi và tràn bộ đếm thời gian |
| Mô phỏng web | 28 kiểm tra trên Edge, kiểm tra thêm chiều ngang ở 375 px |

Các lượt đóng gói debug và APK kiểm thử Android đều hoàn tất. Lần lintDebug trong quá trình phát triển ghi nhận 48 cảnh báo và 1 gợi ý, không có Error/Fatal. Sau đó, cấu hình cài song song đã được kiểm tra riêng bằng assembleDebug và 180 ca JVM. Gói thử ARM64 có ID `com.example.doan24_thu7.preview`, nhãn `Sổ Công Nợ AI 8.0`, chữ ký APK v2 hợp lệ. Nó không đọc chung sổ với ứng dụng cũ.

### 21 ca JVM mới so với bản nền

- **LedgerAssistantTest** gồm 12 ca. Kiểm tra truy vấn có dấu và không dấu, chủ đề mơ hồ, thời gian không hỗ trợ, toàn bộ câu mẫu, phạm vi trống, tiền vượt hạn mức, lịch sử mỏng, phiếu hủy, ba hồ sơ lớn nhất và số dư sau khi ghi thu. Một ca ban đầu nhận nhầm “đã thu hôm qua” thành “đã thu hôm nay”. Đã bổ sung kiểm tra khoảng ngày và chạy lại bộ kiểm thử.
- **InvoiceChecksTest** gồm 5 ca. Giữ dòng nghi trùng để người dùng xem lại, kiểm tra chênh lệch hai chiều, dữ liệu thiếu và khoản trả trước vượt tổng.
- **AlertLevelTest** gồm 4 ca. Kiểm tra các mốc 1–3 ngày, nhóm đã thanh toán, khách tắt IoT, ưu tiên quá hạn, giới hạn số tiền và cờ tương thích với thiết bị cũ.

### Chạy lại

Tại thư mục gốc với các công cụ đã cài đặt, trên Windows dùng các lệnh sau.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
.\gradlew.bat -PpreviewInstall=true :app:testDebugUnitTest :app:assembleDebug
python -m unittest discover -s ml -p "test_*.py" -v
pio run -d firmware
```

## Giới hạn

Chưa chạy bộ kiểm thử giao diện 8.0 trên giả lập hay điện thoại, chưa nạp mạch thật, chưa đo GPIO và chưa thử giao dịch ngân hàng. 67 ca Android của 7.4 thuộc [hồ sơ bản nền](KIEM_THU_V7_4.md). Chưa có bộ câu hỏi tiếng Việt độc lập để ước lượng độ đúng của phân loại ý định. Kiểm thử câu mẫu chỉ xác nhận hành vi dự kiến trong các tình huống đã chọn.
