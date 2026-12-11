# 7.3 — Admin và Người dùng

Kế thừa trực tiếp 7.2 từ `ekt0810/so-cong-no-ai`. Version code 11, version name `7.3-Roles`, schema 4 giữ nguyên. Tiếp tục giữ OCR/rà soát hai bước, VietQR, danh mục, báo cáo, phục hồi và ESP32.

## Cách dùng

1. Đăng nhập `admin1@gmail.com` hoặc `admin2@gmail.com` để quản lý toàn bộ cửa hàng; `nv1@gmail.com` hoặc `nv2@gmail.com` là Người dùng (nhân viên). Mật khẩu demo chung: `190305`.
2. Admin mở Khách hàng → sửa khách → **Phân công quyền truy cập khách hàng** → chọn tài khoản → lưu. Một khách có một người phụ trách; Admin luôn xem được tất cả. Khách chưa phân công chỉ Admin thấy.
3. Đăng xuất rồi vào tài khoản Người dùng. Khách hàng, đơn, thanh toán, số tổng quan, báo cáo và gợi ý AI chỉ tính trên khách được phân công. Không có khách được phân công thì danh sách rỗng; nhờ Admin phân công trước khi tạo đơn.
4. Mở menu góc trên → **Tài khoản và phân quyền** để xem tên/email/vai trò và quyền. Admin thấy danh sách bốn tài khoản có sẵn.

## Ma trận quyền

| Tính năng | Admin | Người dùng |
|---|---|---|
| Khách/đơn/công nợ/khoản thu | Toàn bộ cửa hàng | Chỉ khách được phân công |
| Thêm/sửa/phân công/xóa khách | Có, theo ràng buộc dữ liệu | Không |
| OCR, sửa kết quả, điền bản nháp | Có | Có, ghép khách trong phạm vi |
| Tạo khách mới từ OCR | Có, sau xác nhận | Nhờ Admin tạo/phân công |
| Tạo đơn mới, xác nhận lưu, ghi thực thu | Có | Có, trong phạm vi |
| Sửa/xóa đơn, hủy ghi nhận khoản thu | Có, theo ràng buộc nghiệp vụ | Không |
| Xem/sử dụng VietQR | Có | Có, tài khoản nhận tiền đã cấu hình |
| Đổi tài khoản ngân hàng/hạn mức/danh mục | Có | Không; được xem/chọn mặt hàng |
| Báo cáo/đối chiếu/phiếu thu PDF, CSV | Toàn bộ cửa hàng | Dữ liệu trong phạm vi |
| Nhật ký, sao lưu/khôi phục, đặt lại sổ | Có | Không |
| Thiết lập/điều khiển ESP32, LAN | Có | Không |

Các hạn chế có sẵn được làm rõ bằng tên vai trò, trang quyền và nhãn phân công. Bản này bổ sung việc lọc dữ liệu xuyên suốt, chặn mở màn riêng của Admin và ngăn thao tác bằng ID khách/đơn ngoài phạm vi. Không chỉ ẩn nút.

## Bảo toàn dữ liệu và phiên đăng nhập

Người dùng lưu đơn/thu tiền trên sổ đầy đủ, chỉ đổi đúng dòng thuộc phạm vi của mình. Các dữ liệu khác được giữ nguyên. Đăng xuất/chuyển tài khoản xóa bản nháp OCR/đơn và cache; giao diện được tính lại theo phạm vi mới. Nhật ký vẫn ghi người thực hiện nhưng chỉ Admin xem. Chống trùng OCR và trạng thái AI đã xem dùng nhật ký nội bộ, không cần lộ nhật ký cho Người dùng.

## Giới hạn

Đây là phân quyền trong app đồ án chạy cục bộ. Bốn tài khoản/mật khẩu cố định có sẵn từ nền dự án; chưa có đăng ký, quản trị/tạo tài khoản, đổi mật khẩu, máy chủ xác thực hoặc đồng bộ nhiều thiết bị. Vai trò được lấy từ tài khoản khi đăng nhập, không có nút tự nâng quyền. Không xem đây là bảo mật máy chủ cho sản phẩm thương mại. Ở đây **Người dùng là nhân viên được phân công khách**, chưa phải cổng dành cho khách hàng tự xem công nợ.
