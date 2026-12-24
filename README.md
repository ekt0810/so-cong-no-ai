# Sổ Công Nợ AI - Đồ án 24, phiên bản 8.0-Assistant

Bản 8.0 bổ sung tra cứu công nợ bằng tiếng Việt trên máy, giải thích đóng góp của từng đặc trưng tín nhiệm, kiểm tra chênh lệch và dòng nghi trùng khi nhập hóa đơn, cùng cảnh báo theo hạn trên ESP32. Sổ vẫn dùng JSON phiên bản 4.

- [Hướng dẫn tính năng và ví dụ câu hỏi](docs/NANG_CAP_V8.md)
- [Phạm vi kiểm thử và giới hạn](docs/KIEM_THU_V8.md)
- [Kết nối ESP32 và cách hiểu tín hiệu](firmware/README.md)
- [Mô phỏng một đơn tại quầy](tools/alert-demo.html) có thể tải về và mở ngoại tuyến bằng trình duyệt.

Để giữ ứng dụng cũ khi ký bằng khóa khác, chạy `./gradlew -PpreviewInstall=true :app:assembleDebug` và cài APK đúng kiến trúc trong `app/build/outputs/apk/debug`. Gói thử có mã ứng dụng kết thúc bằng `.preview` và sổ riêng. Trên Windows thay `./gradlew` bằng `.\gradlew.bat`. Các liên kết tải bản 7.4 bên dưới là bản nền.

## Lịch sử và hướng dẫn bản nền 7.4

**Bản 7.4-OCR-Fix** sửa màn rà soát theo phản hồi ảnh: bỏ thẻ dòng chưa tách dài khỏi màn chính, phân biệt tiêu đề/thông tin cửa hàng, giữ bản OCR đối chiếu riêng và xác nhận các dòng còn lại trong một bước rõ ràng. Thu gọn thông tin bổ sung, có nút dùng tên hồ sơ khi SĐT khớp. Giữ tài khoản user1/user2/user3 (mật khẩu 1), phân quyền và xác nhận lưu đơn ở màn tiếp theo. [Cách dùng 7.4](docs/NANG_CAP_V7_4.md).

## Tải app và giải thích code

