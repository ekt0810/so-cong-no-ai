# Giải thích code Sổ Công Nợ AI 7.3.1

**Tài khoản 7.3.1:** `DebtViewModel.accounts` thêm `user1`, `user2`, `user3` với mật khẩu `1`, vai trò `Role.STAFF`. Tên đăng nhập được lưu ở trường `Account.email` để tương thích schema hiện tại; trường này chấp nhận cả tên ngắn và email. `Customer.assignedTo` lưu cùng tên đăng nhập nên Admin phân công được cho tài khoản mới mà không đổi schema. Giao diện đăng nhập dùng bàn phím văn bản và nhãn “Tài khoản hoặc email”. [Cách dùng](NANG_CAP_V7_3_1.md).

**Cập nhật phân quyền 7.3:** [AccessPolicy.kt](../app/src/main/java/com/example/doan24_thu7/AccessPolicy.kt) chặn màn dành riêng cho Admin; [PermissionsScreen.kt](../app/src/main/java/com/example/doan24_thu7/PermissionsScreen.kt) giải thích vai trò trong app. `DebtViewModel` giữ riêng toàn bộ sổ trong các danh sách `allCustomers/allOrders/allPayments/allAudit`, còn các thuộc tính công khai lọc theo tài khoản đăng nhập. Các thao tác vẫn kiểm tra quyền tại hàm nghiệp vụ. `snapshot()` luôn lấy đủ sổ; khi Người dùng lưu đơn hoặc thu tiền, cập nhật trên danh sách đầy đủ để không xóa nhầm khách ngoài phạm vi. Đổi phiên xóa bản nháp/cache và tăng `dataRevision` để giao diện không giữ kết quả của Admin. [Ma trận quyền và giới hạn](NANG_CAP_V7_3.md).

**Cập nhật OCR 7.2:** xem [luồng mới](NANG_CAP_V7_2.md). `applyOcrResult()` chạy tác vụ `applyReviewedOcr()`: chặn dòng chưa xử lý, kiểm tra tổng, ghép SĐT hoặc xác nhận tạo khách rồi chỉ điền bản nháp. `editOcr()` hủy xác nhận cũ khi sửa. `OcrDraft` bổ sung thông tin liên hệ, dòng chưa tách, dòng nguồn và xác nhận từng dòng; không tự tạo hàng từ tổng. Các phần nghiệp vụ kế thừa bên dưới vẫn áp dụng.

Tài liệu này mô tả **bản 7.1 kế thừa đúng nền 7.0 ngày 05/12/2026**. Các liên kết mở trực tiếp file nguồn; số tiền trong ví dụ là số nguyên VND.

## 1. Cấu trúc và cách đọc

```text
app/src/main/java/com/example/doan24_thu7/
  MainActivity.kt       Khởi động, chọn màn hình, màn khách/đơn/thanh toán
  Models.kt             Khách, đơn, mặt hàng, vai trò và Screen
  DebtViewModel.kt      Trạng thái, kiểm tra nghiệp vụ, điều phối lưu sổ
  AiReminderScreen.kt   Chọn/chụp ảnh, rà soát OCR, nhắc nợ và cài đặt
  CustomerQrScreen.kt   VietQR theo khách, số tiền, lưu/chia sẻ ảnh
  OrderFormScreen.kt    Sửa bản nháp và xác nhận lưu đơn
  catalog/             Danh mục và phân tích CSV
  ai/                  OCR, parser, QR, tín nhiệm và gợi ý
  data/                JSON schema 4, kiểm tra dữ liệu, sổ/bản lưu trước
  reports/             Công nợ, thu tiền, đối chiếu khách, PDF/CSV
  notifications/       Lịch nhắc công nợ trên điện thoại
  iot/                 Cấu hình và giao thức ESP32 LAN
app/src/test/           Kiểm thử nghiệp vụ trên máy tính
app/src/androidTest/    Kiểm thử UI, OCR, QR, PDF, phục hồi và thiết bị
ocr-engine/             Tích hợp PaddleOCR và trọng số ONNX
ml/                     Huấn luyện mô hình tín nhiệm bằng Python
ocr-server/             Gateway OCR cloud tùy chọn
firmware/               ESP32 từ nền 7.0
```

Đọc [Models.kt](../app/src/main/java/com/example/doan24_thu7/Models.kt) trước, rồi [MainActivity.kt](../app/src/main/java/com/example/doan24_thu7/MainActivity.kt) và [DebtViewModel.kt](../app/src/main/java/com/example/doan24_thu7/DebtViewModel.kt). Sau đó chọn một luồng dưới đây để lần theo.

