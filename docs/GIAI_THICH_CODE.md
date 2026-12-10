# Giải thích code Sổ Công Nợ AI 4.4

Tài liệu dành cho người muốn đọc, sửa và trình bày đồ án. Các liên kết bên dưới mở đúng file trong kho GitHub. Ví dụ tiền là số nguyên VND; dữ liệu ví dụ không đại diện giao dịch ngân hàng đã xảy ra.

## 1. App giải quyết việc gì?

App quản lý khách hàng, đơn bán chịu và các lần thu tiền. Từ dữ liệu đó, app tính dư nợ, theo dõi hạn trả, đề xuất việc cần làm, soạn nhắc nợ và tạo VietQR. Người dùng có thể chụp/chọn ảnh chứng từ để OCR điền một bản nháp đơn, rồi kiểm tra trước khi lưu.

Ứng dụng chính viết bằng **Kotlin + Jetpack Compose**. OCR chạy trên thiết bị bằng các thư viện và mô hình đóng gói trong APK. Phần Python dùng huấn luyện mô hình tín nhiệm và cung cấp một máy chủ OCR tùy chọn; app không cần máy chủ này để đọc ảnh trên thiết bị.

## 2. Cấu trúc thư mục và thứ tự đọc

```text
app/
  src/main/java/com/example/doan24_thu7/
    MainActivity.kt          Điểm vào Android và chọn màn hình
    DebtViewModel.kt         Trạng thái, nghiệp vụ, điều phối lưu dữ liệu
    Models.kt                Khách hàng, đơn hàng, mặt hàng, màn hình
    OrderFormScreen.kt       Sửa và xác nhận bản nháp đơn
    AiReminderScreen.kt      Nhắc nợ, OCR, cài đặt tài khoản nhận tiền
    CustomerQrScreen.kt      QR riêng theo khách, sửa số tiền, lưu/chia sẻ
    ai/                      OCR, parser, VietQR, tín nhiệm, gợi ý
    data/                    Sổ JSON, mã hóa/giải mã dữ liệu, dữ liệu minh họa
  src/test/                  Kiểm thử nghiệp vụ trên máy tính
  src/androidTest/           Kiểm thử OCR, QR và thao tác trên Android
ocr-engine/                  Bộ tích hợp PaddleOCR và các mô hình ONNX
ml/                          Huấn luyện và đánh giá mô hình tín nhiệm
ocr-server/                  Gateway Google Cloud Vision tùy chọn
firmware/CounterDesk/         Chương trình ESP32 tại quầy
docs/                        Hướng dẫn, giải thích và bằng chứng kiểm thử
```

Nên đọc theo thứ tự: [Models.kt](../app/src/main/java/com/example/doan24_thu7/Models.kt) → [MainActivity.kt](../app/src/main/java/com/example/doan24_thu7/MainActivity.kt) → [DebtViewModel.kt](../app/src/main/java/com/example/doan24_thu7/DebtViewModel.kt), sau đó chọn một luồng bên dưới để lần theo.

## 3. Kiến trúc: màn hình, nghiệp vụ và nơi lưu

```mermaid
flowchart TD
    A[Người dùng bấm nút trên màn hình Compose] --> B[DebtViewModel]
    B --> C[Kiểm tra dữ liệu và quyền]
    C --> D[OCR / parser / tín nhiệm / tạo VietQR]
    C --> E[commit: ghi sổ JSON an toàn]
    E --> F[LocalDebtRepository và AtomicFile]
    F --> G[install: cập nhật trạng thái và chỉ mục]
    G --> H[Compose vẽ lại giao diện]
```

Màn hình nhận `vm: DebtViewModel`, đọc trạng thái và gọi hàm khi có thao tác. `mutableStateOf` và `mutableStateListOf` giúp Compose biết khi nào cần vẽ lại. Ví dụ `ocrBusy=true` làm hiện tiến trình nhận diện; thay `formItems` làm danh sách mặt hàng cập nhật.

`DebtViewModel` giữ dữ liệu qua thao tác xoay màn hình khi Activity được tạo lại. Việc tồn tại sau khi đóng/mở app dựa vào tệp lưu của repository, không dựa vào ViewModel.

