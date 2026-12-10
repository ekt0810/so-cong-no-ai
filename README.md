# Sổ Công Nợ AI — Đồ án 24, phiên bản 4.4

## Tải app và đọc giải thích code

- **[Tải APK 4.4 trong Releases](https://github.com/ekt0810/so-cong-no-ai/releases/tag/v4.4.0)** — chọn `SoCongNo-4.4-arm64.apk` cho điện thoại Android ARM64. Cài cập nhật lên bản trước, giữ nguyên dữ liệu.
- **[Giải thích code bằng tiếng Việt](docs/GIAI_THICH_CODE.md)** — bắt đầu từ cấu trúc dự án, rồi đọc từng luồng OCR, ghép khách, lưu đơn, thanh toán, VietQR, AI và ESP32. Có ví dụ và sơ đồ.
- **[Hướng dẫn sử dụng 4.4](docs/HUONG_DAN_4_4.md)** · **[Kết quả kiểm thử](docs/KIEM_THU_V4_4.md)** · **[Mục lục tài liệu](docs/README.md)**.

Mã nguồn và mô hình OCR nằm trong kho; APK đặt trong Releases để không làm nặng lịch sử Git. Kho này chứa thông tin tài khoản nhận tiền theo yêu cầu của chủ cửa hàng; khi dùng cho cửa hàng khác, đổi cấu hình trong app hoặc `ShopPaymentDefaults.kt`.

## Bản hiện tại

**4.4-OCR-VietQR** đưa chọn/chụp ảnh thật ra luồng tạo đơn, bỏ nút mẫu, giữ cột OCR theo hàng và hỗ trợ thêm kiểu bảng. Có thể thêm khách chưa tồn tại ngay từ OCR, quay lại ghép hồ sơ rồi xác nhận lưu đơn. VietQR hiện ngay trong danh sách/hồ sơ khách, hỗ trợ khách mới chưa có nợ, số tiền tùy chỉnh, chia sẻ và lưu PNG. Tài khoản MB do chủ cửa hàng cung cấp được cấu hình khi sổ chưa có tài khoản nhận; cấu hình hiện có được giữ nguyên. Xem [hướng dẫn 4.4 và phân biệt tính năng đã có](docs/HUONG_DAN_4_4.md).

**4.3-SoThu** bổ sung sổ thu theo kỳ và hình thức thanh toán, xác nhận khoản thu, phiếu PDF và xuất CSV theo bộ lọc cho quản lý. Dùng biểu tượng kính lúp để tra khách, đơn hoặc mã phiếu. Dữ liệu 4.2 mở trực tiếp. Các phiếu cũ thiếu hình thức và số dư lịch sử được giữ nguyên thông tin ban đầu.

**4.2-ESP32** bổ sung ghép mạch Wi-Fi, xác nhận đồng bộ, cảnh báo theo số dư thực tế và firmware cho ESP32 DevKit. Bấm các nhóm hạn trả trên Tổng quan để xem đơn tương ứng. Hồ sơ khách hiển thị năm lần thu gần nhất. Xem [hướng dẫn ghép mạch và thử thanh toán](firmware/CounterDesk/README.md).

**Phiên bản trước 4.1-AI.** Sửa xung đột khách của đơn, bản nháp giữa phiên đăng nhập/khôi phục, kết quả AI cũ và phối hợp OCR. Xem [kiểm thử liên chức năng 4.1](docs/KIEM_THU_V4_1.md).

**Giao diện từ bản 4.0:** Thiết kế lại giao diện sáng, tổng quan tài chính, danh sách khách hàng/đơn hàng, AI hôm nay, tín nhiệm, nhắc nợ, OCR, thống kê và biểu tượng ứng dụng. Giữ nguyên phần xử lý AI, lưu dữ liệu và chống quá tải của v3. Xem [bàn giao giao diện v4](docs/GIAO_DIEN_V4.md).

**Nền tảng v3:** Thêm AI hôm nay tự cập nhật theo giao dịch, giọng văn tự chọn, OCR Tự động, cổng chống quá tải chung, hủy việc đúng vòng đời, cache ảnh trùng, lưu sổ nền và danh sách dựng theo vùng hiển thị. Năm chức năng nền tảng v2 bên dưới vẫn được giữ.

- [Hướng dẫn nâng cấp và kịch bản demo v3](docs/NANG_CAP_AI_V3.md).
- [Cơ chế quá tải đã cài và hướng mở rộng](docs/XU_LY_QUA_TAI.md).
- [Kết quả 94 ca kiểm thử v3](docs/KIEM_THU_V3.md).

**Gói cài:** chọn ARM64 cho điện thoại ARM64, x86_64 cho Pixel 8 giả lập; chọn universal nếu chưa rõ kiến trúc. Mỗi APK là một app cài độc lập, không cần cài nhiều gói cùng lúc. Gói ARM64 khoảng 174 MB, universal khoảng 407 MB. Đây là APK debug dùng kiểm thử/đồ án, chưa phải bản phát hành lên cửa hàng.

**Demo mới:** đăng nhập → thanh điều hướng → **Trợ lý AI**. AI tự phân tích khi app đang mở; không có dịch vụ nhắc nợ thường trực khi đã đóng app. Không tự gửi tin, phê duyệt hạn mức hoặc xác nhận đã nhận tiền.

Bản mở rộng Android từ `CodeApp24.zip`, đối chiếu ảnh đề bài và `DoAn24-V1.docx` được cung cấp. Bản này triển khai năm chức năng AI trong ứng dụng Jetpack Compose, có mã huấn luyện mô hình, OCR trên thiết bị, máy chủ OCR chữ viết tay tùy chọn và bộ kiểm thử. OCR hóa đơn và chữ viết tay tiếng Việt chạy trên thiết bị, không cần API key hoặc máy chủ. Bản 4.4 dùng chọn/chụp ảnh thật trong luồng chính; các ảnh mẫu được giữ trong mã nguồn để kiểm thử. Có sao lưu/khôi phục JSON và quy trình huấn luyện từ CSV có ngày giao dịch.

## Mở và chạy

1. Clone/giải nén vào đường dẫn không dấu (ví dụ `C:/Projects/so-cong-no-ai`) và mở thư mục gốc có **settings.gradle.kts** bằng Android Studio. AGP trên Windows không hỗ trợ ổn định đường dẫn có dấu. Giữ toàn bộ thư mục; không chỉ chép đè MainActivity.kt.
2. Dùng JDK 25, Android SDK 37 và Gradle Wrapper đi kèm. Các phiên bản này kế thừa dự án gốc; đã build với cấu hình đó. Android Studio sẽ tạo `local.properties` theo máy của bạn.
3. Sync Gradle, chọn thiết bị Android 8.0 trở lên và Run `app`. Lần sync đầu cần mạng để tải thư viện. APK đã đóng gói ML Kit, PP-OCRv6 và VietOCR; không tải mô hình khi mở app. Vì chứa mô hình và thư viện native cho nhiều kiến trúc, APK khoảng 407 MB; nên có ít nhất 1,5 GB trống khi cài.
4. Đăng nhập tài khoản có sẵn dưới đây. **Tổng quan → Mở Trợ lý AI** để vào phần mới.

| Vai trò | Tài khoản | Mật khẩu |
|---|---|---|
| Quản lý | admin1@gmail.com hoặc admin2@gmail.com | 190305 |
| Nhân viên | nv1@gmail.com hoặc nv2@gmail.com | 190305 |

Đây là bốn tài khoản cố định theo tài liệu đồ án, không phải hệ thống xác thực cho sản phẩm thương mại. Dữ liệu khởi tạo là minh họa, có nhãn trong giao diện. Tên khách giữ theo dự án gốc; lịch sử giao dịch thêm vào là giả định và không đại diện cho người thật.

## Năm chức năng được triển khai

| Yêu cầu | Cách sử dụng | Mã chính |
|---|---|---|
| AI 1 Chấm điểm và dự báo trễ hạn | Trợ lý AI → chọn khách → xem điểm, xác suất thử nghiệm, lý do | `ai/CreditEngine.kt`, `ai/CreditModel.kt`, `ml/train_model.py` |
| AI 2 Gợi ý hạn mức | Xem hạn mức đề xuất, dư nợ và phần có thể cho thêm; quản lý xác nhận áp dụng | `CreditEngine.kt`, `DebtViewModel.applyLimit` |
| AI 3 Soạn nhắc nợ và VietQR | Cài tài khoản ngân hàng → chọn giọng văn → sửa bản nháp → sao chép, chia sẻ hoặc mở SMS | `ai/ReminderComposer.kt`, `ai/VietQr.kt`, `AiReminderScreen.kt` |
| AI 4 OCR hóa đơn và sổ nợ | Quét OCR → Hóa đơn hoặc Viết tay tiếng Việt → chọn ảnh/chụp camera; xử lý offline | `ai/OfflineDocumentOcr.kt`, `ai/VietnameseHandwritingOcr.kt` |
| AI 5 Điền đơn và kiểm tra | Xem văn bản/ảnh gốc → chọn đúng khách → xác nhận đối chiếu → sửa đơn → xác nhận lưu | `ai/InvoiceParser.kt`, `OrderFormScreen.kt`, `DebtViewModel.kt` |

Trong bảng, đường dẫn Kotlin được tính từ `app/src/main/java/com/example/doan24_thu7/`.

## Cấu hình VietQR

Trong **Nhắc nợ & OCR → Cài đặt**, quản lý nhập tên cửa hàng, tìm ngân hàng hoặc nhập BIN, nhập tài khoản và tên người nhận rồi lưu. Danh mục 48 ngân hàng hỗ trợ chuyển khoản được lấy từ API VietQR ngày 11/11/2026 và đóng gói trong `assets/banks.json`; có thể nhập BIN mới bằng tay.

QR hiển thị trong app được tạo tại chỗ, chứa ngân hàng, tài khoản, số dư nợ và nội dung. Chia sẻ gồm ảnh PNG và bản nháp. Mở SMS chỉ mở ứng dụng nhắn tin, **không gửi tự động**. Bản nháp chứa thêm Quick Link HTTPS đến VietQR. Khi mở liên kết, nhà cung cấp ảnh nhận các tham số thanh toán trong URL; khi dùng chính thức, cấu hình mã mẫu riêng theo tài liệu VietQR. Nếu liên kết ảnh không hoạt động, QR PNG được tạo trên thiết bị vẫn dùng để đối chiếu/đọc.

Bản 4.4 cấu hình tài khoản MB do chủ cửa hàng cung cấp nếu sổ chưa có tài khoản nhận tiền; tài khoản đã cấu hình trước đó được giữ nguyên. Xem chi tiết tại [hướng dẫn VietQR 4.4](docs/HUONG_DAN_4_4.md). Tài khoản toàn số 0 trong kiểm thử chỉ là fixture, **không dùng chuyển tiền**. Kiểm tra người nhận thực tế bằng ứng dụng ngân hàng trước khi dùng. App không tích hợp thông báo giao dịch ngân hàng: tạo/quét QR không có nghĩa đã nhận tiền. Nhân viên phải ghi nhận thanh toán tại màn Thanh toán.

## OCR

Ba chế độ được đóng gói sẵn:

- **Hóa đơn:** PP-OCRv6 phát hiện và đọc chữ, ghép các ô cùng hàng để parser tách mặt hàng.
- **Viết tay tiếng Việt:** PP-OCRv6 tách dòng; VietOCR Transformer tinh chỉnh cho chữ viết tay tiếng Việt đọc từng dòng. Ảnh một dòng được nhận diện trực tiếp. Cắt lề trắng trước khi đổi kích thước giúp giữ nét và dấu.
- **Chữ in nhanh:** ML Kit Latin, phù hợp chứng từ chữ in rõ.

Ở bản 4.4, bấm **Chọn ảnh** hoặc **Chụp ảnh** để đọc chứng từ thật. `DemoDocuments.kt` và ảnh chữ viết tay công khai vẫn được dùng trong bộ kiểm thử tự động, không còn nút quét mẫu trong luồng chính. Đây là dữ liệu kiểm thử, không phải giao dịch hay sổ nợ thật.

Kết quả hiện cùng ảnh gốc và các cảnh báo cần rà soát. Bấm **Xem / sửa văn bản OCR** để mở văn bản và chi tiết nhận diện. Độ tin cậy mô hình không phải xác suất đúng đã hiệu chuẩn. Một ký tự/số tiền vẫn có thể sai dù không có cờ cảnh báo. Không tự sửa số tiền bằng suy đoán. Chứng từ chữ nghiêng, ảnh tối, nét dính hoặc nhiều cột có thể cần cắt ảnh và sửa thủ công.

Các mô hình pretrained do tác giả bên ngoài cung cấp; nguồn, giấy phép và SHA256 nằm trong `ocr-engine/` và `app/src/main/assets/models/vietocr/`. Nhóm tích hợp suy luận Android, tiền xử lý, parser, giao diện kiểm tra và kiểm thử; không nhận là đã tự huấn luyện OCR từ đầu.

Gateway Google Cloud Vision trong `ocr-server/` là lựa chọn phụ, không cần để demo năm chức năng. Chỉ gọi cloud khi nhập cấu hình và xác nhận gửi ảnh.

Parser nhận nhãn tiếng Việt có/không dấu. Dòng hàng rõ ràng có dạng:

```text
Khách hàng: Nguyễn Văn Hùng
SĐT: 0908412889
Xi măng | 2 | 100.000
Gạch | 3 | 50.000
Tổng tiền: 350.000
Đã trả: 50.000
Hạn trả: 20/11/2026
```

Nếu không tách được mặt hàng nhưng đọc được tổng tiền, app tạo **một dòng tạm** mang nhãn cần kiểm tra. Không đọc được trường nào thì giữ trống/cảnh báo, không tự điền dữ liệu mẫu. Hạn trả thiếu năm không được đoán. Chọn khách bằng số điện thoại; tên chỉ được dùng khi không đọc được SĐT và chỉ có một hồ sơ khớp. Chứng từ được xác nhận vẫn phải qua bước lưu đơn. Có chặn chứng từ trùng theo dấu vân tay văn bản đã chuẩn hóa và mã khách; ảnh khác/OCR khác có thể cần người dùng phát hiện trùng thủ công.

## Dữ liệu và phân quyền

Khách, đơn, sổ thu tiền, cấu hình VietQR và nhật ký được lưu cùng một tệp riêng của ứng dụng bằng AtomicFile. Ghi lỗi thì số dư trong bộ nhớ không đổi. Dữ liệu hỏng không bị ghi đè bằng dữ liệu mẫu. ViewModel giữ trạng thái khi xoay màn hình; dữ liệu đã lưu được nạp lại khi khởi động. Bản nháp chưa lưu và token OCR không được cam kết phục hồi sau khi hệ điều hành hủy tiến trình.

Nhân viên được tạo đơn, thu tiền, xem AI, OCR và soạn nhắc nợ. Chỉ quản lý được áp dụng hạn mức hoặc đổi tài khoản ngân hàng. Không xóa khách đã có giao dịch, không xóa đơn đã có thanh toán; điều này giữ căn cứ cho phân tích AI. Không sửa số đã thu bằng biểu mẫu sửa đơn. Đối với sản phẩm thực tế nên bổ sung quy trình hủy/điều chỉnh kế toán thay vì xóa lịch sử.

## Sao lưu và chuẩn bị demo

Quản lý vào **Nhắc nợ & OCR → Cài đặt → Dữ liệu và buổi demo** để xuất JSON qua trình chọn tệp Android. Khôi phục chỉ được ghi sau khi tệp vượt kiểm tra tính nhất quán và bạn xác nhận thay thế. Tệp hỏng không làm đổi dữ liệu hiện tại.

Nút **Đặt lại dữ liệu demo** chỉ có với bộ dữ liệu mang cờ demo. Nó tạo lại giao dịch theo ngày hiện tại, giữ cấu hình ngân hàng và yêu cầu xác nhận. Xuất bản sao lưu trước nếu muốn giữ các thay đổi.

## Chạy kiểm thử

Từ thư mục dự án, sau khi cấu hình SDK/JDK:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Lệnh thứ hai cần thiết bị/giả lập đang kết nối. Báo cáo HTML được tạo trong `app/build/reports/`. Chi tiết kết quả hiện tại nằm trong `docs/KIEM_THU_V3.md`; `docs/KIEM_THU.md` giữ kết quả lịch sử v2.

Huấn luyện lại mô hình minh họa:

```powershell
python -m venv .venv-ml
.\.venv-ml\Scripts\python.exe -m pip install -r ml/requirements.txt
.\.venv-ml\Scripts\python.exe ml/train_model.py
```

Script ghi đồng thời `CreditModel.kt`, `assets/credit_model.json` và `ml/evaluation.json`. Build lại ứng dụng sau khi thay mô hình.

Để huấn luyện từ lịch sử có ngày tạo, hạn mức tại thời điểm tạo và từng lần thanh toán, xem `ml/README.md` và `ml/train_history.py`. Script chia theo thời gian, loại nhãn vượt ranh giới và xuất mô hình ứng viên riêng. Không bịa ngày tạo từ bản sao lưu vốn chưa lưu trường đó.

## Tài liệu đi kèm

- `docs/BAO_CAO_AI.md`: cơ sở thiết kế, công thức, dữ liệu, giới hạn và hướng phát triển.
- `docs/BAO_CAO_AI.docx`: báo cáo Word nền tảng v2 (đọc kèm `docs/NANG_CAP_AI_V3.md` và `docs/XU_LY_QUA_TAI.md` khi trình bày v3), có mục lục, ảnh minh chứng, kết quả và kịch bản bảo vệ; điền thông tin sinh viên ở trang đầu.
- `docs/KICH_BAN_DEMO.md`: kịch bản thao tác và nội dung giải thích khi bảo vệ.
- `docs/TICH_HOP_NHOM.md`: các điểm tích hợp Android, dữ liệu thanh toán, payload IoT.
- `docs/KIEM_THU.md`: kết quả thực tế, phạm vi đã kiểm chứng và chưa kiểm chứng.
- `ml/README.md`: chuẩn CSV và huấn luyện lại bằng lịch sử có ngày tháng.
- `ocr-server/README.md`: cấu hình gateway OCR cloud tùy chọn.
- `THIRD_PARTY_NOTICES.md`: nguồn và giấy phép mô hình, mẫu ảnh.
- `docs/screenshots/`: ảnh kiểm tra giao diện trên giả lập.

## Phạm vi bàn giao

Dùng ZIP đầy đủ để mở dự án vì mô hình ONNX được đóng gói trong assets. Tệp
`AI-changes.patch` chỉ phục vụ xem thay đổi văn bản, không chứa trọng số, ảnh và
các tệp nhị phân; không thể chỉ áp dụng patch rồi bỏ qua tài nguyên trong ZIP.

Mô hình tín nhiệm là **mô hình thử nghiệm huấn luyện bằng dữ liệu tổng hợp**, không phải hệ thống phê duyệt tín dụng đã được kiểm định. Hạn mức là gợi ý để quản lý đánh giá. Các chỉ số ML đi kèm không được diễn giải thành độ chính xác trên khách hàng thật.

Phần IoT từ bản 4.2 hỗ trợ ghép ESP32 trong mạng nội bộ theo hướng dẫn firmware. Phần xuất JSON dự báo AI vẫn dành cho mô phỏng. Không có thông tin dự án Firebase, tài khoản Google Cloud hoặc tài khoản ngân hàng thực trong đầu vào. Không tự deploy, publish hay push mã nguồn. Các file ZIP/Word gốc không bị thay đổi.

## Tài liệu kỹ thuật tham khảo

- [PaddleOCR Android SDK](https://github.com/PaddlePaddle/PaddleOCR/tree/main/deploy/ppocr-android)
- [VietOCR gốc](https://github.com/pbcquoc/vietocr)
- [VietOCR tinh chỉnh chữ viết tay tiếng Việt](https://huggingface.co/vudang449/vietocr-vietnamese-handwriting)
- [Mẫu ảnh chữ viết tay công khai](https://huggingface.co/datasets/brianhuster/VietnameseOCRdataset)

- [ML Kit Text Recognition trên Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- [Google Cloud Vision nhận diện chữ viết tay](https://docs.cloud.google.com/vision/docs/handwriting)
- [VietQR Quick Link](https://www.vietqr.io/qr-dong)
- [Danh sách ngân hàng VietQR](https://api.vietqr.io/v2/banks)
- [AndroidX Test release notes](https://developer.android.com/jetpack/androidx/releases/test)
