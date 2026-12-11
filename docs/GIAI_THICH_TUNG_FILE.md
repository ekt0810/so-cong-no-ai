# Bản đồ từng file nguồn 7.4

Đã đối chiếu **129 file mã** được Git theo dõi: Kotlin/Kotlin Gradle, Python và C++. Mỗi file có mục dưới đây; resource, assets, wrapper và cấu hình khác được giải thích ở cuối. File sinh trong `build/`, cache `.gradle/`, `.artifacts/` và trọng số nhị phân không phải mã cần đọc từng dòng.

[Quay về giải thích kiến trúc và nghiệp vụ](GIAI_THICH_CODE.md) · [Học, sửa, chạy source](HUONG_DAN_HOC_SOURCE.md)

<a id="android"></a>
## Android — giao diện và điều phối

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [AccessPolicy.kt](../app/src/main/java/com/example/doan24_thu7/AccessPolicy.kt) | `canOpen` chặn nhóm màn riêng của Admin; `label` đổi enum vai trò thành chữ hiển thị. Đây là kiểm tra mở màn, các hàm ghi vẫn phải tự kiểm tra quyền. |
| [AiReminderScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiReminderScreen.kt) | Ba phần nhắc nợ, OCR và cài đặt: chọn/chụp ảnh, rà soát trường/dòng, xử lý dòng chưa tách, ghép khách, soạn/chia sẻ tin và cấu hình ngân hàng/cloud. `OcrLinesDialog` gom dòng chưa rõ; `OcrCustomerDialog` tìm/chọn hồ sơ; công ty/MST/email được gập. Các launcher/hộp xác nhận gắn với phiên hiện tại. |
| [AiScoringScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiScoringScreen.kt) | Chọn khách và hiện điểm, mức rủi ro, bằng chứng và hạn mức đề xuất. Admin phải xác nhận áp dụng; màn hình không tự duyệt nợ. |
| [AiTodayScreen.kt](../app/src/main/java/com/example/doan24_thu7/AiTodayScreen.kt) | `AiSummaryCard` đưa vào trợ lý; danh sách việc có lý do, mức ưu tiên và dấu đã xem. Report/readiness được đọc cùng composition để danh sách không đổi số phần tử trong lúc đo layout. |
| [AnalyticsPanels.kt](../app/src/main/java/com/example/doan24_thu7/AnalyticsPanels.kt) | Tổng hợp hoạt động, tuổi nợ, dòng tiền, khoảng ngày nhanh và `TableExportButtons`. Callback xuất dùng đích Android cùng kiểm tra phiên; CSV/PDF gọi exporter, không viết lại phép tính nghiệp vụ ở nút bấm. |
| [AuditScreen.kt](../app/src/main/java/com/example/doan24_thu7/AuditScreen.kt) | Tìm/xem nhật ký theo actor/hành động; `actionLabel` đổi mã thành nhãn. `DeleteConfirmation` giữ bước xác nhận xóa khách/đơn riêng với thao tác điều hướng. |
| [BackupPanel.kt](../app/src/main/java/com/example/doan24_thu7/BackupPanel.kt) | Xuất JSON, chọn tệp nhập hoặc bản lưu trước, phân tích xem trước rồi xác nhận khôi phục. Dùng giới hạn kích thước/phiên/revision; lỗi sổ không được lặng lẽ thay bằng bản rỗng. |
| [CatalogScreen.kt](../app/src/main/java/com/example/doan24_thu7/CatalogScreen.kt) | Xem/tìm mặt hàng; Admin mở `ProductEditor`, màn đơn dùng `CatalogPickerPanel`. Chỉ mặt hàng còn hoạt động được dùng để thêm mới. |
| [CatalogTransferPanel.kt](../app/src/main/java/com/example/doan24_thu7/CatalogTransferPanel.kt) | Đọc CSV từ picker, phân tích ngoài UI thread, xem trước xung đột và xác nhận nhập; xuất danh mục qua đích tệp Android. `analyze` chưa ghi thay đổi vào sổ. |
| [CustomerBusinessFields.kt](../app/src/main/java/com/example/doan24_thu7/CustomerBusinessFields.kt) | Các ô công ty, MST, email, địa chỉ, ghi chú và radio chọn `assignedTo`. `CustomerBusinessDetails` đọc lại thông tin phụ trách tại hồ sơ khách. |
| [CustomerPicker.kt](../app/src/main/java/com/example/doan24_thu7/CustomerPicker.kt) | Bộ chọn khách dùng lại giữa các màn; nhận danh sách trong phạm vi và callback chọn ID. Không tự tạo hay đổi chủ của đơn đã lưu. |
| [CustomerQrScreen.kt](../app/src/main/java/com/example/doan24_thu7/CustomerQrScreen.kt) | Hiển thị VietQR của khách theo dư nợ/số tiền tự nhập, lưu PNG và chia sẻ. Tạo ảnh không ghi nhận một khoản thu. |
| [CustomerStatementPanel.kt](../app/src/main/java/com/example/doan24_thu7/CustomerStatementPanel.kt) | Điểm vào xuất bảng đối chiếu theo khách. Gọi bộ dựng báo cáo và bộ nút xuất chung, tránh tính sổ riêng ở giao diện. |
| [DebtReportPanel.kt](../app/src/main/java/com/example/doan24_thu7/DebtReportPanel.kt) | Chọn ngày bắt đầu/kết thúc, loại ngày, khách và đơn tất toán; xem báo cáo trước khi xuất PDF/CSV. `remember` có revision/tài khoản để tránh kết quả của phiên cũ. |
| [DebtViewModel.kt](../app/src/main/java/com/example/doan24_thu7/DebtViewModel.kt) | Điều phối phiên, phạm vi khách, bản nháp, OCR, thanh toán, danh mục, AI và ghi sổ. `commit`/`snapshot`/`install` là đường ghi tập trung; xem bảng nhóm hàm và phân tích concurrency trong tài liệu chính. |
| [DesignSystem.kt](../app/src/main/java/com/example/doan24_thu7/DesignSystem.kt) | `LedgerTheme`, màu, typography, khung `Page`, `AppCard`, trường nhập, KPI, thẻ đơn và khối gập. Thay thành phần dùng chung ở đây để giao diện nhất quán, tránh sửa từng màn. |
| [DeviceDisplayPanel.kt](../app/src/main/java/com/example/doan24_thu7/DeviceDisplayPanel.kt) | Vẽ OLED giả lập từ `DeviceOutput` và các tác vụ AI, cho xem trang hiển thị. Chỉ là mô phỏng trên điện thoại, không phải bằng chứng thiết bị LAN đã nhận. |
| [DeviceEngine.kt](../app/src/main/java/com/example/doan24_thu7/DeviceEngine.kt) | `DeviceConfig` kiểm tra SSID/IP/giờ yên lặng. `DeviceEngine.project` gom nợ theo khách, sinh `DeviceOutput`, LED/còi và danh sách việc; `isQuiet` xử lý cả khoảng giờ qua nửa đêm. |
| [ItemAssistantPanel.kt](../app/src/main/java/com/example/doan24_thu7/ItemAssistantPanel.kt) | Nhận mô tả hàng, hiển thị dòng trích xuất/nguồn giá/cảnh báo; người dùng sửa và xác nhận mới thêm vào bản nháp. Theo dõi dữ liệu đổi để không dùng gợi ý giá cũ. |
| [LanDevicePanel.kt](../app/src/main/java/com/example/doan24_thu7/LanDevicePanel.kt) | `LanSyncEffect` đồng bộ khi điều kiện phiên/vòng đời/cấu hình cho phép, chỉ dành cho Admin. `LanDevicePanel` nhập host/cổng/khóa, xin quyền LAN và hiển thị trạng thái ACK thật. |
| [LedgerListScreens.kt](../app/src/main/java/com/example/doan24_thu7/LedgerListScreens.kt) | `CustomersScreen`, `OrdersScreen`, `AlertsScreen` lọc/tìm và dựng danh sách theo vùng hiển thị. Dữ liệu vào đã được ViewModel giới hạn; `dataRevision` làm mới kết quả khi sổ/phiên đổi. |
| [MainActivity.kt](../app/src/main/java/com/example/doan24_thu7/MainActivity.kt) | Điểm vào Android, tạo ViewModel/repository trong `DebtApp`, đăng ký hiệu ứng và chọn màn bằng `Screen`. Còn chứa form khách, chi tiết khách, thanh toán, cảnh báo, thiết bị và thống kê; `vnd`/`dueText`/`titleOf` phục vụ hiển thị. |
| [Models.kt](../app/src/main/java/com/example/doan24_thu7/Models.kt) | Định nghĩa `Role`, `Screen`, `Account`, `Customer`, `OrderItem`, `Order`, `DeviceState`. Đây là hợp đồng dữ liệu nền mà màn hình và nghiệp vụ dùng chung. |
| [NotificationSettingsPanel.kt](../app/src/main/java/com/example/doan24_thu7/NotificationSettingsPanel.kt) | Xin quyền thông báo, bật/tắt lịch và thử thông báo. `NotificationSessionEffect` gắn actor/quyền Admin khi phiên đổi, không tạo cơ chế xác thực thứ hai. |
| [OrderFormScreen.kt](../app/src/main/java/com/example/doan24_thu7/OrderFormScreen.kt) | Sửa khách của bản nháp mới, từng dòng hàng, trả trước và hạn trả; tích xác nhận rồi gọi `saveOrder`. Tích hợp chọn hàng từ danh mục và trợ lý mặt hàng. |
| [OverviewScreens.kt](../app/src/main/java/com/example/doan24_thu7/OverviewScreens.kt) | `LoginScreen` nhận tên ngắn hoặc email; `TopBar` có tài khoản/quyền, `BottomBar` đổi tab; `HomeScreen` tổng hợp số dư và lối vào chức năng. Quyền tác động cả nhãn vai trò và thẻ quản trị. |
| [PaymentConfirmation.kt](../app/src/main/java/com/example/doan24_thu7/PaymentConfirmation.kt) | `PaymentRequest` chụp ID đơn, tiền và revision; `prepare` từ chối dữ liệu không hợp lệ trước hộp xác nhận. Đổi số trên form sau đó không được âm thầm đổi yêu cầu đã kiểm tra. |
| [PaymentHistoryPanel.kt](../app/src/main/java/com/example/doan24_thu7/PaymentHistoryPanel.kt) | Hiện khoản thu còn hiệu lực/đã hủy, xuất phiếu và yêu cầu Admin nhập lý do hủy. `VoidRequest` giữ yêu cầu cần xác nhận, không xóa lịch sử. |
| [PermissionsScreen.kt](../app/src/main/java/com/example/doan24_thu7/PermissionsScreen.kt) | Hiện tên tài khoản, vai trò, phạm vi và giải thích quyền. Chỉ Admin thấy danh sách tài khoản demo; không có nút tự đổi vai trò. |

