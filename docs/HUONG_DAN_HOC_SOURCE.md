# Học, sửa và chạy toàn bộ source 7.4

[Giải thích kiến trúc/nghiệp vụ](GIAI_THICH_CODE.md) · [Nhiệm vụ từng file](GIAI_THICH_TUNG_FILE.md)

## 1. Mở đúng source trong Android Studio

APK là gói cài/chạy hoặc để phân tích tài nguyên/bytecode. Muốn học/sửa/build đúng dự án thì dùng **toàn bộ thư mục source**, không mở APK hay ZIP bằng trình phân tích rồi coi đó là project.

1. Clone repo hoặc giải nén source vào đường dẫn không dấu, ví dụ `C:/Projects/SoCongNo`.
2. Android Studio → Open → chọn thư mục có `settings.gradle.kts`, `build.gradle.kts`, `gradlew.bat`, `app/`, `ocr-engine/`.
3. Sync Gradle. Dự án khóa Gradle 9.6.0, AGP 9.4.1, compile/target SDK 37, min SDK 26; các lần kiểm chứng dùng JDK 25. Dùng phiên bản trong source thay vì tự đổi mọi thư viện cùng lúc.
4. SDK path là cấu hình máy riêng; IDE có thể tạo `local.properties`. Không chép đường dẫn SDK từ máy người khác hoặc commit file này.
5. Chọn module `app`, thiết bị Android phù hợp và Run. Thư viện `ocr-engine` được build cùng, không chạy riêng như một app.

`LightEdit` chỉ mở file rời. Khi IDE hỏi Open in Project, mở thư mục source gốc ở bước 2 để có cấu trúc module và Gradle.

## 2. Những khái niệm Kotlin/Compose cần biết

| Cú pháp/khái niệm | Đọc trong dự án như thế nào? |
|---|---|
| `data class` | Kiểu dữ liệu có các thuộc tính; `copy(...)` tạo bản mới với một số trường thay đổi |
| `val`, `var` | Tham chiếu không gán lại hoặc biến có thể đổi; `val` chứa một mutable list vẫn có thể bị sửa phần tử |
| `object` | Đối tượng dùng chung như `InvoiceParser` hoặc `VietQr` |
| `enum class` | Tập trạng thái hữu hạn như `Screen`, `Role`, `OcrMode` |
| `String?`, `?:`, `?.` | Giá trị có thể thiếu, giá trị thay thế, hoặc chỉ gọi khi khác null; không tự hiểu null là số 0 đã được xác minh |
| `map`, `filter`, `sumOf`, `groupBy` | Tạo dữ liệu dẫn xuất: dòng biến đổi, phần trong phạm vi, tổng tiền, nhóm theo khách/đơn |
| `@Composable` | Hàm mô tả giao diện theo trạng thái, không phải chỗ tự ghi sổ mỗi lần vẽ lại |
| `remember` | Giữ giá trị qua các lần composition; phải có khóa phiên/revision phù hợp nếu kết quả phụ thuộc dữ liệu đó |
| `mutableStateOf`, `mutableStateListOf` | Trạng thái mà Compose theo dõi để vẽ lại khi đổi |
| `LaunchedEffect` | Tác vụ coroutine gắn với khóa/vòng đời composition; đổi khóa hủy tác vụ cũ |
| `suspend`, `viewModelScope.launch` | Hàm/tác vụ bất đồng bộ; `suspend` không tự đảm bảo mọi tính toán nằm ngoài UI thread |
| `Dispatchers.IO`, `Default` | Nhánh làm IO hoặc tính toán nền; UI vẫn nhận trạng thái ở đường điều phối thích hợp |
| `Mutex.withLock`, revision, session | Ngăn ghi chồng, nhận ra dữ liệu/phiên thay đổi từ lúc xem trước |
| `use`, `finally`, `release/close` | Dọn stream/session/native resources cả khi lỗi hoặc hủy |

## 3. Lộ trình đọc có bài tập cụ thể

### Bài A — Đăng nhập và phân công

Đọc `Account/Role/Customer` trong Models → `LoginScreen` → `DebtViewModel.login` và các getter phạm vi → AccessPolicy → CustomerBusinessFields. Đặt breakpoint tại `login`, `canAccessCustomer` hoặc `saveCustomer` để quan sát actor và `assignedTo`.

