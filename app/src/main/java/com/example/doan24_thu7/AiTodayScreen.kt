package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*

@Composable
fun AiSummaryCard(vm:DebtViewModel) {
    AppCard(onClick={vm.open(Screen.AI_TODAY)}) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            IconTile(Icons.Default.Star,Indigo)
            Column(Modifier.weight(1f)) {
                Text("AI tự động theo dõi",fontWeight=FontWeight.Bold)
                Text(if(vm.intelligenceReady) "${vm.intelligence.actions.size} việc cần xem · ${vm.intelligence.customerCount} khách đã phân tích"
                    else vm.intelligenceError ?: "Đang cập nhật theo giao dịch mới…",color=TextMuted,fontSize=12.sp)
            }
            Icon(Icons.Default.KeyboardArrowRight,null,tint=Indigo)
        }
        Text("Xem việc AI đề xuất",color=Teal,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
    }
}

@Composable
fun AiTodayScreen(vm:DebtViewModel) {
    val load by OcrWork.gate.load.collectAsState()
    val report=vm.intelligence
    // Read readiness with the report during composition, not later inside the lazy builder.
    val ready=vm.intelligenceReady
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(16.dp),contentPadding=PaddingValues(top=20.dp,bottom=28.dp)) {
        item("intro") { ScreenIntro("Hôm nay nên xử lý gì?","Trợ lý tự cập nhật sau giao dịch và khi sang ngày mới trong lúc mở app.",Icons.Default.Star) }
        item("personal") {
            AppCard {
                Text("Gợi ý cho ${vm.currentUser?.name.orEmpty()}",fontWeight=FontWeight.Bold)
                Text("Theo khách được phân công; trạng thái đã xem được lưu riêng từng tài khoản.",color=TextMuted,fontSize=12.sp)
                if(vm.isAdmin) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(!vm.aiAllCustomers,{vm.setAiScope(false)},label={Text("Việc của tôi")})
                    FilterChip(vm.aiAllCustomers,{vm.setAiScope(true)},label={Text("Toàn cửa hàng")})
                }
                if(vm.isAdmin && !vm.aiAllCustomers) Text("Bao gồm khách chưa phân công để quản lý tiếp nhận.",fontSize=12.sp,color=TextMuted)
            }
        }
        item("tools") {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick={vm.open(Screen.AI_SCORING)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=12.dp)) { Text("Tín nhiệm",fontSize=12.sp) }
                FilledTonalButton(onClick={vm.reminderTab=0;vm.open(Screen.AI_REMINDER)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=12.dp)) { Text("Nhắc nợ",fontSize=12.sp) }
                FilledTonalButton(onClick={vm.reminderTab=1;vm.open(Screen.AI_REMINDER)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp,vertical=12.dp)) { Text("Quét OCR",fontSize=12.sp) }
            }
        }
        if(ready) item("assistant") { LedgerAssistantPanel(vm,report) }
        item("summary") {
            if(ready) {
                Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        KpiCard("Đang quá hạn",vnd(report.overdueAmount),"Ưu tiên đối chiếu",Rose,Modifier.weight(1f))
                        KpiCard("Đến hạn trong 7 ngày",vnd(report.dueNext7Days),"Gồm cả hôm nay",Teal,Modifier.weight(1f))
                    }
                    Text("${report.customerCount} khách đã phân tích · ${report.analyzedOn}",color=TextMuted,fontSize=11.sp)
                }
            } else {
                AppCard { LinearProgressIndicator(Modifier.fillMaxWidth());Text(vm.intelligenceError ?: "Đang phân tích dữ liệu mới…") }
            }
        }
        if(ready) {
            item("heading") { SectionTitle("Đề xuất ưu tiên · ${report.actions.size}") }
            if(report.actions.isEmpty()) item("empty") { EmptyText("Không có việc mới cần ưu tiên. AI sẽ đánh giá lại khi dữ liệu thay đổi.") }
            items(report.actions,key={it.key},contentType={"action"}) { action ->
                val color=if(action.priority>=80) Rose else if(action.priority>=50) Amber else Indigo
                AppCard {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        if(action.customerId.isNotBlank()) PersonAvatar(action.title) else IconTile(Icons.Default.Settings,Indigo)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text(action.title,fontWeight=FontWeight.Bold,fontSize=16.sp)
                            StatusPill(when(action.kind) {
                                AiActionKind.OVERDUE->"Cần thu hồi";AiActionKind.DUE_SOON->"Sắp đến hạn"
                                AiActionKind.OVER_LIMIT->"Vượt hạn mức";AiActionKind.HIGH_RISK->"Cần kiểm tra"
                                AiActionKind.CHECK_HISTORY->"Bổ sung lịch sử";AiActionKind.BANK_SETUP->"Thiết lập VietQR"
                            },color)
                        }
                    }
                    Text(action.reason,color=TextMuted,fontSize=13.sp,lineHeight=20.sp)
                    if(action.amount>0) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("Dư nợ",color=TextMuted,fontSize=13.sp)
                        Text(vnd(action.amount),fontWeight=FontWeight.Bold)
                    }
                    Button(onClick={vm.openAction(action)},modifier=Modifier.fillMaxWidth()) {
                        Text(when(action.kind) { AiActionKind.BANK_SETUP->"Mở cài đặt";AiActionKind.CHECK_HISTORY,AiActionKind.OVER_LIMIT->"Xem phân tích";else->"Xem bản nháp nhắc nợ" })
                    }
                    TextButton(onClick={vm.submit { vm.acknowledge(action) }},modifier=Modifier.align(Alignment.CenterHorizontally)) { Text("Đã xem hôm nay",fontSize=12.sp) }
                }
            }
        }
        item("load") {
            DisclosureCard("Trạng thái xử lý AI","${load.running}/1 OCR đang chạy · ${load.waiting}/2 đang chờ") {
                Text("${load.completed} hoàn tất · ${load.rejected} lượt bận · ${load.cancelled} lượt dừng · ${load.failed} lỗi",fontSize=12.sp,color=TextMuted)
                Text("Khi quá tải, app giới hạn hàng chờ và báo thử lại. Bộ nhớ thấp thì chế độ Tự động dùng OCR nhẹ. Bạn vẫn có thể xem hồ sơ trong lúc nhận diện.",color=TextMuted,fontSize=12.sp)
                Text("${report.insufficientHistory} khách chưa đủ 3 đơn tất toán có ngày trả.",fontSize=12.sp,color=TextMuted)
                Text("Số đến hạn theo lịch không phải dự báo chắc chắn sẽ thu được.",fontSize=12.sp,color=TextMuted)
            }
        }
        item("review") {
            InfoBanner("AI chuẩn bị gợi ý và bản nháp. Bạn xác nhận trước khi gửi tin, ghi nhận tiền, lưu chứng từ hoặc đổi hạn mức.")
        }
        item("model") { Text("Điểm tín nhiệm là mô hình thử nghiệm từ dữ liệu tổng hợp; chưa kiểm định trên khách hàng thật.",color=TextMuted,fontSize=11.sp) }
    }
}
