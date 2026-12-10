# Thiết kế và triển khai phần AI của Đồ án 24

## 1 Mục tiêu và phạm vi

Phần AI hỗ trợ người quản lý theo dõi khả năng trả chậm, tham khảo hạn mức cho nợ, chuẩn bị nhắc nợ và giảm nhập liệu từ chứng từ. Người dùng vẫn quyết định áp dụng hạn mức, gửi tin và xác nhận số tiền. Mã được tích hợp vào ứng dụng Kotlin Jetpack Compose có sẵn, giữ hai màn hình AI theo đặc tả trong DoAn24-V1.docx và kết nối đến màn đơn hàng, thanh toán, khách hàng.

Bản gốc hiển thị `aiScore` gán sẵn, VietQR là dòng chữ mô phỏng, nút OCR điền cứng khách KH-019 và 3.850.000 đồng. Bản này bỏ trường điểm tĩnh khỏi Customer, thay bằng suy luận từ lịch sử, tạo QR có thể giải mã, gọi OCR thật từ ảnh và kiểm tra trước khi ghi dữ liệu. Việc tạo cảnh báo ESP32 vẫn là mô phỏng được ghi rõ trên giao diện; JSON được cung cấp cho người làm IoT.

## 2 Kiến trúc

```mermaid
flowchart TD
    A[Khách hàng và đơn hàng] --> B[Lịch sử từng lần thu tiền]
    B --> C[Trích xuất đặc trưng]
    A --> C
    C --> D[Hồi quy logistic]
    D --> E[Điểm và giải thích rủi ro]
    B --> F[Chính sách gợi ý hạn mức]
    E --> F
    F --> G[Quản lý xem và xác nhận]
    A --> H[Soạn tin theo ngữ cảnh]
    H --> I[VietQR và bản nháp chia sẻ]
    J[Ảnh hoặc camera] --> K[PP-OCRv6 hoặc VietOCR hoặc ML Kit]
    K --> L[Phân tích văn bản OCR]
    L --> M[Đối chiếu ảnh và chọn khách]
    M --> N[Điền biểu mẫu đơn]
    N --> O[Người dùng kiểm tra và lưu]
    O --> A
```

`DebtViewModel` điều phối nghiệp vụ và phân quyền. `CreditEngine`, `InvoiceParser`, `ReminderComposer` và `VietQr` không phụ thuộc dịch vụ mạng. `AndroidAiServices` xử lý ảnh, ML Kit, chia sẻ ảnh QR và giao tiếp HTTPS với gateway chữ viết tay. `LocalDebtRepository` lưu một snapshot nguyên tử, chứa đồng thời số dư và ledger thanh toán.

## 3 Dữ liệu đầu vào

Customer có mã, tên, SĐT, địa chỉ, hạn mức đang áp dụng và quyền bật cảnh báo IoT. Order có mã khách, hạn thanh toán, danh sách hàng, tổng tiền và số đã thu. PaymentRecord có mã giao dịch, mã đơn, số tiền, ngày trả, ghi chú và người ghi nhận. AuditEntry lưu thời điểm UTC, người thực hiện, loại thao tác và nội dung. Hiển thị/ngày nghiệp vụ được tính theo múi giờ Việt Nam.

Không suy ra lịch sử thanh toán từ một biến `paid` tổng hợp. Một đơn đã trả hết chỉ được dùng đánh giá đúng/trễ hạn nếu tổng ledger bằng tổng đơn, tất cả ngày trả hợp lệ, không nằm trong tương lai và hạn thanh toán hợp lệ. Ngày trả có thể null khi nhập số dư cũ không biết ngày; đơn đó bị loại khỏi bằng chứng trả đúng hạn.

Thanh toán nhiều lần dùng ngày của **lần thanh toán cuối cùng** để xác định tất toán. Các lần trả trước vẫn được cộng khi tính tổng tiền thu trong 90 ngày. Đơn còn nợ không được coi là đã thanh toán trễ trong tập đơn tất toán; ảnh hưởng của nó nằm ở đặc trưng dư nợ quá hạn hiện tại.

## 4 Mô hình tín nhiệm và dự báo

### 4.1 Biến đích

Biến đích minh họa là: đơn mua chịu tiếp theo không được thanh toán đầy đủ trước hoặc trong ngày đến hạn. Tại thời điểm đánh giá, chỉ dùng thông tin lịch sử và số dư đã có. Đây là dự báo cấp khách hàng để hỗ trợ xem xét, không phải điểm CIC, không phải mô hình của ngân hàng.

### 4.2 Năm đặc trưng

