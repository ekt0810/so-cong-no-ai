# Giải thích toàn bộ source Sổ Công Nợ AI 7.4

Tài liệu mô tả source **7.4-OCR-Fix**, version code **13**, JSON schema **4**. Nội dung được đối chiếu với code hiện tại, thay cho việc nối các ghi chú nâng cấp cũ. Tiền trong app là số nguyên VND. App là đồ án chạy cục bộ, dùng tài khoản demo; không có backend quản lý đơn hoặc xác thực người dùng.

## Mục lục và cách học

| Muốn hiểu gì? | Đọc ở đâu? |
|---|---|
| Kiến trúc, dữ liệu và luồng nghiệp vụ | Các mục 1–13 bên dưới |
| Nhiệm vụ từng file, gồm thư viện OCR và kiểm thử | [Bản đồ toàn bộ file nguồn](GIAI_THICH_TUNG_FILE.md) |
| Mở source, chạy thử, sửa tính năng và tìm lỗi | [Hướng dẫn đọc, sửa và chạy source](HUONG_DAN_HOC_SOURCE.md) |
| Tài khoản user1/user2/user3 | [Cách dùng 7.3.1](NANG_CAP_V7_3_1.md) |
| Bằng chứng kiểm thử của từng lần bàn giao | [Mục lục tài liệu](README.md) |

Đọc theo thứ tự: `Models.kt` → `MainActivity.kt`/`OverviewScreens.kt` → `DebtViewModel.kt` → một luồng cụ thể như OCR hoặc thanh toán → repository → kiểm thử liên quan. Không cần đọc mô hình ONNX trước khi hiểu cách lưu một đơn.

## 1. Toàn bộ hệ thống gồm những phần nào?

```mermaid
flowchart TD
    UI[Android: giao diện Compose] --> VM[DebtViewModel: trạng thái, quyền, nghiệp vụ]
    VM --> DOMAIN[Parser, tín nhiệm, danh mục, báo cáo, VietQR]
    VM --> REPO[Repository và JSON schema 4]
    VM --> OCR[SmartOcr]
    OCR --> FAST[ML Kit: chữ in nhanh]
    OCR --> ENGINE[ocr-engine: PP-OCRv6 / ONNX / OpenCV]
    OCR --> HAND[VietOCR encoder và decoder trên máy]
    OCR -. khi chọn cloud và đồng ý gửi ảnh .-> GW[ocr-server: FastAPI]
    GW --> CLOUD[Google Cloud Vision]
    VM --> LAN[ESP32 bridge và giao thức ACK]
    LAN --> FW[firmware: OLED, LED, còi]
    REPO --> NOTIFY[AlarmManager: nhắc công nợ]
    TRAIN[ml: huấn luyện Python] -. xuất trọng số .-> DOMAIN
```

`app/` là ứng dụng Android. `ocr-engine/` là thư viện Android được `app` dùng trực tiếp. `ocr-server/` là dịch vụ tùy chọn, không cần bật để OCR offline. `ml/` dùng trên máy tính để huấn luyện/đánh giá, không phải tiến trình chạy bên trong điện thoại. `firmware/` phải biên dịch/nạp riêng lên ESP32. `tools/mock_esp32.py` giả lập phản hồi thiết bị để kiểm thử, không phải firmware thật.

Đường đi thông thường là **giao diện → ViewModel → hàm nghiệp vụ → repository → cập nhật trạng thái → giao diện**. Các hàm tính toán thuần như parser, QR và báo cáo nhận dữ liệu đầu vào rồi trả kết quả; chúng không tự ghi sổ.

## 2. Khởi động và điều hướng Android

[MainActivity.kt](../app/src/main/java/com/example/doan24_thu7/MainActivity.kt) gọi `enableEdgeToEdge()`, `setContent`, `LedgerTheme` rồi `DebtApp()`. Theme Compose thực sự đang dùng nằm trong [DesignSystem.kt](../app/src/main/java/com/example/doan24_thu7/DesignSystem.kt); bộ `ui/theme/` còn lại từ template không được `MainActivity` gọi.

`DebtApp()` tạo `DebtViewModel(LocalDebtRepository(appContext))` bằng factory. Với repository thật, ViewModel đọc tệp trên `Dispatchers.IO`; màn chờ hiện trong lúc `storageLoading`. Nếu chưa có sổ, app tạo demo. Nếu sổ hỏng, app báo lỗi và giữ nguồn cũ, không coi đó là sổ mới để ghi demo đè lên.

Mỗi màn là một hàm `@Composable`, nhận `vm`. `when(vm.screen)` chọn màn theo enum `Screen`. `open()` thêm màn vào lịch sử, `back()` lấy màn trước, `openTab()` đổi tab và xóa lịch sử. `TopBar` có menu tài khoản; `BottomBar` ánh xạ màn con về nhóm tab qua `navigationGroup()`.

