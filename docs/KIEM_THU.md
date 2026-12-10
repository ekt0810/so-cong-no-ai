# Kết quả kiểm chứng bản 2

Ngày kiểm chứng **12/11/2026** (giờ Việt Nam). Môi trường Windows, Android Studio
JBR 25.0.3, Gradle 9.6.0, AGP 9.4.1, SDK 37. Pixel 8 giả lập Android 17/API 37,
1080 × 2400, trang bộ nhớ 16 KB. APK versionCode 2, versionName 2.0-AI,
minSdk 26. Chưa chạy trên điện thoại hoặc ESP32 vật lý.

## Kết quả

| Hạng mục | Kết quả |
|---|---|
| Build app và APK kiểm thử | Thành công |
| Unit test JVM | 41/41: 25 domain, 10 workflow, 5 sao lưu/parser, 1 gốc |
| Android instrumentation và Compose | 16/16: 3 dịch vụ thiết bị, 7 UI AI, 4 OCR offline, 1 luồng MainActivity, 1 gốc |
| Pipeline lịch sử Python | 9/9 |
| Gateway OCR Python | 9/9, mock nhà cung cấp |
| Tổng cộng | **75 ca qua**, có 2 ca gốc |
| Android Lint | **0 lỗi, 40 cảnh báo**, lintDebug thành công |
| Chế độ mạng trong lượt kiểm thử Android cuối | Wi-Fi và dữ liệu di động tắt; bật lại sau lượt chạy |

Cảnh báo lint gồm khuyến nghị version catalog/KTX/Modifier, thư viện có bản mới,
tài nguyên cũ và cấu hình dư thừa. Gateway có một cảnh báo deprecation
Starlette/httpx. Không tuyên bố dự án không còn cảnh báo.

## Luồng đã chạy

1. Tạo ảnh hóa đơn hai mặt hàng theo ngày hiện tại, nhận diện bằng PP-OCRv6 thật,
   tách đúng hai dòng, tổng 3.850.000 đ, đã trả 500.000 đ, số điện thoại và hạn trả.
2. Bấm Quét hóa đơn mẫu trong Compose → đối chiếu → điền biểu mẫu → xác nhận lưu.
   Trước xác nhận không có đơn mới; sau xác nhận số dư tăng 3.350.000 đ.
3. Chọn ảnh qua ActivityResult (stub trình chọn ảnh, không stub OCR), chạy ML Kit
   thật và ghép đúng khách KH-014.
4. Bấm Thử ảnh chữ viết tay; mô hình VietOCR trong APK đọc ảnh công khai thành
   “Bản chất của thành công”. Parser báo thiếu dữ liệu giao dịch.
5. Tách và nhận diện trang ghép từ hai ảnh chữ viết tay thật; giữ đủ hai dòng,
   CER sau bỏ dấu để kiểm tra thứ tự/nội dung dưới 15%. Vẫn có ký tự đọc sai.
6. Ảnh trắng không sinh văn bản công nợ.
7. QR được tạo thành ảnh rồi đọc lại bằng ZXing, payload khớp ngân hàng/tài khoản/
   số tiền/nội dung fixture. Không chuyển tiền.
8. Chấm điểm, hộp xác nhận áp dụng hạn mức, nhật ký, sửa bản nháp, thay ảnh xem
   trước, khởi tạo lại Activity và lưu/mở lại repository.
9. Sao lưu khôi phục giữ đồng thời số dư và ledger; tệp hỏng không đổi dữ liệu;
   nhân viên không được khôi phục/đặt lại; đặt lại demo giữ cấu hình ngân hàng.

## Phép đo chữ viết tay

Bốn ảnh lấy từ brianhuster/VietnameseOCRdataset, các hàng 0, 4, 5, 6.
Nhãn được đọc thủ công; giữ nguyên ảnh. Nguồn và revision ghi tại
`THIRD_PARTY_NOTICES.md`. Chạy VietOCR ONNX trên giả lập:

| Mẫu | Ký tự nhãn | Lỗi Levenshtein | CER |
|---|---:|---:|---:|
| handwriting-00.png | 23 | 0 | 0,00% |
| handwriting-04.png | 77 | 4 | 5,19% |
| handwriting-05.png | 68 | 0 | 0,00% |
| handwriting-06.png | 24 | 2 | 8,33% |
| Gộp | 192 | 6 | **3,125%** |

