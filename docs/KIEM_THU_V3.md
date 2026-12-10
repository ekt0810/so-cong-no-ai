# Kiểm chứng bản AI 3.0

Ngày 12/11/2026. Windows, Android Studio JBR 25, Gradle 9.6.0, AGP 9.4.1, Android SDK 37. Pixel 8 giả lập API 37. `versionCode=3`, `versionName=3.0-AI`, minSdk 26. Bản này chạy cùng các mô hình đóng gói của v2; không thay trọng số.

## Kết quả trên mã bàn giao

| Hạng mục | Kết quả |
|---|---|
| JVM | **51/51 qua** |
| Android instrumentation / Compose / OCR thật | **20/20 qua** |
| Gateway Python, provider giả | **14/14 qua** |
| Pipeline dữ liệu lịch sử Python | **9/9 qua** |
| Tổng | **94 ca qua**, 0 bỏ qua |
| Android lint | **0 lỗi, 40 cảnh báo**, không có Fatal |
| Build APK universal + 4 kiến trúc | Thành công |

Bằng chứng XML và tổng hợp máy đọc được: `docs/evidence/v3/summary.json`, các `TEST-*.xml`, `ocr-server-v3.xml`, `history-v3.xml`, `lint-results-debug.xml`. Các ca gốc của dự án vẫn nằm trong tổng số. Không cộng nhiều lần cùng một ca khi chạy lại.

## Các rủi ro mới đã kiểm tra

- Ghi nhận thanh toán → tính lại ưu tiên; tất toán → không còn nhắc khách đó.
- Đánh dấu đã xem → không lặp cùng việc; sang ngày mới → đánh giá lại.
- Khách thiếu lịch sử nhưng thực tế quá hạn 45 ngày → vẫn xếp việc khẩn, không bị nhãn thiếu dữ liệu che mất.
- So sánh kết quả điểm từ chỉ mục với cách quét toàn ledger: kết quả bằng nhau.
- Burst qua cổng Android: một tác vụ chạy, hàng chờ hữu hạn, tác vụ vượt sức chứa bị từ chối.
- Hủy tác vụ giữ slot đến khi cleanup kết thúc; queue timeout/lỗi engine không làm rò slot.
- Hai yêu cầu thu tiền đồng thời không ghi đè ledger từ cùng bản chụp cũ.
- Thiết bị: giả lập ổ đĩa ghi chậm, UI thread vẫn phản hồi; bấm lưu lần hai không tạo thu tiền lặp.
- Thiết bị: logout khi OCR đang bắt đầu không cho kết quả cũ quay lại.
- Thiết bị: OCR cùng nội dung lần hai dùng cache, không chạy mô hình thêm; vẫn yêu cầu đối chiếu.
- Số điện thoại `+84` ghép đúng hồ sơ dùng `0`; số lạ không được gán bằng tên trùng.
- Gateway burst 12 yêu cầu, cấu hình 2 worker + 2 chờ trong bài test: **4 trả 200, 8 trả 503**, đỉnh thực thi 2 provider, hết việc thì active/waiting về 0.
- Gateway: timeout HTTP và client hủy vẫn giữ slot cho thread provider; circuit mở sau 3 lỗi, chỉ một probe khi hồi phục, queue deadline giải phóng đúng tài nguyên.

## Phép đo và dung lượng

Bài JVM tạo **5.000 khách / 20.000 đơn giả lập** chạy xây chỉ mục + chấm điểm + lập ưu tiên trong **226 ms** ở lượt đo lưu trong XML. Đơn của bài đo đang chưa thanh toán; đây là số đo trên máy Windows hiện tại, không phải thời gian đảm bảo trên điện thoại hay năng lực phục vụ khách thật. Kiểm thử không đặt ngưỡng thời gian dễ gây sai lệch theo máy; kiểm tra số việc và tổng nợ thực tế.

APK (byte, build debug có chữ ký để cài thử):

| Kiến trúc | Dung lượng |
|---|---:|
| ARM64 | 174.150.988 |
| ARMv7 | 153.783.400 |
| x86 | 199.384.720 |
| x86_64 | 215.483.970 |
| Universal | 407.325.681 |

ARM64 giảm khoảng **57%** so với universal; giữ nguyên trọng số OCR. Đã chạy trên máy ảo x86_64; chưa có điện thoại ARM vật lý để xác nhận tốc độ/RAM/chất lượng ảnh camera trên ARM. Mã QR chỉ được đọc/đối chiếu trong test, không chuyển tiền. Chưa gọi cloud/ESP32 thật.

## Cách chạy lại

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest

# ocr-server, trong môi trường Python 3.11+ đã cài requirements-lock.txt
python -m pytest -q

# ML, trong môi trường có numpy theo ml/requirements.txt và pytest
python -m pytest -q ml/test_history.py
```

Cảnh báo lint còn lại chủ yếu là dependency/catalog/API cũ/tài nguyên và khuyến nghị Compose. Python có cảnh báo tương thích pytest plugin hoặc Starlette/httpx tùy môi trường. Các cảnh báo này không được che bằng cách tắt kiểm thử.

Phép đo chất lượng OCR bốn ảnh ở báo cáo v2 vẫn là bộ mẫu cố định nhỏ, không phải benchmark độc lập; không suy ra độ chính xác chung từ 94 ca kiểm thử chức năng này.