## 4. Dữ liệu được biểu diễn thế nào?

| Kiểu dữ liệu | Ý nghĩa | Ví dụ trường chính |
|---|---|---|
| `Customer` | Hồ sơ khách | `id`, `name`, `phone`, `creditLimit`, `iotAlert` |
| `OrderItem` | Một dòng hàng đã lưu | `name`, `qty`, `unitPrice` |
| `Order` | Đơn của một khách | `customerId`, `items`, `total`, `paid`, `dueDate` |
| `DraftLine` | Dòng đang nhập/chỉnh sửa | Số lượng và đơn giá là chuỗi để cho phép ô đang trống |
| `OcrDraft` | Kết quả đọc chứng từ | Văn bản, khách đọc được, mặt hàng, tổng, đã trả, cảnh báo |
| `PaymentRecord` | Một lần thu tiền | Mã đơn, số tiền, ngày thu, hình thức, số dư sau thu |
| `BankSettings` | Tài khoản cửa hàng nhận tiền | BIN ngân hàng, số tài khoản, tên chủ tài khoản |
| `DebtSnapshot` | Toàn bộ sổ tại một thời điểm | Khách, đơn, khoản thu, ngân hàng và nhật ký |

Các kiểu nghiệp vụ bổ sung nằm trong [AiModels.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiModels.kt), còn `DebtSnapshot` nằm trong [DebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/DebtRepository.kt).

`Order.remaining` được tính bằng `(total - paid).coerceAtLeast(0L)`. `Long` dùng lưu tiền nguyên VND. `MoneyInput.parse()` nhận các cách nhập như `100000`, `100.000`, `100k` và từ chối giá trị không hợp lệ; không dùng số thực để cộng tiền.

Ví dụ: 2 bao × 85.000 đ = 170.000 đ; trả trước 20.000 đ thì dư nợ của đơn là 150.000 đ. Dư nợ khách là tổng `remaining` của mọi đơn có cùng `customerId`.

## 5. Điểm vào, điều hướng và quyền

[MainActivity.kt](../app/src/main/java/com/example/doan24_thu7/MainActivity.kt) tạo giao diện và ViewModel với `LocalDebtRepository`. Hàm `DebtApp()` dùng `when(vm.screen)` để chọn màn hình. Danh sách màn hình nằm trong enum `Screen` của `Models.kt`; thanh điều hướng nằm trong [OverviewScreens.kt](../app/src/main/java/com/example/doan24_thu7/OverviewScreens.kt).

Các hàm `open()`, `back()` và `openTab()` quản lý lịch sử điều hướng. `selectedCustomerId` phục vụ màn hồ sơ; `orderCustomerId` giữ khách của bản nháp đơn. Hai biến này tách biệt để việc xem khách khác trong phần AI không âm thầm đổi người nhận nợ của đơn đang sửa.

`login()` đối chiếu bốn tài khoản cố định theo đồ án. `isAdmin` giới hạn các thao tác như sửa hồ sơ, thay ngân hàng, áp dụng hạn mức. Đây là cơ chế demo cục bộ, chưa phải dịch vụ đăng nhập thương mại.

## 6. Luồng chọn ảnh/chụp ảnh và OCR

```mermaid
flowchart TD
    A[Chọn ảnh hoặc TakePicture] --> B[URI của ảnh]
    B --> C[DebtViewModel.scanOcr]
    C --> D[SmartOcr.recognize]
    D --> E{Chế độ}
    E --> F[ML Kit: chữ in nhanh]
    E --> G[PP-OCRv6: hóa đơn]
    E --> H[PP-OCRv6 và VietOCR: viết tay]
    F --> I[Văn bản cùng bố cục hàng]
    G --> I
    H --> I
    I --> J[InvoiceParser.parse]
    J --> K[OcrDraft: mặt hàng và cảnh báo]
    K --> L[Người dùng rà soát và ghép khách]
```

### 6.1. Giao diện nhận ảnh