<a id="android-domain"></a>
## Android — xử lý AI, dữ liệu và tích hợp

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [ai/AiModels.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiModels.kt) | Tiện ích chuẩn hóa tên/SĐT, tiền/ngày; model thu tiền, audit, OCR, tín nhiệm và ngân hàng. `OcrDraft` tách dữ liệu đã đọc, bằng chứng từng hàng, dòng chưa xử lý và `comparisonText` để giữ bản OCR thứ hai riêng với dữ liệu hàng. |
| [ai/AiWorkGate.kt](../app/src/main/java/com/example/doan24_thu7/ai/AiWorkGate.kt) | Cổng hữu hạn cho native OCR, có trạng thái đang chạy/chờ/hoàn tất/lỗi/hủy và từ chối khi bận. `OcrWork` chia sẻ cùng cổng giữa các bộ OCR để tránh chạy nặng đồng thời không kiểm soát. |
| [ai/AndroidAiServices.kt](../app/src/main/java/com/example/doan24_thu7/ai/AndroidAiServices.kt) | Tạo URI camera, giải mã ảnh/EXIF, gọi ML Kit, gọi gateway cloud, vẽ QR và chia sẻ qua Android. Cloud kiểm tra HTTPS/token, giới hạn dữ liệu và không tự chuyển hướng kèm thông tin nhạy cảm. |
| [ai/CreditEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditEngine.kt) | Từ lịch sử đơn/thu hợp lệ trích năm đặc trưng rồi suy luận logistic. Trả điểm/lý do và chính sách hạn mức; loại phiếu hủy/ngày tương lai, đánh dấu thiếu bằng chứng. |
| [ai/CreditModel.kt](../app/src/main/java/com/example/doan24_thu7/ai/CreditModel.kt) | Các hằng số intercept và weights do script huấn luyện xuất. Đây là trọng số tín nhiệm demo thực sự được Kotlin dùng, không phải mạng OCR và không tự huấn luyện trên điện thoại. |
| [ai/DemoDocuments.kt](../app/src/main/java/com/example/doan24_thu7/ai/DemoDocuments.kt) | Dựng ảnh hóa đơn/viết tay biết trước để kiểm thử OCR. Không còn là nút OCR mẫu trên giao diện chính và không dùng kết quả giả thay ảnh người dùng. |
| [ai/IntelligenceEngine.kt](../app/src/main/java/com/example/doan24_thu7/ai/IntelligenceEngine.kt) | `LedgerIndex` chỉ mục đơn/thu theo khách; `IntelligenceEngine` tạo báo cáo và việc ưu tiên theo hạn/rủi ro/hạn mức. `tone` chọn giọng nhắc, không tự gửi tin hoặc phê duyệt thay người dùng. |
| [ai/InvoiceParser.kt](../app/src/main/java/com/example/doan24_thu7/ai/InvoiceParser.kt) | Phân tích nhãn người mua, SĐT, hạn trả, tổng/đã trả và cột hàng. Giữ dòng chưa hiểu/bằng chứng, `isDocumentLine` phân biệt nhãn cửa hàng/tiêu đề cột, phát hiện lệch thành tiền, không tự tạo hàng từ tổng hoặc đoán ô trống. |
| [ai/ItemAssistant.kt](../app/src/main/java/com/example/doan24_thu7/ai/ItemAssistant.kt) | `extract` phân tích mô tả hàng, giải SKU/alias và giá theo quy tắc; `suggest` đề xuất từ dữ liệu cho phép. `ItemExtraction` giữ cảnh báo/nguồn để người dùng kiểm tra trước khi thêm. |
| [ai/OcrLayout.kt](../app/src/main/java/com/example/doan24_thu7/ai/OcrLayout.kt) | `OcrCell` giữ vị trí và chữ; `text` nhóm các ô gần cùng hàng rồi nối theo trục ngang. Đây là bước bảo toàn bố cục trước parser, không hiểu nghiệp vụ hóa đơn. |
| [ai/OfflineDocumentOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/OfflineDocumentOcr.kt) | Bọc PP-OCRv6 dưới cổng OCR, khởi tạo OpenCV/model, nhóm vùng theo hàng và trả chữ cùng thống kê độ tin cậy/thời gian. Luôn giải phóng model/bitmap theo nhánh hoàn tất/hủy/lỗi. |
| [ai/ReminderComposer.kt](../app/src/main/java/com/example/doan24_thu7/ai/ReminderComposer.kt) | Soạn tin nhắc theo số còn nợ/hạn trả/giọng văn; `reference` tạo nội dung chuyển khoản, `quickLink` mã hóa URL ảnh. Khách hết nợ không được nhắc như còn phải thanh toán. |
| [ai/ShopPaymentDefaults.kt](../app/src/main/java/com/example/doan24_thu7/ai/ShopPaymentDefaults.kt) | Chứa cấu hình nhận tiền mặc định được chủ cửa hàng cung cấp; `configureIfEmpty` chỉ điền khi chưa có ngân hàng. Không thay cấu hình đã lưu của người dùng. |
| [ai/SmartOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/SmartOcr.kt) | Chọn AUTO/FAST/DOCUMENT/HANDWRITING/CLOUD; băm ảnh để cache phiên, kiểm tra bộ nhớ và đối chiếu kết quả. Trả `SmartOcrResult` gồm chữ, nguồn, cảnh báo và văn bản đối chiếu thay vì chỉ một chuỗi chắc chắn. |
| [ai/VietQr.kt](../app/src/main/java/com/example/doan24_thu7/ai/VietQr.kt) | `tlv` ghép tag–length–value, `payload` tạo nội dung chuyển khoản VietQR và `crc16` kiểm tra dữ liệu. Trả payload để ZXing vẽ, không gửi lệnh chuyển tiền tới ngân hàng. |
| [ai/VietnameseHandwritingOcr.kt](../app/src/main/java/com/example/doan24_thu7/ai/VietnameseHandwritingOcr.kt) | Phát hiện/ghép vùng thành dòng, cắt lề trắng, chạy encoder/decoder VietOCR và vocabulary. Nhận diện từng dòng có giới hạn và kiểm tra hủy; giải phóng ONNX session/tensor/bitmap. |
| [catalog/CatalogCsv.kt](../app/src/main/java/com/example/doan24_thu7/catalog/CatalogCsv.kt) | Parser CSV hỗ trợ BOM, dấu phân cách, quote, dấu phân cách/xuống dòng trong ô; `merge` xử lý SKU trùng và lựa chọn ghi đè. Kiểm tra cả tệp trước khi thay danh mục. |
| [catalog/Product.kt](../app/src/main/java/com/example/doan24_thu7/catalog/Product.kt) | `Product` kiểm tra dữ liệu SKU/tên/đơn vị/giá; `ProductCatalog.match/search` tìm SKU, tên và alias. Tách danh mục hiện tại khỏi giá đã chốt trong đơn. |
| [data/DebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/DebtRepository.kt) | `DebtSnapshot`, interface `DebtRepository` và `SnapshotCodec` schema 4. Mã hóa/đọc JSON có kiểm tra số nguyên và trường dữ liệu; cung cấp hợp đồng load/save/previous/recover cho thật và mock. |
| [data/DemoData.kt](../app/src/main/java/com/example/doan24_thu7/data/DemoData.kt) | Sinh bộ khách/đơn/thu giả định theo ngày hiện tại, có phân công mẫu cho tài khoản cũ. Không sinh thêm dữ liệu thật hoặc tự phân công cho user1/user2/user3. |
| [data/LedgerValidator.kt](../app/src/main/java/com/example/doan24_thu7/data/LedgerValidator.kt) | Kiểm tra ID, liên kết khách/đơn/thu, tổng tiền, số đã trả và metadata hủy, danh mục/SKU. Là hàng rào cuối trước ghi hoặc nhận snapshot, không chỉ kiểm tra các ô UI. |
| [data/LocalDebtRepository.kt](../app/src/main/java/com/example/doan24_thu7/data/LocalDebtRepository.kt) | Lưu tệp riêng qua `AtomicFile` và khóa dùng chung; giữ checkpoint, từ chối tự khởi tạo khi sổ mất/hỏng nhưng còn dấu vết. Nhánh phục hồi có giữ lại nguồn hỏng để đối chiếu. |
| [iot/Esp32Bridge.kt](../app/src/main/java/com/example/doan24_thu7/iot/Esp32Bridge.kt) | Lưu cấu hình LAN ở preferences, mã hóa khóa qua Android Keystore; tuần tự hóa gửi và cập nhật trạng thái theo phiên. `resetSession` ngăn phản hồi phiên cũ tái xuất hiện. |
| [iot/Esp32Protocol.kt](../app/src/main/java/com/example/doan24_thu7/iot/Esp32Protocol.kt) | `LanConfig`/`DeviceAck`; kiểm tra host private/cổng, giới hạn snapshot, gửi PUT và giới hạn phản hồi. Xác nhận schema/requestId/đầu ra để ACK sai không bị tính thành đồng bộ thành công. |
| [notifications/DebtReminders.kt](../app/src/main/java/com/example/doan24_thu7/notifications/DebtReminders.kt) | AlarmManager, NotificationChannel và receiver; tính digest theo actor/phạm vi, bỏ đơn đã hết nợ. Đăng xuất/tắt nhắc hủy notification; đọc sổ đã lưu để nhắc khi Activity không mở. |
| [reports/CustomerLedgerReports.kt](../app/src/main/java/com/example/doan24_thu7/reports/CustomerLedgerReports.kt) | Dựng bảng phiếu thu, đối chiếu và lịch sử khách; phân biệt khoản thu đã hủy. Tạo `ExportTable` để cùng dữ liệu xuất được PDF/CSV. |
| [reports/DebtPdfWriter.kt](../app/src/main/java/com/example/doan24_thu7/reports/DebtPdfWriter.kt) | Ghi PDF công nợ bằng Android PdfDocument: cột, chữ/số tiền, chia trang và xử lý trường dài. Nhận report đã dựng, không tự thay dữ liệu nợ. |
| [reports/DebtReport.kt](../app/src/main/java/com/example/doan24_thu7/reports/DebtReport.kt) | Các kiểu truy vấn/dòng báo cáo và `DebtReports.build`. Lọc theo khoảng ngày/cơ sở ngày, người được phép xem và lựa chọn gồm đơn tất toán. |
| [reports/LedgerAnalytics.kt](../app/src/main/java/com/example/doan24_thu7/reports/LedgerAnalytics.kt) | Gom dư nợ vào các nhóm tuổi nợ và dựng báo cáo thu theo ngày thanh toán, loại phiếu hủy. Các nhóm tuổi nợ phải phân hoạch số còn nợ không trùng/thiếu. |
| [reports/TableExporter.kt](../app/src/main/java/com/example/doan24_thu7/reports/TableExporter.kt) | `ExportTable` là bảng chung; `csv` xử lý quote và bảo vệ ô giống công thức, `pdf` quấn dòng/chia trang. Giữ tách định dạng đầu ra khỏi logic lọc phạm vi. |
| [ui/theme/Color.kt](../app/src/main/java/com/example/doan24_thu7/ui/theme/Color.kt) | Bảng màu của template Android Studio cũ. `MainActivity` hiện dùng bảng màu trong DesignSystem; sửa file này không tự đổi giao diện LedgerTheme. |
| [ui/theme/Theme.kt](../app/src/main/java/com/example/doan24_thu7/ui/theme/Theme.kt) | Composable `DoAn24Thu7Theme` của template, có nhánh theme hệ thống. Hiện không phải theme Compose được MainActivity gọi; không nhầm với style XML của Activity. |
| [ui/theme/Type.kt](../app/src/main/java/com/example/doan24_thu7/ui/theme/Type.kt) | Typography template, được theme template dùng. Typography giao diện hiện tại được thiết lập trong `DesignSystem.kt`. |

