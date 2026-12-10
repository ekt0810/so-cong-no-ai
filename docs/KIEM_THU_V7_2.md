# Kiểm chứng 7.2-OCR-Review

Nền mã nguồn: 7.1 từ `ekt0810/so-cong-no-ai`. Version code 10, schema 4 giữ nguyên. Kiểm tra trên Windows/JDK 25/SDK 37 và giả lập Android 37.2 x86_64.

## Kết quả và bằng chứng

- 139 kiểm thử đơn vị đạt, gồm parser nhiều bố cục, dữ liệu thiếu/xung đột, giữ dòng trùng, ô trống, cách dòng, xác nhận khách và việc không lưu đơn sớm.
- 61 kiểm thử Android khác nhau: toàn bộ luồng cũ cùng đọc ảnh pixel và sửa một dòng lỗi qua giao diện. Lượt kiểm tra bổ sung cuối chạy lại nhóm ảnh/rà soát trên APK đóng gói; không cộng lượt chạy lại vào tổng bài.
- Android Lint: không Error/Fatal; 40 Warning và 1 Hint.
- Chữ ký APK khớp chứng thư 7.1 được lưu trong bằng chứng của nền mã nguồn.

`docs/evidence/v7.2/` lưu unit XML, nhật ký Android, lint, chứng thư và kết quả OCR thực tế. `samples/ocr72/` lưu sáu ảnh được dựng để kiểm thử, có đáp án biết trước trong `InvoiceImageTest`.

## Kiểm tra trực tiếp trên ảnh

| Kiểu ảnh | Kết quả |
|---|---|
| Các dòng dùng dấu phân cột | Đọc đủ hai hàng, tổng 182.000 đ |
| Bảng các ô chữ tách rời | Đọc đủ hai hàng, tổng 182.000 đ |
| Đơn giá đứng trước số lượng | Dựa tên cột, không đổi lẫn hai cột |
| STT và đơn vị bao/viên | Đọc đúng hai dòng |
| Ảnh xoay 2 độ | Đọc đúng hai dòng |
| Ảnh làm mờ | Một dòng mất dấu phân cột, được giữ là chưa tách; không biến 85.000 thành số lượng |

Ở ảnh mờ, bộ OCR trả chuỗi `Xi mang I2|85000|170000`. Parser cũ có thể hiểu thành số lượng 85.000 và đơn giá 170.000; bản sửa đối chiếu số cột với tiêu đề, giữ dòng nguồn để người dùng sửa. Thử UI chuyển dòng này thành hàng, nhập tên/số lượng/giá đúng, điền bản nháp rồi xác nhận ở màn cuối; dư nợ chỉ phát sinh ở bước cuối.

## Các điều kiện chặn

Chưa tích rà soát, còn dòng chưa xử lý, hàng thiếu tên/số lượng/giá, tổng không khớp, tên khác với hồ sơ có cùng SĐT, thiếu/xung đột SĐT để tạo mới, hoặc nhân viên không có quyền tạo khách đều không được âm thầm tạo hồ sơ/đơn. Tạo mới cần xác nhận. Các trường nhận diện chưa chắc được người dùng sửa/chọn, không tự điền từ tổng hoặc giá danh mục để che thiếu dữ liệu OCR.

Các kiểm thử danh mục CSV, báo cáo, hủy khoản thu, phục hồi sổ, thông báo và mock ESP32 của nền 7.1 vẫn được chạy.

## Phạm vi thực tế

Đây là ảnh tự dựng cùng các ảnh viết tay có sẵn của bộ kiểm thử, không phải ảnh lỗi thực tế từ người dùng. Không tuyên bố OCR đọc chính xác mọi mẫu/mọi ảnh; vùng chữ không được bộ OCR nhận thấy vẫn có thể thiếu. Vì vậy màn rà soát giữ ảnh, văn bản, dòng nguồn và yêu cầu so số dòng. Chưa thử trên mọi điện thoại ARM64 hoặc mạch thật; chưa thực hiện chuyển tiền ngân hàng.
