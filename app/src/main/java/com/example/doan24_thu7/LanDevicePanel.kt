package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.iot.*
import kotlinx.coroutines.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

@Composable
fun LanSyncEffect(vm:DebtViewModel) {
    val context=LocalContext.current.applicationContext
    val lifecycle=(LocalContext.current as? LifecycleOwner)?.lifecycle
    LaunchedEffect(vm) { vm.attachLan(context) }
    val bridge=vm.lanBridge
    LaunchedEffect(vm.sessionId,bridge?.config,vm.dataRevision,vm.intelligenceReady,vm.device.buzzerSnoozed,lifecycle) {
        if(bridge==null) return@LaunchedEffect
        bridge.resetSession()
        lifecycle?.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while(vm.isAdmin && bridge.config.enabled) {
                bridge.synchronize(vm.latestDeviceOutput(),vm.currentUser!!.email)
                delay(5000)
            }
        }
    }
}
@Composable
fun LanDevicePanel(vm:DebtViewModel) {
    if(!vm.isAdmin) { Text("Chỉ Admin được cấu hình và điều khiển thiết bị.");return }
    val bridge=vm.lanBridge ?: return
    val scope=rememberCoroutineScope()
    var host by remember(bridge.config) { mutableStateOf(bridge.config.host) }
    var port by remember(bridge.config) { mutableStateOf(bridge.config.port.toString()) }
    var key by remember { mutableStateOf("") }
    var enabled by remember(bridge.config) { mutableStateOf(bridge.config.enabled) }
    var saving by remember { mutableStateOf(false) }
    fun saveConfig() { saving=true;scope.launch {
        try { bridge.configure(LanConfig(enabled,host.trim(),port.toIntOrNull() ?: 0),key);key="";vm.toast("Đã lưu cấu hình LAN") }
        catch(e:CancellationException) { throw e } catch(e:Exception) { vm.toast(e.message ?: "Không lưu được cấu hình") } finally { saving=false }
    } }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if(granted) saveConfig() else vm.toast("Chưa được cấp quyền mạng nội bộ; LAN chưa được bật")
    }
    DisclosureCard("ESP32 qua mạng nội bộ",if(bridge.config.enabled) bridge.status else "Tắt LAN · app đang dùng mô phỏng") {
        Text("Kết nối thiết bị cùng mạng Wi-Fi bằng IP riêng. Firmware và hướng dẫn đấu nối nằm trong thư mục firmware của mã nguồn.",fontSize=12.sp,color=TextMuted)
        if(vm.isAdmin) {
            AppField("IP ESP32 trong LAN",host) { host=it.take(15) }
            AppField("Cổng HTTP",port,keyboard=KeyboardType.Number) { port=it.take(5) }
            OutlinedTextField(key,{key=it.take(128)},label={Text(if(bridge.hasKey) "Khóa mới (để trống để giữ khóa)" else "Khóa thiết bị")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
            Text("Khóa được mã hóa trên điện thoại, không đưa vào bản sao lưu. Kênh HTTP chỉ dùng trong mạng riêng tin cậy.",fontSize=12.sp,color=TextMuted)
            Row { Switch(enabled,{enabled=it});Text("Bật đồng bộ ESP32 thật",Modifier.padding(start=10.dp,top=12.dp)) }
            Button(onClick={if(enabled && !bridge.permitted()) permission.launch("android.permission.ACCESS_LOCAL_NETWORK") else saveConfig()},enabled=!saving,modifier=Modifier.fillMaxWidth()) { Text("Lưu kết nối LAN") }
        }
        Text(bridge.status,color=if(bridge.ack!=null) Teal else Amber)
        if(bridge.lastAckAt.isNotBlank()) Text("ACK gần nhất: ${bridge.lastAckAt}",fontSize=12.sp,color=TextMuted)
        bridge.ack?.let { ack ->
            val label=when(ack.alertLevel) {
                0 -> "Không có cảnh báo"
                1 -> "Sắp đến hạn · chớp chậm"
                2 -> "Hôm nay · chớp nhanh"
                3 -> "Quá hạn · chớp nhanh"
                else -> "Giao thức cũ · LED "+if(ack.led) "bật" else "tắt"
            }
            Text("Thiết bị xác nhận: "+label+if(ack.buzzer) " · cho phép còi" else " · tắt còi",fontSize=13.sp)
        }
        Text("Khi app đang mở, gửi trạng thái mới nhất mỗi 5 giây. Firmware tự tắt còi khi quá 120 giây không nhận cập nhật.",fontSize=12.sp,color=TextMuted)
    }
}