<a id="thu-vien-ocr"></a>
## Thư viện OCR

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [EngineConfig.kt](../ocr-engine/src/main/java/com/paddle/ocr/EngineConfig.kt) | Cấu hình tài nguyên engine, như số thread ONNX. Tách tài nguyên suy luận khỏi ngưỡng xử lý ảnh. |
| [PaddleOCR.kt](../ocr-engine/src/main/java/com/paddle/ocr/PaddleOCR.kt) | Facade: tạo engine, gọi recognize/recognizeResult qua các đầu vào hỗ trợ và release. App dùng API này thay vì tự ráp toàn bộ detection/recognition. |
| [PaddleOCRConfig.kt](../ocr-engine/src/main/java/com/paddle/ocr/PaddleOCRConfig.kt) | Các ngưỡng/giới hạn detection, unclip, loại box, batch và ngưỡng recognition. Thay ngưỡng có thể đổi số vùng bị thiếu/thừa; không bảo đảm chính xác chỉ vì tăng ngưỡng. |
| [engine/DetectionEngine.kt](../ocr-engine/src/main/java/com/paddle/ocr/engine/DetectionEngine.kt) | Tiền xử lý ảnh, chạy model detection, hậu xử lý bản đồ điểm thành box và thống kê các giai đoạn. Không đọc ký tự trong vùng box. |
| [engine/OCREngine.kt](../ocr-engine/src/main/java/com/paddle/ocr/engine/OCREngine.kt) | Điều phối detection → sắp box → cắt vùng → recognition, gom thời gian và kết quả. Các đầu vào Mat do engine sở hữu được release ngay cả khi lỗi. |
| [engine/OCREngineResult.kt](../ocr-engine/src/main/java/com/paddle/ocr/engine/OCREngineResult.kt) | Kết quả engine cùng thời gian detection/recognition/tổng, số dòng, shape và các số đo chi tiết. Dùng cho chẩn đoán hiệu năng, không phải đơn hàng. |
| [engine/ORTSessionManager.kt](../ocr-engine/src/main/java/com/paddle/ocr/engine/ORTSessionManager.kt) | Nạp hai ONNX model từ assets, cấu hình session và chạy tensor detection/recognition. Quản lý buffer/output/đóng session; trả số liệu thời gian nạp lạnh. |
| [engine/RecognitionEngine.kt](../ocr-engine/src/main/java/com/paddle/ocr/engine/RecognitionEngine.kt) | Tiền xử lý các ảnh dòng, chạy model recognition rồi giải mã ký tự bằng CTC. Trả văn bản/độ tin cậy theo dòng. |
| [model/ModelConfig.kt](../ocr-engine/src/main/java/com/paddle/ocr/model/ModelConfig.kt) | Đọc config YAML và trích danh sách ký tự, gồm scalar/quote cần thiết cho vocabulary. Nếu thứ tự ký tự sai thì chỉ số đầu ra ONNX sẽ biến thành chữ sai. |
| [model/OCRBox.kt](../ocr-engine/src/main/java/com/paddle/ocr/model/OCRBox.kt) | Kiểu vùng tứ giác của chữ; tọa độ dùng để crop, sắp thứ tự và ghép hàng. Không chứa ngữ nghĩa số lượng/giá. |
| [model/OCRError.kt](../ocr-engine/src/main/java/com/paddle/ocr/model/OCRError.kt) | Phân loại lỗi model không có/nạp lỗi, config, ảnh, suy luận và giải mã. Caller có thể hiển thị hoặc bọc lỗi theo loại thay vì thông báo thành công giả. |
| [model/OCRResult.kt](../ocr-engine/src/main/java/com/paddle/ocr/model/OCRResult.kt) | Một kết quả vùng: box, chữ và độ tin cậy. Lớp app quyết định nhóm vùng và đưa vào parser. |
| [model/OCRRunResult.kt](../ocr-engine/src/main/java/com/paddle/ocr/model/OCRRunResult.kt) | Kiểu kết quả bao thành công/thất bại của facade để caller xử lý rõ. Không biến lỗi tải model thành kết quả OCR hợp lệ rỗng. |
| [postprocess/BoxSorter.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/BoxSorter.kt) | Sắp box theo thứ tự đọc từ trên xuống, trái sang phải với xử lý gần cùng hàng. Là bước trước khi nối chữ thành chứng từ. |
| [postprocess/CTCDecoder.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/CTCDecoder.kt) | Chọn chỉ số ký tự từ đầu ra recognition, bỏ blank/lặp theo CTC và tính score. Phụ thuộc đúng vocabulary trong config model. |
| [postprocess/DBPostProcessor.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/DBPostProcessor.kt) | Threshold bản đồ điểm detection, tìm contour, tính score, lọc và chuyển tọa độ về ảnh gốc. Gọi unclip/hình học để ra vùng tứ giác có thể cắt. |
| [postprocess/PolygonUnclip.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/PolygonUnclip.kt) | Nới biên polygon theo tỷ lệ và hình học đường viền. Giúp crop không cắt sát nét chữ; xử lý các đoạn/góc nối của polygon. |
| [postprocess/QuadGeometry.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/QuadGeometry.kt) | Chuẩn hóa thứ tự bốn góc từ hình chữ nhật xoay. Thứ tự góc đúng là điều kiện để crop phối cảnh không bị lật/chéo. |
| [postprocess/QuadTextCrop.kt](../ocr-engine/src/main/java/com/paddle/ocr/postprocess/QuadTextCrop.kt) | Cắt ảnh tứ giác bằng biến đổi phối cảnh, xử lý hướng vùng dài và trả ảnh dòng. Tách vùng chữ khỏi nền trước recognition. |
| [preprocess/DetPreprocessor.kt](../ocr-engine/src/main/java/com/paddle/ocr/preprocess/DetPreprocessor.kt) | Resize theo giới hạn, chuẩn hóa pixel và bố trí tensor cho detection; giữ tỷ lệ để hậu xử lý đưa box về ảnh gốc. |
| [preprocess/RecPreprocessor.kt](../ocr-engine/src/main/java/com/paddle/ocr/preprocess/RecPreprocessor.kt) | Resize/pad các ảnh chữ thành batch tensor theo shape recognition, chuẩn hóa và giữ thông tin kích thước. Không phân tích mặt hàng ở bước này. |
| [util/BitmapUtils.kt](../ocr-engine/src/main/java/com/paddle/ocr/util/BitmapUtils.kt) | Chuyển bytes/Bitmap/Mat giữa BGR và RGB theo đầu vào model. Quản lý kênh màu/kiểu ảnh để inference nhận đúng dữ liệu. |
| [util/ImageUtils.kt](../ocr-engine/src/main/java/com/paddle/ocr/util/ImageUtils.kt) | Tiện ích kích thước ảnh, gồm resize theo bội số 32 phù hợp detection. Đây là ràng buộc tensor, không phải chỉnh số trên hóa đơn. |
| [util/MathUtils.kt](../ocr-engine/src/main/java/com/paddle/ocr/util/MathUtils.kt) | Quy tắc làm tròn dùng chung, gồm `roundHalfToEven`. Giữ cách tính kích thước nhất quán với pipeline model. |
| [util/OpenCVUtils.kt](../ocr-engine/src/main/java/com/paddle/ocr/util/OpenCVUtils.kt) | Khởi tạo thư viện OpenCV native trước xử lý Mat/contour. Không khởi tạo được thì pipeline phải dừng/báo lỗi. |
| [util/YamlUtils.kt](../ocr-engine/src/main/java/com/paddle/ocr/util/YamlUtils.kt) | Tiện ích đếm khoảng trắng đầu dòng cho đọc cấu hình YAML. Chỉ phục vụ config model, không dùng để đọc hóa đơn. |

