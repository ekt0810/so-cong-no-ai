package com.example.doan24_thu7

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*

@Composable
fun LedgerAssistantPanel(vm:DebtViewModel, report:IntelligenceReport) {
    var input by remember(vm.sessionId, vm.aiAllCustomers) { mutableStateOf("") }
    val kind=remember(input) { LedgerAssistant.classify(input) }
    val answer=kind?.let { report.answers[it] }
    DisclosureCard("Hỏi sổ bằng tiếng Việt","7 chủ đề · tính trực tiếp trên sổ, dùng được ngoại tuyến") {
        Text("Ví dụ “Ai đang trễ hạn?” hoặc chọn một chủ đề. Kết quả theo phạm vi đã chọn ở trên.",
            fontSize=13.sp,color=TextMuted)
        OutlinedTextField(input,{input=it.take(140)},Modifier.fillMaxWidth(),
            label={Text("Hỏi về công nợ")},singleLine=true)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Question.entries.forEach { q ->
                FilterChip(selected=kind==q,onClick={input=q.label},label={Text(q.label)})
            }
        }
        if(input.isNotBlank() && (kind==null || answer==null)) {
            Text("Chưa xác định được câu hỏi. Chọn một chủ đề để tra cứu.",color=Amber)
        } else if(kind!=null && answer!=null) {
            Text(kind.label,fontWeight=FontWeight.Bold)
            Text(vnd(answer.total),fontSize=24.sp,fontWeight=FontWeight.Bold,color=Teal)
            val note=when(kind) {
                Question.WEEK -> "Từ ngày mai đến hết ngày thứ bảy tính từ hôm nay."
                Question.CASH -> "Chỉ tính phiếu có ngày thu hôm nay, bỏ phiếu đã hủy."
                Question.RISK -> "Mô hình thử nghiệm, loại khách chưa đủ lịch sử. Không phải dự báo số tiền mất."
                Question.LIMIT -> "Chỉ tính phần dư nợ vượt hạn mức hiện tại."
                else -> "Tính từ các đơn còn dư nợ."
            }
            Text(note,fontSize=12.sp,color=TextMuted)
            Text(report.analyzedOn+" · "+answer.count+" khách có số tiền dương"+
                if(answer.count>3) " · hiện 3 khoản lớn nhất" else "",fontSize=12.sp,color=TextMuted)
            answer.rows.forEach { r ->
                HorizontalDivider(color=Line)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(r.name,Modifier.weight(1f))
                    Text(vnd(r.amount),fontWeight=FontWeight.SemiBold)
                }
                TextButton(onClick={
                    if(vm.intelligenceReady && vm.intelligence===report && vm.aiCustomers().any { it.id==r.customerId }) {
                        vm.selectedCustomerId=r.customerId
                        vm.open(Screen.CUSTOMER_DEBT)
                    }
                }) { Text("Đối chiếu hồ sơ "+r.customerId) }
            }
        }
    }
}
