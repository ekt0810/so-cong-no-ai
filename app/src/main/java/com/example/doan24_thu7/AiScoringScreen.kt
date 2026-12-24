package com.example.doan24_thu7

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*
import kotlin.math.roundToInt

@Composable
fun AiScoringScreen(vm: DebtViewModel) {
    val c=vm.selectedCustomer() ?: vm.customers.firstOrNull()
    var pending by remember { mutableStateOf<Pair<String,Long>?>(null) }
    val clipboard=LocalClipboardManager.current
    val context=LocalContext.current
    var exportText by remember { mutableStateOf("") }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) runCatching { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(exportText) } }
            .onSuccess { vm.toast("Đã xuất dữ liệu cảnh báo AI") }.onFailure { vm.toast("Không ghi được tệp") }
    }
    pending?.let { (id,amount) ->
        AlertDialog(onDismissRequest={pending=null},title={Text("Xác nhận hạn mức")},
            text={Text("Áp dụng ${vnd(amount)} cho ${vm.customers.find { it.id==id }?.name}? Đây là gợi ý thử nghiệm, cần đối chiếu tình hình thực tế. Dư nợ hiện có không thay đổi.")},
            confirmButton={TextButton(onClick={vm.submit { vm.applyLimit(id,amount) };pending=null}){Text("Áp dụng")}},
            dismissButton={TextButton(onClick={pending=null}){Text("Hủy")}})
    }
    Page {
        ScreenIntro("Phân tích tín nhiệm","Hiểu lịch sử trả nợ trước mỗi quyết định.",Icons.Default.Star)
        InfoBanner("Mô hình thử nghiệm từ dữ liệu tổng hợp; điểm và xác suất chưa được kiểm định trên khách hàng thật.",Amber)
        if(c==null) Text("Chưa có khách hàng. Quản lý cần tạo hồ sơ trước.")
        else {
            CustomerPicker(vm,c.id) { vm.selectedCustomerId=it }
            val a=vm.assess(c)
            val color=when(a.level) { RiskLevel.LOW->Teal;RiskLevel.HIGH->Rose;else->Amber }
            AppCard {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    ScoreRing(a.score,color)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(c.name,fontSize=18.sp,fontWeight=FontWeight.Bold)
                        StatusPill(a.level.label,color)
                        Text("Cập nhật ${DebtDates.display(vm.today)}",color=TextMuted,fontSize=11.sp)
                    }
                }
                HorizontalDivider(color=Line)
                Text("Ước lượng trễ hạn đơn tiếp theo: ${(a.lateProbability*100).roundToInt()}%",color=TextMain)
                Text("${a.evidenceCount} đơn có lịch sử đầy đủ · ${a.unknownCount} đơn thiếu ngày trả",color=TextMuted,fontSize=13.sp)
            }
            SectionTitle("Cơ sở đánh giá")
            AppCard { a.reasons.forEachIndexed { i,reason ->
                if(i>0) HorizontalDivider(color=Line)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Info,null,Modifier.size(16.dp),tint=Teal)
                    Text(reason,fontSize=13.sp,lineHeight=20.sp,modifier=Modifier.weight(1f))
                }
            } }
            DisclosureCard("Giải thích điểm AI","Xem tác động của 5 đặc trưng") {
                Text("Mỗi số bên dưới là giá trị đặc trưng nhân với trọng số. Giá trị lớn hơn làm tăng điểm đầu vào z của mô hình, không phải phần trăm trễ hạn.",fontSize=12.sp,color=TextMuted)
                LedgerAssistant.factors(a).forEach { (label,term) ->
                    Text(label+"   "+String.format(java.util.Locale.ROOT,"%+.3f",term))
                }
                Text("Hệ số chặn "+String.format(java.util.Locale.ROOT,"%.3f",CreditModel.INTERCEPT)+". Xác suất được tính từ tổng z qua hàm logistic.",fontSize=12.sp,color=TextMuted)
                if(a.level==RiskLevel.UNKNOWN) Text("Chưa đủ ba đơn có ngày tất toán. Cần xem lịch sử trước khi quyết định.",color=Amber)
            }
            SectionTitle("Hạn mức đề xuất")
            AppCard {
                Text(vnd(a.suggestedLimit),fontSize=26.sp,fontWeight=FontWeight.Bold,color=Teal)
                Text("Đang áp dụng: ${vnd(c.creditLimit)}")
                Text("Dư nợ hiện tại: ${vnd(a.outstanding)}")
                Text("Có thể cho nợ thêm theo gợi ý: ${vnd(a.availableCredit)}",color=Amber)
                Text(a.limitReason,color=TextMuted,fontSize=13.sp)
                if(vm.isAdmin) Button(onClick={pending=c.id to a.suggestedLimit},modifier=Modifier.fillMaxWidth()) { Text("Xem và áp dụng gợi ý") }
                else Text("Chỉ quản lý được áp dụng hạn mức.",color=TextMuted)
            }
            Button(onClick={vm.reminderTab=0;vm.open(Screen.AI_REMINDER)},modifier=Modifier.fillMaxWidth()) { Text("Soạn nhắc nợ & VietQR") }
            OutlinedButton(onClick={vm.reminderTab=1;vm.open(Screen.AI_REMINDER)},modifier=Modifier.fillMaxWidth()) { Text("Quét hóa đơn / sổ nợ") }
            OutlinedButton(onClick={vm.open(Screen.CUSTOMER_DEBT)},modifier=Modifier.fillMaxWidth()) { Text("Xem hồ sơ và lịch sử đơn") }
        }
        SectionTitle("Kết nối với phần IoT")
        AppCard {
            Text("Hàng đợi mô phỏng · chưa kết nối ESP32 thật",color=Amber,fontSize=13.sp)
            OutlinedButton(onClick={vm.sendEarlyWarning()},modifier=Modifier.fillMaxWidth()) { Text("Tạo cảnh báo sớm") }
            OutlinedButton(onClick={clipboard.setText(AnnotatedString(vm.earlyWarningPayload()));vm.toast("Đã sao chép JSON cho nhóm IoT")},modifier=Modifier.fillMaxWidth()) { Text("Sao chép dữ liệu cho IoT") }
            TextButton(onClick={exportText=vm.earlyWarningPayload();export.launch("ai-warning.json")}) { Text("Xuất tệp JSON") }
        }
        if(vm.isAdmin && vm.audit.isNotEmpty()) {
            SectionTitle("Nhật ký thao tác gần đây")
            vm.audit.takeLast(5).reversed().forEach { entry -> AppCard {
                Text(entry.action,fontWeight=FontWeight.Bold,fontSize=13.sp)
                Text("${entry.actor} · ${entry.at}",color=TextMuted,fontSize=11.sp)
                Text(entry.detail,fontSize=12.sp)
            }}
        }
    }
}
