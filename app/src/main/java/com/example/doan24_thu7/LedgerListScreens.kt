package com.example.doan24_thu7

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.normalizeText

@Composable
fun CustomersScreen(vm:DebtViewModel) {
    var query by remember { mutableStateOf("") }
    val rows=remember(query,vm.dataRevision) {
        val needle=normalizeText(query.trim())
        vm.customers.filter { needle.isBlank() || normalizeText(it.name).contains(needle) || it.phone.contains(needle) }
    }
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)) {
        item("intro") { ScreenIntro("Kết nối khách hàng","Theo dõi hồ sơ, dư nợ và lịch sử giao dịch.",Icons.Default.Person) }
        item("search") { SearchField("Tìm tên hoặc số điện thoại",query) { query=it.take(120) } }
        if(vm.isAdmin) item("add") { Button(onClick={vm.openNewCustomer()},modifier=Modifier.fillMaxWidth()) { Text("+ Thêm khách hàng") } }
        item("count") { SectionTitle("Danh sách khách hàng · ${rows.size}") }
        if(rows.isEmpty()) item("empty") { EmptyText("Chưa có khách hàng phù hợp. Thử tìm bằng tên hoặc số điện thoại khác.") }
        items(rows,key={it.id},contentType={"customer"}) { c -> AppCard(onClick={vm.selectedCustomerId=c.id;vm.open(Screen.CUSTOMER_DEBT)}) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                PersonAvatar(c.name)
                Column(Modifier.weight(1f)) {
                    Text(c.name,fontWeight=FontWeight.SemiBold)
                    Text(c.phone,color=TextMuted,fontSize=12.sp)
                }
                Icon(Icons.Default.KeyboardArrowRight,null,tint=TextMuted)
            }
            val debt=vm.debtOf(c.id)
            HorizontalDivider(color=Line)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("Dư nợ hiện tại",color=TextMuted,fontSize=12.sp)
                Text(vnd(debt),color=if(debt>c.creditLimit) Rose else TextMain,fontWeight=FontWeight.Bold,fontSize=17.sp)
            }
            if(debt>c.creditLimit) StatusPill("Vượt hạn mức",Rose)
            TextButton(onClick={vm.openCustomerQr(c.id)}) { Text("VietQR thanh toán") }
        } }
    }
}

@Composable
fun OrdersScreen(vm:DebtViewModel) {
    val filter = vm.orderFilter
    var query by remember { mutableStateOf("") }
    val labels=listOf("Tất cả","Đến hạn / quá hạn","Chưa đến hạn","Đã trả","Hôm nay","Trễ hạn")
    val rows=remember(filter,query,vm.dataRevision) {
        val needle=normalizeText(query.trim())
        vm.orders.filter { o ->
            (needle.isBlank() || normalizeText(o.customerName+" "+o.id+" "+o.customerPhone).contains(needle)) && when(filter) {
                1->o.daysOverdue>=0 && o.remaining>0;2->o.daysOverdue<0 && o.remaining>0;3->o.remaining==0L
                4->o.daysOverdue==0 && o.remaining>0;5->o.daysOverdue>0 && o.remaining>0;else->true
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)) {
        item("intro") { ScreenIntro("Sổ giao dịch","Quản lý đơn hàng và từng khoản thanh toán.",Icons.Default.List) }
        item("filters") { Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { i,s -> FilterChip(filter==i,{vm.orderFilter=i},label={Text(s)}) }
        } }
        item("search") { SearchField("Tìm mã đơn, tên hoặc điện thoại",query) { query=it.take(120) } }
        item("add") { Button(onClick={vm.openNewOrder()},modifier=Modifier.fillMaxWidth()) { Text("+ Tạo đơn mới") } }
        item("ocr") { OutlinedButton(onClick={vm.reminderTab=1;vm.open(Screen.AI_REMINDER)},modifier=Modifier.fillMaxWidth()) { Text("Tạo đơn từ ảnh / camera (OCR)") } }
        item("count") { SectionTitle("Giao dịch · ${rows.size}") }
        if(rows.isEmpty()) item("empty") { EmptyText("Không có đơn hàng phù hợp với bộ lọc hiện tại.") }
        items(rows,key={it.id},contentType={"order"}) { o -> OrderRow(o) { vm.openPayment(o) } }
    }
}

@Composable
fun AlertsScreen(vm:DebtViewModel) {
    val overdue=remember(vm.dataRevision) { vm.overdueOrders().sortedWith(compareByDescending<Order> { it.daysOverdue }.thenByDescending { it.remaining }) }
    val upcoming=remember(vm.dataRevision) { vm.upcomingOrders().sortedByDescending { it.daysOverdue } }
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)) {
        item("intro") { ScreenIntro("Theo dõi khoản cần thu","Ưu tiên theo hạn trả, để không bỏ lỡ công nợ.",Icons.Default.Notifications) }
        item("auto") { AiSummaryCard(vm) }
        item("device") { AppCard(onClick={vm.open(Screen.DEVICE)}) {
            val counter = LocalCounter.current
            Text("Thiết bị ESP32 tại quầy",fontWeight=FontWeight.Bold)
            Text(if (counter?.paired == true) counter.status else "Xem trước cảnh báo · chế độ minh họa")
        } }
        item("overdue") { SectionTitle("Đến hạn / quá hạn (${overdue.size})") }
        if(overdue.isEmpty()) item("empty-overdue") { EmptyText("Chưa có khoản đến hạn cần thu.") }
        items(overdue,key={it.id},contentType={"order"}) { o -> OrderRow(o) { vm.openAlert(o) } }
        item("upcoming") { SectionTitle("Sắp đến hạn (${upcoming.size})") }
        items(upcoming,key={it.id},contentType={"order"}) { o -> OrderRow(o) { vm.openPayment(o) } }
    }
}
