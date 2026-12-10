package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*

@Composable
fun ItemAssistantPanel(vm:DebtViewModel) {
    var expanded by remember(vm.orderCustomerId,vm.editingOrderId) { mutableStateOf(false) }
    var text by remember(vm.orderCustomerId,vm.editingOrderId) { mutableStateOf("") }
    var result by remember(vm.orderCustomerId,vm.editingOrderId) { mutableStateOf<ItemExtraction?>(null) }
    var reviewed by remember(vm.orderCustomerId,vm.editingOrderId) { mutableStateOf(false) }
    val suggestions=remember(vm.orderCustomerId,vm.dataRevision) { ItemAssistant.suggest(vm.orderCustomerId,vm.orders) }
    AppCard {
        Text("Thêm mặt hàng bằng AI",fontWeight=FontWeight.Bold)
        Text("Tách mô tả và gợi ý từ lịch sử của khách đang chọn. Chạy trên máy; kiểm tra lại giá trước khi thêm.",color=TextMuted,fontSize=12.sp)
        OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()) { Text(if(expanded) "Thu gọn trợ lý mặt hàng" else "Mở trợ lý mặt hàng") }
        if(expanded) {
            OutlinedTextField(value=text,onValueChange={text=it.take(10000);result=null;reviewed=false},
                label={Text("Mô tả mặt hàng")},placeholder={Text("Xi măng | 2 | 90000\nGạch 100 viên giá 1500")},
                minLines=3,maxLines=6,modifier=Modifier.fillMaxWidth())
            Text("Mỗi dòng một hàng: Tên | Số lượng | Đơn giá; hoặc Gạch 100 viên giá 1500. Số lượng nguyên; không đoán giá còn thiếu.",color=TextMuted,fontSize=12.sp)
            Button(onClick={result=ItemAssistant.extract(text,vm.products);reviewed=false},modifier=Modifier.fillMaxWidth()) { Text("Phân tích mặt hàng") }
            if(suggestions.isNotEmpty()) {
                Text("Khách đã mua trước đây",fontWeight=FontWeight.SemiBold)
                suggestions.forEach { suggestion ->
                    TextButton(onClick={
                        val item=suggestion.item
                        text=(text.trim()+"\n${item.name} | 1 | ${item.unitPrice}").trim()
                        result=null;reviewed=false
                    },modifier=Modifier.fillMaxWidth()) {
                        Text("${suggestion.item.name} · ${vnd(suggestion.item.unitPrice)} · ${suggestion.evidence} lượt"+
                            if(suggestion.priceVariants>1) " · có nhiều mức giá" else "")
                    }
                }
                Text("Giá thường gặp trong lịch sử, không phải báo giá hiện tại. Sửa số lượng và giá theo giao dịch này.",fontSize=12.sp,color=TextMuted)
            }
            result?.let { extraction ->
                extraction.notes.forEach { Text(it,color=Teal,fontSize=12.sp) }
                extraction.errors.forEach { Text(it,color=Rose,fontSize=12.sp) }
                extraction.items.forEach { Text("${it.name} · ${it.qty} × ${vnd(it.unitPrice)} = ${vnd(it.qty*it.unitPrice)}",fontSize=13.sp) }
                if(extraction.items.isNotEmpty() && extraction.errors.isEmpty()) {
                    Row {
                        Checkbox(reviewed,{reviewed=it})
                        Text("Tôi đã kiểm tra tên hàng, số lượng và đơn giá.",modifier=Modifier.padding(top=12.dp))
                    }
                    Button(onClick={
                        val existing=vm.formItems.filterNot { it.name.isBlank() && it.unitPrice.isBlank() }
                        if(existing.size+extraction.items.size>50) vm.toast("Mỗi đơn tối đa 50 mặt hàng.")
                        else {
                            vm.formItems.clear();vm.formItems.addAll(existing)
                            vm.formItems.addAll(extraction.items.map { DraftLine(it.name,it.qty.toString(),it.unitPrice.toString()) })
                            vm.orderReviewed=false;result=null;text="";reviewed=false;expanded=false
                            vm.toast("Đã thêm mặt hàng vào bản nháp; kiểm tra và lưu đơn để ghi sổ.")
                        }
                    },enabled=reviewed,modifier=Modifier.fillMaxWidth()) { Text("Thêm ${extraction.items.size} mặt hàng vào đơn") }
                }
            }
        }
    }
}
