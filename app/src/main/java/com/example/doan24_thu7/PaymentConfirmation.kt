package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.doan24_thu7.ai.MoneyInput

private data class PaymentRequest(val orderId:String,val customer:String,val amount:Long,val remaining:Long,val revision:Int)
@Composable
fun PaymentConfirmation(vm:DebtViewModel,o:Order) {
    var request by remember(o.id,vm.sessionId) { mutableStateOf<PaymentRequest?>(null) }
    fun prepare(all:Boolean) {
        val amount=if(all) o.remaining else MoneyInput.parse(vm.paymentText)
        if(amount==null || amount<=0 || amount>o.remaining) { vm.toast("Số tiền phải lớn hơn 0 và không vượt dư nợ");return }
        request=PaymentRequest(o.id,o.customerName,amount,o.remaining,vm.dataRevision)
    }
    Button(onClick={prepare(false)},modifier=Modifier.fillMaxWidth()) { Text("Thu số tiền trên") }
    OutlinedButton(onClick={prepare(true)},modifier=Modifier.fillMaxWidth()) { Text("Trả hết ${vnd(o.remaining)}") }
    request?.let { r -> AlertDialog(onDismissRequest={request=null},title={Text("Xác nhận đã nhận tiền")},
        text={Text("${r.customer}\nĐơn ${r.orderId}\nSố tiền: ${vnd(r.amount)}\nCòn nợ sau thu: ${vnd(r.remaining-r.amount)}\nChỉ xác nhận khi đã thực nhận khoản này.")},
        confirmButton={TextButton(onClick={request=null;vm.submit { vm.payAmount(r.orderId,r.amount,r.revision) }}) { Text("Đã nhận tiền, ghi vào sổ") }},
        dismissButton={TextButton(onClick={request=null}) { Text("Kiểm tra lại") }}) }
}
