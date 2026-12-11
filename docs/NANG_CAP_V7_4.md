# 7.4 — Sửa bước điền OCR và gọn màn rà soát

Kế thừa source 7.3.1 và tài liệu toàn bộ source. Version code 13, version name `7.4-OCR-Fix`, schema 4 giữ nguyên.

## Đối chiếu ba ảnh phản hồi

| Phản hồi | Thay đổi |
|---|---|
| Đã tích xác nhận nhưng không điền được đơn | Còn dòng chưa rõ thì ô xác nhận mở ngay phần đối chiếu; xác nhận trong hộp thoại cập nhật cả dấu đã xem các dòng và xác nhận chung, không để hai trạng thái lệch nhau |
| Phần thẻ dòng chưa tách quá dài/thừa | Bỏ các thẻ đó khỏi màn chính, gom vào một nút đối chiếu. Nhãn cửa hàng và tiêu đề bảng đã biết không bị coi là mặt hàng lỗi. Bản OCR thứ hai giữ riêng, không sinh hàng loạt việc chặn chỉ vì chữ khác |
| Thông tin khách cần dễ rà soát hơn | Tách nhóm khách/chứng từ/hàng; gập công ty/MST/email, tìm khách trong hộp chọn. Hiện hồ sơ trùng SĐT và nút dùng tên trong hồ sơ để người dùng chủ động sửa tên OCR mất chữ/dấu |

## Luồng sử dụng

1. Chọn/chụp ảnh, kiểm tra tên/SĐT/địa chỉ; nếu đúng khách trùng SĐT, chọn hồ sơ và có thể bấm **Dùng tên trong hồ sơ**. App giữ chữ OCR gốc để đối chiếu, không tự sửa hồ sơ khách đã lưu.
2. Kiểm tra hạn trả/tổng/đã trả và từng mặt hàng. Thêm hàng còn thiếu, sửa dòng thiếu số lượng/giá. Tổng hàng hiện ngay để so với tổng chứng từ.
3. Nếu còn dòng chưa rõ, bấm **Đối chiếu dòng chưa rõ** hoặc tích ô xác nhận để mở phần này. Dòng là mặt hàng thì chuyển vào danh sách rồi nhập đúng các số; dòng đã được nhập ở trên/không phải hàng thì xác nhận rõ. Có nút xác nhận đã đối chiếu tất cả các dòng còn lại trong một lần.
4. Bấm **Điền vào đơn để kiểm tra**, xác nhận khách mới nếu cần/quyền cho phép. App chỉ tạo bản nháp đơn.
5. Ở màn tiếp theo kiểm tra lần cuối và xác nhận lưu. Chỉ bước này mới tạo đơn/công nợ; hồ sơ khách mới có thể đã được tạo riêng ở bước xác nhận trước.

## Giữ dữ liệu chưa chắc để xử lý

Chuỗi trong ảnh như `CA HÀNG: MINH AN` và `Mặt hàng | Ddn giá | Thành tin` được dùng làm ca kiểm thử phân biệt ngữ cảnh. Dòng `NƯớc mắm Nam Ngu | J4 5 6 | 52.000 d | 208.000 d` vẫn là dòng chưa rõ; không đoán J4 5 6 thành 4/456. Người dùng phải xem ảnh và nhập/xác nhận. Xác nhận gộp là hành động rõ của người dùng, không tự bỏ hàng ở nền. Đổi nội dung rà soát hủy xác nhận trước đó; API nghiệp vụ vẫn chặn nếu chưa xử lý dòng.

Chưa có ảnh hóa đơn gốc của lần quét trong ba screenshot, nên các ca mới tái hiện chữ quan sát được từ screenshot và luồng UI, cộng bộ ảnh OCR pixel có sẵn. Không tuyên bố đã tái quét chính xác hóa đơn gốc hay đọc đúng mọi mẫu. [Kết quả kiểm thử](KIEM_THU_V7_4.md).

Tài khoản/phân quyền, VietQR, danh mục, báo cáo, hủy khoản thu, phục hồi, thông báo và ESP32 được giữ; tài khoản user1/user2/user3 vẫn có mật khẩu 1 và phải được Admin phân công khách.

## Ảnh minh họa từ kiểm thử UI

Đây là dữ liệu tái hiện trong kiểm thử, không phải tái quét hóa đơn gốc.

![Rà soát tên theo hồ sơ](screenshots/v7.4/customer-review.png)

![Đối chiếu gộp các dòng chưa rõ](screenshots/v7.4/lines-dialog.png)
