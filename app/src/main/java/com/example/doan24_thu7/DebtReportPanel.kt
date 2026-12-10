package com.example.doan24_thu7

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.DebtDates
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.*
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DebtReportPanel(vm:DebtViewModel) {
    var from by remember { mutableStateOf(DebtDates.display(vm.today.withDayOfMonth(1))) }
    var to by remember { mutableStateOf(DebtDates.display(vm.today)) }
    var basis by remember { mutableStateOf(ReportDateBasis.DUE) }
    var includeSettled by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<DebtReport?>(null) }
    var busy by remember { mutableStateOf(false) }
    var customerQuery by remember { mutableStateOf("") };var owner by remember { mutableLongStateOf(0L) }
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val report=pending;pending=null
        if(uri!=null && report!=null && vm.currentUser?.email==report.actor && vm.sessionId==owner) {
            busy=true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri,"wt")?.use { DebtPdfWriter.write(report,it) }
                            ?: error("Không mở được tệp đích")
                    }
                    vm.toast("Đã xuất PDF ${report.rows.size} đơn hàng.")
                } catch(e:CancellationException) { throw e }
                  catch(e:Exception) { vm.toast("Không lưu được PDF. Kiểm tra vị trí lưu và dung lượng rồi thử lại.") }
                finally { busy=false }
            }
        }
    }
    DisclosureCard("Xuất công nợ theo ngày","Chọn ngày, xem tổng và lưu PDF") {
        Text("Lọc theo hạn thanh toán hoặc ngày tạo đơn. Số đã thu và số còn nợ là số dư hiện tại, không phải số dư tại ngày quá khứ.",fontSize=12.sp,color=TextMuted)
        ReportDateBasis.entries.forEach { option -> FilterChip(basis==option,{basis=option},label={Text(option.label)}) }
        QuickDateRanges(vm.today) { a,b->from=DebtDates.display(a);to=DebtDates.display(b) }
        AppField("Lọc khách hoặc công ty",customerQuery) { customerQuery=it.take(100) }
        AppField("Từ ngày dd/MM/yyyy",from) { from=it.take(10) }
        AppField("Đến ngày dd/MM/yyyy",to) { to=it.take(10) }
        Row { Checkbox(includeSettled,{includeSettled=it});Text("Bao gồm đơn đã tất toán",Modifier.padding(top=12.dp)) }
        val report=remember(from,to,basis,includeSettled,customerQuery,vm.dataRevision,vm.currentUser?.email) {
            runCatching {
                val start=DebtDates.parse(from) ?: error("Ngày bắt đầu chưa hợp lệ.")
                val end=DebtDates.parse(to) ?: error("Ngày kết thúc chưa hợp lệ.")
                val people=(if(vm.isAdmin) vm.customers.toList() else vm.personalCustomers()).filter {
                    com.example.doan24_thu7.ai.normalizeText(customerQuery.trim()) in com.example.doan24_thu7.ai.normalizeText(it.name+" "+it.company+" "+it.phone)
                }
                DebtReports.build(ReportQuery(start,end,basis,includeSettled),vm.orders,people,vm.bank.shopName,vm.currentUser!!.email,
                    (if(vm.isAdmin) "Toàn cửa hàng" else "Khách được phân công")+if(customerQuery.isNotBlank()) " · Lọc: $customerQuery" else "",
                    ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")))
            }
        }
        val preview=report.getOrNull()
        if(preview!=null) {
            Text("${preview.rows.size} đơn · Còn nợ ${vnd(preview.remaining)}")
            Text("Đã thu ${vnd(preview.paid)} · Tổng ${vnd(preview.total)}",fontSize=12.sp,color=TextMuted)
            if(preview.unknownDates>0) Text("${preview.unknownDates} đơn cũ chưa có ngày tạo; không đoán ngày để đưa vào báo cáo.",color=Amber,fontSize=12.sp)
            Text(preview.scope,fontSize=12.sp,color=TextMuted)
        } else Text(report.exceptionOrNull()?.message.orEmpty(),color=Rose,fontSize=12.sp)
        Button(onClick={
            owner=vm.sessionId
            pending=preview?.copy(exportedAt=ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")))
            launcher.launch("Cong-no-${from.replace('/','-')}-${to.replace('/','-')}.pdf")
        },enabled=preview!=null && !busy && pending==null,modifier=Modifier.fillMaxWidth()) { Text(if(busy) "Đang xuất PDF…" else "Lưu báo cáo PDF") }
        if(preview!=null) TableExportButtons(vm,ExportTable("Công nợ",preview.scope,
            listOf("Mã đơn","Khách hàng","Công ty","Điện thoại","Ngày lọc","Tổng VND","Đã thu VND","Còn nợ VND"),
            preview.rows.map { listOf(it.orderId,it.customer,it.company,it.phone,it.date,it.total.toString(),it.paid.toString(),it.remaining.toString()) },"Số dư tại lúc xuất"),
            "Cong-no-${from.replace('/','-')}-${to.replace('/','-')}",false)
    }
}