## 2. Giao diện, trạng thái và lưu dữ liệu

```mermaid
flowchart TD
    A[Người dùng thao tác trên Compose] --> B[DebtViewModel]
    B --> C[Kiểm tra quyền và dữ liệu]
    C --> D[OCR / parser / tính toán / tạo QR]
    C --> E[commit snapshot]
    E --> F[Repository ghi sổ và bản lưu trước]
    F --> G[install cập nhật trạng thái và chỉ mục]
    G --> A
```

Màn hình đọc các biến `mutableStateOf`/`mutableStateListOf` trong ViewModel. Khi dữ liệu đổi, Compose vẽ lại phần cần cập nhật. ViewModel giữ trạng thái qua xoay màn hình; repository giữ sổ sau khi đóng/mở app.

`DebtApp()` dùng `when(vm.screen)` để chọn màn hình. `open()`, `back()` và `openTab()` điều hướng. `selectedCustomerId` phục vụ xem hồ sơ, còn `orderCustomerId` giữ khách của đơn đang sửa để việc duyệt màn AI không đổi nhầm người nhận nợ.

`login()` dùng các tài khoản cố định của đồ án; `isAdmin` chặn những thao tác dành cho quản lý. Đây chưa phải dịch vụ xác thực thương mại.

## 3. Các kiểu dữ liệu quan trọng

| Kiểu | Ý nghĩa |
|---|---|
| `Customer` | Tên/SĐT, hạn mức, công ty, MST, email, người phụ trách |
| `OrderItem` | Tên hàng, số lượng, đơn giá của một dòng đã lưu |
| `Order` | Khách, các dòng hàng, tổng, đã trả, hạn trả, ngày tạo |
| `DraftLine` | Dòng đang nhập; số lượng/giá là chuỗi để ô có thể đang trống |
| `OcrDraft` | Văn bản OCR, thông tin đọc được, mặt hàng và cảnh báo |
| `PaymentRecord` | Một lần thu; có thời điểm/người/lý do hủy và `isVoided` |
| `Product` | SKU, tên, đơn vị, giá, tên gọi khác, trạng thái bán |
| `BankSettings` | Tài khoản cửa hàng nhận tiền |
| `DebtSnapshot` | Khách, đơn, khoản thu, danh mục, ngân hàng, nhật ký, cấu hình thiết bị |

`Order.remaining = max(total - paid, 0)`. Tiền dùng `Long`, không dùng số thực để cộng tiền. `MoneyInput.parse()` nhận các định dạng như `100000`, `100.000`, `100k`, kiểm tra giới hạn rồi trả số nguyên.

Ví dụ 2 bao × 85.000 = 170.000 đ; đã trả 20.000 thì còn 150.000 đ. Dư nợ khách là tổng `remaining` của các đơn thuộc khách đó.

## 4. Luồng ảnh thật → OCR → bản nháp

```mermaid
flowchart TD
    A[GetContent hoặc TakePicture] --> B[URI ảnh]
    B --> C[DebtViewModel.scanOcr]
    C --> D[SmartOcr.recognize]
    D --> E[ML Kit / PP-OCRv6 / VietOCR]
    E --> F[Ghép vùng chữ theo hàng]
    F --> G[InvoiceParser.parse]
    G --> H[OcrDraft và cảnh báo]
    H --> I[Rà soát và ghép khách]
    I --> J[applyOcrResult chỉ điền bản nháp]
    J --> K[Kiểm tra rồi saveOrder]
```

`OcrPanel()` trong [AiReminderScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiReminderScreen.kt) dùng `GetContent()` để chọn ảnh và `TakePicture()` để camera ghi ảnh. [AndroidAiServices.kt](../app/src/main/java/com/example/doan24_thu7/ai/AndroidAiServices.kt) tạo URI cache qua FileProvider, kiểm tra ảnh, giảm kích thước và xoay theo EXIF. Hủy camera không chạy OCR.

`scanOcr()` đặt trạng thái bận, chạy coroutine và nhận văn bản/kết quả lỗi. Mã thế hệ của tác vụ giúp kết quả cũ không cập nhật vào phiên quét mới. [SmartOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/SmartOcr.kt) chọn chế độ:

- `FAST`: ML Kit chữ in.
- `DOCUMENT`: PP-OCRv6 hóa đơn.
- `HANDWRITING`: VietOCR tiếng Việt cùng bộ tách vùng chữ.
- `AUTO`: đọc nhanh, khi thiếu trường và đủ bộ nhớ thì đối chiếu với PP-OCRv6.
- `CLOUD`: gateway được cấu hình, chỉ gửi ảnh sau xác nhận.

Điểm chọn kết quả tự động dựa trên mức đầy đủ của các trường, không phải xác suất đúng. Cache băm ảnh + chế độ giúp tránh đọc lại cùng ảnh trong phiên. [AiWorkGate.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiWorkGate.kt) giới hạn một tác vụ native và hai tác vụ chờ.

[OcrLayout.kt](../app/src/main/java/com/example/doan24_thu7/ai/OcrLayout.kt) nhóm các vùng chữ gần cùng tọa độ dọc, sắp theo chiều ngang và nối ô hàng bằng `|`. PP-OCRv6 có xử lý cùng mục đích trong [OfflineDocumentOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/OfflineDocumentOcr.kt). Việc này giúp tên, số lượng và giá không bị nối thành các cột lẫn lộn.

## 5. Parser tách mặt hàng thế nào?

[InvoiceParser.kt](../app/src/main/java/com/example/doan24_thu7/ai/InvoiceParser.kt) tìm nhãn tiếng Việt có/không dấu để lấy khách, SĐT, hạn trả, tổng và tiền đã trả; sau đó tách các dòng hàng.

```text
Khách hàng: Khách ví dụ
SĐT: 0931104401
1 | Xi măng PC40 | bao | 2 | 85.000 | 170.000
Gạch ống 10 1.200 12.000
Tổng tiền: 182.000
Đã trả: 20.000
Hạn trả: 20/12/2026
```

Hai dòng được chuyển thành `DraftLine("Xi măng PC40", "2", "85000")` và `DraftLine("Gạch ống", "10", "1200")`. Parser kiểm tra số lượng × giá, tổng các dòng và tổng chứng từ. Trường thiếu/khác nhau sinh cảnh báo. Từ 7.2, nếu chỉ có tổng tiền thì danh sách hàng để trống; người dùng phải bổ sung từng dòng, không tạo dòng tổng giả. Dòng chưa hiểu được giữ trong `unresolvedLines` để rà soát.

## 6. Ghép khách và hai bước xác nhận

`parseOcr()` ưu tiên SĐT đã chuẩn hóa; khi không có SĐT mới so tên. Chỉ tự chọn khi tìm được duy nhất một khách. Người dùng luôn phải đối chiếu hồ sơ.

`openCustomerFromOcr()` điền tên/SĐT sang form thêm khách. `saveCustomer()` giữ toàn bộ kiểm tra công ty, MST/email, người phụ trách của 7.0; khi lưu xong sẽ quay lại OCR, ghép ID khách vừa tạo và yêu cầu rà soát lại.

1. `ocrReviewed` xác nhận ảnh và khách. `applyOcrResult()` chỉ chuyển sang bản nháp.
2. `orderReviewed` xác nhận các dòng, đã trả và hạn trả. [OrderFormScreen.kt](../app/src/main/java/com/example/doan24_thu7/OrderFormScreen.kt) gọi `saveOrder()` mới ghi sổ.

`saveOrder()` kiểm tra quyền, khách, từng dòng, giới hạn tiền, ngày và trả trước. Nội dung OCR chuẩn hóa + ID khách được băm SHA-256, ghi trong nhật ký để chặn cùng nội dung bị tạo nợ hai lần. Đây không phải nhận dạng mọi ảnh trùng khi văn bản OCR thay đổi; người dùng vẫn cần kiểm tra lịch sử.

## 7. Danh mục và trợ lý mặt hàng của 7.0

[CatalogScreen.kt](../app/src/main/java/com/example/doan24_thu7/CatalogScreen.kt) quản lý SKU/tên/đơn vị/giá. [CatalogTransferPanel.kt](../app/src/main/java/com/example/doan24_thu7/CatalogTransferPanel.kt) và [CatalogCsv.kt](../app/src/main/java/com/example/doan24_thu7/catalog/CatalogCsv.kt) xử lý nhập CSV, xem trước, xung đột và xác nhận; không nhập một phần khi lỗi.

[ItemAssistantPanel.kt](../app/src/main/java/com/example/doan24_thu7/ItemAssistantPanel.kt) nhận mô tả như `XM01 | 2`, dùng danh mục/lịch sử khi giá không được ghi rõ và chỉ ra nguồn giá. Đây là trích xuất/quy tắc cục bộ, không gọi LLM. Chọn hàng và trợ lý vẫn nằm trong form đơn sau khi điền OCR. Giá danh mục mới không tự đổi đơn đã lưu.