| Thứ tự | Tên | Công thức và khoảng giá trị |
|---|---|---|
| 1 | lateRate | (Số đơn tất toán trễ + 1) / (số đơn tất toán đủ lịch sử + 2); làm trơn Laplace |
| 2 | meanDelay | min(1, số ngày trễ trung bình của đơn tất toán / 30); đơn đúng hạn có 0 ngày |
| 3 | overdueShare | Dư nợ quá hạn / tổng dư nợ; bằng 0 nếu không còn nợ |
| 4 | utilization | min(1, tổng dư nợ / hạn mức đang áp dụng / 2); xử lý riêng hạn mức bằng 0 |
| 5 | thinHistory | 1 − min(số đơn đủ lịch sử, 10) / 10 |

Tên, SĐT, địa chỉ, giới tính, tuổi và thuộc tính nhạy cảm không vào vector. Phân loại nợ quá hạn trong engine dùng ngày hôm nay lớn hơn hạn trả; đến hạn hôm nay chưa bị tính trễ. Giao diện cảnh báo cũ vẫn gom đến hạn hôm nay vào danh sách cần thu.

### 4.3 Huấn luyện và suy luận

Script `ml/train_model.py` dùng seed 24016, tạo 9.000 mẫu tổng hợp và nhãn Bernoulli theo một hàm rủi ro được công khai trong script. Chia cố định 6.000 mẫu train, 1.500 validation và 1.500 test. Tối ưu binary cross entropy với L2 bằng gradient descent. Không có dữ liệu khách thực trong quá trình huấn luyện này.

Hệ số được xuất vào Kotlin và JSON:

```text
z = -3.133371496
    + 2.226284198 × lateRate
    + 1.301332375 × meanDelay
    + 2.010851524 × overdueShare
    + 1.168714232 × utilization
    + 0.360205934 × thinHistory
p = 1 / (1 + exp(-z))
score = round(100 × (1 − p))
```

`p` chỉ là ước lượng từ mô hình minh họa. Phân nhóm thấp khi p < 0,25; cần theo dõi khi 0,25 ≤ p < 0,55; cao khi p ≥ 0,55. Nếu dưới ba đơn đủ lịch sử, nhóm hiển thị “Chưa đủ lịch sử” dù vẫn trình bày giá trị thử nghiệm. Nhãn không biến thành quyết định từ chối tự động.

### 4.4 Đánh giá

Kết quả test độc lập của bộ **dữ liệu tổng hợp**:

| Chỉ số | Giá trị |
|---|---:|
| Số mẫu test | 1.500 |
| Accuracy | 0,6940 |
| Precision tại ngưỡng 0,5 | 0,6222 |
| Recall tại ngưỡng 0,5 | 0,4516 |
| ROC AUC | 0,7292 |
| Brier score | 0,1978 |
| TN / FP / FN / TP | 789 / 153 / 306 / 252 |

Các chỉ số này kiểm tra pipeline có học được quy luật của dữ liệu tự sinh hay không. **Không thể dùng chúng để khẳng định độ chính xác đối với khách hàng thực.** Threshold 0,5 dùng tính confusion matrix; ngưỡng hiển thị nhóm 0,25 và 0,55 là chính sách demo riêng, chưa tối ưu bằng validation.

Để phát triển tiếp cần thu lịch sử thực có quyền sử dụng, quy định rõ nhãn và thời điểm dự báo, chia train/validation/test theo khách và thời gian, tránh dùng thanh toán tương lai làm đầu vào, đánh giá hiệu chuẩn xác suất và chi phí bỏ sót/báo nhầm. Cần kiểm tra độ ổn định giữa nhóm khách và thời kỳ trước khi thay mô hình tổng hợp. Không đạt các bước đó thì tiếp tục gắn nhãn thử nghiệm.

### 4.5 Huấn luyện lại từ lịch sử giao dịch

Script `ml/train_history.py` nhận orders.csv và payments.csv. Mỗi đơn có ngày tạo, hạn trả, tổng và hạn mức tại lúc tạo. Mỗi thanh toán có mã, ngày và số tiền. Đặc trưng chỉ lấy thông tin đến hết ngày trước khi tạo đơn mục tiêu; các sự kiện cùng ngày bị bỏ để không đoán thứ tự.

Chỉ gán nhãn cho đơn đã đến hạn tại cuối kỳ quan sát. Train, validation và test chia theo ngày tạo. Các đơn thuộc tập trước nhưng chưa đến hạn ở thời điểm tập sau bắt đầu được loại để tránh dùng kết quả tương lai. Có thể gặp lại cùng khách qua các thời kỳ; đây không phải đánh giá khách hoàn toàn mới.