Các hiệu ứng gốc có nhiệm vụ riêng:

| Hiệu ứng | Khi nào chạy và để làm gì? |
|---|---|
| `repeatOnLifecycle(STARTED)` | Khi Activity ở trạng thái bắt đầu, khoảng 30 giây cập nhật ngày/giờ và số ngày quá hạn |
| `LaunchedEffect(dataRevision, account, aiAllCustomers)` | Chờ ngắn rồi tính lại gợi ý AI khi sổ hoặc phạm vi đổi |
| `NotificationSessionEffect` | Gắn lịch nhắc điện thoại với tài khoản hiện tại; đăng xuất xóa liên kết |
| `LanSyncEffect` | Đồng bộ thiết bị theo điều kiện vòng đời, cấu hình và quyền Admin |
| `LaunchedEffect(message)` | Hiển thị thông báo Snackbar |

ViewModel sống qua xoay Activity, nhưng phiên đăng nhập và bản nháp không được lưu lâu dài vào JSON. Không hứa khôi phục nguyên bản nháp sau khi hệ điều hành hủy toàn bộ tiến trình.

## 3. Kiểu dữ liệu và cách tính tiền

Các kiểu nền nằm ở [Models.kt](../app/src/main/java/com/example/doan24_thu7/Models.kt), phần AI/thu tiền ở [AiModels.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiModels.kt).

| Kiểu | Lưu gì? | Điểm cần hiểu |
|---|---|---|
| `Account`, `Role` | Tên đăng nhập, mật khẩu demo, tên hiển thị, `ADMIN`/`STAFF` | `STAFF` được gọi là Người dùng trên giao diện |
| `Customer` | ID, tên, SĐT, địa chỉ, hạn mức, cảnh báo thiết bị, công ty/MST/email/ghi chú, `assignedTo` | `assignedTo` là tên đăng nhập tài khoản phụ trách |
| `OrderItem` | Tên, số lượng, đơn giá đã chốt | Giá danh mục đổi sau này không đổi giá lịch sử |
| `Order` | Khách, mặt hàng, tổng, đã trả, hạn trả, ngày tạo | `remaining = max(total - paid, 0)` |
| `DraftLine` | Tên, số lượng và đơn giá đang nhập | Số lượng/giá là chuỗi để ô có thể đang trống hoặc cần sửa |
| `OcrDraft` | Chữ gốc, thông tin khách, dòng hàng, tổng/đã trả, cảnh báo, dòng chưa tách và bằng chứng | Chưa phải đơn đã lưu |
| `PaymentRecord` | Một lần thu, ngày, người ghi, metadata hủy | `isVoided` giúp loại khoản hủy khỏi tổng thu và lịch sử tín nhiệm |
| `Product` | SKU, tên, đơn vị, giá, alias, đang bán | Dùng cho chọn hàng và trợ lý mặt hàng |
| `BankSettings` | BIN, số tài khoản, tên nhận, tên cửa hàng, mẫu ảnh liên kết | Là tài khoản cửa hàng nhận tiền |
| `DebtSnapshot` | Toàn bộ khách, đơn, thu tiền, ngân hàng, audit, demo, cấu hình mô phỏng, danh mục | Đơn vị dữ liệu được kiểm tra và ghi xuống tệp |
| `CreditAssessment`, `IntelligenceReport` | Điểm, lý do, đề xuất hạn mức và việc cần xử lý | Kết quả tính toán có thể bị làm mới khi dữ liệu đổi |
| `DeviceOutput`, `LanConfig`, `DeviceAck` | Đầu ra thiết bị, cấu hình LAN và phản hồi | Tách khỏi các trường mô phỏng `DeviceState` |

Ví dụ một đơn có 2 bao × 85.000 = 170.000 đ, trả trước 20.000 thì còn 150.000 đ. Ghi thu tiếp 50.000 làm `paid` tăng lên 70.000 và dư nợ còn 100.000, đồng thời thêm `PaymentRecord`. Không chỉ thay số trên màn hình.

`MoneyInput.parse()` nhận các dạng tiền được hỗ trợ rồi kiểm tra định dạng/giới hạn. `DebtDates` đọc ngày chặt chẽ, dùng múi giờ Việt Nam cho ngày hiện tại. Những helper ngày/nhập liệu cũ còn trong `MainActivity.kt` không thay thế các bước kiểm tra ở `DebtViewModel`.

## 4. Tài khoản, phân quyền và phạm vi dữ liệu

[DebtViewModel.kt](../app/src/main/java/com/example/doan24_thu7/DebtViewModel.kt) có bảy tài khoản demo:

| Vai trò | Đăng nhập | Mật khẩu |
|---|---|---|
| Admin | `admin1@gmail.com`, `admin2@gmail.com` | `190305` |
| Người dùng cũ | `nv1@gmail.com`, `nv2@gmail.com` | `190305` |
| Người dùng mới | `user1`, `user2`, `user3` | `1` |