<a id="kiem-thu"></a>
## Kiểm thử Android và JVM

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [app/src/androidTest/java/com/example/doan24_thu7/AiDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/AiDeviceTest.kt) | Gọi ML Kit trên ảnh pixel, giải mã QR bằng reader khác và kiểm tra repository thật đọc lại lịch sử thanh toán. |
| [app/src/androidTest/java/com/example/doan24_thu7/AiUiTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/AiUiTest.kt) | Kiểm tra các màn tín nhiệm/nhắc nợ/OCR, quyền xác nhận, ảnh preview/gallery và model viết tay. Có chụp hình giao diện làm bằng chứng. |
| [app/src/androidTest/java/com/example/doan24_thu7/AutomaticAiDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/AutomaticAiDeviceTest.kt) | Việc AI tự cập nhật, cache cùng ảnh, hủy OCR khi logout và lưu chậm không chặn UI/bấm trùng. Phát hiện lỗi native/vòng đời mà unit test thuần không thấy. |
| [app/src/androidTest/java/com/example/doan24_thu7/ComprehensiveDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/ComprehensiveDeviceTest.kt) | UI danh mục/trợ lý/thu/audit, ghi CSV/PDF thật, thông báo, socket ACK và khóa LAN mã hóa. Nhóm LAN dùng mock `tools/mock_esp32.py`. |
| [app/src/androidTest/java/com/example/doan24_thu7/CrossFeatureDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/CrossFeatureDeviceTest.kt) | Bản nháp không đổi khách khi đi qua cài đặt, QR/tin đổi khi thu, OCR đang chờ, restore hủy kết quả cũ và UI staff không lộ thao tác quản trị. |
| [app/src/androidTest/java/com/example/doan24_thu7/DesignLayoutTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/DesignLayoutTest.kt) | Màn hẹp với cỡ chữ lớn vẫn tới được hành động chính; thẻ thiết bị không xuất hiện cho Người dùng. Kiểm tra khả năng dùng layout, không đánh giá ảnh OCR. |
| [app/src/androidTest/java/com/example/doan24_thu7/DesignNavigationTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/DesignNavigationTest.kt) | Vào Activity thật, đi qua các tab/AI/OCR/cài đặt/báo cáo/thiết bị và menu/back/logout. Các ô đăng nhập đã đổi nhãn theo bản 7.3.1. |
| [app/src/androidTest/java/com/example/doan24_thu7/ExampleInstrumentedTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/ExampleInstrumentedTest.kt) | Xác nhận package/app context của template trên Android. Không coi là kiểm thử đầy đủ chức năng. |
| [app/src/androidTest/java/com/example/doan24_thu7/FinalizationDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/FinalizationDeviceTest.kt) | Picker CSV thật, xác nhận nhập/hủy phiếu, PDF phiếu thu, giữ checkpoint/nguồn hỏng và Admin phục hồi qua UI. |
| [app/src/androidTest/java/com/example/doan24_thu7/InvoiceImageTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/InvoiceImageTest.kt) | Dựng sáu ảnh hóa đơn có đáp án, gọi OCR thực rồi so hàng/tổng; ảnh mờ phải giữ dòng chưa chắc thay vì ép số sai thành dữ liệu hợp lệ. |
| [app/src/androidTest/java/com/example/doan24_thu7/InvoiceReviewUiTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/InvoiceReviewUiTest.kt) | Chuyển dòng chưa tách thành hàng, xác nhận gộp, sửa tên theo hồ sơ và bỏ thẻ dư khỏi màn chính; chỉ xác nhận màn đơn cuối mới tạo công nợ. |
| [app/src/androidTest/java/com/example/doan24_thu7/MainFlowTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/MainFlowTest.kt) | Đăng nhập Activity thật, vào AI, recreate Activity rồi tiếp tục màn hiện tại, đi qua OCR/cài ngân hàng. Chứng minh xoay màn không mất ViewModel trong luồng này. |
| [app/src/androidTest/java/com/example/doan24_thu7/OcrQrFlowTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/OcrQrFlowTest.kt) | Nâng sổ có dữ liệu cũ, camera thật/cancel, QR đọc được/lưu PNG, số tiền tùy chỉnh không ghi thu và thêm khách OCR rồi xác nhận đơn. |
| [app/src/androidTest/java/com/example/doan24_thu7/OfflineOcrTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/OfflineOcrTest.kt) | Đọc hóa đơn và ảnh chữ viết tay bằng model đóng gói, đo văn bản, nhiều dòng và ảnh trắng. Cần thiết bị/giả lập vì sử dụng bitmap/native models. |
| [app/src/androidTest/java/com/example/doan24_thu7/RolePermissionsUiTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/RolePermissionsUiTest.kt) | Đổi Admin sang staff làm biến mất khách ngoài phạm vi, trang quyền theo vai trò và nhập cả user1/user2/user3 mật khẩu 1 qua UI. |
| [app/src/androidTest/java/com/example/doan24_thu7/UpgradeDeviceTest.kt](../app/src/androidTest/java/com/example/doan24_thu7/UpgradeDeviceTest.kt) | Trợ lý mặt hàng có xác nhận, profile/assignment, đổi phạm vi/tài khoản, OLED và PDF nhiều trang/chọn đích tệp thật. |
| [app/src/test/java/com/example/doan24_thu7/AiDomainTest.kt](../app/src/test/java/com/example/doan24_thu7/AiDomainTest.kt) | Kiểm tra ngày/tiền chặt chẽ, parser, đặc trưng tín nhiệm, QR/CRC, nhắc nợ và round-trip snapshot. Bài tính toán thuần chạy JVM, không chứng minh OCR nhận đúng ảnh thật. |
| [app/src/test/java/com/example/doan24_thu7/AiWorkflowTest.kt](../app/src/test/java/com/example/doan24_thu7/AiWorkflowTest.kt) | Kiểm tra lưu thu tiền, vượt tiền/lỗi ổ đĩa, giới hạn quyền, hai bước OCR và chống đơn trùng. Dùng repository bộ nhớ để chứng minh khi nào sổ thực sự đổi. |
| [app/src/test/java/com/example/doan24_thu7/AutoIntelligenceTest.kt](../app/src/test/java/com/example/doan24_thu7/AutoIntelligenceTest.kt) | Kiểm tra việc AI, dấu đã xem/ngày đổi, chỉ mục tương đương, gate quá tải/hủy, quy mô 5.000 khách và ghi đồng thời không đè sổ. |
| [app/src/test/java/com/example/doan24_thu7/BackupTest.kt](../app/src/test/java/com/example/doan24_thu7/BackupTest.kt) | Kiểm tra phục hồi đúng số dư/lịch sử, từ chối backup lỗi, hạn chế quyền, đặt lại demo và nhãn tiếng Việt không dấu/NFD. |
| [app/src/test/java/com/example/doan24_thu7/ComprehensiveTest.kt](../app/src/test/java/com/example/doan24_thu7/ComprehensiveTest.kt) | Danh mục/alias/giá lịch sử, số JSON không hợp lệ, xác nhận thanh toán cũ, tuổi nợ/dòng tiền, CSV và ranh giới LAN/lịch nhắc. |
| [app/src/test/java/com/example/doan24_thu7/CrossFeatureTest.kt](../app/src/test/java/com/example/doan24_thu7/CrossFeatureTest.kt) | Kiểm tra chéo chọn khách–đơn–AI, đổi phiên/restore, nháp hết hiệu lực, retry lưu, luồng thu/tất toán và các thao tác Admin. Đây là nơi tìm lỗi giữa nhiều tính năng. |
| [app/src/test/java/com/example/doan24_thu7/ExampleUnitTest.kt](../app/src/test/java/com/example/doan24_thu7/ExampleUnitTest.kt) | Test template `2 + 2 == 4`. Giữ theo khung dự án; không phải kiểm chứng nghiệp vụ hoặc chất lượng AI. |
| [app/src/test/java/com/example/doan24_thu7/FinalizationTest.kt](../app/src/test/java/com/example/doan24_thu7/FinalizationTest.kt) | Hủy phiếu thu, lý do/revision/ghi lỗi, schema metadata hủy, đối chiếu/phạm vi, CSV phức tạp/xung đột và phục hồi sổ đang khóa do lỗi. |
| [app/src/test/java/com/example/doan24_thu7/InvoiceReviewTest.kt](../app/src/test/java/com/example/doan24_thu7/InvoiceReviewTest.kt) | Nhiều bố cục/cột/ô trống, tên xuống dòng, dòng lặp, người mua/người bán, thông tin khách và xác nhận tạo/ghép khách. Không cho tổng tiền sinh hàng giả. |
| [app/src/test/java/com/example/doan24_thu7/OcrVietQrTest.kt](../app/src/test/java/com/example/doan24_thu7/OcrVietQrTest.kt) | Kiểm tra điền cấu hình nhận tiền khi thiếu, giữ sổ/metadata cũ, tạo khách từ OCR và payload QR theo khách/số tiền. Không chuyển tiền ngân hàng. |
| [app/src/test/java/com/example/doan24_thu7/RolePermissionsTest.kt](../app/src/test/java/com/example/doan24_thu7/RolePermissionsTest.kt) | Phạm vi khách/đơn/thu, chặn ID ngoài quyền, giữ đầy đủ sổ khi staff ghi, xóa nháp khi đổi phiên, AI/chống OCR trùng nội bộ, ba tài khoản mới và phân công được lưu lại. |
| [app/src/test/java/com/example/doan24_thu7/UpgradeTest.kt](../app/src/test/java/com/example/doan24_thu7/UpgradeTest.kt) | Trợ lý mặt hàng, profile công ty/assignment, cá nhân hóa AI, màn hình thiết bị, báo cáo ngày và giới hạn nâng cấp dữ liệu từ các nền trước. |