## 8. Lưu sổ, bản trước và phục hồi

[DebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/DebtRepository.kt) định nghĩa snapshot, interface và `SnapshotCodec` schema 4. [LedgerValidator.kt](../app/src/main/java/com/example/doan24_thu7/data/LedgerValidator.kt) kiểm tra liên kết khách/đơn, số tiền, SKU và sổ thanh toán trước khi ghi.

[LocalDebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/LocalDebtRepository.kt) dùng AtomicFile và giữ `debt-previous.json` trước lần ghi tiếp theo. Sổ chính hỏng hoặc thiếu khi còn bản trước không được thay bằng demo. Khi phục hồi, bản lỗi được giữ riêng; quản lý xem trước và xác nhận trong [BackupPanel.kt](../app/src/main/java/com/example/doan24_thu7/BackupPanel.kt).

`commit()` trong ViewModel tuần tự hóa việc ghi bằng mutex, kiểm tra phiên/revision, thêm nhật ký, ghi trên IO rồi mới cập nhật giao diện. Ghi lỗi không được thể hiện như đã thu/lưu thành công. Sổ vẫn là dữ liệu cục bộ, chưa đồng bộ nhiều điện thoại.

## 9. Thu tiền, hủy khoản thu và báo cáo

[PaymentConfirmation.kt](../app/src/main/java/com/example/doan24_thu7/PaymentConfirmation.kt) chụp số tiền, đơn và revision tại bước kiểm tra. `payAmount()` chỉ ghi khi dữ liệu chưa thay đổi và tiền nằm trong dư nợ.

[PaymentHistoryPanel.kt](../app/src/main/java/com/example/doan24_thu7/PaymentHistoryPanel.kt) cho xem/xuất phiếu và quản lý hủy khoản thu nhập nhầm. `voidPayment()` yêu cầu lý do, giữ bản ghi cũ cùng metadata hủy và tăng lại dư nợ; không thực hiện hoàn tiền ngân hàng. Các khoản hủy không được tính thành tiền thu hoặc lịch sử trả đúng hạn.

[CustomerStatementPanel.kt](../app/src/main/java/com/example/doan24_thu7/CustomerStatementPanel.kt), [CustomerLedgerReports.kt](../app/src/main/java/com/example/doan24_thu7/reports/CustomerLedgerReports.kt), [LedgerAnalytics.kt](../app/src/main/java/com/example/doan24_thu7/reports/LedgerAnalytics.kt) và [TableExporter.kt](../app/src/main/java/com/example/doan24_thu7/reports/TableExporter.kt) dựng đối chiếu khách, phiếu thu, công nợ, tuổi nợ, PDF/CSV. Xem [giới hạn nghiệp vụ v7](NANG_CAP_V7.md): đây là chứng từ nội bộ và báo cáo theo sổ, chưa phải kế toán đóng kỳ bất biến hoặc hóa đơn thuế.

## 10. VietQR thật được tạo thế nào?

```mermaid
flowchart LR
    A[Ngân hàng, tài khoản, số tiền, mã khách] --> B[VietQr.payload]
    B --> C[Chuỗi TLV cùng CRC16]
    C --> D[ZXing tạo Bitmap]
    D --> E[Hiển thị / chia sẻ / lưu PNG]
```

[ShopPaymentDefaults.kt](../app/src/main/java/com/example/doan24_thu7/ai/ShopPaymentDefaults.kt) chứa ngân hàng do chủ cửa hàng cung cấp. Nhánh khởi tạo chỉ bổ sung khi sổ chưa có tài khoản, giữ nguyên danh mục và mọi trường schema 4.

[VietQr.kt](../app/src/main/java/com/example/doan24_thu7/ai/VietQr.kt) ghép trường `ID + độ dài + giá trị`: thông tin NAPAS/ngân hàng/tài khoản ở tag 38, VND ở tag 53, số tiền ở tag 54, nội dung ở tag 62 và CRC16 ở tag 63. Khi số tiền bằng 0, tag 54 được bỏ để người trả tự nhập.

