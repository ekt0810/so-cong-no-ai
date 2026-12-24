# ESP32 nhắc công nợ - v8

Firmware dành cho ESP32 DevKit, OLED SSD1306 128×64 I²C, LED và còi chủ động. Android gửi toàn bộ trạng thái qua Wi-Fi LAN mỗi 5 giây khi app ở phía trước, Admin đã đăng nhập và đồng bộ LAN được bật. Mỗi gói có mã yêu cầu; app chỉ báo đã đồng bộ khi ACK khớp mã và trạng thái đầu ra.

## Cảnh báo theo mức của bản 8.0

Ứng dụng và firmware 8.0 dùng thêm các trường `alertLevel` (0–3), `upcomingAmount` (đồng) và `dueToday` trong mỗi mục nợ. ESP32 luân phiên các trang nợ, việc AI và trang sắp đến hạn. Tổng tiền sắp đến hạn tách khỏi các khoản đã đến hạn. Thiết bị áp dụng mức cao nhất của các khách bật IoT.

| Mức | Điều kiện | LED | Còi khi chuyển mức |
| --- | --- | --- | --- |
| 0 | Không còn khoản cần báo | Tắt | Tắt |
| 1 | Còn 1–3 ngày | 1 Hz | Tắt |
| 2 | Đến hạn hôm nay | 2 Hz | 1 xung 150 ms |
| 3 | Quá hạn | 2 Hz | 2 xung 150 ms, cách nhau 150 ms |

Mỗi lần thay đổi mức, bộ định thời bắt đầu chu kỳ mới. Cập nhật số tiền trong cùng một mức không phát lại tiếng. Tạm tắt hoặc vào giờ yên lặng hủy xung còn lại. Sau khi hết hiệu lực 120 giây, trạng thái mới nhận được sẽ được xét lại từ đầu.

ACK trả về mức cùng các cờ lệnh của bản tin, không phải phép đo chân GPIO. Với ứng dụng cũ, khi bản tin không có `alertLevel`, firmware tiếp tục điều khiển hai chân theo hai cờ ổn định. Với firmware cũ, chỉ hai cờ nợ đến hạn/quá hạn có tác dụng. Cài cả hai thành phần 8.0 để có cảnh báo sớm.

Có thể thử riêng bộ tạo nhịp trên máy tính từ thư mục gốc với `c++ -std=c++11 firmware/native/alert_pattern_test.cpp -o alert_test` và chạy `./alert_test`. Mã thoát 0 khi mọi kiểm tra đạt. Đây là kiểm tra logic thời gian, chưa đo trên GPIO. [Kết quả 8.0](../docs/KIEM_THU_V8.md).

## Đấu nối

| Bộ phận | ESP32 |
|---|---|
| OLED VCC / GND | 3V3 / GND |
| OLED SDA / SCL | GPIO21 / GPIO22 |
| OLED địa chỉ I²C | 0x3C |
| LED cảnh báo | GPIO2 (LED ngoài cần điện trở hạn dòng) |
| Tín hiệu còi chủ động | GPIO25, mức HIGH bật |

Dùng module còi có đầu điều khiển hoặc mạch transistor phù hợp, nối chung GND; không cấp tải còi công suất trực tiếp từ GPIO. Còi thụ động cần đổi sang PWM. Chỉnh hằng số chân/địa chỉ nếu bo mạch khác cấu hình trên.

## Cấu hình và nạp

1. Mở thư mục `firmware` bằng PlatformIO, hoặc cài PlatformIO CLI.
2. Chép `include/secrets.h.example` thành `include/secrets.h` trên máy của bạn.
3. Điền Wi-Fi 2,4 GHz và khóa riêng 16–128 ký tự ASCII, không khoảng trắng. Thay toàn bộ giá trị bắt đầu bằng `REPLACE_`; firmware từ chối khóa mẫu.
4. Chạy `pio run` để biên dịch. Khi đã nối đúng bo mạch và xác định cổng, dùng `pio run -t upload --upload-port COMx` để nạp.
5. Xem địa chỉ ESP32 trong trang quản trị DHCP của router; nên giữ IP cố định bằng DHCP reservation. Điện thoại và ESP32 cần cùng mạng, không bật client isolation.
6. Trong app: **Thiết bị ESP32 → ESP32 qua mạng nội bộ**, quản lý nhập IP, cổng 80 và cùng khóa. Bật đồng bộ, lưu kết nối; cho phép truy cập mạng nội bộ nếu Android yêu cầu. Trạng thái thành công phải có **Đã nhận ACK từ thiết bị**.

`secrets.h` và `.pio/` được loại khỏi Git/gói nguồn. Khóa trên điện thoại được mã hóa bằng Android Keystore và không xuất trong JSON sao lưu. Sau khi chuyển sang điện thoại khác cần nhập lại cấu hình LAN.

## Hoạt động

- `PUT /state`, header `X-Device-Key`: nhận schema 1 gồm `requestId`, `led`, `buzzer`, `debts`, `tasks`; tối đa 10 khoản nợ và 10 việc AI, gói tối đa 16 KB.
- `GET /health` cũng cần khóa; trả schema, trạng thái đầu ra và uptime.
- OLED luân phiên trang khoản nợ/việc AI mỗi 5 giây; bỏ dấu tiếng Việt theo font ASCII trên phần cứng. OLED mô phỏng trong app vẫn hiển thị tiếng Việt.
- Thanh toán hết nợ sẽ gửi trạng thái mới, tắt cảnh báo khi không còn khoản đến hạn. Giờ yên lặng và nút tạm tắt còi được tính ở app.
- Khi app đóng/đăng xuất, điện thoại mất mạng hoặc quá 120 giây không có cập nhật, firmware tự tắt LED/còi và hiện chờ đồng bộ. Nó không tự chạy AI hay giữ cảnh báo vô thời hạn dựa trên dữ liệu cũ.
- HTTP chỉ dùng trong mạng riêng tin cậy, không mở cổng ra Internet. Khóa xác thực không mã hóa nội dung truyền trên LAN.

## Kiểm chứng của bản nền v6

Đã biên dịch cho `esp32dev` bằng cấu hình PlatformIO đi kèm: RAM 45.592 byte, Flash 788.945 byte. Đã kiểm thử HTTP từ giả lập Android tới máy chủ mô phỏng, gồm ACK hợp lệ, xóa cảnh báo, sai khóa, sai mã ACK, sai đầu ra và phản hồi quá lớn. **Chưa nạp/chạy trên mạch ESP32 vật lý**, chưa xác nhận điện áp/âm lượng/OLED thực tế.

Tài liệu nền tảng: [ESP32 Wi-Fi API](https://docs.espressif.com/projects/arduino-esp32/en/latest/api/wifi.html), [WebServer example](https://github.com/espressif/arduino-esp32/blob/master/libraries/WebServer/examples/WebServer/WebServer.ino), [Android local network permission](https://developer.android.com/privacy-and-security/local-network-permission).