<a id="python-firmware"></a>
## Python, firmware và công cụ

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [firmware/src/main.cpp](../firmware/src/main.cpp) | `setup` cấu hình Wi-Fi/HTTP/GPIO/OLED; `updateState` nhận snapshot đã kiểm tra, `sendAck` phản hồi requestId/đầu ra, `loop` luân phiên trang và tắt cảnh báo sau TTL. Không chạy AI trên ESP32. |
| [ml/test_history.py](../ml/test_history.py) | Kiểm tra không rò sự kiện tương lai/cùng ngày, ngày tất toán, nhãn trả một phần, ranh giới chia tập, AUC có đồng hạng và khả năng học đặc trưng. |
| [ml/train_history.py](../ml/train_history.py) | Đọc CSV ngày tháng, tạo đặc trưng chỉ từ quá khứ, chia thời gian có loại nhãn vượt ranh giới, fit/evaluate và xuất ứng viên vào `--output`. Không tự thay model Android. |
| [ml/train_model.py](../ml/train_model.py) | Sinh dữ liệu tổng hợp tái lập, học logistic, xuất model JSON/Kotlin và evaluation. Có ghi đè model demo trong app khi chạy; không phải script OCR. |
| [ocr-server/app.py](../ocr-server/app.py) | API FastAPI nhận JPEG/PNG, xác thực token, giới hạn upload/tần suất/deadline và gọi Google Vision qua thread. Trả chữ cần rà soát, không tạo đơn/khách. |
| [ocr-server/load_control.py](../ocr-server/load_control.py) | Admission hữu hạn, semaphore, counters và circuit breaker theo tiến trình. Chỗ chạy chỉ được trả khi provider thực sự kết thúc, kể cả HTTP đã timeout/hủy. |
| [ocr-server/test_app.py](../ocr-server/test_app.py) | Test quyền/token thiếu, MIME/ảnh/kích thước, response, redaction lỗi, tần suất và hợp đồng client Google/cleanup bằng mock. |
| [ocr-server/test_overload.py](../ocr-server/test_overload.py) | Test burst, timeout, client disconnect, queue deadline, circuit mở/hồi phục và giới hạn số thread provider. Không gọi Google hoặc phát sinh giao dịch thật. |
| [tools/mock_esp32.py](../tools/mock_esp32.py) | HTTP fixture loopback cổng 8766, trả ACK đúng/sai mã/sai LED/quá lớn theo khóa demo; ghi payload để kiểm tra. Không dùng như dịch vụ thiết bị sản xuất. |

