# 7.2 — OCR nhiều bố cục và rà soát không bỏ dòng âm thầm

Kế thừa trực tiếp mã nguồn 7.1 tải từ `ekt0810/so-cong-no-ai`. Version code 10, version name `7.2-OCR-Review`; giữ schema dữ liệu 4 và các tính năng danh mục, báo cáo, hủy khoản thu, phục hồi, thông báo và ESP32.

## Thay đổi xử lý OCR

- Không tạo mặt hàng giả từ tổng tiền khi chưa đọc được dòng hàng.
- Đọc bảng theo tên cột, kể cả khi số lượng và đơn giá đảo vị trí; hỗ trợ STT và các ô đơn vị rõ ràng.
- Giữ ô trống, không dồn các ô làm đơn giá bị hiểu thành số lượng. Hàng thiếu/mất cột phải được rà soát.
- Dòng chưa tách được có số thứ tự nguồn, giữ cả những dòng trùng nhau. Người dùng chuyển thành mặt hàng, sửa đủ giá/số lượng, hoặc xác nhận đã xử lý/đây không phải hàng.
- Mỗi mặt hàng hiện dòng gốc gồm mã, đơn vị và các cột phụ nếu ảnh có. Không suy ra giá/số lượng còn thiếu.
- Phần khách hàng được ưu tiên sau nhãn người mua/khách hàng để hạn chế lấy nhầm SĐT cửa hàng. Có nhiều SĐT thì để trống lựa chọn và yêu cầu kiểm tra.
- Chế độ tự động giữ những dòng khác nhau giữa hai bộ OCR để đối chiếu, không chỉ chọn một kết quả rồi bỏ phần còn lại.

## Luồng rà soát và khách hàng

1. Chọn/chụp ảnh. Đối chiếu số dòng với ảnh gốc.
2. Sửa tên, SĐT, địa chỉ, công ty, MST, email, hạn trả, tổng và đã trả ngay tại màn OCR. Sửa từng tên hàng/số lượng/giá; có thể thêm hoặc xóa dòng.
3. Xử lý tất cả dòng chưa tách. Tổng mặt hàng phải khớp tổng chứng từ đã rà soát nếu tổng này có được nhập/đọc.
4. Tích xác nhận và bấm **Điền vào đơn để kiểm tra**:
   - Khớp duy nhất theo SĐT: chọn hồ sơ đã có; không tự ghi đè hồ sơ từ OCR.
   - SĐT có sẵn nhưng tên khác: yêu cầu người dùng chọn xác nhận đúng khách.
   - Chưa có khách, có tên/SĐT hợp lệ: hỏi xác nhận tạo hồ sơ mới từ thông tin vừa rà soát. Chỉ quản lý được tạo khách.
   - Thiếu hoặc xung đột tên/SĐT: yêu cầu sửa thông tin hoặc chọn khách, không tự đoán.
5. App chỉ điền bản nháp. **Đơn và công nợ chỉ được lưu sau xác nhận ở màn tiếp theo.** Có thể hủy bước này mà chưa có đơn mới; hồ sơ khách vừa xác nhận tạo được lưu riêng.

Mọi thay đổi nội dung rà soát hủy trạng thái xác nhận cũ. Tạo mã thanh toán hoặc nhận diện OCR không tự ghi nhận khoản thu.

## Tự kiểm thử bằng ảnh

`InvoiceImageTest` dựng ảnh pixel có nhãn và giá trị biết trước, rồi gọi ML Kit thực sự: bảng dấu phân cách, bảng cột tách rời, cột đảo vị trí, STT/đơn vị, ảnh xoay 2 độ và ảnh làm mờ. Đối với ảnh mờ làm mất dấu phân cột, yêu cầu kiểm thử là giữ dòng chưa chắc để rà soát, không ép thành một kết quả đúng giả tạo.

`InvoiceReviewTest` kiểm tra trường khách, tránh SĐT người bán, nhiều SĐT, ô trống, dòng tên xuống hàng, dòng lặp, không tạo hàng từ tổng, không lưu trước xác nhận và không tạo hồ sơ khi còn dòng chưa xử lý. Các kiểm thử nghiệp vụ/Android của nền 7.1 tiếp tục được chạy.

## Giới hạn thực tế

Không có ảnh lỗi thực tế do người dùng cung cấp trong lần sửa này; bộ ảnh kiểm thử là ảnh tự tạo có đáp án biết trước, cộng các ảnh viết tay của bộ kiểm thử cũ. OCR vẫn có thể bỏ cả vùng ảnh hoặc đọc sai ký tự; app không thể đảm bảo nhận diện đúng mọi chứng từ. Cần đối chiếu ảnh gốc và số dòng. Các dòng nhận được nhưng chưa hiểu phải hiện cho người dùng xử lý; không tự biến tổng tiền thành hàng hay tự bổ sung thông tin khách bị thiếu.