- **[Tải APK 7.4 trong Releases](https://github.com/ekt0810/so-cong-no-ai/releases/tag/v7.4.0)**: chọn `SoCongNo-7.4-arm64.apk` cho điện thoại Android ARM64.
- **[Giải thích toàn bộ source bằng tiếng Việt](docs/GIAI_THICH_CODE.md)**: kiến trúc và luồng nghiệp vụ hiện tại; **[bản đồ 129 file mã](docs/GIAI_THICH_TUNG_FILE.md)** gồm Android, thư viện OCR, Python, firmware và kiểm thử; **[hướng dẫn học/sửa/chạy](docs/HUONG_DAN_HOC_SOURCE.md)** có bài tập và lệnh thực hành.
- **[Nâng cấp 7.1 và cách dùng](docs/NANG_CAP_V7_1.md)** · **[Kiểm chứng 7.1](docs/KIEM_THU_V7_1.md)** · **[Mục lục tài liệu](docs/README.md)**.

**7.1-OCR-VietQR kế thừa trực tiếp bản 7.0 ngày 05/12/2026**, giữ schema 4, danh mục CSV, hủy khoản thu, đối chiếu khách, phục hồi sổ, báo cáo, thông báo nền và ESP32 LAN. Bổ sung OCR chọn/chụp ảnh thật, thêm khách từ chứng từ và QR thanh toán có sẵn cho khách cũ/mới. Version code tăng từ 8 lên 9.

Nhánh 4.4 trước đó xuất phát từ 4.3, không phải nền nâng cấp 7.0; dùng **7.1** thay thế. Lịch sử Git giữ riêng commit phục hồi nguyên nền 7.0 để đối chiếu nguồn kế thừa.

**Nền tảng 7.0-AI.** Bổ sung hủy ghi nhận khoản thu có lý do/nhật ký, phiếu thu PDF/CSV, đối chiếu từng khách, nhập/xuất danh mục CSV, bản lưu trước lần ghi và phục hồi sổ hỏng có xác nhận. Đọc [hướng dẫn v7](docs/NANG_CAP_V7.md) và [kết quả kiểm chứng v7](docs/KIEM_THU_V7.md). JSON schema 4 đọc dữ liệu các bản trước; giữ sao lưu trước khi nâng cấp.

**Nền tảng 6.0:** Danh mục SKU/giá/đơn vị, trợ lý mặt hàng từ danh mục/lịch sử, PDF/CSV công nợ/thu tiền, tuổi nợ, bộ lọc, nhật ký, nhắc nợ nền và ESP32 LAN có ACK. [Hướng dẫn v6](docs/NANG_CAP_V6.md), [kiểm chứng v6](docs/KIEM_THU_V6.md), [firmware và đấu nối](firmware/README.md). Đã biên dịch firmware và thử giao tiếp bằng mock; chưa thử mạch vật lý.

**Nền tảng 5.0:** PDF theo ngày, OLED mô phỏng hiển thị việc AI, gợi ý riêng theo tài khoản, hồ sơ công ty và trợ lý thêm mặt hàng. [Đối chiếu yêu cầu v5](docs/NANG_CAP_V5.md), [kiểm chứng v5](docs/KIEM_THU_V5.md).

**Nền tảng 4.1-AI:** Sửa xung đột khách của đơn, bản nháp giữa phiên đăng nhập/khôi phục, kết quả AI cũ và phối hợp OCR. Xem [kiểm thử liên chức năng 4.1](docs/KIEM_THU_V4_1.md).

**Giao diện từ bản 4.0:** Thiết kế lại giao diện sáng, tổng quan tài chính, danh sách khách hàng/đơn hàng, AI hôm nay, tín nhiệm, nhắc nợ, OCR, thống kê và biểu tượng ứng dụng. Giữ nguyên phần xử lý AI, lưu dữ liệu và chống quá tải của v3. Xem [bàn giao giao diện v4](docs/GIAO_DIEN_V4.md).

**Nền tảng v3:** Thêm AI hôm nay tự cập nhật theo giao dịch, giọng văn tự chọn, OCR Tự động, cổng chống quá tải chung, hủy việc đúng vòng đời, cache ảnh trùng, lưu sổ nền và danh sách dựng theo vùng hiển thị. Năm chức năng nền tảng v2 bên dưới vẫn được giữ.

- [Hướng dẫn nâng cấp và kịch bản demo v3](docs/NANG_CAP_AI_V3.md).
- [Cơ chế quá tải đã cài và hướng mở rộng](docs/XU_LY_QUA_TAI.md).
- [Kết quả 94 ca kiểm thử v3](docs/KIEM_THU_V3.md).

**Gói cài:** chọn ARM64 cho điện thoại ARM64, x86_64 cho Pixel 8 giả lập; chọn universal nếu chưa rõ kiến trúc. Mỗi APK là một app cài độc lập, không cần cài nhiều gói cùng lúc. Gói ARM64 khoảng 174 MB, universal khoảng 407 MB. Đây là APK debug dùng kiểm thử/đồ án, chưa phải bản phát hành lên cửa hàng.

**Demo mới:** Tổng quan → **Danh mục mặt hàng**, thêm SKU `XM01`, Xi măng, bao, 90000; tạo đơn → trợ lý mặt hàng → nhập `XM01 | 2`. Báo cáo có thu tiền, tuổi nợ và công nợ PDF/CSV. Bật nhắc hằng ngày trong Cài đặt nếu cần thông báo khi app đóng. AI phân tích và LAN đồng bộ khi app mở. Không tự gửi tin, phê duyệt hạn mức hoặc xác nhận đã nhận tiền.

Bản mở rộng Android từ `CodeApp24.zip`, đối chiếu ảnh đề bài và `DoAn24-V1.docx` được cung cấp. Bản này triển khai năm chức năng AI trong ứng dụng Jetpack Compose, có mã huấn luyện mô hình, OCR trên thiết bị, máy chủ OCR chữ viết tay tùy chọn và bộ kiểm thử. Bản 2.0 chạy cả OCR hóa đơn và OCR chữ viết tay tiếng Việt trên thiết bị, không cần API key hoặc máy chủ. Dùng chọn/chụp ảnh thật trong app, sao lưu/khôi phục JSON và quy trình huấn luyện từ CSV có ngày giao dịch.

## Mở và chạy

1. Giải nén vào đường dẫn không dấu (ví dụ `C:/Projects/DoAn24Thu7`) và mở thư mục **DoAn24Thu7** bằng Android Studio. AGP trên Windows không hỗ trợ ổn định đường dẫn có dấu. Giữ toàn bộ thư mục; không chỉ chép đè MainActivity.kt.
2. Dùng JDK 25, Android SDK 37 và Gradle Wrapper đi kèm. Các phiên bản này kế thừa dự án gốc; đã build với cấu hình đó. Android Studio sẽ tạo `local.properties` theo máy của bạn.
3. Sync Gradle, chọn thiết bị Android 8.0 trở lên và Run `app`. Lần sync đầu cần mạng để tải thư viện. APK đã đóng gói ML Kit, PP-OCRv6 và VietOCR; không tải mô hình khi mở app. Vì chứa mô hình và thư viện native cho nhiều kiến trúc, APK khoảng 407 MB; nên có ít nhất 1,5 GB trống khi cài.
4. Đăng nhập tài khoản có sẵn dưới đây. **Tổng quan → Mở Trợ lý AI** để vào phần mới.

| Vai trò | Tài khoản | Mật khẩu |
|---|---|---|
| Quản lý | admin1@gmail.com hoặc admin2@gmail.com | 190305 |
| Người dùng | user1, user2 hoặc user3 | 1 |
| Nhân viên cũ | nv1@gmail.com hoặc nv2@gmail.com | 190305 |

Đây là các tài khoản demo cố định (bổ sung ba tên đăng nhập ở bản 7.3.1), không phải hệ thống xác thực cho sản phẩm thương mại. Dữ liệu khởi tạo là minh họa, có nhãn trong giao diện. Tên khách giữ theo dự án gốc; lịch sử giao dịch thêm vào là giả định và không đại diện cho người thật.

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

Bản 7.1 cấu hình tài khoản MB do chủ cửa hàng cung cấp khi sổ chưa có ngân hàng; giữ nguyên tài khoản đã cấu hình. Xem `docs/NANG_CAP_V7_1.md`. Tài khoản toàn số 0 trong kiểm thử chỉ là fixture, **không dùng chuyển tiền**. Kiểm tra người nhận thực tế bằng ứng dụng ngân hàng trước khi dùng. App không tích hợp thông báo giao dịch ngân hàng: tạo/quét QR không có nghĩa đã nhận tiền. Nhân viên phải ghi nhận thanh toán tại màn Thanh toán.

## OCR

Ba chế độ được đóng gói sẵn:

- **Hóa đơn:** PP-OCRv6 phát hiện và đọc chữ, ghép các ô cùng hàng để parser tách mặt hàng.
- **Viết tay tiếng Việt:** PP-OCRv6 tách dòng; VietOCR Transformer tinh chỉnh cho chữ viết tay tiếng Việt đọc từng dòng. Ảnh một dòng được nhận diện trực tiếp. Cắt lề trắng trước khi đổi kích thước giúp giữ nét và dấu.
- **Chữ in nhanh:** ML Kit Latin, phù hợp chứng từ chữ in rõ.

Bản 7.1 dùng **Chọn ảnh** hoặc **Chụp ảnh** trong luồng chính. Ảnh mẫu và `DemoDocuments.kt` được giữ trong kiểm thử; không còn nút quét mẫu trên màn OCR.

Kết quả luôn hiện cùng ảnh gốc, thời gian và số vùng có độ tin cậy thấp. Độ tin cậy mô hình không phải xác suất đúng đã hiệu chuẩn. Một ký tự/số tiền vẫn có thể sai dù không có cờ cảnh báo. Không tự sửa số tiền bằng suy đoán. Chứng từ chữ nghiêng, ảnh tối, nét dính hoặc nhiều cột có thể cần cắt ảnh và sửa thủ công.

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

Nếu không tách được mặt hàng, app giữ dòng nguồn để rà soát; **không tạo hàng từ tổng tiền**. Không đọc được trường nào thì giữ trống/cảnh báo, không tự điền dữ liệu mẫu. Hạn trả thiếu năm không được đoán. Ghép khách theo SĐT trong phạm vi tài khoản; thiếu hoặc xung đột thì người dùng phải chọn/xác nhận. Tạo hồ sơ mới cần Admin và xác nhận riêng. Chứng từ được xác nhận vẫn phải qua bước lưu đơn. Có chặn chứng từ trùng theo dấu vân tay văn bản đã chuẩn hóa và mã khách; ảnh khác/OCR khác có thể cần người dùng phát hiện trùng thủ công.

## Dữ liệu và phân quyền

Khách, đơn, sổ thu tiền, cấu hình VietQR và nhật ký được lưu cùng một tệp riêng của ứng dụng bằng AtomicFile. Ghi lỗi thì số dư trong bộ nhớ không đổi. Dữ liệu hỏng không bị ghi đè bằng dữ liệu mẫu. ViewModel giữ trạng thái khi xoay màn hình; dữ liệu đã lưu được nạp lại khi khởi động. Bản nháp chưa lưu và token OCR không được cam kết phục hồi sau khi hệ điều hành hủy tiến trình.

Nhân viên được tạo đơn, thu tiền, xem AI, OCR và soạn nhắc nợ. Chỉ quản lý được áp dụng hạn mức, đổi tài khoản ngân hàng, nhập danh mục hoặc hủy khoản thu nhập nhầm. Không xóa khách đã có giao dịch hay đơn đã có phiếu thu (kể cả phiếu hủy). Hủy khoản thu giữ chứng từ cũ và lý do/người/thời điểm, cập nhật số dư/AI; không phải thao tác hoàn tiền ngân hàng. Không sửa số đã thu bằng biểu mẫu sửa đơn.

## Sao lưu và chuẩn bị demo

Quản lý vào **Nhắc nợ & OCR → Cài đặt → Dữ liệu và buổi demo** để xuất JSON qua trình chọn tệp Android. Khôi phục chỉ được ghi sau khi tệp vượt kiểm tra tính nhất quán và bạn xác nhận thay thế. Tệp hỏng không làm đổi dữ liệu hiện tại.

Nút **Đặt lại dữ liệu demo** chỉ có với bộ dữ liệu mang cờ demo. Nó tạo lại giao dịch theo ngày hiện tại, giữ cấu hình ngân hàng và yêu cầu xác nhận. Xuất bản sao lưu trước nếu muốn giữ các thay đổi.

## Chạy kiểm thử

Từ thư mục dự án, sau khi cấu hình SDK/JDK:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Lệnh thứ hai dùng giả lập Android và cần chạy `python tools/mock_esp32.py` trong terminal riêng cho các ca LAN (giả lập gọi host `10.0.2.2:8766`). Báo cáo HTML được tạo trong `app/build/reports/`. Chi tiết kết quả hiện tại nằm trong `docs/KIEM_THU_V7.md`; các tài liệu kiểm thử v2–v6 giữ kết quả lịch sử.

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

Phần IoT gồm mô phỏng trong app và kết nối ESP32 LAN với firmware đi kèm; chưa chạy trên mạch vật lý. Không có Firebase/cloud đồng bộ đa máy trong bản này. Không có thông tin dự án Firebase, tài khoản Google Cloud hoặc tài khoản ngân hàng thực trong đầu vào. Không tự deploy, publish hay push mã nguồn. Các file gốc không bị thay đổi.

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