Pipeline xuất mô hình ứng viên, SHA256 đầu vào và các chỉ số vào thư mục riêng. Mỗi tập phải có ít nhất 50 đơn và hai lớp; ngưỡng này chỉ kiểm tra đầu vào, không chứng minh đủ mẫu thực tế. Chín ca kiểm thử kiểm tra nhãn, chia thời gian, AUC đồng hạng và thanh toán tương lai. Bộ kiểm tra CLI dùng dữ liệu giao dịch sinh tự động và được ghi rõ synthetic. Mô hình hiện trong APK vẫn là bản tổng hợp đã nêu ở mục 4.3.

## 5 Gợi ý hạn mức

Tính `paid90` là tổng các lần thu tiền có ngày trong (hôm nay − 90 ngày, hôm nay]. Tổng gồm trả trước và thu nợ; không cộng các khoản không biết ngày hoặc ngày tương lai. Mức cơ sở bằng `paid90 / 3 × hệ số`.

| Nhóm | Hệ số |
|---|---:|
| Thấp | 1,5 |
| Cần theo dõi | 1,0 |
| Cao | 0,5 |
| Chưa đủ lịch sử | 0,5 |

Có nợ quá hạn từ 30 ngày thì đề xuất hạn mức 0, để quản lý xem xét tạm dừng cấp thêm nợ. Khách dưới ba đơn lịch sử có mức khởi đầu từ 500.000 đến 1.000.000 đồng; đây là chính sách minh họa cố định. Các trường hợp đủ lịch sử làm tròn xuống 100.000 đồng và trần 50 triệu. Có thể cho thêm = max(0, hạn mức đề xuất − dư nợ hiện tại).

Hạn mức đề xuất không đồng nghĩa hạn mức đã được áp dụng. Quản lý phải bấm xem, xác nhận, và hệ thống kiểm tra lại đề xuất trước khi ghi. Nhật ký lưu người áp dụng, hạn mức cũ/mới và phiên bản mô hình. Nhân viên bị chặn cả ở giao diện và ViewModel. Đơn vượt hạn mức có cảnh báo để đối chiếu; bản đồ án chưa triển khai cơ chế phê duyệt bán chịu nhiều cấp.

## 6 Soạn tin và VietQR

Ba giọng văn có thể lựa chọn: thân thiện, trang trọng và nhắc rõ hạn. Nội dung lấy trực tiếp tên khách, tổng phần chưa trả, số đơn, dư nợ trễ và hạn gần nhất. Khách trả hết nhận câu thông báo không còn nợ, không có QR thu tiền. Không thêm phí phạt, không bịa cam kết, không đe dọa.

Đây là **sinh văn bản theo mẫu và luật ngữ cảnh**, không phải LLM. Cách này cho kết quả nhất quán với dữ liệu, chạy offline và không cần gửi sổ nợ cho dịch vụ sinh văn bản. UI luôn cho sửa bản nháp.

QR là payload TLV theo cấu trúc chuyển khoản tài khoản NAPAS, chứa AID A000000727, BIN, số tài khoản, dịch vụ QRIBFTTA, tiền tệ 704, quốc gia VN, số tiền và nội dung. CRC16 CCITT-FALSE kiểm tra toàn vẹn; ZXing dựng ảnh có vùng trắng xung quanh. Tên người nhận hiển thị bên ngoài QR, không phải bằng chứng ngân hàng đã xác nhận người thụ hưởng.

Kiểm thử dùng bộ đọc ZXing độc lập đọc lại ảnh sinh ra và so sánh payload. Chưa thực hiện giao dịch thật hoặc xác nhận với ứng dụng ngân hàng thực. Quick Link tạo đúng tham số URL được mã hóa, nhưng dịch vụ bên ngoài có chính sách template riêng và có thể thay đổi.

## 7 OCR và tự động điền

Ảnh được giới hạn kích thước, giảm mẫu tối đa khoảng 2.400 pixel theo chiều lớn, chỉnh hướng EXIF. Ba đường xử lý chạy trên thiết bị: PP-OCRv6 cho hóa đơn, VietOCR Transformer tinh chỉnh cho chữ viết tay tiếng Việt, và ML Kit Latin cho chữ in nhanh.

PP-OCRv6 dùng mô hình phát hiện vùng chữ và mô hình nhận diện ký tự. Các ô có đường cơ sở gần nhau được ghép theo thứ tự trái sang phải, giữ dấu phân cách bảng. Với chữ viết tay, các vùng phát hiện được ghép thành dòng; ảnh một dòng dùng trực tiếp. VietOCR cắt lề trắng, đổi ảnh về RGB cao 32 pixel, chuẩn hóa [0,1], chạy encoder và decoder tự hồi quy với token bắt đầu 1/kết thúc 2, tối đa 128 bước. Không thêm từ hoặc sửa số dựa trên danh sách khách.

