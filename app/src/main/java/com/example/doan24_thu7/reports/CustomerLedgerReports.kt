package com.example.doan24_thu7.reports

import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.*
import java.time.LocalDate

object CustomerLedgerReports {
    fun receipt(p:PaymentRecord,o:Order,c:Customer,shop:String):ExportTable {
        require(p.orderId==o.id && o.customerId==c.id)
        return ExportTable(if(p.isVoided) "PHIẾU THU ĐÃ HỦY" else "PHIẾU GHI NHẬN THU TIỀN",shop.take(90),
            listOf("Thông tin","Nội dung"),buildList {
                add(listOf("Mã phiếu",p.id));add(listOf("Ngày ghi nhận",p.paidOn ?: "Chưa rõ ngày"))
                add(listOf("Khách hàng",c.name));add(listOf("Công ty / MST","${c.company} / ${c.taxCode}"))
                add(listOf("Mã đơn",o.id));add(listOf("Số tiền ghi nhận (VND)",p.amount.toString()))
                add(listOf("Người ghi nhận",p.actor.ifBlank { "Chưa rõ" }));add(listOf("Nội dung",p.note))
                if(p.isVoided) { add(listOf("Thời điểm hủy (UTC)",p.voidedAt));add(listOf("Người hủy",p.voidedBy));add(listOf("Lý do hủy",p.voidReason)) }
                add(listOf("Trạng thái hiện tại",if(p.isVoided) "Đã hủy ghi nhận; không tính vào tiền đã thu" else "Đang được tính vào sổ thu"))
            },"Phiếu nội bộ theo dữ liệu sổ; không phải hóa đơn thuế hay xác nhận từ ngân hàng.")
    }
    fun statement(c:Customer,orders:List<Order>,today:LocalDate):ExportTable {
        val rows=orders.filter { it.customerId==c.id }.sortedWith(compareBy<Order> { DebtDates.parse(it.dueDate) }.thenBy { it.id })
        return ExportTable("ĐỐI CHIẾU CÔNG NỢ KHÁCH HÀNG","${c.name.take(70)} · ${c.phone} · ${DebtDates.display(today)}",
            listOf("Mã đơn","Ngày tạo","Hạn trả","Tổng VND","Đã thu VND","Còn nợ VND"),
            rows.map { listOf(it.id,it.createdOn ?: "Chưa rõ",it.dueDate,it.total.toString(),it.paid.toString(),it.remaining.toString()) },
            "Số dư hiện tại: tổng ${rows.sumOf { it.total }}; thu ${rows.sumOf { it.paid }}; nợ ${rows.sumOf { it.remaining }} VND.")
    }
    fun history(c:Customer,orders:List<Order>,payments:List<PaymentRecord>):ExportTable {
        val ids=orders.filter { it.customerId==c.id }.map { it.id }.toSet()
        return ExportTable("LỊCH SỬ THU VÀ HỦY GHI NHẬN",c.name.take(90),
            listOf("Ngày thu","Mã đơn","Số tiền VND","Người thu","Trạng thái","Lý do hủy"),
            payments.filter { it.orderId in ids }.sortedBy { it.paidOn?.let(DebtDates::parse) }.map {
                listOf(it.paidOn ?: "Chưa rõ",it.orderId,it.amount.toString(),it.actor,if(it.isVoided) "ĐÃ HỦY" else "Hợp lệ",it.voidReason)
            },"Khoản ĐÃ HỦY giữ lại để đối chiếu, không được tính vào số đã thu hiện tại.")
    }
}
