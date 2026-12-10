package com.example.doan24_thu7

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.reports.CustomerLedgerReports

@Composable
fun CustomerStatementPanel(vm:DebtViewModel,c:Customer) {
    DisclosureCard("Đối chiếu công nợ của khách","Bảng đơn hàng và lịch sử thu / hủy ghi nhận") {
        Text("Số dư tại thời điểm xuất; gồm cả đơn đã tất toán. Ngày tạo/thu cũ bị thiếu được ghi Chưa rõ.",fontSize=12.sp,color=TextMuted)
        Text("Bảng đối chiếu đơn hàng")
        TableExportButtons(vm,CustomerLedgerReports.statement(c,vm.orders,vm.today),"Doi-chieu-${c.id}")
        Text("Lịch sử thu và khoản đã hủy")
        TableExportButtons(vm,CustomerLedgerReports.history(c,vm.orders,vm.payments),"Lich-su-thu-${c.id}")
    }
}
