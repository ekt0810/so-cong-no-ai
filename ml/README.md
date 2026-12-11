# Huấn luyện và đánh giá mô hình tín nhiệm

## Mô hình đang chạy trong APK

`train_model.py` tạo 9.000 mẫu tổng hợp với seed 24016, chia 6.000 huấn luyện,
1.500 validation và 1.500 test. Mục tiêu là minh họa huấn luyện hồi quy logistic,
trích xuất đặc trưng và suy luận Android. Kết quả trong `evaluation.json` chỉ đo
trên dữ liệu tổng hợp. Không được dùng các chỉ số này để khẳng định độ chính xác
với khách hàng thật. Mô hình không dùng tên, điện thoại, giới tính hoặc địa chỉ.

Chạy tại thư mục gốc:

```powershell
python -m pip install -r ml/requirements.txt
python ml/train_model.py
python -m unittest discover -s ml -p "test_*.py" -v
```

## Quy trình với dữ liệu giao dịch có ngày tháng

`train_history.py` tạo một **mô hình ứng viên ở thư mục riêng**, không tự thay
mô hình trong app. Chuẩn bị CSV UTF-8, ngày ISO `yyyy-MM-dd`, số tiền nguyên VND.
Không cần tên, số điện thoại hoặc địa chỉ.

`orders.csv`:

```csv
id,customerId,createdOn,dueDate,total,creditLimitAtOrigination
O001,C001,2026-01-02,2026-01-12,500000,2000000
O002,C001,2026-02-01,2026-02-15,750000,2000000
```

`payments.csv`:

```csv
id,orderId,paidOn,amount
P001,O001,2026-01-10,200000
P002,O001,2026-01-15,300000
```

Ví dụ trên chỉ minh họa schema; không đủ mẫu để huấn luyện.

```powershell
python ml/train_history.py --orders data/orders.csv --payments data/payments.csv --validation-from 2026-07-01 --test-from 2026-09-01 --observed-through 2026-10-31 --data-kind real --output ml/candidate
```

Mỗi tập cần tối thiểu 50 đơn đã đến hạn và đủ hai lớp trả đúng/trễ. Đây là ngưỡng
kiểm tra kỹ thuật, không bảo đảm đủ cỡ mẫu cho sử dụng thực tế.
Chỉ chọn `--data-kind real` khi giao dịch thực sự được ghi nhận và được phép xử lý.
Với dữ liệu sinh tự động, bắt buộc chọn `synthetic`.

### Chống rò rỉ dữ liệu

1. Đặc trưng của một đơn chỉ sử dụng đơn và thanh toán **đến hết ngày trước ngày
   tạo đơn đó**. Các sự kiện cùng ngày bị loại để không đoán thứ tự khi thiếu giờ.
2. Nhãn bằng 1 nếu tổng đã trả đến hết hạn trả nhỏ hơn tổng đơn; chỉ gán nhãn khi
   hạn trả không sau ngày kết thúc quan sát.
3. Huấn luyện, validation và test chia theo ngày tạo đơn. Loại các nhãn của tập
   trước mà chưa quan sát được khi tập sau bắt đầu.
4. Có thể gặp lại cùng khách ở thời điểm sau; đây là đánh giá tương lai theo thời
   gian, không phải đánh giá khách hoàn toàn mới.
5. Hạn mức phải là hạn mức tại lúc tạo đơn. Không lấy hạn mức hiện tại điền ngược
   cho toàn bộ lịch sử.

Schema hiện tại có `Order.createdOn` cho ngày tạo đơn, nhưng chưa lưu hạn mức
lịch sử tại lúc cấp nợ; dữ liệu cũ có thể thiếu bằng chứng ngày giao dịch. Vì vậy
**không chuyển trực tiếp mọi bản sao lưu thành tập huấn luyện lịch sử** bằng cách
đoán ngày hoặc điền hạn mức hiện tại ngược vào quá khứ. Cần xuất hai CSV từ nguồn
lịch sử có đầy đủ trường và kiểm tra nguồn dữ liệu trước khi chạy.

### Đọc kết quả và tích hợp

Thư mục ứng viên gồm `credit_model.json`, `CreditModel.kt`, `evaluation.json`.
Báo cáo có accuracy, precision, recall, ROC-AUC xử lý trường hợp đồng hạng, Brier,
ma trận nhầm lẫn, baseline lớp đa số, mốc thời gian và SHA256 của đầu vào.
Không có thông tin định danh cá nhân trong các tệp xuất.

Trước khi đổi mô hình: xem số lượng mẫu và lớp, so với baseline, đo calibration,
kiểm tra các nhóm khách và các trường hợp trả một phần/thiếu lịch sử. Ngưỡng
0,25 và 0,55 cùng chính sách hạn mức vẫn là lựa chọn thiết kế cần đánh giá riêng.
Chỉ sau đánh giá mới thay hai tệp model tương ứng trong app, cập nhật nhãn nguồn
dữ liệu trên giao diện và chạy lại toàn bộ kiểm thử. Không tự động áp dụng hạn mức.
