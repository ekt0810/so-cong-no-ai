package com.example.doan24_thu7

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.doan24_thu7.ai.*

@Composable
fun OrderFormScreen(vm: DebtViewModel) {
    Page {
        ScreenIntro(if(vm.editingOrderId==null) "Đơn hàng mới" else "Sửa đơn ${vm.editingOrderId}","Kiểm tra thông tin, rồi xác nhận để ghi vào sổ.",Icons.Default.List)
        if(vm.editingOrderId==null && vm.ocrOrderFingerprint==null) OutlinedButton(onClick={vm.reminderTab=1;vm.open(Screen.AI_REMINDER)},modifier=Modifier.fillMaxWidth()) { Text("Chọn / chụp ảnh để điền đơn bằng OCR") }
        Text("Khách hàng nhận nợ", color=TextMuted)
        if(vm.editingOrderId==null) CustomerPicker(vm,vm.orderCustomerId) { vm.selectOrderCustomer(it) }
        val customer=vm.orderCustomer()
        Text(if(customer!=null) "${customer.name} · ${customer.phone}" else "Chọn khách hàng nhận nợ")
        vm.ocrOrderFingerprint?.let {
            SectionTitle("Bước 3 · Kiểm tra và xác nhận lưu")
            Text("Đơn điền từ OCR. Đối chiếu lại từng trường; chưa lưu vào sổ nợ.",color=Amber)
            vm.ocrExpectedTotal?.let { Text("Tổng đọc trên chứng từ: ${vnd(it)}",color=TextMuted) }
        }
        CatalogPickerPanel(vm)
        ItemAssistantPanel(vm)
        vm.formItems.forEachIndexed { index, line ->
            AppCard {
                Text("Mặt hàng ${index+1}",fontWeight=FontWeight.Bold)
                AppField("Tên hàng",line.name) { vm.formItems[index]=line.copy(name=it); vm.orderReviewed=false }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    AppField("Số lượng",line.quantity,Modifier.weight(1f),KeyboardType.Number) { vm.formItems[index]=line.copy(quantity=it); vm.orderReviewed=false }
                    AppField("Đơn giá (đ)",line.unitPrice,Modifier.weight(2f),KeyboardType.Number) { vm.formItems[index]=line.copy(unitPrice=it); vm.orderReviewed=false }
                }
                if(vm.formItems.size>1) TextButton(onClick={vm.formItems.removeAt(index);vm.orderReviewed=false}) { Text("Xóa dòng",color=Rose) }
            }
        }
        OutlinedButton(onClick={vm.formItems.add(DraftLine());vm.orderReviewed=false},enabled=vm.formItems.size<50,modifier=Modifier.fillMaxWidth()) { Text("+ Thêm mặt hàng") }
        if(vm.editingOrderId==null) AppField("Tiền đã trả (đ)",vm.ordPrepaid,keyboard=KeyboardType.Number) { vm.ordPrepaid=it;vm.orderReviewed=false }
        else Text("Đã thu: ${vm.ordPrepaid} đ · ghi nhận thu thêm tại màn Thanh toán",color=TextMuted)
        AppField("Hạn trả dd/MM/yyyy",vm.ordDue) { vm.ordDue=it;vm.orderReviewed=false }
        val total=vm.draftTotal()
        val remain=(total-(MoneyInput.parse(vm.ordPrepaid) ?: 0)).coerceAtLeast(0)
        AppCard {
            Text("Tổng tiền: ${vnd(total)}")
            Text("Còn nợ: ${vnd(remain)}",color=Amber,fontWeight=FontWeight.Bold)
            val c=vm.orderCustomer()
            val prior=vm.orders.filter { it.customerId==c?.id && it.id!=vm.editingOrderId }.sumOf { it.remaining }
            if(c!=null && prior+remain>c.creditLimit) Text("Dư nợ sau đơn này vượt hạn mức đang áp dụng ${vnd(c.creditLimit)}. Cần quản lý xem xét.",color=Rose)
            if(vm.ocrExpectedTotal!=null && total!=vm.ocrExpectedTotal) Text("Tổng mặt hàng khác tổng OCR. Chỉ xác nhận khi đã đối chiếu chứng từ.",color=Rose)
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Checkbox(checked=vm.orderReviewed,onCheckedChange={vm.orderReviewed=it})
            Text("Tôi đã kiểm tra khách hàng, các mặt hàng, số đã trả và hạn trả.")
        }
        Button(onClick={vm.submit { vm.saveOrder() }},enabled=vm.orderReviewed,modifier=Modifier.fillMaxWidth()) { Text("Xác nhận và lưu đơn") }
        OutlinedButton(onClick={vm.back()},modifier=Modifier.fillMaxWidth()) { Text("Hủy") }
    }
}