[CustomerQrScreen.kt](../app/src/main/java/com/example/doan24_thu7/CustomerQrScreen.kt) lấy tổng dư nợ hoặc số tiền tùy chỉnh. `ReminderComposer.reference()` tạo nội dung theo ID khách; `AndroidAiServices.qrBitmap()` tạo ảnh bằng ZXing. Mọi khách dùng tài khoản cửa hàng nhận tiền, khác nội dung/số tiền. Tên trên màn app là cấu hình, chưa có tra cứu xác minh chủ tài khoản; tên nhận cần được đối chiếu trong ứng dụng ngân hàng.

Việc tạo/quét/chia sẻ QR không gọi `payAmount()`. Người dùng phải xác nhận riêng sau khi thực nhận tiền.

## 11. AI tín nhiệm và việc hôm nay

[CreditEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditEngine.kt) lấy lịch sử trả trễ, tỷ trọng quá hạn, mức dùng hạn mức và độ mỏng dữ liệu. Trọng số logistic nằm trong [CreditModel.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditModel.kt): `p = 1 / (1 + exp(-z))`, điểm xấp xỉ `(1-p) × 100`.

Khi chưa đủ ba đơn tất toán có ngày trả, giao diện báo thiếu lịch sử. Hạn mức là chính sách theo tiền thu 90 ngày và rủi ro, có xác nhận quản lý; không phải mô hình học máy riêng. Mã huấn luyện trong [ml/](../ml/README.md) dùng dữ liệu tổng hợp. OCR dùng mô hình pretrained; xem [nguồn và giấy phép](../THIRD_PARTY_NOTICES.md).

[IntelligenceEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/IntelligenceEngine.kt) lập chỉ mục và ưu tiên việc theo hạn/rủi ro. [ReminderComposer.kt](../app/src/main/java/com/example/doan24_thu7/ai/ReminderComposer.kt) soạn mẫu văn bản theo dư nợ và giọng văn, không gọi LLM. Không tự gửi SMS/email.

## 12. Thông báo điện thoại và ESP32

[DebtReminders.kt](../app/src/main/java/com/example/doan24_thu7/notifications/DebtReminders.kt) dùng AlarmManager để nhắc theo lịch hằng ngày và BroadcastReceiver để xử lý sự kiện hệ thống. Nền 7.0 hỗ trợ nhắc khi app không mở; Android tiết kiệm pin/force-stop có thể trì hoãn hoặc ngừng lịch. Quản lý xem toàn cửa hàng, nhân viên theo khách phụ trách.

[LanDevicePanel.kt](../app/src/main/java/com/example/doan24_thu7/LanDevicePanel.kt), [Esp32Bridge.kt](../app/src/main/java/com/example/doan24_thu7/iot/Esp32Bridge.kt) và [Esp32Protocol.kt](../app/src/main/java/com/example/doan24_thu7/iot/Esp32Protocol.kt) quản lý LAN và kiểm tra ACK. Trạng thái mô phỏng được phân biệt với đồng bộ thật. Firmware ở [firmware/](../firmware/README.md), giữ nền 7.0. Không coi gửi xong là thiết bị đã nhận nếu ACK không khớp.

## 13. Kiểm thử và cách trình bày

[Kiểm chứng 7.1](KIEM_THU_V7_1.md) lưu kết quả 126 unit + 58 Android và phép thử cập nhật APK 7.0 → 7.1. Các nhóm `FinalizationTest/FinalizationDeviceTest` kiểm tra hủy khoản thu, CSV, đối chiếu và phục hồi. `OcrVietQrTest/OcrQrFlowTest` kiểm tra bổ sung OCR/QR, cả sổ có danh mục và phiếu đã hủy. Các nhóm v5/v6 và OCR cũ tiếp tục nằm trong lượt đầy đủ.

Khi trình bày có thể nói:

> App dùng Compose cho giao diện, ViewModel cho nghiệp vụ và repository schema 4 để lưu sổ. OCR đọc ảnh thật rồi parser tạo bản nháp; con người ghép khách và xác nhận trước khi ghi nợ. Danh mục, hủy khoản thu, đối chiếu và phục hồi được giữ từ nền 7.0. VietQR chứa tài khoản cửa hàng, số tiền và mã khách; xác nhận nhận tiền là bước riêng. AI tín nhiệm là mô hình thử nghiệm, còn hạn mức và ưu tiên việc là chính sách có giải thích.

Giới hạn cần nêu rõ: tài khoản demo cố định, dữ liệu cục bộ, tín nhiệm từ dữ liệu tổng hợp, OCR có thể sai, chưa đối soát ngân hàng tự động; kiểm thử hiện dùng giả lập và mock LAN, chưa bao phủ mọi điện thoại/mạch thật.