`OcrPanel()` trong [AiReminderScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiReminderScreen.kt) đăng ký hai Android Activity Result:

- `GetContent()` mở nơi chọn ảnh và trả về URI.
- `TakePicture()` yêu cầu ứng dụng camera ghi ảnh vào URI do app tạo.

[AndroidAiServices.cameraUri()](../app/src/main/java/com/example/doan24_thu7/ai/AndroidAiServices.kt) tạo file cache và URI qua `FileProvider`. Cấu hình quyền chia sẻ URI nằm trong [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) và [file_paths.xml](../app/src/main/res/xml/file_paths.xml). Khi hủy camera, app không gọi OCR.

`decodeImage()` kiểm tra ảnh, giảm kích thước trước khi xử lý và đọc EXIF để xoay đúng hướng. Ảnh xem trước giúp đối chiếu kết quả với chứng từ gốc.

### 6.2. ViewModel điều phối

`scanOcr()` đặt trạng thái đang đọc, hủy kết quả rà soát cũ, chọn chế độ và chạy coroutine. Khi có kết quả, nó gọi `parseOcr()`; khi lỗi, nó đưa thông báo vào `ocrError`. Mã thế hệ của tác vụ giúp kết quả cũ không cập nhật nhầm vào phiên quét mới.

[SmartOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/SmartOcr.kt) xử lý các chế độ:

| Chế độ | Hoạt động |
|---|---|
| `FAST` | Dùng ML Kit đọc chữ in |
| `DOCUMENT` | Dùng PP-OCRv6 phát hiện vùng chữ và đọc hóa đơn |
| `HANDWRITING` | Dùng VietOCR cho chữ viết tay tiếng Việt |
| `AUTO` | Đọc nhanh trước; khi thiếu trường và đủ bộ nhớ thì thử PP-OCRv6, chọn kết quả theo mức đầy đủ của trường |
| `CLOUD` | Gửi tới gateway đã cấu hình sau khi người dùng xác nhận; có nhánh dự phòng chữ in trên thiết bị |

Điểm dùng trong chế độ tự động dựa trên sự có mặt của tổng tiền, SĐT, hạn trả, tiền đã trả và số dòng hàng. Điểm này không phải xác suất OCR đúng.

`SmartOcr` còn băm nội dung ảnh và chế độ để tái sử dụng kết quả ảnh trùng trong phiên. [AiWorkGate.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiWorkGate.kt) giới hạn một tác vụ native đang chạy và tối đa hai tác vụ chờ, tránh nhiều mô hình lớn cùng chiếm bộ nhớ.

### 6.3. Vì sao cần ghép chữ theo hàng?

Một bảng có thể được OCR trả về thành ba khối riêng: tên ở bên trái, số lượng ở giữa, giá bên phải. Nếu nối theo thứ tự khối, các cột dễ bị lẫn. [OcrLayout.kt](../app/src/main/java/com/example/doan24_thu7/ai/OcrLayout.kt) nhóm vùng chữ gần cùng tọa độ dọc rồi sắp theo tọa độ ngang. Với dòng hàng, các ô được nối bằng `|` để parser phân biệt cột. PP-OCRv6 có xử lý cùng mục đích trong [OfflineDocumentOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/OfflineDocumentOcr.kt).

## 7. Từ văn bản OCR thành mặt hàng

[InvoiceParser.kt](../app/src/main/java/com/example/doan24_thu7/ai/InvoiceParser.kt) nhận văn bản và trả về `OcrDraft`. Nó dùng nhãn và biểu thức chính quy để lấy tên khách, SĐT, hạn trả, tổng tiền, đã trả; sau đó tách các dòng mặt hàng.

Ví dụ đầu vào:

```text
Khách hàng: Khách ví dụ
SĐT: 0931104401
1 | Xi măng PC40 | bao | 2 | 85.000 | 170.000
Gạch ống 10 1.200 12.000
Tổng tiền: 182.000
Đã trả: 20.000
Hạn trả: 20/12/2026
```

Kết quả mặt hàng:

