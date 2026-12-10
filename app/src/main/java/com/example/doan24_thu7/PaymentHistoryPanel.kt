package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.PaymentRecord
import com.example.doan24_thu7.reports.CustomerLedgerReports

private data class VoidRequest(val payment:PaymentRecord,val revision:Int)
@Composable
fun PaymentHistoryPanel(vm:DebtViewModel,o:Order) {
    var count by remember(o.id) { mutableIntStateOf(20) }
    var pending by remember(o.id,vm.sessionId) { mutableStateOf<VoidRequest?>(null) }
    var reason by remember { mutableStateOf("") }
    val rows=vm.payments.filter { it.orderId==o.id }.asReversed()
    if(rows.isEmpty()) Text("Chưa ghi nhận khoản thu.",fontSize=13.sp,color=TextMuted)
    rows.take(count).forEach { p -> key(p.id) {
        DisclosureCard("${p.paidOn ?: "Chưa rõ ngày"} · ${vnd(p.amount)}",if(p.isVoided) "ĐÃ HỦY · mở xem lý do" else "${p.note} · chi tiết / phiếu thu") {
            Text("Mã phiếu: ${p.id}",fontSize=12.sp)
            Text("Người ghi: ${p.actor.ifBlank { "Chưa rõ" }}",fontSize=12.sp,color=TextMuted)
            if(p.isVoided) {
                Text("Đã hủy: ${p.voidReason}",color=Rose,fontSize=13.sp)
                Text("${p.voidedBy} · ${p.voidedAt}",fontSize=12.sp,color=TextMuted)
            }
            vm.customers.find { it.id==o.customerId }?.let { c ->
                TableExportButtons(vm,CustomerLedgerReports.receipt(p,o,c,vm.bank.shopName),"Phieu-thu-${p.id}")
            }
            if(vm.isAdmin && !p.isVoided) OutlinedButton(onClick={pending=VoidRequest(p,vm.dataRevision);reason=""}) { Text("Hủy ghi nhận khoản thu",color=Rose) }
        }
    } }
    if(rows.size>count) TextButton(onClick={count+=20}) { Text("Hiện thêm khoản thu (${minOf(count,rows.size)}/${rows.size})") }
    pending?.let { request -> AlertDialog(onDismissRequest={pending=null},title={Text("Hủy khoản thu nhập nhầm")},
        text={Column {
            Text("Đơn ${o.id}\nKhách ${o.customerName}\nSố tiền ${vnd(request.payment.amount)}\nDư nợ sẽ tăng tương ứng. Giữ nguyên phiếu cũ và lưu người/lý do hủy. Thao tác này không chuyển hay hoàn tiền qua ngân hàng.",fontSize=13.sp)
            AppField("Lý do hủy (5–500 ký tự)",reason) { reason=it.take(500) }
        }},
        confirmButton={TextButton(onClick={val r=reason;pending=null;vm.submit { vm.voidPayment(request.payment.id,r,request.revision) }},enabled=reason.trim().length>=5) { Text("Xác nhận hủy ghi nhận",color=Rose) }},
        dismissButton={TextButton(onClick={pending=null}) { Text("Giữ khoản thu") }}) }
}