Đăng nhập Admin bằng `admin1@gmail.com`/`190305`; sửa một khách và phân công cho `user1`. Đăng xuất, nhập `user1`/`1`: chỉ khách đó và đơn/thu của khách đó được thấy. `user2` chưa được phân công vẫn rỗng. Mở tài khoản mới không tự chuyển khách của nhân viên cũ.

Không đổi `isAdmin` thành luôn đúng để vượt màn, vì khi đó không còn kiểm thử đúng luồng phân quyền. Mục đích là theo dõi ba lớp giao diện, điều hướng và nghiệp vụ cùng bảo vệ một quy tắc.

### Bài B — Tạo một đơn thủ công

Đọc OrderFormScreen → `openNewOrder` → `draftItems/saveOrder` → `commit` → LedgerValidator → LocalDebtRepository → `install`. Theo dõi riêng `orderCustomerId`, `selectedCustomerId`, `dataRevision`.

Nhập một hàng 2 × 85.000, trả trước 20.000; tích xác nhận và lưu. Sổ có một đơn tổng 170.000, đã trả 20.000, dư 150.000 và một bản ghi trả trước. Chưa tích xác nhận thì chỉ có bản nháp. Thử thiếu giá một dòng: lưu phải từ chối cả đơn, không bỏ dòng đó rồi lưu phần còn lại.

### Bài C — Một hóa đơn OCR

Đọc OcrPanel → `scanOcr` → SmartOcr → bộ nhận diện → OcrLayout/InvoiceParser → `applyReviewedOcr` → OrderFormScreen → `saveOrder`.

Dùng ảnh có hai hàng biết trước và so số dòng với ảnh gốc. Sửa tên/SĐT/hạn trả/tổng/đã trả và hàng. Nếu có dòng chưa tách, mở **Đối chiếu dòng chưa rõ**, chuyển thành hàng và sửa hoặc xác nhận rõ đã đối chiếu trong hộp thoại. Tích xác nhận chung khi còn dòng sẽ mở hộp này, không chỉ báo lỗi ở cuối màn. Bấm **Điền vào đơn để kiểm tra** rồi quan sát `orders.size`: chưa tăng. Xác nhận lưu ở màn đơn mới tăng. Nếu vừa tạo hồ sơ khách OCR, hồ sơ có thể đã lưu riêng dù chưa tạo đơn.

Không dùng duy nhất `warnings.isEmpty()` làm bằng chứng OCR đúng; cả ảnh và các vùng hoàn toàn không được phát hiện vẫn cần đối chiếu. Không lấy tổng hóa đơn dựng một hàng để làm ca kiểm thử giả thành công.

### Bài D — Thu và hủy ghi nhận

Đọc PaymentScreen/PaymentConfirmation → `payAmount` → PaymentHistoryPanel → `voidPayment`. Thu 50.000 từ đơn dư 150.000; còn 100.000. Hủy ghi nhận đúng khoản thu bằng Admin và lý do: dư trở lại 150.000, phiếu cũ vẫn tồn tại với metadata hủy.

Mở QR trước và sau thu để xem số tiền thay đổi; tạo ảnh QR không làm số đã trả tăng. Việc hủy trong sổ không phải chuyển tiền hoàn lại tại ngân hàng.

### Bài E — Theo một báo cáo và một việc AI

Đọc `DebtReports.build`/`LedgerAnalytics.cash` → panel → exporter; so số thu với PaymentRecord theo ngày, loại khoản hủy. Sau đó đọc CreditEngine → LedgerIndex/IntelligenceEngine → `refreshIntelligence` → AiTodayScreen. Tính một phần đặc trưng bằng tay để hiểu tại sao điểm/gợi ý đổi sau khi thu.

## 4. Khi muốn sửa tính năng