```kotlin
DraftLine("Xi măng PC40", "2", "85000")
DraftLine("Gạch ống", "10", "1200")
```

Parser hỗ trợ dấu phân cột, khoảng trắng rõ ràng, một số cột STT và đơn vị. Nó đối chiếu thành tiền dòng với số lượng × đơn giá, rồi đối chiếu tổng các dòng với tổng chứng từ. Trường thiếu hoặc không khớp sinh cảnh báo. Nếu chỉ đọc được tổng mà chưa tách được hàng, nó tạo một dòng tổng có nhãn cần kiểm tra; người dùng phải tách/sửa khi cần. Parser không tự ghi đơn vào sổ.

## 8. Ghép khách, thêm khách từ OCR và hai bước xác nhận

`DebtViewModel.parseOcr()` ưu tiên so SĐT đã chuẩn hóa; khi OCR không có SĐT mới tìm tên trùng sau chuẩn hóa dấu/chữ hoa. Chỉ tự chọn khi kết quả khớp duy nhất. Các trường hợp khác yêu cầu người dùng chọn hồ sơ.

`openCustomerFromOcr()` mở form thêm khách, điền tên và SĐT đọc được, đồng thời đặt cờ `customerFromOcr`. Sau khi `saveCustomer()` lưu thành công, cờ này khiến app quay về màn OCR, chọn ID khách vừa tạo và bỏ đánh dấu đã rà soát để người dùng kiểm tra lại.

Hai xác nhận có nhiệm vụ khác nhau:

1. `ocrReviewed`: đã đối chiếu chứng từ và chọn đúng hồ sơ. `applyOcrResult()` chỉ chuyển dữ liệu sang bản nháp đơn.
2. `orderReviewed`: đã kiểm tra các dòng hàng, tiền đã trả và hạn trả trên [OrderFormScreen.kt](../app/src/main/java/com/example/doan24_thu7/OrderFormScreen.kt). `saveOrder()` mới được phép ghi sổ.

Trước khi lưu, `saveOrder()` kiểm tra quyền, khách hàng, từng mặt hàng, giới hạn tiền, ngày hợp lệ, trả trước không vượt tổng và xác nhận rà soát. Với đơn OCR, SHA-256 từ văn bản chuẩn hóa + ID khách được lưu trong nhật ký `OCR_ORDER` để chặn nhập lại cùng nội dung cho cùng khách. Cơ chế này không phải nhận dạng mọi chứng từ trùng: khi nội dung OCR đổi đáng kể, người dùng vẫn phải kiểm tra lịch sử.

## 9. Sổ được lưu an toàn thế nào?

[DebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/DebtRepository.kt) chứa ba thành phần:

- `DebtRepository`: giao diện `load()` / `save()`; có thể thay cách lưu mà không viết lại màn hình.
- `LocalDebtRepository`: đọc/ghi `debt-ai-v1.json` trong thư mục riêng của ứng dụng.
- `SnapshotCodec`: đổi `DebtSnapshot` sang JSON và ngược lại, kiểm tra tính hợp lệ và giới hạn dữ liệu.

Hàm `commit()` trong ViewModel dùng mutex để tuần tự hóa lưu, kiểm tra phiên đăng nhập và phiên bản dữ liệu, thêm nhật ký, rồi lưu snapshot trên luồng IO. `AtomicFile` giúp hạn chế tệp dở dang nếu ghi lỗi. Chỉ khi ghi thành công, `install()` mới cập nhật trạng thái giao diện và chỉ mục. Khi ghi thất bại, app không báo thành công hoặc cộng tiền vào trạng thái như đã lưu.

[BackupPanel.kt](../app/src/main/java/com/example/doan24_thu7/BackupPanel.kt) hỗ trợ quản lý xuất/khôi phục sổ. Đây là lưu cục bộ, chưa phải đồng bộ nhiều điện thoại hoặc cơ sở dữ liệu đám mây.

## 10. VietQR: tài khoản cửa hàng và nội dung riêng cho khách

