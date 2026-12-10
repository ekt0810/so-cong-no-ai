package com.example.doan24_thu7

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.*
import java.time.LocalDate

@Composable
fun OperationsSummary(vm:DebtViewModel) {
    val todayPaid=vm.payments.filter { !it.isVoided && it.paidOn==DebtDates.display(vm.today) }.sumOf { it.amount }
    AppCard {
        Text("Hoạt động hôm nay",fontWeight=FontWeight.Bold)
        Text("Đã thu: ${vnd(todayPaid)}",color=Teal)
        Text("${vm.orders.count { it.createdOn==DebtDates.display(vm.today) }} đơn mới · ${vm.orders.count { it.remaining>0 && it.daysOverdue==0 }} đơn đến hạn",color=TextMuted,fontSize=13.sp)
        OutlinedButton(onClick={vm.open(Screen.CATALOG)},modifier=Modifier.fillMaxWidth()) { Text("Danh mục mặt hàng") }
    }
}
@Composable
fun DebtAgingPanel(vm:DebtViewModel) {
    val buckets=remember(vm.dataRevision,vm.today) { LedgerAnalytics.aging(vm.orders,vm.today) }
    DisclosureCard("Phân tích tuổi nợ","Phân nhóm khoản còn nợ theo số ngày quá hạn") {
        val total=buckets.sumOf { it.amount }
        buckets.forEachIndexed { index,b->
            Text("${b.label} · ${b.count} đơn",fontSize=13.sp)
            Text(vnd(b.amount),fontWeight=FontWeight.Bold,color=if(index>=2) Rose else Teal)
            LinearProgressIndicator(progress={if(total==0L) 0f else b.amount.toFloat()/total},modifier=Modifier.fillMaxWidth(),color=if(index>=2) Rose else Teal)
        }
    }
}
@Composable
fun QuickDateRanges(today:LocalDate,onPick:(LocalDate,LocalDate)->Unit) {
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        TextButton(onClick={onPick(today,today)}) { Text("Hôm nay",fontSize=12.sp) }
        TextButton(onClick={onPick(today.minusDays(6),today)}) { Text("7 ngày",fontSize=12.sp) }
        TextButton(onClick={onPick(today.withDayOfMonth(1),today)}) { Text("Tháng này",fontSize=12.sp) }
    }
}
@Composable
fun CashFlowPanel(vm:DebtViewModel) {
    var from by remember { mutableStateOf(DebtDates.display(vm.today.withDayOfMonth(1))) };var to by remember { mutableStateOf(DebtDates.display(vm.today)) }
    DisclosureCard("Báo cáo thu tiền","Từng khoản đã ghi nhận theo ngày thanh toán") {
        QuickDateRanges(vm.today) { a,b->from=DebtDates.display(a);to=DebtDates.display(b) }
        AppField("Thu từ ngày dd/MM/yyyy",from) { from=it.take(10) };AppField("Thu đến ngày dd/MM/yyyy",to) { to=it.take(10) }
        val result=remember(from,to,vm.dataRevision,vm.currentUser?.email) { runCatching {
            val a=DebtDates.parse(from) ?: error("Ngày bắt đầu không hợp lệ");val b=DebtDates.parse(to) ?: error("Ngày kết thúc không hợp lệ")
            LedgerAnalytics.cash(a,b,vm.orders,vm.payments,if(vm.isAdmin) vm.customers.toList() else vm.personalCustomers())
        } }
        val report=result.getOrNull()
        if(report==null) Text(result.exceptionOrNull()?.message.orEmpty(),color=Rose)
        else {
            Text("Đã thu ${vnd(report.total)} · ${report.entries.size} khoản",fontWeight=FontWeight.Bold,color=Teal)
            Text("Loại khoản đã hủy theo trạng thái hiện tại. ${report.voidedCount} khoản hủy có ngày thu trong kỳ.",fontSize=12.sp,color=TextMuted)
            if(report.unknownDateAmount>0) Text("${vnd(report.unknownDateAmount)} thu cũ thiếu ngày; không đưa vào kỳ báo cáo.",color=Amber,fontSize=12.sp)
            report.byDay.entries.toList().takeLast(7).forEach { (day,amount)->Text("$day: ${vnd(amount)}",fontSize=13.sp) }
            val table=ExportTable("BÁO CÁO THU TIỀN","$from - $to · ${report.entries.size} khoản · ${vnd(report.total)}",
                listOf("Ngày thu","Mã đơn","Khách hàng","Số tiền VND","Người thu","Ghi chú"),
                report.entries.map { listOf(it.date,it.orderId,it.customer,it.amount.toString(),it.actor,it.note) },
                "Xuất bởi ${vm.currentUser?.email} · Chỉ các khoản thu đã được ghi vào sổ.")
            TableExportButtons(vm,table,"Thu-tien-${from.replace('/','-')}-${to.replace('/','-')}")
        }
    }
}

@Composable
fun TableExportButtons(vm:DebtViewModel,table:ExportTable,name:String,pdfEnabled:Boolean=true) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var pending by remember { mutableStateOf<ExportTable?>(null) };var owner by remember { mutableStateOf(0L) };var busy by remember { mutableStateOf(false) }
    fun write(uri:android.net.Uri?,pdf:Boolean) {
        val captured=pending;pending=null
        if(uri==null || captured==null || vm.sessionId!=owner || !vm.isLoggedIn) return
        busy=true;scope.launch {
            try { withContext(Dispatchers.IO) { requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use { if(pdf) TableExporter.pdf(captured,it) else it.write(TableExporter.csv(captured)) } };vm.toast("Đã lưu ${if(pdf) "PDF" else "CSV"}") }
            catch(e:CancellationException) { throw e } catch(e:Exception) { vm.toast("Không lưu được báo cáo. Kiểm tra vị trí lưu và thử lại.") } finally { busy=false }
        }
    }
    val csv=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { write(it,false) }
    val pdf=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { write(it,true) }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={pending=table;owner=vm.sessionId;csv.launch("$name.csv")},enabled=!busy && pending==null,modifier=Modifier.weight(1f)) { Text("Xuất CSV") }
        if(pdfEnabled) OutlinedButton(onClick={pending=table;owner=vm.sessionId;pdf.launch("$name.pdf")},enabled=!busy && pending==null && table.rows.size<=5000,modifier=Modifier.weight(1f)) { Text("Xuất PDF") }
    }
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
}
