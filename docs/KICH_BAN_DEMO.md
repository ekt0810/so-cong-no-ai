# Kịch bản trình diễn phần AI

## Chuẩn bị

Cài APK hoặc Run từ Android Studio. Tài khoản quản lý `admin1@gmail.com`, mật khẩu `190305`; nhân viên `nv1@gmail.com`, cùng mật khẩu. Lần đầu app có năm khách và lịch sử giả định được gắn nhãn minh họa. Trong tab OCR đã có nút Quét hóa đơn mẫu và Thử ảnh chữ viết tay; không cần chép ảnh vào điện thoại. Nếu thử gửi/chuyển tiền, thay tài khoản ngân hàng bằng tài khoản được phép sử dụng và tự kiểm tra người nhận; demo chức năng không cần gửi tin hay chuyển tiền.

Nút Quét hóa đơn mẫu tạo hạn sau ngày hiện tại 10 ngày. Ảnh tĩnh ở thư mục samples vẫn giữ ngày 20/11/2026; nếu dùng ảnh đó phải kiểm tra ngày. Trước buổi demo, quản lý có thể xuất JSON và đặt lại bộ demo ở Cài đặt.

## 1 Chấm điểm và dự báo khoảng hai phút

1. Đăng nhập quản lý, mở Trợ lý AI.
2. Chọn Nguyễn Văn Hùng rồi Phạm Minh Tuấn để so sánh lịch sử thường trả trễ và lịch sử đúng hạn trong dữ liệu demo.
3. Chỉ rõ điểm 0–100, phần trăm thử nghiệm, nhóm rủi ro và số đơn có lịch sử đủ.
4. Mở cơ sở đánh giá, giải thích tỷ lệ trễ, ngày trễ, dư nợ quá hạn, sử dụng hạn mức, độ dày lịch sử.

Nội dung nói: “Em dùng hồi quy logistic chạy ngay trên Android. Vì chưa có dữ liệu lịch sử thật, mô hình hiện học bằng dữ liệu tổng hợp, nên em ghi rõ là thử nghiệm. Những yếu tố được giải thích từ sổ giao dịch; em không dùng tên hay số điện thoại để chấm điểm.”

## 2 Gợi ý hạn mức khoảng một phút

1. Xem hạn mức đang áp dụng và hạn mức đề xuất của khách.
2. Giải thích tiền đã thu 90 ngày chia ba, nhân hệ số rủi ro và trừ dư nợ để tính khả năng cho thêm.
3. Bấm Xem và áp dụng gợi ý; chỉ ra hộp xác nhận và nhật ký sau khi áp dụng.
4. Nếu cần, đăng nhập nhân viên để chứng minh không có quyền áp dụng hoặc đổi tài khoản nhận tiền.

Nội dung nói: “Gợi ý chưa tự thay đổi chính sách của cửa hàng. Quản lý chịu trách nhiệm xác nhận và thao tác được ghi lại.”

## 3 Nhắc nợ và VietQR khoảng hai phút

1. Vào Soạn nhắc nợ & VietQR → Cài đặt → tìm ngân hàng, nhập thông tin nhận tiền đã được phép sử dụng rồi lưu.
2. Quay về tab Nhắc nợ, chọn khách còn nợ.
3. Xem QR và kiểm tra số tiền bằng phần còn lại, không phải tổng đơn ban đầu.
4. Đổi giọng văn, sửa nội dung; chọn Sao chép hoặc mở bảng chia sẻ rồi hủy để tránh gửi nhầm.
5. Với khách đã tất toán, chứng minh không còn QR thu nợ.

Nội dung nói: “Mã QR được tạo cục bộ, không phải ảnh trang trí. Việc tạo QR không chứng minh tiền đã về; thu ngân ghi nhận thanh toán riêng. Nội dung nhắc nợ là mẫu có ngữ cảnh, chưa dùng LLM.”

## 4 OCR và tự điền khoảng ba phút