[ShopPaymentDefaults.kt](../app/src/main/java/com/example/doan24_thu7/ai/ShopPaymentDefaults.kt) chứa tài khoản nhận tiền do chủ cửa hàng cung cấp. Khi mở sổ chưa có tài khoản, nhánh khởi tạo repository cục bộ bổ sung cấu hình này; tài khoản đã nhập được giữ nguyên.

[CustomerQrScreen.kt](../app/src/main/java/com/example/doan24_thu7/CustomerQrScreen.kt) lấy khách đang chọn, tính dư nợ và tạo QR. Khách có dư nợ được điền sẵn số tiền; khách mới chưa có đơn được tạo mã không ấn định số tiền. Người dùng cũng có thể nhập số tiền muốn trả hoặc xóa ô tiền để người trả tự nhập.

Các bước tạo mã:

```mermaid
flowchart LR
    A[BankSettings, số tiền, mã khách] --> B[VietQr.payload]
    B --> C[Chuỗi thanh toán có CRC16]
    C --> D[ZXing QRCodeWriter]
    D --> E[Bitmap QR trên màn hình]
    E --> F[Chia sẻ hoặc lưu PNG]
```

[VietQr.kt](../app/src/main/java/com/example/doan24_thu7/ai/VietQr.kt) xây dựng chuỗi trường theo dạng `ID + độ dài + giá trị`:

| Trường | Nội dung trong code |
|---|---|
| `00` | Phiên bản payload |
| `01` | `12` khi điền số tiền; `11` khi để người trả nhập |
| `38` | Định danh NAPAS, BIN, tài khoản nhận, dịch vụ `QRIBFTTA` |
| `53` | Mã tiền tệ VND `704` |
| `54` | Số tiền; bỏ trường này khi amount = 0 |
| `58` | Quốc gia `VN` |
| `62` | Nội dung chuyển khoản theo mã khách |
| `63` | CRC16 để kiểm tra chuỗi |

`ReminderComposer.reference(customer)` tạo nội dung theo ID khách. `AndroidAiServices.qrBitmap()` dùng ZXing để biến payload thành ảnh. Toàn bộ quá trình tạo QR hiển thị diễn ra trên thiết bị.

QR của các khách dùng **cùng tài khoản cửa hàng nhận tiền**; khác nội dung chuyển khoản và số tiền. App không cần tài khoản ngân hàng của từng khách. Tên chủ tài khoản hiển thị lấy từ cấu hình, chưa có tra cứu xác minh ngân hàng. Tạo, quét, lưu hoặc chia sẻ QR không gọi hàm ghi nhận thu tiền.

## 11. Ghi nhận khoản thu, phiếu PDF và CSV

[CollectPayment.kt](../app/src/main/java/com/example/doan24_thu7/CollectPayment.kt) cho nhập số tiền, chọn tiền mặt/chuyển khoản, ghi chú, kiểm tra số dư sau thu rồi xác nhận. Nó gọi `DebtViewModel.pay()` với dữ liệu đã rà soát.

`pay()` từ chối số tiền không dương hoặc vượt dư nợ. Khi hợp lệ, nó cập nhật `Order.paid` và thêm `PaymentRecord` trong cùng snapshot. Bản ghi khoản thu giữ `balanceAfter` tại thời điểm thu, nên lần thu sau không làm đổi số dư trên phiếu trước.

[Cashbook.kt](../app/src/main/java/com/example/doan24_thu7/Cashbook.kt) lọc khoản thu theo thời gian, hình thức và từ khóa. [CashbookScreens.kt](../app/src/main/java/com/example/doan24_thu7/CashbookScreens.kt) hiển thị sổ và phiếu; [ReceiptPdf.kt](../app/src/main/java/com/example/doan24_thu7/ReceiptPdf.kt) dựng PDF. CSV xuất đúng các hàng đang lọc và bảo vệ ô văn bản bắt đầu bằng ký tự công thức khi mở bằng phần mềm bảng tính.

## 12. AI tín nhiệm và đề xuất hạn mức

[CreditEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditEngine.kt) trích đặc trưng từ đơn và lịch sử thanh toán: tỷ lệ trả trễ, mức trễ trung bình, tỷ trọng nợ quá hạn, mức dùng hạn mức và độ mỏng lịch sử. Các trọng số nằm trong [CreditModel.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditModel.kt).

```text
z = hệ số chặn + tổng(đặc trưng × trọng số)
p = 1 / (1 + exp(-z))
điểm = làm tròn((1 - p) × 100)
```

`p` là đầu ra thử nghiệm dự báo trễ hạn. Khi chưa đủ ba đơn tất toán có ngày trả hợp lệ, giao diện báo chưa đủ lịch sử. Các đơn thiếu ngày thanh toán không được coi như bằng chứng trả đúng hạn.

Hạn mức đề xuất dùng chính sách dựa trên tiền thu 90 ngày và hệ số rủi ro, có điều kiện giảm/dừng khi quá hạn. Nó không phải một mô hình học máy riêng. Quản lý cần xem và xác nhận áp dụng.

Mã huấn luyện nằm trong [ml/](../ml/README.md). Mô hình tín nhiệm hiện có được huấn luyện bằng dữ liệu tổng hợp; OCR dùng mô hình pretrained bên ngoài. Khi thuyết trình, cần phân biệt phần nhóm tích hợp/viết quy trình với phần mô hình có sẵn.

## 13. AI hôm nay và soạn nhắc nợ

[IntelligenceEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/IntelligenceEngine.kt) tạo `LedgerIndex` để tra dữ liệu theo khách/đơn, sau đó xếp việc theo mức ưu tiên: quá hạn, vượt hạn mức, sắp đến hạn, rủi ro và thiếu lịch sử. Khi dữ liệu thay đổi, `refreshIntelligence()` tính lại; kết quả cũ không được áp vào phiên/dữ liệu mới.

[ReminderComposer.kt](../app/src/main/java/com/example/doan24_thu7/ai/ReminderComposer.kt) ghép nội dung từ dư nợ thật trong sổ, hạn trả và giọng văn. Đây là mẫu văn bản theo ngữ cảnh, chưa gọi LLM sinh nội dung. Nó có thể kèm Quick Link tới dịch vụ ảnh VietQR; khi mở link này, dịch vụ nhận các tham số trong URL. QR bitmap trong app vẫn được tạo cục bộ.

Mở SMS hoặc bảng chia sẻ chỉ chuẩn bị nội dung; app không tự gửi tin. Phân tích/đồng bộ diễn ra khi app đang hoạt động, không phải một dịch vụ nhắc nợ thường trực sau khi đóng app.

## 14. Kết nối ESP32 tại quầy

[CounterPanel.kt](../app/src/main/java/com/example/doan24_thu7/CounterPanel.kt) giữ cấu hình ghép, trạng thái và đồng bộ khi app ở trạng thái hoạt động. [CounterLink.kt](../app/src/main/java/com/example/doan24_thu7/CounterLink.kt) chọn hàng đợi đơn đến hạn/quá hạn, tạo dữ liệu đèn/còi/số dư, gửi qua mạng nội bộ và chờ phản hồi xác nhận.

Firmware nằm trong [CounterDesk.ino](../firmware/CounterDesk/CounterDesk.ino). Khi thu một phần, số dư gửi xuống giảm; khi tất toán, app chọn đơn cần thu kế tiếp; khi hết đơn thì tắt cảnh báo. Phần cảnh báo mô phỏng trong app và kết nối thật có trạng thái riêng. Xem [hướng dẫn phần cứng](../firmware/CounterDesk/README.md) để nối và thử mạch.

## 15. Muốn sửa tính năng thì mở file nào?

