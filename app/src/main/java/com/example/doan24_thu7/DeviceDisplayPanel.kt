package com.example.doan24_thu7

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun DeviceDisplayPanel(vm:DebtViewModel) {
    val output=vm.deviceOutput()
    val pageCount=(output.debts.size+output.tasks.size).coerceAtLeast(1)
    var page by remember { mutableIntStateOf(0) }
    LaunchedEffect(output.debts,output.tasks,vm.device.online) {
        page=0
        while(vm.device.online && pageCount>1) { delay(5000);page=(page+1)%pageCount }
    }
    val selected=page.coerceIn(0,pageCount-1)
    AppCard {
        Text("ESP32 · mô phỏng OLED",fontWeight=FontWeight.Bold)
        Text("Mô phỏng tại ứng dụng, chưa kết nối mạch thật.",color=TextMuted,fontSize=12.sp)
        if(!vm.device.online) InfoBanner("Mất Wi-Fi: đang hiển thị trạng thái nhận lần cuối. Kết nối lại để cập nhật công nợ và AI.")
        Column(Modifier.fillMaxWidth().background(Color(0xFF10231F),RoundedCornerShape(12.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(if(vm.device.online) "WI-FI OK  •  ${selected+1}/$pageCount" else "WI-FI OFFLINE",color=Color(0xFF8BE8BB),fontFamily=FontFamily.Monospace,fontSize=12.sp)
            val debt=output.debts.getOrNull(selected)
            val task=output.tasks.getOrNull(selected-output.debts.size)
            Text(when { debt!=null -> debt.name; task!=null -> "AI: ${task.title}"; output.alertLevel==1 -> "Sắp đến hạn"; else -> "Không có nợ đến hạn" },color=Color.White,fontWeight=FontWeight.Bold)
            Text(when { debt!=null -> "${vnd(debt.amount)} · ${if(debt.dueToday) "Đến hạn hôm nay" else "Quá hạn"}"; task!=null -> task.reason; output.alertLevel==1 -> vnd(output.upcomingAmount); else -> "Đèn và còi đang tắt" },color=Color(0xFFB9F3D5),fontSize=13.sp)
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            StatusPill(when(output.alertLevel) {
                1 -> "LED chậm"
                2,3 -> "LED bật"
                else -> "LED tắt"
            },if(output.alertLevel>0) Rose else Teal)
            StatusPill(if(output.buzzerOn) "Còi bật" else "Còi tắt",if(output.buzzerOn) Amber else Teal)
        }
        if(output.upcomingAmount>0L) Text("Còn 1–3 ngày: "+vnd(output.upcomingAmount),color=Amber)
        Text(when(output.alertLevel) {
            3 -> "Quá hạn · LED 2 lần/giây" + if(output.buzzerOn) " · 2 tiếng khi chuyển mức" else ""
            2 -> "Hôm nay · LED 2 lần/giây" + if(output.buzzerOn) " · 1 tiếng khi chuyển mức" else ""
            1 -> "Sắp đến hạn · LED 1 lần/giây, không còi"
            else -> "Chưa có khoản cần cảnh báo"
        },fontSize=12.sp,color=TextMuted)
        if(output.quiet) Text("Trong giờ yên lặng: tắt còi, giữ cảnh báo LED.",color=TextMuted,fontSize=12.sp)
        Text("Công nợ toàn cửa hàng · việc AI của ${vm.currentUser?.name.orEmpty()}. Mỗi trang tự chuyển sau 5 giây.",color=TextMuted,fontSize=12.sp)
        if(pageCount>1) OutlinedButton(onClick={page=(selected+1)%pageCount},modifier=Modifier.fillMaxWidth()) { Text("Trang OLED tiếp theo") }
        OutlinedButton(onClick={vm.toggleSnooze()},enabled=vm.device.online,modifier=Modifier.fillMaxWidth()) { Text(if(vm.device.buzzerSnoozed) "Bật lại còi" else "Tạm tắt còi") }
    }
}
