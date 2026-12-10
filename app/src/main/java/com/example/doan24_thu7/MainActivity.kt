package com.example.doan24_thu7

import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doan24_thu7.data.LocalDebtRepository
import com.example.doan24_thu7.ai.*
import kotlinx.coroutines.delay
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// ============ MODEL ============
// ============ TIỆN ÍCH ============
private val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)

fun vnd(amount: Long): String = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " đ"

internal fun String.digits(): String = filter { it.isDigit() }

internal fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

internal fun defaultDue(): String = dateFmt.format(Date(System.currentTimeMillis() + 10L * 86_400_000L))

internal fun daysUntil(dueDate: String): Int = try {
    val due = dateFmt.parse(dueDate)!!
    val today = dateFmt.parse(dateFmt.format(Date()))!!
    TimeUnit.MILLISECONDS.toDays(today.time - due.time).toInt()
} catch (e: Exception) {
    0
}

internal fun itemOf(name: String, qty: String, price: String): OrderItem? {
    val q = qty.digits().toIntOrNull() ?: 0
    val p = price.digits().toLongOrNull() ?: 0L
    return if (name.isNotBlank() && q > 0) OrderItem(name.trim(), q, p) else null
}

fun dueText(o: Order): String = when {
    o.remaining == 0L -> "Đã tất toán"
    o.daysOverdue > 0 -> "Quá hạn ${o.daysOverdue} ngày"
    o.daysOverdue == 0 -> "Đến hạn hôm nay"
    else -> "Còn ${-o.daysOverdue} ngày"
}

fun statusColor(o: Order): Color = when {
    o.remaining == 0L -> Teal
    o.daysOverdue >= 0 -> Rose
    else -> Amber
}

fun titleOf(s: Screen): String = when (s) {
    Screen.CASHBOOK -> "Sổ thu tiền"
    Screen.RECEIPT -> "Phiếu thu"
    Screen.SEARCH -> "Tìm trong sổ"
    Screen.LOGIN -> "Đăng nhập"
    Screen.HOME -> "Tổng quan"
    Screen.CUSTOMERS -> "Khách hàng"
    Screen.CUSTOMER_FORM -> "Hồ sơ khách hàng"
    Screen.CUSTOMER_DEBT -> "Chi tiết khách hàng"
    Screen.CUSTOMER_QR -> "VietQR của khách hàng"
    Screen.ORDERS -> "Đơn hàng"
    Screen.ORDER_FORM -> "Đơn hàng mới"
    Screen.PAYMENT -> "Thanh toán"
    Screen.PAYMENT_DONE -> "Tất toán"
    Screen.ALERTS -> "Cảnh báo"
    Screen.ALERT_DETAIL -> "Chi tiết cảnh báo"
    Screen.DEVICE -> "Thiết bị ESP32"
    Screen.DEVICE_OFFLINE -> "Hàng đợi đồng bộ"
    Screen.STATS -> "Thống kê công nợ"
    Screen.AI_TODAY -> "AI hôm nay"
    Screen.AI_SCORING -> "Trợ lý AI"
    Screen.AI_REMINDER -> "Nhắc nợ & OCR"
}

// ============ VIEWMODEL ============
// ============ ACTIVITY ============
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        setContent {
            LedgerTheme {
                DebtApp(this@MainActivity.lifecycle)
            }
        }
    }
}

