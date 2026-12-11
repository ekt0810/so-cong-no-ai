# 7.3.1 — Thêm tài khoản Người dùng

Version code 12, version name `7.3.1-Users`, giữ schema 4 và quyền của bản 7.3.

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Người dùng | user1 | 1 |
| Người dùng | user2 | 1 |
| Người dùng | user3 | 1 |
| Admin | admin1@gmail.com hoặc admin2@gmail.com | 190305 |
| Nhân viên cũ | nv1@gmail.com hoặc nv2@gmail.com | 190305 |

Nhập trực tiếp `user1`/`user2`/`user3` vào **Tài khoản hoặc email**, không thêm đuôi `@gmail.com`. Vai trò được lấy từ tài khoản khi đăng nhập. Các tài khoản mới đều là Người dùng, không có quyền Admin.

## Phân công khách

Đăng nhập Admin → Khách hàng → sửa khách → **Phân công quyền truy cập khách hàng** → chọn **Người dùng 1 · user1**, **Người dùng 2 · user2** hoặc **Người dùng 3 · user3** → lưu. Đăng nhập tài khoản vừa được phân công để xem khách, đơn và công nợ tương ứng.

Tài khoản mới chưa có khách được phân công; app không tự thay đổi người phụ trách của dữ liệu cũ. Nếu chưa có khách, nhờ Admin phân công trước khi tạo đơn. Trang **Tài khoản và phân quyền** của Admin liệt kê cả ba tài khoản mới.

Giữ các tài khoản cũ và dữ liệu đã lưu. Đây vẫn là tài khoản demo cục bộ, chưa có máy chủ xác thực hoặc giao diện tự đăng ký/đổi mật khẩu. Xem [ma trận quyền 7.3](NANG_CAP_V7_3.md).

[Kết quả kiểm thử](KIEM_THU_V7_3_1.md).