| Thay đổi | Các chỗ cần đi cùng nhau |
|---|---|
| Thêm trường khách | Customer → form/detail → reset/saveCustomer → SnapshotCodec encode/decode → LedgerValidator → backup/restore/test tương thích |
| Thêm trường đơn/thu | Model → form/xác nhận → ViewModel → codec/validator → báo cáo/AI liên quan; kiểm tra dữ liệu cũ và tổng sổ |
| Thêm màn mới | Screen → titleOf → DebtApp when → menu/tab → AccessPolicy; Kotlin thường báo các `when` chưa đầy đủ |
| Thêm mẫu OCR | Ảnh có đáp án → kết quả chữ/bố cục → parser → rà soát → test không bỏ dòng hoặc tự suy số thiếu |
| Thay giới hạn tiền | MoneyInput cùng validator, parser, phép nhân số lượng, báo cáo và các kiểm thử overflow; không chỉ đổi ô nhập |
| Thay giá/danh mục | Product/CatalogCsv/ItemAssistant; không viết ngược giá mới vào đơn lịch sử |
| Thay model tín nhiệm | Phân biệt train_model ghi model demo với train_history xuất ứng viên; kiểm tra feature order, trọng số, nguồn dữ liệu và ngưỡng |
| Thay thiết bị/protocol | Android payload/ACK, firmware và mock phải cùng schema; test sai requestId/sai LED/còi và hết nợ |

Giữ đường ghi dữ liệu đi qua ViewModel/commit. Không để Composable tự sửa JSON hoặc dùng danh sách `customers/orders` đã lọc làm toàn bộ snapshot. Đó là cách dễ làm mất dữ liệu khách ngoài phạm vi khi Người dùng lưu.

## 5. Build và kiểm thử Android