`login()` chuẩn hóa tên nhập bằng `trim().lowercase()`, so mật khẩu, rồi lấy vai trò từ tài khoản tìm được. Trường `Account.email` có tên lịch sử nhưng đang chứa cả email và tên ngắn. Không cần thêm `@gmail.com` cho `user1`. Mật khẩu này nằm trong source vì là demo; chưa có đăng ký, hash mật khẩu, dịch vụ xác thực hay quản trị tài khoản trực tuyến.

Phân quyền có ba lớp:

1. Giao diện ẩn nút quản trị và hiển thị vai trò tại trang `PermissionsScreen`.
2. [AccessPolicy.kt](../app/src/main/java/com/example/doan24_thu7/AccessPolicy.kt) chặn mở màn Nhật ký, sửa khách, thiết bị và hàng đợi thiết bị đối với Người dùng.
3. Hàm nghiệp vụ như `saveBank`, `saveCustomer`, `voidPayment`, `restoreBackup`, `saveProduct` vẫn kiểm tra Admin. Các thao tác theo khách/đơn dùng dữ liệu đã lọc hoặc `canAccessCustomer()`.

Các danh sách riêng `allCustomers/allOrders/allPayments/allAudit` giữ đầy đủ sổ. Các getter công khai `customers/orders/payments` chỉ trả phần được xem. Chưa đăng nhập thì rỗng; Admin thấy tất cả; Người dùng thấy khách có `assignedTo == currentUser.email` và đơn/thu tiền tương ứng. Audit công khai chỉ dành cho Admin.

Điểm quan trọng: **`snapshot()` luôn lấy toàn bộ sổ**, không lấy danh sách đã lọc. Người dùng thêm đơn hoặc thu tiền cập nhật đúng dòng trong danh sách đầy đủ; nhờ vậy không xóa mất đơn của người khác khi ghi JSON. `allAudit` vẫn được dùng nội bộ để chống trùng OCR và nhớ việc AI đã xem, dù Người dùng không được mở audit.

Admin phân công tại form sửa khách. Ba tài khoản mới chưa có khách sẵn; không tự lấy khách của tài khoản cũ. Đăng xuất/chuyển phiên xóa nháp, cache, kết quả AI và tăng `dataRevision`/mã phiên để màn hình hoặc tác vụ cũ không trộn dữ liệu giữa tài khoản. Phân quyền này ở ứng dụng cục bộ, không phải kiểm soát truy cập trên máy chủ.

## 5. DebtViewModel điều phối và lưu sổ

| Nhóm hàm | Nhiệm vụ |
|---|---|
| `open`, `openTab`, `back` | Điều hướng và kiểm tra quyền mở màn |
| `login`, `logout`, `clearTransientForms` | Quản lý phiên, bỏ bản nháp/đích chọn cũ |
| `openNewCustomer`, `saveCustomer`, `deleteCustomer` | Hồ sơ và người phụ trách; kiểm tra quyền, SĐT, email/MST và quan hệ dữ liệu |
| `selectOrderCustomer`, `openNewOrder`, `openEditOrder`, `draftItems`, `saveOrder` | Bản nháp đơn, kiểm tra từng dòng, ngày, tiền và xác nhận |
| `openPayment`, `pay`, `payAmount`, `voidPayment` | Ghi thu và hủy ghi nhận, bảo toàn lịch sử |
| `scanOcr`, `parseOcr`, `editOcr`, `applyReviewedOcr` | Đọc ảnh, tách dữ liệu, rà soát, ghép khách và điền đơn |
| `assess`, `refreshIntelligence`, `acknowledge`, `setAiScope` | Tín nhiệm, việc hôm nay, dấu đã xem theo tài khoản |
| `saveProduct`, `importProducts`, `saveBank` | Danh mục và tài khoản nhận tiền |
| `exportBackup`, `previousBackup`, `restoreBackup`, `resetDemo` | Xuất/khôi phục và đặt lại bộ minh họa |
| `refreshDate`, `deviceOutput`, `saveDevice`, `sendEarlyWarning` | Ngày hiện tại, đầu ra và cấu hình mô phỏng thiết bị |
| `submit`, `commit`, `snapshot`, `install` | Điều phối tác vụ lưu, chống ghi đè và cập nhật trạng thái |

`selectedCustomerId` phục vụ việc xem khách ở nhiều màn; `orderCustomerId` giữ riêng người mua của đơn đang nhập. Chọn một khách khác để xem AI không được âm thầm chuyển đơn sang khách đó.

### Một lần ghi dữ liệu diễn ra thế nào?

