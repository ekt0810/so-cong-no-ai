# Ghép ESP32 với Sổ Công Nợ 4.2

Dùng ESP32 DevKit dùng chip ESP32 thường. Nối OLED SSD1306 128×64 I²C địa chỉ 0x3C với SDA GPIO21, SCL GPIO22 và nguồn phù hợp của module. LED đỏ dùng GPIO25, LED vàng GPIO26, mỗi LED mắc nối tiếp điện trở 330 Ω về GND. GPIO27 điều khiển đầu IN của module còi chủ động có mức kích cao tương thích 3,3 V. Các module dùng chung GND.

1. Mở `CounterDesk.ino` trong Arduino IDE. Chọn **ESP32 Dev Module**, cài Arduino core ESP32 3.3.3, Adafruit SSD1306 và Adafruit GFX cùng thư viện phụ thuộc. Nạp sketch.
2. Mở Serial Monitor ở **115200** và bấm EN. Mạch in tên Wi-Fi, mật khẩu riêng, địa chỉ IP và mã ghép. Mặc định mạch tự phát Wi-Fi. Nối điện thoại vào mạng này và chọn tiếp tục dùng mạng nếu điện thoại báo thiếu Internet. Nếu dùng router của quầy, điền `STORE_SSID` và `STORE_PASSWORD` trước khi nạp rồi cho điện thoại vào cùng mạng.
3. Đăng nhập app bằng tài khoản quản lý. Mở **Tổng quan → Thiết bị ESP32 → Ghép ESP32 qua Wi-Fi**, nhập IP và mã ghép 32 ký tự từ Serial. Trên Android 17 trở lên, cấp quyền mạng cục bộ. Nhãn **Đã đồng bộ** xuất hiện khi mạch xác nhận đã áp dụng trạng thái. Cấu hình ghép được lưu riêng trên điện thoại.
4. Tạo đơn đến hạn cho khách đã bật cảnh báo. LED vàng báo đến hạn hôm nay, đỏ báo quá hạn. OLED hiện đơn trễ lâu nhất (hòa thì ưu tiên dư nợ lớn hơn), tên hiển thị không dấu, số tiền còn lại của đơn và số đơn đang chờ. Thu một phần để xem số tiền giảm, hoặc trả hết để chuyển sang đơn kế tiếp. Tắt tiếng giữ nguyên LED và sổ thu.
5. App gửi lại trạng thái khi dữ liệu đổi và mỗi 5 giây trong lúc đăng nhập và app ở tiền cảnh. Khi mất Wi-Fi hoặc đóng app, mạch hết thời hạn đồng bộ sau 18 giây và tắt tín hiệu cũ. Mở lại app để lấy số dư mới nhất. Thiết kế dành cho một điện thoại quản lý một quầy.

TCP cổng 8424 dùng thử thách ngẫu nhiên từng kết nối và AES-GCM với mã ghép riêng của mạch. Phản hồi có xác thực gắn với đúng bản cập nhật. Tránh đưa mã ghép và mật khẩu Wi-Fi lên ảnh thuyết trình. OLED và mạch vật lý cần thử tại quầy.
