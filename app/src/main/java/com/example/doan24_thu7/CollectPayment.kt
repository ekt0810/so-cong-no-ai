package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import com.example.doan24_thu7.ai.MoneyInput
import com.example.doan24_thu7.ai.PaymentMethod

private data class ReviewedPayment(val order: Order, val amount: Long, val method: PaymentMethod, val note: String)

@Composable
internal fun CollectPayment(vm: DebtViewModel, order: Order) {
    var method by rememberSaveable(order.id) { mutableStateOf<PaymentMethod?>(null) }
    var note by rememberSaveable(order.id) { mutableStateOf("") }
    var reviewed by remember { mutableStateOf<ReviewedPayment?>(null) }
    val amount = MoneyInput.parse(vm.paymentText)
    val valid = amount != null && amount in 1..order.remaining
    AppCard {
        SectionTitle("Ghi nhận khoản thu")
        AppField("Số tiền khách trả (đ)",vm.paymentText,keyboard=KeyboardType.Number) { vm.paymentText=it.take(25) }
        if (valid) Text("Còn lại sau khi thu · ${vnd(order.remaining-requireNotNull(amount))}",color=Teal,fontSize=13.sp)
        else if (vm.paymentText.isNotBlank()) Text("Số tiền phải lớn hơn 0 và tối đa ${vnd(order.remaining)}.",color=Rose)
        Text("Hình thức thanh toán",color=TextMuted,fontSize=13.sp)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf(PaymentMethod.CASH,PaymentMethod.TRANSFER).forEach { choice ->
                FilterChip(method==choice,{ method=choice },label={Text(choice.label)})
            }
        }
        AppField("Ghi chú (tùy chọn)",note) { note=it.take(160) }
        Button(onClick={ reviewed=ReviewedPayment(order,requireNotNull(amount),requireNotNull(method),note) },
            enabled=valid && method!=null && !vm.saving,modifier=Modifier.fillMaxWidth()) { Text("Kiểm tra khoản thu") }
    }
    reviewed?.let { draft ->
        AlertDialog(onDismissRequest={reviewed=null},title={Text("Xác nhận đã nhận tiền")},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(draft.order.customerName,fontWeight=FontWeight.Bold)
                Text(draft.order.id,color=TextMuted)
                Text("${vnd(draft.amount)} · ${draft.method.label}",fontWeight=FontWeight.Bold,color=Teal)
                Text("Dư nợ sau lần thu · ${vnd(draft.order.remaining-draft.amount)}")
                if(draft.note.isNotBlank()) Text(draft.note)
            }
        },confirmButton={Button(onClick={
            reviewed=null
            vm.submit { vm.pay(false,draft.method,draft.note,draft.order,draft.amount) }
        }) { Text("Ghi sổ") }},dismissButton={TextButton(onClick={reviewed=null}) { Text("Sửa lại") }})
    }
}
