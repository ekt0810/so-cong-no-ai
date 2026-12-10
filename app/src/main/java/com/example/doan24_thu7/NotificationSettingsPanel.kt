package com.example.doan24_thu7

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.notifications.DebtReminders
import kotlinx.coroutines.*

@Composable
fun NotificationSessionEffect(vm:DebtViewModel) {
    val context=LocalContext.current.applicationContext
    LaunchedEffect(vm.currentUser?.email) { DebtReminders.bindAccount(context,vm.currentUser?.email.orEmpty(),vm.isAdmin) }
}
@Composable
fun NotificationSettingsPanel(vm:DebtViewModel) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var enabled by remember { mutableStateOf(DebtReminders.enabled(context)) }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        enabled=granted;DebtReminders.setEnabled(context,granted)
        vm.toast(if(granted) "Đã bật nhắc công nợ hằng ngày" else "Chưa được cấp quyền thông báo; có thể bật lại trong cài đặt Android")
    }
    DisclosureCard("Nhắc công nợ trên điện thoại","Tổng hợp hằng ngày khoảng 09:00") {
        Text("Nhắc cả khi app không mở. Android có thể trì hoãn lịch khi tiết kiệm pin. Nhắc dừng khi đăng xuất hoặc tắt tùy chọn; không gửi tin cho khách.",fontSize=12.sp,color=TextMuted)
        Text(if(vm.isAdmin) "Phạm vi: công nợ toàn cửa hàng." else "Phạm vi: khách hàng được giao cho tài khoản của bạn.",fontSize=12.sp,color=TextMuted)
        Row {
            Switch(enabled,{value->
                DebtReminders.bindAccount(context,vm.currentUser?.email.orEmpty(),vm.isAdmin)
                if(value && Build.VERSION.SDK_INT>=33 && !DebtReminders.permitted(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else { enabled=value;DebtReminders.setEnabled(context,value) }
            })
            Text("Bật nhắc hằng ngày",Modifier.padding(start=12.dp,top=12.dp))
        }
        OutlinedButton(onClick={scope.launch {
            val posted=withContext(Dispatchers.IO) { runCatching { DebtReminders.notifyCurrent(context) }.getOrDefault(false) }
            vm.toast(if(posted) "Đã hiển thị thông báo trên điện thoại" else "Không có khoản đến hạn hoặc chưa được phép thông báo")
        }},enabled=enabled,modifier=Modifier.fillMaxWidth()) { Text("Kiểm tra thông báo ngay") }
    }
}