Mô hình VietOCR dùng bản fine-tune công khai của vudang449, revision f1973b930f907c378f6e3152ce9d8658724b228a, định dạng ONNX fp16. PP-OCRv6 và VietOCR được tích hợp dưới giấy phép Apache 2.0; dự án không tuyên bố tự huấn luyện các trọng số OCR. Phần được xây dựng cho đồ án là tích hợp Android, tiền xử lý, lựa chọn chế độ, cấu trúc hóa chứng từ, xác nhận và lưu giao dịch.

Mô hình và runtime được đóng gói trong APK nên lần quét đầu không cần Internet. Độ tin cậy trung bình chỉ giúp ưu tiên xem lại; không bảo đảm từng số tiền đúng. Giới hạn ảnh nhiều dòng là 60 dòng cho mỗi lần quét chữ viết tay. Kết quả văn bản vào parser, không trực tiếp sửa sổ nợ. Camera dùng ứng dụng chụp của thiết bị và FileProvider; thư viện dùng trình chọn ảnh, không xin quyền đọc toàn bộ kho ảnh.

Gateway Cloud Vision là đường xử lý phụ tùy chọn; năm chức năng chính không phụ thuộc vào gateway. Endpoint yêu cầu HTTPS, Bearer token, giới hạn ảnh và số yêu cầu. Dùng `DOCUMENT_TEXT_DETECTION`, chỉ dẫn ngôn ngữ tiếng Việt/Anh. Google credentials nằm trên máy chủ. Có xác nhận gửi ảnh trước mỗi lần gọi; token chỉ giữ trong phiên.

Parser hỗ trợ tiền VND có dấu phân nhóm thống nhất, số nguyên, k/nghìn/ngàn và tr/triệu. Không bỏ ký tự để biến `-1000` thành `1000` hoặc `1.2` thành `12`. Ngày phải hợp lệ và đủ năm. Nếu tổng chứng từ khác tổng hàng, tiền đã trả vượt tổng hoặc thiếu trường, cảnh báo phải được người dùng xử lý.

Hai bước kiểm tra: đối chiếu kết quả OCR/chọn hồ sơ, sau đó kiểm tra biểu mẫu đơn và xác nhận lưu. Tạo mới dùng UUID, không tính mã từ số bản ghi; tránh trùng mã sau xóa dữ liệu. Thanh toán không nhận số âm, không vượt phần nợ còn lại và cập nhật ledger/số dư cùng snapshot. Chỉ sau khi ghi thành công mới phản hồi lưu thành công.

## 8 Kiểm thử và giới hạn

Kết quả chạy cụ thể ghi ở KIEM_THU.md. Các lớp unit test kiểm tra quy tắc số tiền/ngày, dữ liệu thiếu, trễ hạn, tính hạn mức, quyền quản lý, idempotency chứng từ, lưu lỗi và mở lại. Instrumentation test chạy OCR thật, giải mã QR, lưu dữ liệu Android và thao tác Compose trên giả lập. Gateway được kiểm thử với nhà cung cấp giả lập để tránh sử dụng credentials hoặc gửi chứng từ.

Giới hạn cần trình bày khi bảo vệ: chưa có dữ liệu tín dụng thực để kiểm định; CER hiện mới đo trên bốn dòng chữ viết tay công khai dùng kiểm tra tích hợp, chưa có benchmark độc lập đủ lớn hoặc sổ nợ viết tay thực; chưa gọi Cloud Vision thật; chưa chuyển tiền thật; chưa nối ESP32/Firebase; chưa có đồng bộ nhiều máy hoặc xác thực sản phẩm. Ngôn ngữ giao diện và tài liệu nêu rõ các ranh giới này.

## 9 Phần việc có thể báo cáo là đã thực hiện

- Thiết kế mô hình dữ liệu thanh toán và trích xuất đặc trưng.
- Viết pipeline huấn luyện/suy luận logistic minh họa và xuất báo cáo đánh giá.
- Cài chính sách gợi ý hạn mức có giải thích, phân quyền và xác nhận.
- Tạo tin nhắn theo ngữ cảnh, QR chuyển khoản và luồng chia sẻ bản nháp.
- Tích hợp OCR ảnh, camera, parser và điền đơn có kiểm tra.
- Tích hợp VietOCR chữ viết tay tiếng Việt offline và gateway OCR cloud tùy chọn.
- Bổ sung nút tạo ảnh hóa đơn demo theo ngày hiện tại, sao lưu/khôi phục và đặt lại demo.
- Viết pipeline CSV giao dịch có ngày, chia theo thời gian và kiểm tra chống rò rỉ nhãn.
- Bổ sung lưu dữ liệu nguyên tử, kiểm thử, tài liệu demo và hợp đồng dữ liệu cho IoT.

Các câu trên mô tả phần mã bàn giao; không thay cho việc người phụ trách đọc, chạy và hiểu mã trước khi thuyết trình.