| Việc cần sửa | File bắt đầu |
|---|---|
| Thêm màn hình hoặc đổi tuyến điều hướng | `Models.kt`, `MainActivity.kt`, `OverviewScreens.kt` |
| Tên trường, cách nhập hoặc nút lưu đơn | `OrderFormScreen.kt`, `DebtViewModel.saveOrder()` |
| Chọn ảnh, camera, bước rà soát | `AiReminderScreen.kt`, `DebtViewModel.scanOcr()` |
| Cách đọc chứng từ có nhãn/bảng khác | `InvoiceParser.kt`, `OcrLayout.kt` |
| Chọn mô hình nhận diện và xử lý bộ nhớ | `SmartOcr.kt`, `OfflineDocumentOcr.kt`, `VietnameseHandwritingOcr.kt` |
| Tài khoản nhận mặc định khi cài mới | `ai/ShopPaymentDefaults.kt` |
| QR theo khách, số tiền và lưu ảnh | `CustomerQrScreen.kt`, `ai/VietQr.kt` |
| Cách tính tín nhiệm/hạn mức | `ai/CreditEngine.kt`, `ml/` |
| Quy tắc ưu tiên việc hôm nay | `ai/IntelligenceEngine.kt` |
| Nội dung nhắc nợ | `ai/ReminderComposer.kt` |
| Định dạng sổ và sao lưu | `data/DebtRepository.kt`, `BackupPanel.kt` |
| Hình thức thu, phiếu PDF và CSV | `CollectPayment.kt`, `ReceiptPdf.kt`, `Cashbook.kt` |
| Mạng và đồng bộ thiết bị tại quầy | `CounterPanel.kt`, `CounterLink.kt`, `firmware/CounterDesk/` |

## 16. Đọc kiểm thử để hiểu hành vi

| Bộ kiểm thử | Chứng minh điều gì? |
|---|---|
| [OcrVietQrTest](../app/src/test/java/com/example/doan24_thu7/OcrVietQrTest.kt) | Parser, bố cục hàng, QR đúng tài khoản, QR chưa ấn định tiền, thêm khách và hai xác nhận |
| [AiWorkflowTest](../app/src/test/java/com/example/doan24_thu7/AiWorkflowTest.kt) | OCR không tự lưu, chống ghi trùng, phân quyền và lỗi lưu trữ |
| [OcrQrFlowTest](../app/src/androidTest/java/com/example/doan24_thu7/OcrQrFlowTest.kt) | Camera/hủy camera, QR quét được, lưu PNG, sổ cũ và thêm khách qua giao diện |
| [AiUiTest](../app/src/androidTest/java/com/example/doan24_thu7/AiUiTest.kt) | Chọn ảnh chạy OCR thật, nhận diện offline, kiểm tra và lưu trên giao diện |
| [MainFlowTest](../app/src/androidTest/java/com/example/doan24_thu7/MainFlowTest.kt) | Đăng nhập, điều hướng và xoay màn hình |

Bản 4.4 đã đạt 75 kiểm thử đơn vị và 14 kiểm thử Android trong lượt kiểm chứng được lưu tại [evidence/v4.4](evidence/v4.4/). Camera được thử qua hợp đồng Android với ảnh biết trước trên giả lập; chưa phải kiểm chứng ống kính mọi điện thoại hoặc một giao dịch chuyển tiền thật. Chi tiết và giới hạn tại [KIEM_THU_V4_4.md](KIEM_THU_V4_4.md).

## 17. Cách trình bày ngắn khi bảo vệ đồ án

> App chia thành giao diện Compose, ViewModel xử lý nghiệp vụ và repository lưu sổ cục bộ. Với OCR, người dùng đưa ảnh thật vào; mô hình đọc chữ, parser tách trường và mặt hàng, sau đó con người ghép khách và kiểm tra trước khi lưu. VietQR được sinh từ tài khoản cửa hàng, số tiền và mã khách; việc ghi nhận tiền là một bước xác nhận riêng. Phần tín nhiệm dùng mô hình logistic thử nghiệm từ lịch sử thanh toán, còn hạn mức và việc cần làm là các quy tắc có giải thích. Bộ kiểm thử kiểm tra cả nghiệp vụ lẫn thao tác trên Android.

Khi được hỏi về giới hạn, nêu rõ: đăng nhập cố định theo đồ án, dữ liệu cục bộ, mô hình tín nhiệm từ dữ liệu tổng hợp, OCR có thể sai, và chưa có đối soát ngân hàng tự động. Nguồn mô hình và giấy phép nằm trong [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