// ============ KHUNG ỨNG DỤNG ============
@Composable
fun DebtApp(lifecycle: Lifecycle) {
    val appContext = LocalContext.current.applicationContext
    val vm: DebtViewModel = viewModel(factory = remember(appContext) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DebtViewModel(LocalDebtRepository(appContext)) as T
        }
    })
    LaunchedEffect(vm,lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while(true) { vm.refreshDate();delay(30_000) }
        }
    }
    LaunchedEffect(vm.dataRevision,vm.isLoggedIn) {
        if(vm.isLoggedIn) { delay(250);vm.refreshIntelligence() }
    }
    val counter = remember(appContext) { CounterSession(appContext) }
    CounterSync(vm, counter, lifecycle)
    val ledgerPages = key(vm.currentUser?.email) { androidx.compose.runtime.saveable.rememberSaveableStateHolder() }
    val snackbar = remember { SnackbarHostState() }

    BackHandler(enabled = vm.canGoBack && !vm.saving) { vm.back() }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            snackbar.showSnackbar(it)
            vm.message = null
        }
    }

    if(vm.saving) AlertDialog(onDismissRequest={},confirmButton={},title={Text("Đang lưu an toàn")},
        text={Column { LinearProgressIndicator(Modifier.fillMaxWidth());Text("Đợi ghi dữ liệu hoàn tất…") }})
    CompositionLocalProvider(LocalCounter provides counter) {
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = CanvasBg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { if (vm.isLoggedIn) TopBar(vm) },
        bottomBar = { if (vm.isLoggedIn) BottomBar(vm) }
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
          Box(Modifier.widthIn(max = 760.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            if(vm.storageLoading) Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                CircularProgressIndicator();Text("Đang mở sổ công nợ…")
            } else when (vm.screen) {
                Screen.CASHBOOK -> ledgerPages.SaveableStateProvider("cashbook") { CashbookScreen(vm) }
                Screen.RECEIPT -> ReceiptScreen(vm)
                Screen.SEARCH -> ledgerPages.SaveableStateProvider("search") { LedgerSearchScreen(vm) }
                Screen.LOGIN -> LoginScreen(vm)
                Screen.HOME -> HomeScreen(vm)
                Screen.CUSTOMERS -> CustomersScreen(vm)
                Screen.CUSTOMER_FORM -> CustomerFormScreen(vm)
                Screen.CUSTOMER_DEBT -> CustomerDebtScreen(vm)
                Screen.CUSTOMER_QR -> CustomerQrScreen(vm)
                Screen.ORDERS -> OrdersScreen(vm)
                Screen.ORDER_FORM -> OrderFormScreen(vm)
                Screen.PAYMENT -> PaymentScreen(vm)
                Screen.PAYMENT_DONE -> PaymentDoneScreen(vm)
                Screen.ALERTS -> AlertsScreen(vm)
                Screen.ALERT_DETAIL -> AlertDetailScreen(vm)
                Screen.DEVICE -> CounterPanel(vm)
                Screen.DEVICE_OFFLINE -> DeviceOfflineScreen(vm)
                Screen.STATS -> StatsScreen(vm)
                Screen.AI_TODAY -> AiTodayScreen(vm)
                Screen.AI_SCORING -> AiScoringScreen(vm)
                Screen.AI_REMINDER -> AiReminderScreen(vm)
            }
          }
        }
    }
    }
}

@Composable
fun CustomerFormScreen(vm: DebtViewModel) {
    Page {
        ScreenIntro(if(vm.editingCustomerId==null) "Thêm khách hàng" else "Sửa thông tin khách hàng",
            "Thông tin liên hệ và chính sách công nợ.",Icons.Default.Person)
        AppField("Họ và tên", vm.custName) { vm.custName = it }
        AppField("Số điện thoại", vm.custPhone, keyboard = KeyboardType.Phone) { vm.custPhone = it }
        AppField("Địa chỉ", vm.custAddress) { vm.custAddress = it }
        AppField("Hạn mức nợ (đ)", vm.custLimit, keyboard = KeyboardType.Number) { vm.custLimit = it }
        InfoBanner("VietQR có sẵn ngay sau khi lưu hồ sơ. Mã dùng tài khoản nhận tiền của cửa hàng và nội dung riêng cho khách hàng.")

        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bật cảnh báo thiết bị từ ngày đến hạn", color = TextMain, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Switch(checked = vm.custIot, onCheckedChange = { vm.custIot = it })
            }
        }

        Button(onClick = { vm.submit { vm.saveCustomer() } }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(12.dp)) {
            Text("Lưu", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        OutlinedButton(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("Hủy") }
    }
}

