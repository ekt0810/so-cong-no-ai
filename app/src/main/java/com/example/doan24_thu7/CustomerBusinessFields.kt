package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CustomerBusinessFields(vm:DebtViewModel) {
    SectionTitle("Thông tin công ty và người phụ trách")
    AppField("Tên công ty",vm.custCompany) { vm.custCompany=it.take(2000) }
    AppField("Mã số thuế",vm.custTaxCode) { vm.custTaxCode=it.take(14) }
    AppField("Email liên hệ",vm.custEmail,keyboard=KeyboardType.Email) { vm.custEmail=it.take(2000) }
    AppField("Địa chỉ công ty",vm.custCompanyAddress) { vm.custCompanyAddress=it.take(2000) }
    AppField("Ghi chú khách hàng",vm.custNote) { vm.custNote=it.take(2000) }
    Text("Phân công quyền truy cập khách hàng",color=TextMuted)
    // Wrap in rows rather than a wide menu so all account names remain accessible at large font sizes.
    (listOf("" to "Chưa phân công")+vm.accounts.map { it.email to it.name }).forEach { (email,name) ->
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            RadioButton(vm.custAssignedTo==email,{vm.custAssignedTo=email})
            TextButton(onClick={vm.custAssignedTo=email},modifier=Modifier.weight(1f)) { Text(if(email.isBlank()) name else "$name · $email") }
        }
    }
}

@Composable
fun CustomerBusinessDetails(c:Customer,vm:DebtViewModel) {
    listOf("Công ty" to c.company,"Mã số thuế" to c.taxCode,"Email" to c.email,
        "Địa chỉ công ty" to c.companyAddress,"Ghi chú" to c.note).filter { it.second.isNotBlank() }.forEach { (label,value) ->
        Text("$label: $value",color=TextMuted,fontSize=13.sp)
    }
    Text("Phụ trách: "+(vm.accounts.find { it.email==c.assignedTo }?.name ?: c.assignedTo.ifBlank { "Chưa phân công" }),color=TextMuted,fontSize=13.sp)
}