```mermaid
sequenceDiagram
    participant U as Người dùng
    participant V as DebtViewModel
    participant R as LocalDebtRepository
    U->>V: Xác nhận và bấm lưu
    V->>V: Kiểm tra quyền, dữ liệu, xác nhận
    V->>V: commitMutex + session + revision
    V->>V: Thêm AuditEntry vào snapshot đầy đủ
    V->>R: Kiểm tra LedgerValidator và ghi trên IO
    R->>R: Giữ bản trước, ghi AtomicFile
    R-->>V: Thành công
    V->>V: install, dựng LedgerIndex, tăng dataRevision
    V-->>U: Hiện số liệu mới và thông báo
```

`submit()` chặn bấm trùng bằng cờ `saving` và chạy coroutine. `commitMutex` tuần tự hóa ghi; `revision` phát hiện sổ đã thay đổi từ khi người dùng xem trước, `sessionGeneration` phát hiện đổi phiên. Phần ghi và cài snapshot được bảo vệ bằng `NonCancellable` để việc hủy coroutine không bỏ giao diện dở dang sau khi đã ghi tệp. Có lỗi thì trả thất bại và giữ trạng thái trước đó, không hiển thị như đã nhận tiền.

[DebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/DebtRepository.kt) chứa interface repository và `SnapshotCodec`. JSON schema 4 lưu cả metadata hủy khoản thu, có nhánh đọc các schema cũ được hỗ trợ. [LedgerValidator.kt](../app/src/main/java/com/example/doan24_thu7/data/LedgerValidator.kt) kiểm tra ID/liên kết khách–đơn–thu, tổng tiền, danh mục và tính nhất quán trước khi ghi.

[LocalDebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/LocalDebtRepository.kt) dùng:

- `debt-ai-v1.json`: sổ hiện tại. `v1` trong tên tệp không phải schema JSON hiện tại.
- `debt-previous.json`: bản hợp lệ trước lần ghi tiếp theo; không phải lịch sử vô hạn.
- `debt-damaged-<UUID>.json`: nguồn lỗi được giữ khi phục hồi theo nhánh tương ứng.

Sổ thiếu nhưng còn checkpoint cũng được báo lỗi để người dùng phục hồi rõ ràng. `BackupPanel` xem trước dữ liệu nhập, gắn revision và yêu cầu Admin xác nhận. `resetDemo()` chỉ dùng khi sổ mang nhãn demo. JSON sao lưu không mang theo khóa LAN trong Keystore.

## 6. OCR: ảnh thật đến bản nháp và hai lần xác nhận

```mermaid
flowchart TD
    A[Chọn ảnh hoặc chụp camera] --> B[URI qua ActivityResult và FileProvider]
    B --> C[SmartOcr nhận diện chữ]
    C --> D[InvoiceParser tạo OcrDraft]
    D --> E[Sửa trường, dòng hàng và xử lý dòng chưa tách]
    E --> F[Tích đã đối chiếu ảnh]
    F --> G[Điền vào đơn để kiểm tra]
    G --> H{Khách đã rõ?}
    H -->|SĐT khớp duy nhất trong phạm vi| I[Ghép hồ sơ]
    H -->|Chưa chắc| J[Chọn khách hoặc xác nhận tạo mới bởi Admin]
    J --> I
    I --> K[Bản nháp OrderFormScreen]
    K --> L[Xác nhận đơn và bấm lưu]
    L --> M[saveOrder rồi commit]
```

`OcrPanel()` trong [AiReminderScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiReminderScreen.kt) dùng `GetContent` và `TakePicture`. URI camera do `AndroidAiServices.cameraUri()` tạo trong cache; FileProvider cho ứng dụng camera quyền ghi phù hợp. Hủy chụp không tạo đơn. `decodeImage()` kiểm tra/giảm kích thước ảnh và xoay theo EXIF.

### Chọn bộ OCR

| Chế độ | Đường đi trong code |
|---|---|
| `FAST` | `AndroidAiServices.recognize()` → ML Kit Latin |
| `DOCUMENT` | `OfflineDocumentOcr` → thư viện PP-OCRv6 trong `ocr-engine` |
| `HANDWRITING` | `VietnameseHandwritingOcr` → phát hiện dòng + VietOCR encoder/decoder |
| `AUTO` | Đọc ML Kit, kiểm tra mức đầy đủ; nếu cần và đủ bộ nhớ thì đối chiếu PP-OCRv6 |
| `CLOUD` | Gateway HTTPS đã cấu hình; nếu lỗi có nhánh dự phòng chữ in trên máy và cảnh báo |

[SmartOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/SmartOcr.kt) tính điểm mức đầy đủ dựa vào trường nhận được, không phải độ đúng đã xác minh. Khi đọc hai bộ, kết quả còn lại được giữ trong `alternativeText`; ViewModel giữ toàn bộ bản đọc thứ hai trong `OcrDraft.comparisonText`, hiện khi mở **Kết quả OCR đối chiếu**. Không biến mọi khác biệt chính tả giữa hai bộ thành một dòng hàng bị chặn. Cache là băm nội dung ảnh + chế độ, chỉ trong phiên; không cache cloud. Mã có giới hạn kích thước, thời gian, bộ nhớ và số tác vụ; không nhận vô hạn ảnh nặng.

