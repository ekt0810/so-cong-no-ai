package com.example.doan24_thu7

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight

@Composable
fun PermissionsScreen(vm:DebtViewModel) {
    Page {
        SectionTitle("Tài khoản và phân quyền")
        AppCard {
            Text(vm.currentUser?.name.orEmpty(),fontWeight=FontWeight.Bold)
            Text(vm.currentUser?.email.orEmpty())
            Text("Vai trò: ${AccessPolicy.label(vm.currentUser?.role)}",color=Teal)
            Text("Vai trò được xác định khi đăng nhập; không tự chuyển sang Admin trong giao diện.")
        }
        Text("Khách trong phạm vi: ${vm.customers.size} · Đơn hàng: ${vm.orders.size}",color=TextMuted)
        SectionTitle("Quyền Admin")
        AppCard {
            Text("Quản lý hồ sơ và phân công khách hàng; sửa/xóa đơn; hủy khoản thu có lý do; cấu hình VietQR, hạn mức, danh mục và thiết bị.")
            Text("Xem nhật ký, xuất/khôi phục sổ và đặt lại dữ liệu minh họa.")
        }
        SectionTitle("Quyền Người dùng")
        AppCard {
            Text("Chỉ xem khách, đơn, công nợ và khoản thu được Admin phân công. Có thể OCR/rà soát, tạo đơn và ghi nhận thực thu cho các khách này; dùng VietQR đã cấu hình.")
            Text("Không thay tài khoản nhận tiền, sửa danh mục/hạn mức, hủy khoản thu, xóa dữ liệu hoặc phục hồi toàn bộ sổ.")
        }
        if(vm.isAdmin) {
            SectionTitle("Tài khoản đồ án")
            vm.accounts.forEach { account -> AppCard {
                Text(account.name,fontWeight=FontWeight.Bold)
                Text(account.email)
                Text(AccessPolicy.label(account.role))
            } }
        }
        Text("Các tài khoản hiện tại là tài khoản demo cố định, chưa có máy chủ xác thực và quản trị tài khoản trực tuyến.",color=TextMuted)
    }
}
