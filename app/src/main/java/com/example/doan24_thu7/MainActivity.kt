package com.example.doan24_thu7

import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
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
    Screen.CATALOG -> "Danh mục mặt hàng"
    Screen.PERMISSIONS -> "Tài khoản và phân quyền"
    Screen.AUDIT -> "Nhật ký hoạt động"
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
                DebtApp()
            }
        }
    }
}

// ============ KHUNG ỨNG DỤNG ============
@Composable
fun DebtApp() {
    val appContext = LocalContext.current.applicationContext
    val vm: DebtViewModel = viewModel(factory = remember(appContext) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DebtViewModel(LocalDebtRepository(appContext)) as T
        }
    })
    val lifecycle=(LocalContext.current as? LifecycleOwner)?.lifecycle
    LaunchedEffect(vm,lifecycle) {
        lifecycle?.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while(true) { vm.refreshDate();delay(30_000) }
        }
    }
    LaunchedEffect(vm.dataRevision,vm.currentUser?.email,vm.aiAllCustomers) {
        if(vm.isLoggedIn) { delay(250);vm.refreshIntelligence() }
    }
    val snackbar = remember { SnackbarHostState() }
    DeleteConfirmation(vm)
    NotificationSessionEffect(vm)
    LanSyncEffect(vm)

    BackHandler(enabled = vm.canGoBack && !vm.saving) { vm.back() }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            snackbar.showSnackbar(it)
            vm.message = null
        }
    }

    if(vm.saving) AlertDialog(onDismissRequest={},confirmButton={},title={Text("Đang lưu an toàn")},
        text={Column { LinearProgressIndicator(Modifier.fillMaxWidth());Text("Đợi ghi dữ liệu hoàn tất…") }})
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
                Screen.DEVICE -> DeviceScreen(vm)
                Screen.DEVICE_OFFLINE -> DeviceOfflineScreen(vm)
                Screen.STATS -> StatsScreen(vm)
                Screen.CATALOG -> CatalogScreen(vm)
                Screen.AUDIT -> AuditScreen(vm)
                Screen.PERMISSIONS -> PermissionsScreen(vm)
                Screen.AI_TODAY -> AiTodayScreen(vm)
                Screen.AI_SCORING -> AiScoringScreen(vm)
                Screen.AI_REMINDER -> AiReminderScreen(vm)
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
        InfoBanner("VietQR có sẵn ngay sau khi lưu hồ sơ, dùng tài khoản cửa hàng và nội dung riêng theo khách.")
        CustomerBusinessFields(vm)
        AppField("Hạn mức nợ (đ)", vm.custLimit, keyboard = KeyboardType.Number) { vm.custLimit = it }

        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bật cảnh báo thiết bị khi quá hạn", color = TextMain, fontSize = 14.sp, modifier = Modifier.weight(1f))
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
            CustomerBusinessDetails(c,vm)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Tổng mua", vnd(totalBuy), "", TextMain, Modifier.weight(1f))
            KpiCard("Còn nợ", vnd(remaining), "", if (remaining > 0L) Amber else Teal, Modifier.weight(1f))
        }

        AppCard {
            Text("VietQR thanh toán",fontWeight=FontWeight.Bold,color=Teal)
            Text(if(remaining>0) "Quét để thanh toán ${vnd(remaining)} cho khách hàng này." else "QR đã sẵn sàng. Người trả nhập số tiền khi quét.",color=TextMuted)
            Button(onClick={vm.openCustomerQr(c.id)},modifier=Modifier.fillMaxWidth()) { Text("Mở VietQR của khách hàng") }
        }

        AppCard {
            val assessment = vm.assess(c)
            Text("AI: ${assessment.score}/100 · ${assessment.level.label}", color = Teal)
            Text("Hạn mức áp dụng: ${vnd(c.creditLimit)}", color = TextMuted)
            OutlinedButton(onClick = { vm.open(Screen.AI_SCORING) }) { Text("Xem phân tích và gợi ý hạn mức") }
        }
        CustomerStatementPanel(vm,c)
        SectionTitle("Đơn hàng")
        if (list.isEmpty()) EmptyText("Khách hàng chưa có đơn nào")
        list.forEach { o -> OrderRow(o) { vm.openPayment(o) } }

        Button(onClick = { vm.openNewOrder(c.id) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Tạo đơn mới")
        }

        if (vm.isAdmin) {
            OutlinedButton(onClick = { vm.openEditCustomer(c) }, modifier = Modifier.fillMaxWidth()) { Text("Sửa thông tin") }
            OutlinedButton(onClick = { vm.pendingDeleteCustomer=c.id }, modifier = Modifier.fillMaxWidth()) {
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

        SectionTitle("Lịch sử thu tiền")
        PaymentHistoryPanel(vm,o)
        if (o.remaining > 0L) {
            OutlinedButton(onClick = { vm.selectedCustomerId = o.customerId; vm.reminderTab = 0; vm.open(Screen.AI_REMINDER) }, modifier = Modifier.fillMaxWidth()) { Text("Soạn nhắc nợ & VietQR") }
            SectionTitle("Ghi nhận thanh toán")
            AppField("Số tiền khách trả (đ)", vm.paymentText, keyboard = KeyboardType.Number) {
                vm.paymentText = it.filter { c -> c.isDigit() }
            }
            PaymentConfirmation(vm,o)
        }

        if (vm.isAdmin) {
            OutlinedButton(onClick = { vm.openEditOrder(o) }, modifier = Modifier.fillMaxWidth()) { Text("Sửa đơn") }
            OutlinedButton(onClick = { vm.pendingDeleteOrder=o.id }, modifier = Modifier.fillMaxWidth()) {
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
            Text("Quá hạn", color = Rose, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(o.customerName, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("${o.id} · ${dueText(o)}", color = TextMuted, fontSize = 14.sp)
            Text("Còn nợ: ${vnd(o.remaining)}", color = Rose, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }

        AppCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Chuông", color = TextMuted, fontSize = 14.sp)
                Text(if (vm.buzzerOn()) "Đang kêu" else "Đang tắt", color = TextMain, fontSize = 14.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Đèn đỏ", color = TextMuted, fontSize = 14.sp)
                Text(if (vm.deviceOutput().ledOn) "Bật" else "Tắt", color = TextMain, fontSize = 14.sp)
            }
        }

        Button(onClick = { vm.openPayment(o) }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(12.dp)) {
            Text("Thu nợ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        OutlinedButton(onClick = { vm.toggleSnooze() }, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.device.buzzerSnoozed) "Bật lại chuông" else "Tạm tắt chuông")
        }
        OutlinedButton(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("Quay lại") }
    }
}

@Composable
fun DeviceScreen(vm: DebtViewModel) {
    val d = vm.device
    Page {
        AppCard {
            Text(d.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Trạng thái mô phỏng trong ứng dụng",color=TextMuted,fontSize=12.sp)
            Text(
                if (d.online) "Đang kết nối" else "Mất kết nối",
                color = if (d.online) Teal else Rose,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text("Wi-Fi: ${d.ssid}", color = TextMuted, fontSize = 14.sp)
            Text("IP: ${d.ip}", color = TextMuted, fontSize = 14.sp)
            Text("Đồng bộ lần cuối: ${d.lastSync}", color = TextMuted, fontSize = 14.sp)
        }

        LanDevicePanel(vm)
        DeviceDisplayPanel(vm)
        if (vm.isAdmin) {
            SectionTitle("Cấu hình")
            AppField("Tên Wi-Fi", vm.devSsid) { vm.devSsid = it }
            AppField("Địa chỉ IP", vm.devIp) { vm.devIp = it }
            AppField("Giờ yên lặng", vm.devQuiet) { vm.devQuiet = it }
            Button(onClick = { vm.submit { vm.saveDevice() } }, modifier = Modifier.fillMaxWidth()) {
                Text("Lưu cấu hình")
            }
        }

        Button(
            onClick = {
                if (d.online) vm.toggleWifi()
                vm.open(Screen.DEVICE_OFFLINE)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (d.online) "Mô phỏng mất Wi-Fi" else "Xem hàng đợi & kết nối lại")
        }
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
            Text("Mô phỏng: trạng thái mới nhất được đồng bộ khi kết nối lại. Chưa gửi tới phần cứng thật.", color = TextMuted, fontSize = 14.sp)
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
        DebtReportPanel(vm)
        CashFlowPanel(vm)
        DebtAgingPanel(vm)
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

