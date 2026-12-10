package com.example.doan24_thu7

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal class CounterSession(context: Context, prefsName: String = "counter_pair") {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    var host by mutableStateOf(prefs.getString("host", "").orEmpty()); private set
    var key by mutableStateOf(prefs.getString("key", "").orEmpty()); private set
    var status by mutableStateOf("Chờ đồng bộ")
    var linked by mutableStateOf(false)
    var lastAck by mutableStateOf("")
    var retry by mutableIntStateOf(0)
    val paired get() = host.isNotEmpty()
    fun configure(address: String, secret: String) {
        linked = false
        lastAck = ""
        status = "Chờ đồng bộ"
        host = address
        key = secret
        prefs.edit().putString("host", address).putString("key", secret).apply()
        retry++
    }
}

internal val LocalCounter = staticCompositionLocalOf<CounterSession?> { null }

@Composable
internal fun CounterSync(vm: DebtViewModel, session: CounterSession, lifecycle: Lifecycle?) {
    val context = LocalContext.current
    val host = session.host
    val key = session.key
    val frame = remember(vm.dataRevision, vm.device.buzzerSnoozed) {
        val queue = counterQueue(vm.customers, vm.orders)
        CounterFrame(queue.firstOrNull(), queue.size, vm.device.buzzerSnoozed)
    }
    LaunchedEffect(host, key, frame, vm.isLoggedIn, vm.storageError, session.retry, lifecycle) {
        session.linked = false
        if (vm.storageError != null) { session.status = "Chưa đọc được sổ"; return@LaunchedEffect }
        if (!session.paired || !vm.isLoggedIn || lifecycle == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                while (isActive) {
                    val permitted = Build.VERSION.SDK_INT < 37 || context.checkSelfPermission(
                        Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
                    if (!permitted) {
                        session.linked = false
                        session.status = "Cần quyền mạng cục bộ"
                    } else {
                        try {
                            withContext(Dispatchers.IO) { CounterLink.sync(host, key, frame) }
                            session.linked = true
                            session.status = "Đã đồng bộ"
                            session.lastAck = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) {
                            session.linked = false
                            session.status = "Chưa nhận xác nhận"
                        }
                    }
                    delay(5000)
                }
            } finally { session.linked = false; session.status = "Chờ đồng bộ" }
        }
    }
}

@Composable
internal fun CounterPanel(vm: DebtViewModel) {
    val session = LocalCounter.current ?: return
    val queue = remember(vm.dataRevision) { counterQueue(vm.customers, vm.orders) }
    val first = queue.firstOrNull()
    val live = session.paired
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        session.retry++
    }
    fun ensurePermission() {
        if (Build.VERSION.SDK_INT >= 37 && context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
            != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }
    var setup by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf(session.host) }
    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    Page {
        AppCard {
            StatusPill(if (live) session.status else if (vm.device.online) "Chế độ minh họa" else "Minh họa · ngoại tuyến", if (session.linked) Teal else Amber)
            Text("Thiết bị tại quầy", fontSize=22.sp, fontWeight=FontWeight.Bold)
            Text(if (live) "Wi-Fi · ${session.host} · xác nhận gần nhất: ${session.lastAck.ifBlank { "chưa có" }}"
                else "Xem cảnh báo theo sổ hiện tại. Ghép mạch để đưa thông tin lên OLED.", color=TextMuted)
            if (live && !session.linked) {
                Text("Kiểm tra mạng Wi-Fi, địa chỉ IP và mã ghép của mạch.", color=TextMuted)
                OutlinedButton(onClick={ensurePermission();session.retry++}) { Text("Thử kết nối lại") }
            }
        }
        AppCard {
            Text("Khoản ưu tiên trên OLED", color=TextMuted, fontSize=13.sp)
            Text(first?.customerName ?: "Đã xử lý hết", fontWeight=FontWeight.Bold, fontSize=20.sp)
            if (first != null) {
                Text(vnd(first.remaining), color=Rose, fontSize=26.sp, fontWeight=FontWeight.Bold)
                Text("${first.id} · ${dueText(first)}", color=TextMuted)
            }
            HorizontalDivider(color=Line)
            Text("Đèn " + when { first == null -> "tắt"; first.daysOverdue > 0 -> "đỏ"; else -> "vàng" } +
                "   ·   Còi " + if ((!live && !vm.device.online) || first == null || vm.device.buzzerSnoozed) "tắt" else "báo theo nhịp")
            if (live && !session.linked) Text("Đây là trạng thái chờ gửi tới mạch.",color=Amber)
            if (first != null) {
                Button(onClick={vm.openPayment(first)},modifier=Modifier.fillMaxWidth()) { Text("Mở khoản thu") }
                TextButton(onClick={vm.toggleSnooze()}) { Text(if(vm.device.buzzerSnoozed) "Bật lại âm báo" else "Tắt tiếng tại quầy") }
            }
        }
        SectionTitle("Chờ xử lý · ${queue.size} đơn")
        if (queue.isEmpty()) EmptyText("Chưa có đơn đến hạn của khách đã bật cảnh báo thiết bị.")
        queue.take(3).forEach { order -> OrderRow(order) { vm.openPayment(order) } }
        if (queue.size > 3) TextButton(onClick={vm.openTab(Screen.ALERTS)}) { Text("Xem các khoản đến hạn") }
        if (!live) {
            TextButton(onClick={vm.open(Screen.DEVICE_OFFLINE)}) { Text("Thử mất kết nối · mô phỏng") }
        }
        if (vm.isAdmin) {
            OutlinedButton(onClick={setup=!setup},modifier=Modifier.fillMaxWidth()) {
                Text(if (setup) "Đóng cấu hình" else if (live) "Quản lý ghép mạch" else "Ghép ESP32 qua Wi-Fi")
            }
            if (setup) AppCard {
                Text("Dùng cùng mạng Wi-Fi với ESP32. Lấy IP và mã 32 ký tự từ Serial Monitor của mạch.",color=TextMuted)
                AppField("IP của ESP32", address) { address=it.trim().take(15) }
                OutlinedTextField(value=secret,onValueChange={secret=it.trim().take(32)},singleLine=true,
                    label={Text("Mã ghép của mạch")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
                if(error.isNotBlank()) Text(error,color=Rose)
                Button(onClick={
                    if (!CounterLink.validHost(address) || !secret.matches(Regex("[0-9a-fA-F]{32}")))
                        error="Nhập IP mạng nội bộ và đủ 32 ký tự hex."
                    else {
                        session.configure(address,secret);secret="";error="";setup=false;ensurePermission()
                    }
                }) { Text("Kết nối mạch") }
                if(live) TextButton(onClick={session.configure("","");setup=false;secret="";address=""}) { Text("Bỏ ghép mạch") }
            }
        }
    }
}