1. Mở Quét OCR, bấm Quét hóa đơn mẫu. Ứng dụng tạo ảnh và chạy PP-OCRv6 thật. Có thể tắt Wi-Fi/dữ liệu di động để chứng minh chạy offline.
2. Chờ OCR thật trả văn bản. Đối chiếu ảnh với tên, số điện thoại, tổng và hạn trả.
3. Chỉ ra cảnh báo nếu không tách được mặt hàng: app dùng tổng tạm thời và vẫn yêu cầu kiểm tra.
4. Chọn đúng hồ sơ, đánh dấu đã đối chiếu và Điền vào đơn để kiểm tra.
5. Xác nhận tổng 3.850.000 đồng, đã trả 500.000 đồng, còn 3.350.000 đồng. Sửa mô tả hàng nếu cần.
6. Trước khi đánh dấu đã kiểm tra, nút lưu bị vô hiệu. Đánh dấu rồi lưu.
7. Mở đơn vừa lưu để chứng minh đã tạo đúng số nợ. Thử cùng văn bản một lần nữa để thấy chặn trùng.

Nội dung nói: “OCR là bước nhận diện, parser là bước cấu trúc dữ liệu. Hai bước này có thể sai, nên đơn chưa được ghi khi vừa quét xong. Không nhận ra thì app báo thiếu, không thay bằng kết quả mẫu.”

Nếu không có ảnh, có thể dán mẫu văn bản trong README để minh họa riêng bước parser/điền đơn; phải nói rõ đây là kiểm tra văn bản, không gọi nó là demo OCR ảnh.

## 5 Chữ viết tay nâng cao và IoT khoảng một phút

Bấm Thử ảnh chữ viết tay: chế độ tự chuyển sang VietOCR tiếng Việt, nhận diện dòng “Bản chất của thành công” từ ảnh thật. Giải thích đây là mẫu công khai, không phải chứng từ bán hàng; parser phải cảnh báo thiếu số tiền/hạn trả và không tự tạo đơn. Có thể chọn ảnh sổ nợ của nhóm ở chế độ Viết tay tiếng Việt và đối chiếu kết quả.

Nói rõ: “Mô hình OCR là pretrained mã nguồn mở; em tích hợp suy luận, tiền xử lý và luồng kiểm tra. Mô hình không cần mạng nhưng có thể sai dấu hoặc số, nên không bỏ bước xác nhận.” Cloud là lựa chọn bổ sung, không cần cấu hình trong buổi demo.

Trên màn chấm điểm, tạo cảnh báo sớm và sao chép/xuất JSON cho nhóm IoT. Giải thích `simulation: true` và việc nhóm IoT cần triển khai transport/ACK để điều khiển đèn OLED/còi thật.

## Câu hỏi thường gặp khi bảo vệ

**Vì sao không chấm điểm cố định như bản đầu?** Điểm cố định không phản ánh khi khách thanh toán thêm hoặc phát sinh trễ hạn. Engine tính lại theo dữ liệu giao dịch hiện tại.

**Vì sao chọn logistic?** Mô hình nhỏ, chạy offline, dễ kiểm tra đặc trưng và tái lập huấn luyện; phù hợp minh họa pipeline khi chưa có dữ liệu lớn. Chưa thể kết luận nó tốt nhất cho dữ liệu thực.

**Accuracy 69,4% có tốt không?** Đó chỉ là kết quả trên bộ dữ liệu tự sinh, không chứng minh chất lượng thực tế. Cần thêm dữ liệu, đối chiếu baseline, AUC, recall, calibration và chi phí báo nhầm/bỏ sót.

**OCR chữ viết tay chính xác bao nhiêu?** Bốn dòng công khai dùng kiểm tra tích hợp có số lỗi và CER chi tiết ở KIEM_THU.md. Tập này rất nhỏ, đã được dùng khi chọn tiền xử lý nên không phải benchmark độc lập; không suy ra độ chính xác trên mọi hóa đơn hay sổ nợ. Chứng từ thực cần đánh giá riêng và luôn có người xác nhận.

**VietQR đã nối ngân hàng chưa?** Đã tạo QR mang dữ liệu chuyển khoản và đọc lại thành công bằng bộ giải mã; chưa có kết nối nhận giao dịch, webhook hay tự xác nhận thanh toán.

**Nhân viên có thể tự đổi hạn mức không?** Không. ViewModel kiểm tra vai trò khi áp dụng, kể cả bỏ qua nút trên giao diện.

**Mất mạng có chạy được không?** Chấm điểm, gợi ý, bản nháp, QR, lưu dữ liệu và OCR bundled chạy trên thiết bị. Gateway chữ viết tay, mở Quick Link và gửi qua ứng dụng ngoài cần kết nối phù hợp.
