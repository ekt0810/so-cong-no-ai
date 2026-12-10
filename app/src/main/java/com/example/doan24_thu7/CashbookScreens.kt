package com.example.doan24_thu7

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.doan24_thu7.ai.*
import java.io.OutputStream
import kotlinx.coroutines.*

@Composable
private fun SaveDocumentButton(vm: DebtViewModel, label: String, type: String, filename: String,
                               enabled: Boolean = true, write: (OutputStream) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var writing by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(type)) { uri ->
        if (uri != null && enabled && vm.isLoggedIn) {
            writing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openOutputStream(uri,"wt")).use(write)
                    }
                    vm.toast("Đã lưu tệp")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { vm.toast("Không ghi được tệp. Hãy chọn lại nơi lưu.") }
                finally { writing = false }
            }
        }
    }
    OutlinedButton(onClick={launcher.launch(filename)},enabled=enabled && !writing) {
        Text(if (writing) "Đang lưu…" else label)
    }
}

@Composable
private fun ReceiptLine(row: ReceiptRow, onClick: () -> Unit) {
    AppCard(onClick=onClick) {
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
            PersonAvatar(row.payer,Modifier.size(36.dp))
            Column(Modifier.weight(1f)) {
                Text(row.payer,fontWeight=FontWeight.SemiBold)
                Text(row.payment.orderId,color=TextMuted,fontSize=12.sp)
            }
            Text(vnd(row.payment.amount),color=Teal,fontWeight=FontWeight.Bold)
        }
        Text(listOf(row.payment.paidOn ?: "Chưa rõ ngày",row.payment.method.label).joinToString("  ·  "),color=TextMuted,fontSize=12.sp)
    }
}

@Composable
internal fun CashbookScreen(vm: DebtViewModel) {
    var period by rememberSaveable { mutableStateOf(CashPeriod.MONTH) }
    var method by rememberSaveable { mutableStateOf<PaymentMethod?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val ledger = remember(vm.dataRevision) { receiptRows(vm.orders,vm.payments,vm.demoData) }
    val rows = remember(ledger,period,method,query,vm.today) { filterReceipts(ledger,vm.today,period,query,method) }
    val total = remember(rows) { rows.sumOf { it.payment.amount } }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            CashPeriod.entries.forEach { option -> FilterChip(period==option,{ period=option },label={Text(option.label)}) }
        } }
        item { Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Navy,Color(0xFF09665F))),
            RoundedCornerShape(20.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("TỔNG TIỀN ĐÃ THU",color=Color(0xFFC4E3DD),fontSize=12.sp,letterSpacing=1.sp)
            Text(vnd(total),color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Bold)
            Text("${rows.size} phiếu thu · ${period.label}",color=Color.White,fontSize=13.sp)
        } }
        item { SearchField("Tên khách, mã đơn hoặc mã phiếu",query) { query=it.take(120) } }
        item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Box {
                TextButton(onClick={menu=true}) { Text(method?.label ?: "Mọi hình thức");Icon(Icons.Default.ArrowDropDown,null) }
                DropdownMenu(menu,{ menu=false }) {
                    (listOf(null) + PaymentMethod.entries).forEach { choice ->
                        DropdownMenuItem(text={Text(choice?.label ?: "Mọi hình thức")},onClick={method=choice;menu=false})
                    }
                }
            }
            if (vm.isAdmin) SaveDocumentButton(vm,"Xuất CSV","text/csv","So-thu-${vm.today}.csv",rows.isNotEmpty()) { stream ->
                stream.bufferedWriter(Charsets.UTF_8).use { writeCashCsv(rows,it) }
            }
        } }
        if(rows.isEmpty()) item { EmptyText("Chưa có khoản thu phù hợp. Bạn có thể chọn Toàn bộ hoặc đổi từ khóa.") }
        items(rows,key={it.payment.id}) { row -> ReceiptLine(row) { vm.openReceipt(row.payment.id) } }
    }
}

