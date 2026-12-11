# Kiểm chứng 7.4-OCR-Fix

Version code 13, schema 4. Môi trường Windows/JDK 25/SDK 37, giả lập Android 37.2 x86_64.

## Kết quả

- Toàn bộ **159 unit tests đạt**, không lỗi/bỏ qua. Bảy bài mới tái hiện nhãn cửa hàng/tiêu đề méo chữ, nội dung chưa hiểu lẫn giữa nhãn cột, số lượng chưa rõ, bản OCR thứ hai, xác nhận gộp/snapshot cũ, chuyển dòng không đoán số/không thêm lặp và sửa tên theo hồ sơ có hành động rõ.
- Toàn bộ **67 Android tests đạt**. Nhóm InvoiceReviewUiTest có 3 bài: sửa dòng chưa tách rồi xác nhận lưu cuối, tên lỗi/metadata trong screenshot không chặn bản nháp, xác nhận chung mở hộp đối chiếu và chỉ điền bản nháp sau khi xác nhận rõ. Các bài nền danh mục, báo cáo, QR, phục hồi, phân quyền và mock LAN vẫn chạy.
- Build APK/AndroidTest thành công. Lint không Error/Fatal, 40 Warning và 1 Hint.
- Chữ ký APK khớp bản 7.3.1 và các bản trước; APK ARM64 có versionName 7.4-OCR-Fix. Chưa thử trên điện thoại ARM64 vật lý.

Bằng chứng ở [evidence/v7.4](evidence/v7.4/): unit XML, build/lint, Android và chứng thư. Bộ UI rà soát còn được chạy lại để xác nhận ảnh minh họa; không cộng lượt lặp vào tổng số bài.

## Cách tái hiện từ ảnh phản hồi

| Chuỗi/tình huống | Kết quả mong đợi đã kiểm tra |
|---|---|
| CA HÀNG: MINH AN | Ngữ cảnh cửa hàng, giữ trong chữ gốc, không tạo việc chặn mặt hàng |
| Mặt hàng / Ddn giá / Thành tin | Nhận là tiêu đề bảng nếu chỉ có các nhãn đã biết, không đưa vào hàng lỗi |
| NƯớc mắm Nam Ngu / J4 5 6 / 52.000 d / 208.000 d | Giữ dòng cần đối chiếu; không đoán số lượng |
| Dng Quc Bo + SĐT 0918776554 | Hiện hồ sơ trùng SĐT; người dùng bấm dùng tên hồ sơ mới sửa thành Đặng Quốc Bảo, chữ OCR gốc được giữ |
| Tích xác nhận khi còn dòng chưa rõ | Mở hộp đối chiếu ngay; cần hành động xác nhận trong hộp, không âm thầm bỏ dòng |
| Điền vào đơn để kiểm tra | Chưa tăng số đơn/công nợ; vẫn phải xác nhận lưu ở màn sau |
| Bản nháp đổi sau lúc mở đối chiếu | Không nhận xác nhận snapshot cũ |

Nhóm sáu bố cục ảnh pixel và viết tay có sẵn vẫn chạy trong bộ Android. Chưa có ảnh hóa đơn gốc trong phản hồi này; không tuyên bố đã chạy lại chính hóa đơn đó hoặc nâng độ đúng mọi ảnh.

## Gói bàn giao

APK ARM64 175035673 byte. SHA256 `44f002b0e6ddd1019fdf2d6b0f5091c47ced455d771302de67b347d8018544ef`; file Downloads khớp gói phát hành. Đây vẫn là APK debug đồ án, tài khoản cố định và dữ liệu cục bộ. Không thực hiện giao dịch ngân hàng hoặc thử mạch ESP32 vật lý.
