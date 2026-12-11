# Kiểm chứng 7.3.1-Users

Windows/JDK 25/SDK 37, giả lập Android 37.2 x86_64. Version code 12, schema 4.

- Toàn bộ 152 unit tests đạt. Ba bài bổ sung xác nhận cả ba tên đăng nhập/mật khẩu 1 chỉ có quyền Người dùng, từ chối mật khẩu sai và Admin phân công khách cho user3 được lưu/đọc lại đúng phạm vi.
- Chạy 7 kiểm thử Android liên quan: RolePermissionsUiTest (4), MainFlowTest (1), DesignNavigationTest (2), đều đạt. Bài mới nhập cả user1/user2/user3 với mật khẩu 1 qua giao diện đăng nhập và xác nhận vai trò Người dùng. Đây là kiểm thử chọn lọc cho bản vá; không chạy lại toàn bộ 64 bài Android của bản 7.3.
- Build APK và AndroidTest thành công. APK ARM64 version 7.3.1-Users, chữ ký khớp các bản trước; chưa thử trên điện thoại ARM64 vật lý.

Bằng chứng trong [evidence/v7.3.1](evidence/v7.3.1/): unit XML, build, Android và chứng thư. APK SHA256: `8451e052aaf5ce52f0360a570364c109b500dc097cc1b975e0fe794bbbbbc1d5`, 174448556 byte. Bản Downloads có cùng SHA256.

Không đổi dữ liệu/người phụ trách cũ. Tài khoản mới mặc định không có khách; Admin phải phân công. Đây vẫn là tài khoản demo cục bộ.