@Composable
fun CustomerDebtScreen(vm: DebtViewModel) {
    val c = vm.selectedCustomer() ?: return
    val list = vm.orders.filter { it.customerId == c.id }
    val totalBuy = list.sumOf { it.total }
    val remaining = list.sumOf { it.remaining }

    Page {
        AppCard {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                PersonAvatar(c.name,Modifier.size(56.dp))
                Column {
                    Text(c.name,color=TextMain,fontWeight=FontWeight.Bold,fontSize=20.sp)
                    Text(c.phone,color=TextMuted,fontSize=14.sp)
                }
            }
            HorizontalDivider(color=Line)
            Text(c.address, color = TextMuted, fontSize = 14.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Tổng mua", vnd(totalBuy), "", TextMain, Modifier.weight(1f))
            KpiCard("Còn nợ", vnd(remaining), "", if (remaining > 0L) Amber else Teal, Modifier.weight(1f))
        }

        AppCard {
            Text("VietQR thanh toán",fontWeight=FontWeight.Bold,color=Teal)
            Text(if(remaining>0) "Quét để thanh toán ${vnd(remaining)} cho khách hàng này." else "QR đã sẵn sàng. Người trả nhập số tiền trong ứng dụng ngân hàng.",color=TextMuted)
            Button(onClick={vm.openCustomerQr(c.id)},modifier=Modifier.fillMaxWidth()) { Text("Mở VietQR của khách hàng") }
        }

        AppCard {
            val assessment = vm.assess(c)
            Text(if (assessment.level == RiskLevel.UNKNOWN) "Tín nhiệm · cần thêm lịch sử trả nợ" else "AI: ${assessment.score}/100 · ${assessment.level.label}", color = Teal)
            Text("Hạn mức áp dụng: ${vnd(c.creditLimit)}", color = TextMuted)
            OutlinedButton(onClick = { vm.open(Screen.AI_SCORING) }) { Text("Xem phân tích và gợi ý hạn mức") }
        }
        val recent = remember(c.id, vm.dataRevision) {
            val ids = list.map { it.id }.toSet()
            vm.payments.asReversed().filter { it.orderId in ids }
                .sortedByDescending { it.paidOn?.let(DebtDates::parse) }.take(5)
        }
        if (recent.isNotEmpty()) {
            SectionTitle("Lần thu gần đây")
            AppCard {
                recent.forEachIndexed { index, payment ->
                    if (index > 0) HorizontalDivider(color=Line)
                    Row(Modifier.fillMaxWidth().clickable { vm.openReceipt(payment.id) }, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(payment.paidOn ?: "Chưa rõ ngày", fontWeight=FontWeight.Medium)
                            Text(payment.orderId, color=TextMuted, fontSize=12.sp)
                        }
                        Text("+ ${vnd(payment.amount)}", color=Teal, fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
        SectionTitle("Đơn hàng")
        if (list.isEmpty()) EmptyText("Khách hàng chưa có đơn nào")
        list.forEach { o -> OrderRow(o) { vm.openPayment(o) } }

        Button(onClick = { vm.openNewOrder(c.id) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Tạo đơn mới")
        }

        if (vm.isAdmin) {
            OutlinedButton(onClick = { vm.openEditCustomer(c) }, modifier = Modifier.fillMaxWidth()) { Text("Sửa thông tin") }
            OutlinedButton(onClick = { vm.submit { vm.deleteCustomer(c.id) } }, modifier = Modifier.fillMaxWidth()) {
                Text("Xóa khách hàng", color = Rose)
            }
        }
    }
}

@Composable
fun PaymentScreen(vm: DebtViewModel) {
    val o = vm.selectedOrder() ?: return
    Page {
        ScreenIntro("Ghi nhận khoản thu","Đối chiếu số dư trước khi ghi nhận thanh toán.",Icons.Default.CheckCircle)
        AppCard {
            Text(o.customerName, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("${o.id} · ${o.customerPhone}", color = TextMuted, fontSize = 14.sp)
            Text("Hạn ${o.dueDate} · ${dueText(o)}", color = statusColor(o), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }

        AppCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tổng tiền", color = TextMuted, fontSize = 15.sp)
                Text(vnd(o.total), color = TextMain, fontSize = 15.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Đã trả", color = TextMuted, fontSize = 15.sp)
                Text(vnd(o.paid), color = TextMain, fontSize = 15.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Còn nợ", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(vnd(o.remaining), color = statusColor(o), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (o.remaining > 0L) {
            CollectPayment(vm,o)
            OutlinedButton(onClick={vm.selectedCustomerId=o.customerId;vm.reminderTab=0;vm.open(Screen.AI_REMINDER)},modifier=Modifier.fillMaxWidth()) {
                Text("Soạn nhắc nợ & VietQR")
            }
        }
        SectionTitle("Lịch sử thu tiền")
        val history = remember(o.id,vm.dataRevision) { vm.payments.asReversed().filter { it.orderId==o.id } }
        if (history.isEmpty()) EmptyText("Đơn này chưa có lần thu tiền nào.")
        history.forEach { p -> AppCard(onClick={ vm.openReceipt(p.id) }) {
            Text(vnd(p.amount),fontWeight=FontWeight.Bold,color=Teal)
            Text("${p.paidOn ?: "Chưa rõ ngày"} · ${p.method.label}",color=TextMuted)
            Text("Xem phiếu thu",fontSize=12.sp,color=Teal)
        } }

        if (vm.isAdmin) {
            OutlinedButton(onClick = { vm.openEditOrder(o) }, modifier = Modifier.fillMaxWidth()) { Text("Sửa đơn") }
            OutlinedButton(onClick = { vm.submit { vm.deleteOrder(o.id) } }, modifier = Modifier.fillMaxWidth()) {
                Text("Xóa đơn", color = Rose)
            }
        }
    }
}

@Composable
fun PaymentDoneScreen(vm: DebtViewModel) {
    val o = vm.selectedOrder() ?: return
    Page {
        Spacer(Modifier.height(24.dp))
        AppCard {
            IconTile(Icons.Default.CheckCircle,Teal,Modifier.size(64.dp).align(Alignment.CenterHorizontally))
            Text("Đã tất toán", color = Teal, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Text("${o.customerName} · ${o.id}", color = TextMain, fontSize = 16.sp)
            Text("Tổng ${vnd(o.total)} · Đã trả ${vnd(o.paid)}", color = TextMuted, fontSize = 14.sp)
        }
        AppCard {
            Text("Trạng thái cảnh báo", color = TextMuted, fontSize = 13.sp)
            Text(
                if (vm.overdueOrders().isEmpty()) "Không còn khoản quá hạn nào"
                else "Còn ${vm.overdueOrders().size} khoản quá hạn",
                color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp
            )
        }
        Button(onClick = { vm.openTab(Screen.HOME) }, modifier = Modifier.fillMaxWidth()) {
            Text("Về Tổng quan")
        }
        OutlinedButton(onClick = { vm.openTab(Screen.ORDERS) }, modifier = Modifier.fillMaxWidth()) {
            Text("Xem danh sách đơn")
        }
    }
}

@Composable
fun AlertDetailScreen(vm: DebtViewModel) {
    val o = vm.selectedOrder() ?: return
    Page {
        AppCard {
            Text(dueText(o), color = statusColor(o), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(o.customerName, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("${o.id} · ${dueText(o)}", color = TextMuted, fontSize = 14.sp)
            Text("Còn nợ: ${vnd(o.remaining)}", color = Rose, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }

        AppCard(onClick = { vm.open(Screen.DEVICE) }) {
            val enabled = vm.customers.any { it.id == o.customerId && it.iotAlert }
            Text("Cảnh báo tại quầy", fontWeight = FontWeight.Bold)
            Text(if (enabled && o.remaining > 0 && o.daysOverdue >= 0) "Đơn đang trong danh sách cảnh báo"
                else "Đơn ngoài danh sách cảnh báo", color = TextMuted)
            Text("Xem thiết bị ESP32 →", color = Teal)
        }

        Button(onClick = { vm.openPayment(o) }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(12.dp)) {
            Text("Thu nợ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        OutlinedButton(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("Quay lại") }
    }
}

@Composable
fun DeviceOfflineScreen(vm: DebtViewModel) {
    val d = vm.device
    Page {
        AppCard {
            Text(
                if (d.online) "Thiết bị đang trực tuyến" else "Mất kết nối với ${d.name}",
                color = if (d.online) Teal else Rose,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
            Text("Các lệnh sẽ được xếp hàng đợi và gửi khi có mạng trở lại.", color = TextMuted, fontSize = 14.sp)
        }

        if (vm.isAdmin) {
            AppCard {
                Text("Cấu hình mô phỏng", fontWeight=FontWeight.Bold)
                AppField("Tên Wi-Fi minh họa", vm.devSsid) { vm.devSsid = it }
                AppField("Địa chỉ IP minh họa", vm.devIp) { vm.devIp = it }
                AppField("Giờ yên lặng minh họa", vm.devQuiet) { vm.devQuiet = it }
                OutlinedButton(onClick={vm.saveDevice()}) { Text("Lưu cấu hình") }
            }
        }
        SectionTitle("Hàng đợi (${d.pending.size})")
        if (d.pending.isEmpty()) EmptyText("Không có lệnh chờ")
        d.pending.forEach { cmd ->
            AppCard { Text(cmd, color = TextMain, fontSize = 14.sp) }
        }

        Button(onClick = { vm.toggleWifi() }, modifier = Modifier.fillMaxWidth()) {
            Text(if (d.online) "Ngắt kết nối (mô phỏng)" else "Thử kết nối lại")
        }
        OutlinedButton(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("Quay lại") }
    }
}

@Composable
fun StatsScreen(vm: DebtViewModel) {
    val totalSales = vm.orders.sumOf { it.total }
    val totalPaid = vm.orders.sumOf { it.paid }
    val totalRemaining = vm.orders.sumOf { it.remaining }
    Page {
        ScreenIntro("Bức tranh công nợ","Tổng hợp từ các đơn hàng đang có trong sổ.",Icons.Default.DateRange)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Doanh số", vnd(totalSales), "${vm.orders.size} đơn", TextMain, Modifier.weight(1f))
            KpiCard("Đã thu", vnd(totalPaid), "", Teal, Modifier.weight(1f))
        }
        KpiCard("Còn nợ", vnd(totalRemaining), "Quá hạn: ${vnd(vm.totalOverdue())}", Amber)

        AppCard {
            val collected=if(totalSales>0) totalPaid.toFloat()/totalSales else 0f
            Text("Tiến độ thu tiền",fontWeight=FontWeight.Bold)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("${(collected*100).toInt()}% đã thu",fontSize=24.sp,fontWeight=FontWeight.Bold,color=Teal)
                Text("${vm.orders.count { it.remaining==0L }} đơn tất toán",color=TextMuted,fontSize=12.sp)
            }
            LinearProgressIndicator(progress={collected.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(9.dp),color=Teal,trackColor=Mint)
            Text("Dựa trên tổng số đã trả và tổng doanh số; không phải dự báo thu tiền.",color=TextMuted,fontSize=12.sp)
        }
        SectionTitle("Cơ cấu công nợ")
        AppCard {
            Text("Quá hạn: ${vnd(vm.totalOverdue())}", color = Rose, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("${vm.overdueOrders().size} đơn cần thu gấp", color = TextMuted, fontSize = 14.sp)
        }
        AppCard {
            Text("Sắp đến hạn: ${vnd(vm.totalUpcoming())}", color = Amber, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("${vm.upcomingOrders().size} đơn", color = TextMuted, fontSize = 14.sp)
        }
    }
}