`AiWorkGate` giới hạn một tác vụ native và hai tác vụ chờ. Hủy tác vụ phải đợi phần native giải phóng tài nguyên trước khi trả chỗ. `ocrGeneration`/phiên ngăn kết quả từ ảnh hoặc tài khoản trước ghi lại lên bản nháp mới.

### Từ vùng chữ sang mặt hàng

`OcrLayout` và phần nhóm hàng của `OfflineDocumentOcr` sắp vùng chữ theo tọa độ, ghép các ô cùng hàng bằng `|`. [InvoiceParser.kt](../app/src/main/java/com/example/doan24_thu7/ai/InvoiceParser.kt) đọc nhãn có/không dấu, ưu tiên phần người mua, kiểm tra SĐT, hạn trả đủ năm, tổng/đã trả; nhận bảng có tên cột hoặc các dòng đủ tên/số lượng/giá.

Có tiêu đề cột thì parser lấy số lượng và đơn giá theo tên cột, kể cả khi đổi thứ tự. Ô trống không được dồn sang cột bên cạnh. STT và đơn vị chỉ được bỏ khi nhận ra rõ ràng. Dòng sai định dạng hoặc tên xuống hàng chưa tách được được giữ trong `unresolvedLines`; các dòng giống nhau ở vị trí khác vẫn có số dòng nguồn để rà soát. `itemEvidence` giữ dòng gốc cho hàng đã nhận. `isDocumentLine()` loại nhãn cửa hàng có dấu hai chấm và tiêu đề cột đã biết khỏi các tác vụ chặn; toàn bộ chữ vẫn còn trong rawText. Dòng số lượng chưa rõ như `J4 5 6` tiếp tục nằm trong unresolvedLines, không đoán thành 4 hay 456.

Parser **không tạo mặt hàng từ tổng tiền**, không tự tìm giá danh mục để lấp ô OCR thiếu. Nếu có tổng, tổng các hàng phải khớp ở bước điền đơn. Tất cả dòng chưa tách phải được chuyển thành hàng/sửa hoặc được người dùng xác nhận đã xử lý. Một vùng chữ không được OCR phát hiện vẫn có thể thiếu hoàn toàn, vì vậy người dùng phải đối chiếu cả ảnh và số dòng.

### Ghép khách và ranh giới ghi dữ liệu

`parseOcr()` và `applyReviewedOcr()` ghép theo SĐT chuẩn hóa trong phạm vi tài khoản. Source hiện tại **không tự ghép chỉ theo tên khi thiếu SĐT**. Cùng SĐT nhưng khác tên cần chọn xác nhận đúng hồ sơ. Thiếu/xung đột thì chọn hồ sơ hoặc sửa thông tin; chưa có khách cần Admin và xác nhận tạo mới.

`applyOcrResult()` gọi `submit { applyReviewedOcr() }`. Nếu người dùng xác nhận tạo khách, hồ sơ khách được lưu riêng trước; bước này vẫn chưa tạo đơn/công nợ. Sau đó app điền `formItems`, hạn trả, đã trả và fingerprint vào form đơn. `ocrReviewed` và `orderReviewed` là hai xác nhận khác nhau; sửa kết quả OCR hủy trạng thái xác nhận trước đó.

Từ 7.4, `OcrLinesDialog` thay các thẻ dài bằng phần đối chiếu riêng. Nếu còn dòng chưa rõ, tích xác nhận chung sẽ mở hộp này; người dùng bổ sung hàng/sửa hoặc xác nhận rõ các dòng đã có trong hàng/không phải hàng. `confirmOcrReview(expected)` kiểm tra bản nháp chưa đổi rồi ghi acknowledgedLines và ocrReviewed cùng lúc. `applyReviewedOcr()` vẫn chặn nếu gọi trực tiếp với dòng chưa xử lý. `convertOcrLine` đưa nguyên dòng sang hàng với số lượng/giá trống để sửa, không tự đoán và không thêm lặp khi bấm lại.

Thông tin khách, chứng từ và hàng được chia nhóm; công ty/MST/email gập mặc định. `OcrCustomerDialog` tìm/chọn hồ sơ trong phạm vi tài khoản. Khi SĐT khớp nhưng tên bị OCR mất chữ/dấu, nút **Dùng tên trong hồ sơ** gọi `useOcrCustomerName`, là lựa chọn rõ của người dùng; rawText giữ nguyên, không ghi đè hồ sơ đã lưu.

`saveOrder()` mới kiểm tra toàn bộ form rồi ghi đơn, trả trước và audit. Fingerprint SHA-256 của văn bản chuẩn hóa + ID khách chặn cùng chứng từ tạo nợ lại. Nếu OCR đọc khác văn bản ở lần sau thì fingerprint có thể khác; không thay việc đối chiếu lịch sử.