Viết thường và chuẩn hóa khoảng trắng trước khi tính; giữ dấu tiếng Việt và dấu
câu. Đây là **bốn mẫu kiểm tra tích hợp**, đã dùng khi lựa chọn tiền xử lý, không
phải benchmark độc lập. Chưa xác định trùng lặp với dữ liệu train của OCR. Không
diễn giải thành “độ chính xác 96,875% trên mọi sổ nợ”. Hai mẫu ngắn và hai mẫu dài
đều từ một nguồn; chưa có mẫu hóa đơn/sổ nợ viết tay thật của nhóm.

Bản PP-OCRv6 đơn lẻ đã được thử trước khi bổ sung VietOCR, sai nhiều dấu trên các
mẫu này. Bản cuối dùng chế độ VietOCR riêng và cắt lề trắng; không sửa kết quả
bằng cách đối chiếu đáp án mẫu. Bằng chứng gồm cả baseline và kết quả cuối.

## Huấn luyện và nghiệp vụ

Mô hình tín nhiệm đang dùng: 9.000 mẫu tổng hợp, seed 24016, chia 6000/1500/1500;
test accuracy 0,694, AUC 0,7292, Brier 0,1978. Chỉ đánh giá trên dữ liệu tổng hợp.
Tham số JSON và Kotlin phải khớp. `ml/evaluation.json` chứa số liệu đầy đủ.

Pipeline `train_history.py` kiểm tra thanh toán tương lai không ảnh hưởng đặc
trưng trước đó, loại sự kiện cùng ngày, nhãn trả một phần/đúng ngày, đơn chưa đủ
thời gian quan sát, loại nhãn vượt ranh giới chia tập, AUC đồng hạng và khả năng
học một đặc trưng có tín hiệu. Đã chạy CLI trên fixture **tổng hợp** 400 đơn,
chia 96 train / 84 validation / 164 test, loại 56 đơn vượt ranh giới. Đây là
kiểm tra pipeline đầu cuối, không thay mô hình trong APK.

Các unit test nghiệp vụ còn kiểm tra ngày nhuận/ngày hỏng, tiền âm/sai nhóm/vượt
giới hạn, thiếu lịch sử, trễ dài ngày, hạn mức 0, thu vượt dư nợ, phân quyền,
lưu thất bại, chống trùng OCR, khách không xác định và dữ liệu lưu bị hỏng.

## Lệnh tái hiện

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
python -m unittest discover -s ml -p "test_*.py" -v
python -m pytest ocr-server -q
```

Lệnh Python cần môi trường và dependencies tương ứng trong ml/ và ocr-server/.
Lượt Android cuối dùng `adb install --no-streaming -r` và `adb shell am instrument`
để giữ tệp minh chứng sau test. Tắt Wi-Fi/dữ liệu trên máy ảo trước khi chạy.
Lệnh `connectedDebugAndroidTest` có thể gỡ APK kiểm thử sau khi chạy.

## Bằng chứng trong gói

- `evidence/TEST-*.xml`: kết quả JVM.
- `evidence/android-instrumentation-v2.txt`: **OK (16 tests)**, 48,551 giây.
- `evidence/lint-results-debug.xml`: 0 lỗi, 40 cảnh báo.
- `evidence/handwriting-evaluation.json`: nhãn, kết quả, CER và thời gian từng mẫu.
- `evidence/paddle-handwriting-evaluation.json`: baseline trước nâng cấp.
- `evidence/handwriting-page.txt`, `evidence/offline-invoice.txt`: OCR thực.
- `evidence/history-cli-smoke.json`: CLI lịch sử trên dữ liệu tổng hợp.
- `evidence/ocr-server-tests.xml`: gateway mock 9 ca.
- `screenshots/`: ảnh từ Compose trên Android; ảnh chỉ chụp phần đang hiển thị
  của màn có cuộn, không phải toàn bộ nội dung.

## Phạm vi chưa kiểm chứng

Chưa benchmark độc lập trên sổ nợ thực; chưa kiểm định tín nhiệm khách thật;
chưa chụp bằng camera vật lý; chưa thử mọi máy từ Android 8 trở lên; chưa gọi
Cloud Vision thật, chuyển khoản, gửi SMS thật, điều khiển ESP32 hoặc đồng bộ
Firebase. Các việc đó không được suy ra là đã đạt từ 75 ca kiểm thử trên.

## Toàn vẹn đầu vào

ZIP và Word gốc được đọc, không sửa. SHA256:

```text
CodeApp24.zip
FD14C3AB91A91C7F7BB47E50DCD97CB3C5862BB11CFC8B57E23A6CC5C78D90DC
DoAn24-V1.docx
8B55573674B2CD2470282AA7BBB9BAEF124650DE226560BABABDD652C74C6A03
```