<a id="gradle"></a>
## Cấu hình build bằng Kotlin

| File | Nhiệm vụ và chỗ cần hiểu |
|---|---|
| [app/build.gradle.kts](../app/build.gradle.kts) | Application ID, SDK/minSdk, versionCode/versionName, Java compatibility, splits ABI và dependency UI/OCR/test. Nơi đổi phiên bản APK; `implementation(project(":ocr-engine"))` nối thư viện local. |
| [build.gradle.kts](../build.gradle.kts) | Khai báo plugin gốc bằng version catalog, `apply false` để module tự áp dụng. Không chứa logic tính công nợ. |
| [ocr-engine/build.gradle.kts](../ocr-engine/build.gradle.kts) | Module Android library, namespace/minSdk và dependency ONNX Runtime, OpenCV, coroutine. Được gộp vào APK app, không cài như một app riêng. |
| [settings.gradle.kts](../settings.gradle.kts) | Khai báo repository Gradle, tên dự án, toolchain resolver và hai module `app`/`ocr-engine`. Module mới muốn tham gia build phải được khai báo ở đây. |

## Manifest, resource và tài nguyên mô hình

| File/nhóm | Giải thích |
|---|---|
| [AndroidManifest app](../app/src/main/AndroidManifest.xml) | Entry Activity, quyền Internet/LAN/thông báo/boot, receiver và FileProvider. `allowBackup=false`; cleartext hỗ trợ LAN, cloud vẫn bị kiểm tra HTTPS trong code. |
| [AndroidManifest thư viện](../ocr-engine/src/main/AndroidManifest.xml) | Manifest tối thiểu của Android library, được hợp nhất khi build app. |
| [file_paths.xml](../app/src/main/res/xml/file_paths.xml) | Chỉ chia sẻ các nhánh cache `camera/` và `shared/` qua URI FileProvider, không mở toàn bộ thư mục dữ liệu. |
| [backup_rules.xml](../app/src/main/res/xml/backup_rules.xml), [data_extraction_rules.xml](../app/src/main/res/xml/data_extraction_rules.xml) | Quy tắc backup/chuyển dữ liệu của Android; không thay thế JSON backup do Admin xuất rõ ràng. |
| [strings.xml](../app/src/main/res/values/strings.xml), [colors.xml](../app/src/main/res/values/colors.xml), [themes.xml](../app/src/main/res/values/themes.xml) | Tên app, màu/style phía Android XML. Phần lớn chữ hiện tại nằm trực tiếp trong Composable; style XML và LedgerTheme Compose là hai lớp khác nhau. |
| [drawable](../app/src/main/res/drawable/), [mipmap](../app/src/main/res/mipmap-anydpi-v26/) | Vector nền/biểu tượng và adaptive launcher icon; các thư mục mipmap theo mật độ chứa ảnh WebP cho thiết bị tương ứng. |
| [banks.json](../app/src/main/assets/banks.json) | Danh mục BIN/ngân hàng đóng gói cho ô chọn; không là kết nối kiểm tra chủ tài khoản hoặc đồng bộ số dư ngân hàng. |
| [credit_model.json](../app/src/main/assets/credit_model.json), [ml/evaluation.json](../ml/evaluation.json) | Thông tin model demo và đánh giá tổng hợp. Kotlin hiện dùng hằng số CreditModel.kt; không tự đọc JSON này để tự thay trọng số lúc mở app. |
| [VietOCR README](../app/src/main/assets/models/vietocr/README.md), [MODEL_MANIFEST.json](../app/src/main/assets/models/vietocr/MODEL_MANIFEST.json), [vocab.txt](../app/src/main/assets/models/vietocr/vocab.txt) | Nguồn/SHA256/điều kiện dùng model và thứ tự vocabulary. `encoder_fp16.onnx`/`decoder_fp16.onnx` là trọng số suy luận nhị phân, không phải source huấn luyện. |
| [Detection assets](../ocr-engine/src/main/assets/models/det/), [Recognition assets](../ocr-engine/src/main/assets/models/rec/) | Mỗi nhóm gồm inference.onnx và YAML cấu hình. YAML nhận diện chứa vocabulary/metadata; phải khớp model khi thay. |
| [Ảnh mẫu đóng gói](../app/src/main/assets/samples/), [samples](../samples/) | Ảnh/fixture có đáp án hoặc dùng đo OCR, không thay ảnh thật do người dùng chọn. Bộ sáu ảnh hóa đơn ở samples/ocr72 được tạo cho InvoiceImageTest. |
| [Keep rules app](../app/src/main/keepRules/rules.keep), [ProGuard OCR](../ocr-engine/proguard-rules.pro) | Nơi khai báo giữ lớp khi tối ưu/thu nhỏ. Các comment/template tại đây không tự chứng minh build release đã tối ưu hay đã kiểm tra đủ native. |