## 7. Bên trong thư viện OCR và mô hình chữ viết tay

[ocr-engine](GIAI_THICH_TUNG_FILE.md#thu-vien-ocr) là phần tích hợp thư viện bên ngoài, có thông báo giấy phép trong source. Chuỗi xử lý chính:

`PaddleOCR` → `OCREngine` → `DetectionEngine` → `DetPreprocessor` → ONNX detection → `DBPostProcessor` → `BoxSorter` → `QuadTextCrop` → `RecognitionEngine` → `RecPreprocessor` → ONNX recognition → `CTCDecoder` → các `OCRResult`.

Detection tìm vùng có chữ; recognition đọc nội dung trong từng vùng. `ORTSessionManager` quản lý phiên ONNX, tensor và trọng số. OpenCV xử lý resize, contour, hình học và cắt phối cảnh. Việc `release()`/`close()`/`Mat.release()` quan trọng vì dữ liệu native không được quản lý hoàn toàn như một chuỗi Kotlin.

Với chữ viết tay, `VietnameseHandwritingOcr` nhóm các vùng cùng dòng, thêm lề, cắt khoảng trắng, đưa ảnh dòng vào encoder VietOCR rồi decoder sinh ký tự theo `vocab.txt`. Đây là giải mã mô hình, không phải gọi LLM để tự sửa hóa đơn. Thư mục assets giữ trọng số, vocabulary, nguồn và SHA256 của model; không thể đọc ONNX như một file source Kotlin.

## 8. Danh mục, trợ lý hàng và lưu đơn thủ công

`Product` kiểm tra SKU/tên/đơn vị/giá. `ProductCatalog` tìm theo SKU, tên hoặc alias. `CatalogScreen` cho xem/chọn; chỉ Admin sửa. `CatalogTransferPanel` đọc CSV qua Android picker, `CatalogCsv.parse/merge` phân tích và xử lý xung đột. Nhập cần xem trước, xác nhận và revision còn đúng; lỗi không được nhập một phần.

`ItemAssistant.extract()` tách mô tả như `XM01 | 2`; giá ghi rõ được ưu tiên, nếu thiếu thì thử danh mục/lịch sử theo logic của source và hiển thị nguồn. Nếu có nhiều cách hiểu thì không chọn ngẫu nhiên một giá. Đây là quy tắc cục bộ, không gọi dịch vụ chat. `ItemAssistantPanel` cho xem/sửa/xác nhận trước khi thêm vào form.

`OrderFormScreen` giữ các số đang nhập dạng chuỗi. `draftItems()` chỉ tạo `OrderItem` khi dòng hợp lệ; `saveOrder()` so số dòng hợp lệ với số dòng đang có để không âm thầm bỏ dòng lỗi. Khi sửa đơn đã có, không đổi khách hoặc sửa số đã trả trực tiếp; lịch sử thu tiền quản lý phần đã trả. Người dùng được tạo đơn trong phạm vi, chỉ Admin sửa/xóa đơn theo ràng buộc nghiệp vụ.

## 9. Thu tiền, hủy khoản thu và xuất báo cáo

`PaymentConfirmation.prepare()` tạo `PaymentRequest` chứa ID đơn, tiền và revision để người dùng kiểm tra. `payAmount()` tìm đơn trong phạm vi, kiểm tra số tiền lớn hơn 0 và không vượt dư nợ, cập nhật `paid`, thêm bản ghi thu rồi commit sổ đầy đủ.

`PaymentHistoryPanel` hiển thị lịch sử, xuất phiếu và mở xác nhận hủy. `voidPayment()` chỉ dành cho Admin, cần lý do và revision hiện hành; đánh dấu bản ghi bị hủy, giữ người/thời điểm/lý do và giảm `paid` tương ứng. Đây là hủy ghi nhận trong sổ, không gọi ngân hàng để hoàn tiền. Không xóa mất bằng chứng thu cũ.

| File/nhóm | Vai trò báo cáo |
|---|---|
| `DebtReport.kt` | Chọn khoảng ngày/cơ sở ngày và dựng báo cáo công nợ |
| `LedgerAnalytics.kt` | Nhóm tuổi nợ và tổng thu theo ngày thanh toán |
| `CustomerLedgerReports.kt` | Phiếu thu, đối chiếu và lịch sử theo khách |
| `DebtPdfWriter.kt` | PDF báo cáo công nợ với phân trang/định dạng |
| `TableExporter.kt` | PDF và CSV từ bảng, xử lý quote/xuống dòng và nội dung giống công thức |
| `DebtReportPanel`, `AnalyticsPanels`, `CustomerStatementPanel` | Chọn điều kiện, xem trước, nhận đích ghi tệp từ Android |

Người dùng xuất dữ liệu trong phạm vi của mình; Admin xuất toàn cửa hàng. Công nợ là dư nợ theo sổ, dòng tiền dùng ngày thu và loại khoản hủy. Không coi PDF/CSV này là hóa đơn thuế hay sổ kế toán đã khóa kỳ. Tác vụ xuất có kiểm tra phiên để kết quả tài khoản cũ không quay lại phiên mới.

## 10. Nhắc nợ và VietQR

`ReminderComposer.compose()` nhận khách, đơn, giọng văn và ngân hàng để tạo bản nháp. `reference()` dùng mã khách cho nội dung thanh toán; `quickLink()` tạo URL ảnh QR khi chia sẻ liên kết. Không tự gửi SMS/email: app chỉ sao chép/chia sẻ hoặc mở ứng dụng nhắn tin để người dùng quyết định.

`VietQr.payload()` mã hóa các trường TLV: thông tin ngân hàng/tài khoản trong tag 38, VND ở tag 53, tiền ở tag 54, nội dung ở tag 62 và CRC16 ở tag 63. `AndroidAiServices.qrBitmap()` dùng ZXing vẽ payload thành ảnh trên máy. Số tiền 0 được xử lý như QR chưa điền số tiền theo logic payload.

`CustomerQrScreen` dùng dư nợ khách hoặc số tiền tùy chỉnh, có lưu/chia sẻ PNG. Tất cả khách chuyển về tài khoản cửa hàng, khác nội dung/số tiền. `ShopPaymentDefaults.configureIfEmpty()` chỉ bổ sung tài khoản mặc định khi chưa cấu hình; không ghi đè tài khoản đã lưu. Tên chủ tài khoản trên app là cấu hình, chưa có API xác minh tên ngân hàng.

Tạo/quét QR không gọi `payAmount()` và không xác nhận đã nhận tiền. Ghi thực thu là bước riêng. Liên kết ảnh QR có thể gửi thông tin thanh toán trong URL tới nhà cung cấp ảnh; ảnh QR dựng cục bộ không cần yêu cầu đó.

## 11. Tín nhiệm, ưu tiên việc và nhắc hằng ngày

`CreditEngine.assess()` chỉ dùng lịch sử của khách đang xét. Bản ghi hủy không tham gia bằng chứng. Đơn tất toán phải có đủ tổng thu/ngày trả hợp lệ; nếu thiếu thì tính là lịch sử chưa rõ, không coi là trả đúng hạn.

| Đặc trưng | Công thức/ý nghĩa trong source |
|---|---|
| `lateRate` | Tỷ lệ trả trễ có làm trơn `(lateCount + 1) / (settledCount + 2)` |
| `meanDelay` | Số ngày trễ trung bình chia 30, giới hạn 0–1 |
| `overdueShare` | Dư nợ quá hạn / tổng dư nợ |
| `utilization` | Dư nợ / hạn mức / 2, giới hạn 0–1; có xử lý hạn mức 0 |
| `thinHistory` | `1 - min(settledCount, 10) / 10` |

`z = intercept + sum(feature × weight)`, `p = 1 / (1 + exp(-z))`, điểm xấp xỉ `(1-p) × 100`. Chưa đủ ba đơn tất toán đủ bằng chứng thì mức `UNKNOWN`; còn lại dùng ngưỡng 0,25/0,55. Hạn mức là chính sách riêng theo tiền thu 90 ngày/hệ số rủi ro; quá hạn từ 30 ngày có đề xuất dừng cấp thêm. Chỉ Admin xác nhận mới áp dụng hạn mức.

`LedgerIndex` nhóm đơn/thu theo khách để tránh lọc toàn bộ sổ liên tục. `IntelligenceEngine.analyze()` tạo việc quá hạn, sắp đến hạn, vượt hạn mức, rủi ro/thiếu lịch sử hoặc thiết lập ngân hàng. `refreshIntelligence()` tính ngoài UI thread và chỉ cài kết quả nếu phiên/revision/ngày/phạm vi còn khớp. `acknowledge()` ghi dấu đã xem theo tài khoản. `AiTodayScreen` chụp report và trạng thái sẵn sàng cùng composition trước khi dựng danh sách để không lệch số phần tử khi dữ liệu đổi.

`DebtReminders` dùng AlarmManager cho khoảng 09:00 giờ Việt Nam. Receiver xử lý lịch và các sự kiện boot/cập nhật app/thay đổi giờ; nội dung chỉ là tổng số khoản cần xem, theo tài khoản đã gắn. Android tiết kiệm pin hoặc force-stop có thể trì hoãn/ngừng lịch. Đây không phải tiến trình liên tục 24/7 trong app.

## 12. ESP32, Python và các phần ngoài APK

### Thiết bị mô phỏng và thiết bị LAN

`DeviceEngine.project()` gom nợ đến hạn/quá hạn của khách bật `iotAlert`, tạo LED/còi, áp dụng giờ yên lặng và nút tạm tắt còi. `DeviceDisplayPanel` hiển thị OLED mô phỏng. Các trường Wi-Fi/IP mô phỏng trong sổ không có nghĩa app đã cấu hình Wi-Fi thật của ESP32.

`LanDevicePanel` cấu hình kết nối thật dành cho Admin. `Esp32Bridge` lưu khóa được mã hóa qua Android Keystore; không xuất khóa trong backup. `Esp32Protocol` kiểm tra host/cổng, tạo snapshot có `requestId`, gửi HTTP LAN và kiểm tra ACK khớp mã cũng như LED/còi. Gửi xong không đồng nghĩa đã đồng bộ nếu ACK sai. [Firmware](../firmware/README.md) nhận `PUT /state`, vẽ OLED và điều khiển chân; hết 120 giây không cập nhật thì tắt LED/còi và chờ đồng bộ mới. `loop()` không tự chạy OCR hoặc tính tín nhiệm.

### Gateway OCR tùy chọn

[ocr-server/app.py](../ocr-server/app.py) là FastAPI: `/health` báo dịch vụ/cấu hình token, `/v1/status` cần xác thực, `/v1/ocr` nhận bytes JPEG/PNG với Bearer token rồi gọi Vision. App Android yêu cầu HTTPS cho cloud; HTTP được cho phép ở manifest để dùng LAN nhưng không bỏ kiểm tra HTTPS của cloud.

`load_control.py` giữ admission hữu hạn, semaphore cho hai provider đang chạy, bốn chờ/upload và circuit breaker. Các deadline upload/chờ/phản hồi là lớp kiểm soát riêng. HTTP timeout hoặc client hủy không trả lại capacity trong khi thread provider vẫn chạy; `provider_task` mới giải phóng khi công việc thực sự xong. Bộ đếm/rate limit theo tiến trình, chưa phải hạn mức dùng chung giữa nhiều instance. Kiểm thử dùng mock provider; không chứng minh đã gọi Google thật.

### Huấn luyện tín nhiệm

`ml/train_model.py` sinh 9.000 mẫu tổng hợp với seed cố định, chia 6.000/1.500/1.500, học logistic và xuất `credit_model.json`, `CreditModel.kt`, `evaluation.json`. **Chạy script này có ghi đè model demo trong app**; APK suy luận bằng hằng số trong `CreditModel.kt` chứ không tự tải bản JSON mới từ mạng.

`ml/train_history.py` đọc hai CSV có ngày giao dịch và hạn mức tại lúc tạo đơn. Đặc trưng chỉ dùng sự kiện trước ngày tạo, loại sự kiện cùng ngày khi không có giờ, chia train/validation/test theo thời gian và loại nhãn vượt ranh giới quan sát. Nó xuất model ứng viên vào thư mục do `--output` chỉ định, không tự thay model đang chạy. `Order.createdOn` hiện có trong schema, nhưng sổ không có đầy đủ hạn mức lịch sử tại lúc cấp nợ và dữ liệu legacy có thể thiếu bằng chứng ngày; không tự biến backup thành tập huấn luyện bằng cách đoán trường thiếu.

Các chỉ số dữ liệu tổng hợp không chứng minh độ chính xác với khách thật. OCR dùng trọng số pretrained bên ngoài; phần tích hợp không được mô tả như đã huấn luyện OCR từ đầu. Xem [nguồn/giấy phép](../THIRD_PARTY_NOTICES.md).

## 13. Kiểm thử hiện có và giới hạn bàn giao

| Mốc | Bằng chứng đã chạy |
|---|---|
| 7.3 | 149 unit + toàn bộ 64 Android, lint không Error/Fatal |
| 7.3.1 | 152 unit + 7 Android chọn lọc liên quan tài khoản/điều hướng/phân quyền |
| 7.4 | 159 unit + toàn bộ 67 Android đạt; lint không Error/Fatal. [Bằng chứng và ca tái hiện](KIEM_THU_V7_4.md) |

[Bản đồ kiểm thử](GIAI_THICH_TUNG_FILE.md#kiem-thu) giải thích từng lớp. [Kiểm chứng 7.3.1](KIEM_THU_V7_3_1.md) và [7.3](KIEM_THU_V7_3.md) chứa log/XML. Ví dụ `ExampleUnitTest` chỉ là test template phép cộng; không dùng nó để chứng minh nghiệp vụ.

Các ranh giới thực tế cần giữ khi học hoặc trình bày: dữ liệu cục bộ; tài khoản demo; Người dùng là nhân viên được phân công, chưa phải cổng khách tự xem nợ; OCR có thể sai/mất vùng; xác nhận thu thủ công; không tự đối soát ngân hàng; AI tín nhiệm thử nghiệm; phần cứng được kiểm thử qua mock và các lần biên dịch ghi trong tài liệu, chưa bao phủ mọi điện thoại/mạch thật.
