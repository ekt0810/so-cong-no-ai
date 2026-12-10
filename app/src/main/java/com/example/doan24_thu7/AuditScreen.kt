package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.normalizeText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AuditScreen(vm:DebtViewModel) {
    if(!vm.isAdmin) { EmptyText("Chỉ quản lý được xem nhật ký toàn cửa hàng.");return }
    var query by remember { mutableStateOf("") }
    val rows=vm.audit.asReversed().filter { normalizeText(query) in normalizeText("${actionLabel(it.action)} ${it.action} ${it.detail} ${it.actor}") }
    LazyColumn(contentPadding=PaddingValues(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SectionTitle("Nhật ký hoạt động");Text("Lưu tối đa 5.000 thao tác gần nhất, gồm người thực hiện và thời gian.",color=TextMuted,fontSize=12.sp) }
        item { SearchField("Tìm người thực hiện, mã đơn hoặc thao tác",query) { query=it.take(120) } }
        if(rows.isEmpty()) item { EmptyText("Chưa có thao tác phù hợp.") }
        items(rows) { a -> AppCard {
            Text(actionLabel(a.action),fontWeight=FontWeight.Bold)
            Text(a.detail,fontSize=13.sp)
            Text(a.actor,color=Teal,fontSize=12.sp)
            Text(runCatching { Instant.parse(a.at).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) }.getOrDefault(a.at),color=TextMuted,fontSize=12.sp)
        } }
    }
}
fun actionLabel(value:String)=mapOf("SAVE_CUSTOMER" to "Lưu hồ sơ khách","SAVE_ORDER" to "Lưu đơn hàng","OCR_ORDER" to "Lưu đơn từ OCR",
    "PAYMENT" to "Ghi nhận thu tiền","SAVE_PRODUCT" to "Cập nhật danh mục","AI_REVIEW" to "Đã xem gợi ý AI","BANK_SETTINGS" to "Đổi tài khoản nhận tiền",
    "DEVICE_CONFIG" to "Cấu hình thiết bị","RESTORE_BACKUP" to "Khôi phục dữ liệu","RESET_DEMO" to "Đặt lại demo","APPLY_LIMIT" to "Áp dụng hạn mức",
    "DELETE_ORDER" to "Xóa đơn","DELETE_CUSTOMER" to "Xóa khách","VOID_PAYMENT" to "Hủy ghi nhận thu","IMPORT_CATALOG" to "Nhập danh mục CSV")[value] ?: value

@Composable
fun DeleteConfirmation(vm:DebtViewModel) {
    val customerId=vm.pendingDeleteCustomer;val orderId=vm.pendingDeleteOrder
    if(customerId==null && orderId==null) return
    val name=vm.customers.find { it.id==customerId }?.name ?: orderId.orEmpty()
    fun dismiss() { vm.pendingDeleteCustomer=null;vm.pendingDeleteOrder=null }
    AlertDialog(onDismissRequest={dismiss()},title={Text("Xác nhận xóa")},text={Text("Xóa $name? Khách có giao dịch hoặc đơn có thanh toán sẽ được giữ để bảo toàn lịch sử.")},
        confirmButton={TextButton(onClick={dismiss();vm.submit { if(customerId!=null) vm.deleteCustomer(customerId) else if(orderId!=null) vm.deleteOrder(orderId) }}) { Text("Xác nhận xóa",color=Rose) }},
        dismissButton={TextButton(onClick={dismiss()}) { Text("Giữ lại") }})
}