Từ thư mục source gốc, PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:lintDebug
```

Thêm `--offline` khi dependency đã được tải đủ; lần đầu thường cần mạng. Build không tự chứng minh các UI test đã chạy. Unit XML ở `app/build/test-results/testDebugUnitTest`, HTML ở `app/build/reports/tests/testDebugUnitTest`, lint ở `app/build/reports/`.

APK debug ở `app/build/outputs/apk/debug/`: ARM64 cho điện thoại ARM64, x86_64 cho giả lập x86_64; universal chứa nhiều kiến trúc và lớn hơn. Các model OCR/native libraries là nguyên nhân APK lớn. Đây là build debug đồ án, chưa là bản phát hành cửa hàng đã thiết lập signing riêng.

### Chạy instrumented tests

Mở giả lập/thiết bị trước. Với các bài LAN đầy đủ, chạy mock trong một terminal riêng:

```powershell
python tools/mock_esp32.py
```

Mock nghe loopback cổng 8766; Android Emulator dùng host `10.0.2.2` để tới máy chủ host trong bài kiểm thử. Mock không đại diện mạch thật. Không khởi động nhiều mock cùng cổng.

Ví dụ lệnh trực tiếp với giả lập x86_64 sau khi build hai APK:

```powershell
adb install -r -t app/build/outputs/apk/debug/app-x86_64-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.example.doan24_thu7.test/androidx.test.runner.AndroidJUnitRunner
```

Cần `adb` trong PATH, hoặc dùng `platform-tools/adb.exe` trong SDK của máy. Nếu có nhiều thiết bị, thêm `-s SERIAL` vào từng lệnh. Các lệnh cài lại APK debug là ví dụ kiểm thử; không gỡ app đang giữ sổ thật chỉ để xử lý lỗi chữ ký. Chứng thư debug có thể khác giữa hai máy build; dùng đúng bản ký tương thích và sao lưu trong app khi cần.

Kết quả hiện tại xem [kiểm chứng 7.4](KIEM_THU_V7_4.md). Lịch sử: 7.3.1 chạy 152 unit + 7 bài Android chọn lọc, 7.3 chạy 149 unit + 64 Android. Không cộng số bài của các lần chạy lại thành tổng bài khác nhau.

## 6. Python, gateway và firmware

Các phần này có môi trường riêng, không cần chạy tất cả để mở app offline.

| Phần | Chạy/đọc ở đâu? | Lưu ý có tác động |
|---|---|---|
| Kiểm thử huấn luyện lịch sử | `python -m unittest discover -s ml -p "test_*.py" -v` | Cần dependency ML; không gọi train_model chỉ để chạy test |
| Huấn luyện demo | `python ml/train_model.py` | Ghi đè model JSON/Kotlin và evaluation; lưu ý diff trước khi commit |
| Huấn luyện lịch sử ứng viên | [ml/README](../ml/README.md) | Cần CSV có ngày/hạn mức lịch sử; `--output` tách khỏi model app |
| Test gateway | Trong thư mục ocr-server, `python -m pytest -q` sau khi cài dependency riêng | Mock provider không gọi Google thật |
| Chạy gateway | [ocr-server/README](../ocr-server/README.md) | Cần token, ADC của Google và HTTPS từ điện thoại; không nhúng khóa vào source/APK |
| Firmware | Trong firmware, `pio run` | Chỉ compile; nạp mạch là bước riêng có chọn cổng và cấu hình secrets |
| LAN mock | `python tools/mock_esp32.py` | Chỉ dùng kiểm thử loopback; dừng khi xong |

## 7. Tìm lỗi từ triệu chứng

| Triệu chứng | Tìm nguyên nhân theo thứ tự |
|---|---|
| user1 đăng nhập được nhưng không có khách | Admin đã phân công đúng `assignedTo=user1` chưa? Đây là phạm vi mặc định rỗng, không phải tự mất sổ |
| Đăng nhập sai | Tên ngắn không thêm đuôi email, mật khẩu user1/2/3 là 1; tài khoản Admin/nhân viên cũ dùng 190305 |
| OCR sai hàng/cột | Ảnh gốc → chữ OCR/nguồn/chẩn đoán → vùng/cột ghép → parser → dòng chưa tách; không chỉ sửa regex khi ảnh đã thiếu vùng |
| Bấm điền OCR mà chưa có đơn | Đúng thiết kế: còn màn kiểm tra đơn và xác nhận lưu; kiểm tra khách/tổng/dòng chưa xử lý và ô xác nhận |
| Lưu bị từ chối sau khi xem trước | Revision/phiên có thay đổi, còn dòng lỗi, ngày/tiền không hợp lệ hoặc không đủ quyền? Đọc thông báo và mở lại bước xem trước |
| Số dư đổi nhưng phiếu báo cáo sai | So Order.paid với các PaymentRecord còn hiệu lực, ngày thu và phạm vi; không cộng phiếu đã hủy |
| QR hiển thị nhưng chưa nhận tiền | App chỉ tạo nội dung chuyển khoản, không có webhook đối soát ngân hàng; kiểm tra giao dịch thực rồi mới ghi nhận |
| AI thiếu lịch sử/điểm chưa cập nhật | Đủ ba đơn tất toán với ngày thu hợp lệ chưa? Xem dataRevision, intelligenceReady, phiên và aiAllCustomers |
| Sổ hỏng sau mở app | Không xóa tệp/khởi tạo demo đè; dùng Admin và luồng backup/phục hồi có xem trước, giữ nguồn lỗi |
| Thiết bị gửi rồi vẫn lỗi | Kiểm tra quyền Admin/LAN, host/cổng/khóa, requestId/LED/còi trong ACK; mô phỏng Wi-Fi không phải kết nối LAN thật |
| Đã sửa UI mà không thấy thay đổi | Có đang sửa theme template thay vì DesignSystem hoặc mở APK/source cũ không? Kiểm tra versionName và module/build đang cài |

## 8. Cách trình bày source khi học/bảo vệ

Có thể trình bày theo một giao dịch xuyên suốt: đăng nhập → phạm vi khách → chọn/chụp hóa đơn → sửa OCR → xác nhận hồ sơ → bản nháp → xác nhận lưu → thu tiền → báo cáo/QR/AI thay đổi. Với mỗi bước, mở đúng file trong bản đồ và chỉ ra đầu vào, kiểm tra, đầu ra và nơi ghi dữ liệu.

Phân biệt rõ: Compose là UI; ViewModel điều phối và kiểm tra; repository lưu JSON; logistic là AI tín nhiệm demo; PP-OCR/VietOCR là model pretrained; trợ lý hàng/nhắc nợ/ưu tiên có nhiều quy tắc cục bộ. Không mô tả mọi hàm có chữ AI là LLM, không lấy số đo mock/ảnh dựng làm độ chính xác trên mọi khách hàng/hóa đơn.
