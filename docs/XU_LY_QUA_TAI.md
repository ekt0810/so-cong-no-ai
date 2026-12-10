# Xử lý quá tải và tự động hóa AI — bản 3.0

## Phạm vi thực tế

Ứng dụng Android lưu sổ trên từng thiết bị; điểm tín nhiệm và OCR chạy tại máy. Gateway FastAPI là tùy chọn cho Google Cloud Vision. Không có máy chủ giao dịch dùng chung, Redis, tài khoản cloud hoặc ESP32 thật trong bộ đầu vào. Các cơ chế dưới đây đã được cài vào mã; kiến trúc mở rộng ở cuối là hướng triển khai tiếp, chưa deploy.

## Luồng tự động

```text
Lưu đơn / ghi nhận tiền / sửa khách / khôi phục / đổi ngày
  → tăng phiên bản dữ liệu
  → gộp thay đổi trong 250 ms
  → lấy bản chụp nhất quán, phân tích trên Dispatchers.Default
  → chỉ nhận kết quả nếu phiên bản vẫn mới nhất
  → AI hôm nay + điểm + gợi ý hạn mức + giọng văn nhắc nợ
```

Tất toán xong tự bỏ khách khỏi việc nhắc nợ. Đã xem hôm nay được lưu vào nhật ký; số dư, loại cảnh báo hoặc ngày thay đổi sẽ tạo gợi ý mới. Một khách chỉ có một việc ưu tiên cao nhất, có lý do cụ thể. Quá hạn quan sát được vẫn được cảnh báo khi mô hình thiếu lịch sử.

Tự động ở đây là khi ứng dụng đang mở và sau giao dịch. Không có dịch vụ chạy thường trực khi app đã bị đóng, không tự gửi SMS/cloud, không tự ghi nhận tiền hoặc tăng hạn mức. Thông tin thanh toán, người nhận QR và số OCR vẫn được người dùng duyệt. Mô hình tín nhiệm thử nghiệm học dữ liệu tổng hợp; không tự huấn luyện hay tự thay trọng số bằng các dự đoán của chính nó.

## Android: giới hạn tải trước khi quá tải

| Thành phần | Cơ chế hiện có | Giới hạn / hành vi |
|---|---|---|
| Phân tích toàn sổ | Chỉ mục khách → đơn, đơn → thanh toán; cache điểm khách không đổi | Loại việc quét toàn sổ cho từng khách; tác vụ cũ bị hủy khi dữ liệu đổi |
| Giao diện | LazyColumn / LazyRow với khóa ổn định | Chỉ dựng dòng đang nhìn; tìm tên không dấu, số điện thoại, mã đơn |
| Lưu giao dịch | Ghi AtomicFile trên Dispatchers.IO; mutex + phiên bản + chặn bấm lặp | Ghi thành công mới cập nhật số dư; lỗi ghi giữ số dư cũ; không nhận hai bản chụp cũ ghi đè nhau |
| OCR chung | Một cổng cho ML Kit, PP-OCRv6, VietOCR và OCR cloud | 1 tác vụ thực thi, tối đa 2 chờ; chờ quá 15 giây trả trạng thái bận |
| Dừng OCR | Job thuộc ViewModel; hủy theo vòng đời/đăng xuất; kiểm tra thế hệ kết quả | Chuyển màn hình/xoay máy không mất tác vụ; kết quả cũ không nhập vào phiên đăng nhập mới |
| Native inference | Giữ slot tới khi inference/cleanup thực sự kết thúc | Hủy không lập tức giải phóng slot nếu native chưa dừng; tránh chồng hai mô hình |
| OCR deadline | 120 giây cho quy trình; kiểm tra hủy giữa các dòng/token | Đây là hủy hợp tác, không phải cưỡng chế dừng tức thời native |
| Ảnh | Đọc tối đa 20 MiB; kiểm tra kích thước trước giải mã | 100 triệu pixel đầu vào tối đa, giảm cạnh về không quá 2.400 pixel |
| Bộ nhớ | Đọc ActivityManager.MemoryInfo trước chọn mô hình | Khi lowMemory hoặc RAM trống ≤350 MiB, Tự động dùng ML Kit; mô hình nặng báo cần giải phóng RAM |
| Cache OCR | SHA-256 nội dung ảnh + chế độ | Tối đa 4 kết quả/5 phút trong RAM; xóa khi đăng xuất/khôi phục/đặt lại; cloud không cache |
| Sổ cục bộ | Kiểm tra kích thước và số lượng khi nạp/ghi | 20 MB JSON, 5.000 khách, 20.000 đơn, 50.000 lần thu, 50 dòng hàng/đơn |

Giới hạn bộ nhớ là phòng ngừa, không bảo đảm mọi máy đều đủ RAM. Không cache mô hình nặng thường trực; giải phóng sau dùng để ưu tiên bộ nhớ. Đổi lại lần quét tiếp theo có chi phí nạp mô hình.