## Cấu hình, môi trường và tài liệu còn lại

| File/nhóm | Giải thích |
|---|---|
| [gradlew](../gradlew), [gradlew.bat](../gradlew.bat), [wrapper JAR](../gradle/wrapper/gradle-wrapper.jar) | Bootstrap Gradle trên Unix/Windows; JAR là chương trình wrapper, thường không sửa tay. Dùng wrapper để đúng phiên bản dự án. |
| [gradle-wrapper.properties](../gradle/wrapper/gradle-wrapper.properties) | URL Gradle 9.6.0, hash bản phân phối và cấu hình tải/cache. Hash giúp kiểm tra tệp tải về. |
| [libs.versions.toml](../gradle/libs.versions.toml) | Version catalog alias plugin/library: AGP 9.4.1, Compose BOM 2026.02.01 và các thư viện khai báo. Một số dependency có version trực tiếp trong build.gradle.kts. Đây là phiên bản khóa của source, không phải khuyến nghị phiên bản mới nhất. |
| [gradle.properties](../gradle.properties), [gradle-daemon-jvm.properties](../gradle/gradle-daemon-jvm.properties) | JVM memory/UTF-8, configuration cache và yêu cầu toolchain của Gradle daemon. `local.properties` là đường SDK riêng từng máy, không đưa lên Git. |
| [requirements ML](../ml/requirements.txt) | Dependency dùng để huấn luyện/kiểm thử Python tín nhiệm; không cài vào APK. |
| [requirements gateway](../ocr-server/requirements.txt), [requirements lock](../ocr-server/requirements-lock.txt) | Dependency FastAPI/Vision/Pillow/test; lock giúp tái lập môi trường gateway. Chạy bằng môi trường Python riêng để không lẫn dependency Android. |
| [platformio.ini](../firmware/platformio.ini), [secrets.h.example](../firmware/include/secrets.h.example) | Chọn bo/thư viện và mẫu thông tin Wi-Fi/khóa thiết bị. File secrets.h thật và .pio là riêng máy/bỏ qua Git. |
| [.gitignore](../.gitignore), [.gitattributes](../.gitattributes) | Bỏ cache/build/bí mật và quy định xử lý tệp/xuống dòng. Không nhầm artifact cục bộ bị bỏ qua với source đã push. |
| [THIRD_PARTY_NOTICES](../THIRD_PARTY_NOTICES.md), [OCR LICENSE](../ocr-engine/LICENSE), [VietOCR LICENSE](../app/src/main/assets/models/vietocr/LICENSE) | Nguồn và giấy phép phần tích hợp/model; giữ khi chia sẻ source, không nhận toàn bộ thư viện/model là tự viết. |
| [docs](README.md), [ml README](../ml/README.md), [gateway README](../ocr-server/README.md), [firmware README](../firmware/README.md) | Hướng dẫn từng phần; tài liệu v4/v5/v6/v7 và evidence là lịch sử bàn giao. Đọc bản giải thích 7.4 hiện tại trước để tránh áp dụng hành vi đã thay. |
| [docs/evidence](evidence/) | XML/log/chứng thư và một số ảnh bằng chứng. Đây là kết quả các lần chạy đã ghi nhận, không phải test tự chạy khi mở thư mục. |