@Composable
internal fun ReceiptScreen(vm: DebtViewModel) {
    val row = remember(vm.receiptId,vm.dataRevision) {
        val p = vm.payments.find { it.id==vm.receiptId }
        val order = p?.let { item -> vm.orders.find { it.id==item.orderId } }
        if (p==null || order==null) null else ReceiptRow(p,p.payer.ifBlank { order.customerName },p.paidOn?.let(DebtDates::parse),vm.demoData)
    }
    if (row == null) { EmptyText("Phiếu thu không còn trong sổ."); return }
    val p = row.payment
    Page {
        AppCard {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                IconTile(Icons.Default.CheckCircle,Teal)
                Column { Text(p.shop.ifBlank { "Sổ công nợ" },fontWeight=FontWeight.Bold)
                    Text(if(row.demo) "Phiếu thu minh họa" else "Phiếu thu đã ghi sổ",color=TextMuted,fontSize=12.sp) }
            }
            Text(vnd(p.amount),fontSize=32.sp,fontWeight=FontWeight.Bold,color=Teal)
            HorizontalDivider(color=Line)
            listOf("Khách hàng" to row.payer,"Mã đơn" to p.orderId,"Ngày thu" to (p.paidOn ?: "Chưa rõ ngày"),
                "Hình thức" to p.method.label,"Người ghi nhận" to p.actor.ifBlank { "Chưa ghi nhận" }).forEach { (label,value) ->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(label,Modifier.weight(0.9f),color=TextMuted,fontSize=13.sp)
                    Text(value,Modifier.weight(1.4f),fontWeight=FontWeight.Medium)
                }
            }
            p.balanceAfter?.let { HorizontalDivider(color=Line);Text("Còn lại sau lần thu · ${vnd(it)}",fontWeight=FontWeight.Bold) }
            if(p.note.isNotBlank()) Text(p.note,color=TextMuted)
            Text(row.code,color=TextMuted,fontSize=11.sp)
        }
        SaveDocumentButton(vm,"Lưu phiếu thu PDF","application/pdf","Phieu-thu-${p.id.replace(Regex("[^a-zA-Z0-9-]"),"_").take(70)}.pdf") { writeReceiptPdf(row,it) }
        TextButton(onClick={vm.openTab(Screen.CASHBOOK)}) { Text("Xem sổ thu tiền") }
    }
}

@Composable
internal fun LedgerSearchScreen(vm: DebtViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val needle = normalizeText(query.trim())
    val ledger = remember(vm.dataRevision) { receiptRows(vm.orders,vm.payments,vm.demoData) }
    val people = remember(needle,vm.dataRevision) {
        if (needle.isEmpty()) emptyList() else vm.customers.filter { normalizeText("${it.id} ${it.name} ${it.phone}").contains(needle) }
    }
    val orders = remember(needle,vm.dataRevision) {
        if (needle.isEmpty()) emptyList() else vm.orders.filter { normalizeText("${it.id} ${it.customerName} ${it.customerPhone}").contains(needle) }
            .sortedWith(compareByDescending<Order> { it.remaining>0 }.thenByDescending { it.daysOverdue })
    }
    val receipts = remember(needle,ledger) { if(needle.isEmpty()) emptyList() else ledger.filter { needle in it.keywords } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val sizes = listOf(people.size,orders.size,receipts.size)
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { SearchField("Tên, điện thoại hoặc mã giao dịch",query) { query=it.take(120);tab=0 } }
        if(needle.isEmpty()) item { EmptyText("Nhập tên khách, số điện thoại, mã đơn hoặc mã phiếu thu.") }
        else {
            val active = if (tab==0) sizes.indexOfFirst { it>0 }.coerceAtLeast(0) else tab-1
            item { Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Khách","Đơn","Phiếu thu").forEachIndexed { i,label ->
                    FilterChip(active==i,{tab=i+1},label={Text("$label · ${sizes[i]}")})
                }
            } }
            if(sizes[active]==0) item { EmptyText("Chưa tìm thấy kết quả phù hợp.") }
            when(active) {
                0 -> items(people,key={"c"+it.id}) { c -> AppCard(onClick={vm.selectedCustomerId=c.id;vm.open(Screen.CUSTOMER_DEBT)}) {
                    Text(c.name,fontWeight=FontWeight.Bold);Text("${c.phone}  ·  ${c.id}",color=TextMuted)
                } }
                1 -> items(orders,key={"o"+it.id}) { order -> OrderRow(order) { vm.openPayment(order) } }
                2 -> items(receipts,key={"p"+it.payment.id}) { row -> ReceiptLine(row) { vm.openReceipt(row.payment.id) } }
            }
        }
    }
}