Chế độ **Tự động** đọc nhanh bằng ML Kit, kiểm tra các trường tổng tiền/điện thoại/hạn trả/đã trả/mặt hàng. Khi thiếu trường, chạy PP-OCRv6 để phân tích lại bố cục. Hai bộ đọc tổng tiền khác nhau thì ghi cảnh báo cả hai số. Điểm chất lượng chỉ là độ đầy đủ trường, không phải độ tin cậy đã hiệu chuẩn. Chữ viết tay vẫn có chế độ VietOCR riêng; app không giả vờ phân loại chữ viết tay chắc chắn từ ảnh.

## Gateway: bảo vệ tài nguyên và nhà cung cấp

Mặc định **mỗi tiến trình** có 2 slot thực thi + 4 slot chờ/đang tải ảnh. Kiểm tra token và Content-Type trước khi nhận ảnh; giới hạn 8 MiB và 24 triệu pixel. Các mốc:

- 20 yêu cầu/phút cho token dùng chung; vượt trả **429**, `Retry-After: 60`.
- Không còn sức chứa hoặc circuit breaker mở: **503**, `Retry-After: 30`.
- Upload quá 10 giây: **408**. Chờ slot quá 3 giây: **503**, `Retry-After: 5`.
- RPC cloud timeout 35 giây, `retry=None` để tránh tự nhân số lần gọi.
- HTTP đợi kết quả tối đa 40 giây: **504**. Task provider được shield; client ngắt kết nối/hết hạn không làm mở slot khi thread cloud còn chạy.
- 3 lỗi provider liên tiếp mở circuit 30 giây; hết thời gian chỉ cho một yêu cầu thăm dò. Thành công mới đóng circuit.
- `GET /v1/status` cần Bearer token, trả active/waiting/capacity/circuit và bộ đếm. Không trả ảnh, văn bản chứng từ hoặc token.
- Android nhận lỗi máy chủ sẽ thử OCR chữ in tại máy; không gửi lại ảnh tự động. Nếu ảnh là chữ viết tay, người dùng được hướng dẫn chuyển chế độ.

Các bộ đếm/cache/circuit ở RAM sẽ mất khi tiến trình khởi động lại. Nhiều Uvicorn worker nhân tổng hạn mức theo số worker; cấu hình demo **một worker**. Không mô tả rate limit này là hạn mức toàn cụm hoặc riêng từng người dùng.

## Chạy lại kiểm thử quá tải

```powershell
# Trong thư mục dự án
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest

# Trong ocr-server, dùng Python 3.11+ và môi trường đã cài requirements-lock.txt
python -m pytest -q test_app.py test_overload.py
```

`test_overload.py` dùng provider giả có độ trễ, không gửi chứng từ ra Internet và không phát sinh chi phí cloud. Bài kiểm thử tạo burst 12 yêu cầu, đo số thread đồng thời, xác minh trả 503, timeout, client hủy, hết hạn hàng chờ và hồi phục circuit. Kiểm thử này chứng minh cơ chế điều phối, không phải benchmark năng lực Google Cloud hay thử tải production.

## Hướng mở rộng khi có nhiều cửa hàng

1. Chuyển sổ giao dịch sang API + PostgreSQL với transaction, idempotency key cho thu tiền/tạo đơn; Room làm cache cục bộ và outbox. Không đồng bộ bằng cách ghi đè toàn bộ JSON từ hai điện thoại.
2. Tách API nhận việc và worker OCR. Đẩy mã công việc vào Redis Streams/RabbitMQ; ảnh lưu object storage có thời hạn, không nhét ảnh vào message. Trả `202 + jobId`; app đọc trạng thái có backoff và jitter.
3. Áp quota theo người dùng/cửa hàng, giới hạn tổng backlog, dung lượng và tuổi việc. Khi đầy trả 429/503 ngay; không tăng hàng chờ vô hạn.
4. Autoscale worker theo tuổi việc p95, độ dài hàng chờ và tài nguyên; vẫn đặt trần tổng worker/chi phí. Một mô hình nặng chỉ nhận số việc phù hợp RAM/GPU đã đo.
5. Retry chỉ lỗi tạm thời, tối đa 2 lần, backoff có jitter và idempotency; lỗi xác thực/ảnh hỏng không retry. Hết lượt đưa dead-letter queue để người vận hành xem.
6. Theo dõi p50/p95/p99, lỗi 429/503/504, circuit, số slot, tuổi việc, RAM, ANR và crash. Cảnh báo theo số đo, rồi hạ cấp sang OCR nhẹ/local khi cần. Đặt SLO sau khi đo trên hạ tầng thật; không hứa số người dùng chưa thử tải.
7. Muốn AI có chất lượng thực tế: thu thập lịch sử được phép dùng, chia dữ liệu theo thời gian, đánh giá calibration và sai số theo nhóm dữ liệu, quản lý phiên bản mô hình, chỉ phát hành ứng viên đã được đánh giá. Không tự lấy dự đoán làm nhãn huấn luyện.

## Cơ sở kỹ thuật

- [Android: tối ưu Compose, cache phép tính và khóa cho danh sách](https://developer.android.com/develop/ui/compose/performance/bestpractices).
- [Kotlin: timeout bất đồng bộ và vòng đời tài nguyên](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/with-timeout.html).
- [FastAPI: async và thao tác chặn trong thread pool](https://fastapi.tiangolo.com/async/).

- [Android: tạo APK riêng theo kiến trúc để giảm dung lượng](https://developer.android.com/build/configure-apk-splits).