## Tra cứu thay đổi nhanh

| Muốn sửa | Bắt đầu ở đâu và kiểm tra liên quan |
|---|---|
| Nhãn/màu/bố cục | Màn tương ứng + DesignSystem; kiểm tra cỡ chữ lớn và điều hướng |
| Tài khoản/quyền | DebtViewModel.accounts, AccessPolicy và các guard nghiệp vụ; RolePermissionsTest/UI |
| Mẫu hóa đơn mới | OcrLayout/OfflineDocumentOcr → InvoiceParser → màn rà soát; InvoiceReviewTest/InvoiceImageTest |
| Sổ/khách/đơn/thu | Models/AiModels → codec/validator → ViewModel → màn; cần test round-trip và bảo toàn lịch sử/phạm vi |
| Giá danh mục/CSV | Product/CatalogCsv/ItemAssistant và các panel; Comprehensive/Finalization tests |
| Model tín nhiệm | train_model hoặc train_history → CreditModel/CreditEngine; AiDomain/AutoIntelligence + Python tests |
| QR/nhắc nợ | VietQr, ReminderComposer, CustomerQrScreen; kiểm tra payload bằng reader độc lập |
| Báo cáo | reports/* và panel liên quan; so tổng, ngày, phạm vi, hủy thu và PDF nhiều trang |
| Thiết bị | DeviceEngine → Esp32Protocol/Bridge → firmware; mock trước, mạch thật là bước riêng |
