# Sổ Công Nợ AI 7.0 — hoàn thiện quy trình đối chiếu và phục hồi

Version code 8, ngày 05/12/2026. Giữ các chức năng AI, OCR, IoT, báo cáo, thông báo và danh mục của v6. Bản gốc trong Downloads và các gói v5/v6 không thay đổi.

## Những phần được bổ sung

| Phần | Cách hoạt động |
|---|---|
| Hủy khoản thu nhập nhầm | Chỉ quản lý; bắt buộc lý do 5–500 ký tự, xem lại số tiền/khách/đơn rồi xác nhận. Giữ phiếu cũ, ghi thời điểm/người/lý do hủy. Dư nợ tăng tương ứng; không chuyển hay hoàn tiền ngân hàng. |
| Phiếu thu PDF/CSV | Mở lịch sử thu của đơn, mở một khoản rồi xuất. Phiếu đã hủy có tiêu đề/trạng thái rõ ràng. Đây là chứng từ nội bộ từ sổ, không phải hóa đơn thuế hay xác nhận của ngân hàng. |
| Đối chiếu từng khách | Hồ sơ công nợ → Đối chiếu công nợ của khách: xuất bảng tất cả đơn và lịch sử thu/hủy thu. Số dư là hiện tại, ngày cũ thiếu được ghi Chưa rõ. |
| Nhập danh mục hàng loạt | Chọn CSV UTF-8 hoặc dán nội dung, xem trước, chọn có cập nhật SKU đã có hay không, xác nhận rồi nhập một lần. Nếu có lỗi/conflict thì không nhập một phần. |
| Bản lưu trước lần ghi | Trước khi ghi sổ mới, giữ một phiên bản sổ hợp lệ cũ trong máy. Quản lý có thể xem trước và xác nhận phục hồi. |
| Phục hồi sổ hỏng | Không tạo demo để thay sổ hỏng/thiếu khi còn bản lưu trước. Cho phép quản lý phục hồi từ bản trước hoặc JSON đã xuất; giữ bản lỗi riêng trong bộ nhớ ứng dụng trước khi thay thế. |
| Nhật ký và thiết bị | Tìm nhật ký bằng cả tên thao tác tiếng Việt; màn thiết bị phân biệt rõ trạng thái mô phỏng với ACK LAN thật. |

## Thử nhanh

1. Cài một APK v7, đăng nhập `admin1@gmail.com` / `190305`.
2. Danh mục mặt hàng → **Nhập / xuất danh mục CSV** → **Điền mẫu CSV** → **Xem trước CSV**. Kiểm tra hai hàng, tích xác nhận, nhập. Nếu SKU đã tồn tại, kiểm tra trước khi bật cập nhật SKU.
3. Tạo đơn → trợ lý mặt hàng → `XM01 | 2`. Giá lấy từ SKU đã nhập; đối chiếu trước khi thêm và lưu.
4. Mở đơn có khoản thu → mở dòng lịch sử → xuất PDF phiếu thu. Thử **Hủy ghi nhận khoản thu**, ghi lý do như “Nhập trùng chứng từ”, xác nhận. Phiếu vẫn còn với trạng thái ĐÃ HỦY; dư nợ và báo cáo cập nhật.
5. Mở hồ sơ khách → **Đối chiếu công nợ của khách** → xuất bảng đơn hoặc lịch sử thu/hủy.
6. Cài đặt → **Dữ liệu và buổi demo** → **Xem bản lưu trước lần ghi gần nhất**. Xem số khách/đơn/mặt hàng/dư nợ; bấm Hủy nếu chỉ muốn kiểm tra. Xác nhận sẽ thay toàn bộ sổ bằng bản đó.

## CSV danh mục

Sáu cột, giữ tên cột; hỗ trợ dấu phẩy hoặc dấu chấm phẩy, UTF-8 có/không BOM, ô có dấu ngoặc kép/xuống dòng:

```csv
sku,name,unit,unitPrice,aliases,active
XM01,Xi măng,bao,90000,ximang,true
G01,Gạch,viên,1500,gach,true
```

- Giá là VND; `active` nhận true/false hoặc 1/0. Có thể dùng định dạng tiền được app hỗ trợ như 90k.
- SKU không trùng trong tệp; nhập tối đa 1 MB, 5.000 dòng mặt hàng. Giá phải dương. Thông báo lỗi có dòng tương ứng khi phù hợp.
- Cập nhật SKU giữ mã nội bộ; không đổi giá/số lượng của đơn đã lưu và không xóa các mặt hàng ngoài tệp.
- CSV xuất có bảo vệ ô giống công thức; tên bắt đầu bằng =, +, -, @ có thể được thêm dấu nháy. Kiểm tra ô này nếu nhập ngược lại.

## Dữ liệu và giới hạn

- JSON schema **4** lưu thông tin hủy; đọc được schema 1/2/3. Bản v6 trở về trước không đọc được schema 4, nên xuất/giữ riêng bản sao lưu cũ trước khi nâng cấp.
- Hủy ghi nhận là sửa khoản đã nhập sai; không phải nghiệp vụ hoàn tiền hàng bán. Tổng thu theo ngày loại các khoản đã bị hủy dựa trên trạng thái hiện tại; không phải báo cáo kế toán đóng kỳ bất biến.
- AI tín nhiệm và tiền thu 90 ngày không tính khoản đã hủy; việc hủy tất toán có thể kích hoạt lại LED/cảnh báo khi nợ đến hạn.
- Trước khi hủy/nhập CSV/khôi phục, app kiểm tra sổ có thay đổi kể từ lúc xem trước không. Nếu thay đổi, cần xem lại rồi xác nhận mới.
- Chỉ có **một** bản trước lần ghi gần nhất; mỗi thay đổi tiếp theo thay bản này. Nó nằm trong máy, không bảo vệ khỏi mất máy/gỡ app, nên vẫn cần xuất JSON ra vị trí riêng.
- Bản lỗi được giữ dưới tên `debt-damaged-<UUID>.json` trong files riêng của app. Nếu không thể giữ bản lỗi (hết dung lượng/quyền truy cập), app không tiếp tục ghi đè. Khi cả sổ và bản trước đều hỏng, cần JSON sao lưu bên ngoài.
- Ứng dụng vẫn dùng tài khoản demo cố định và dữ liệu cục bộ. Chưa có xác thực máy chủ/đồng bộ đa điện thoại. Không tự gửi tin nhắn, publish, deploy hay push.
- Firmware/LAN giữ nguyên từ v6: đã biên dịch và thử giao thức bằng mock; chưa thử mạch ESP32/điện thoại ARM64 vật lý.

Mã mới: `PaymentHistoryPanel.kt`, `CustomerStatementPanel.kt`, `reports/CustomerLedgerReports.kt`, `CatalogTransferPanel.kt`, `catalog/CatalogCsv.kt`, `data/LocalDebtRepository.kt`. Kết quả chạy thực tế ở `KIEM_THU_V7.md`.
