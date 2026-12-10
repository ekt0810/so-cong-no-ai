package com.example.doan24_thu7.reports

import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.DebtDates
import java.time.LocalDate

enum class ReportDateBasis(val label:String) { DUE("Hạn thanh toán"), CREATED("Ngày tạo đơn") }
data class ReportQuery(val from:LocalDate,val to:LocalDate,val basis:ReportDateBasis=ReportDateBasis.DUE,val includeSettled:Boolean=false)
data class ReportRow(val orderId:String,val customer:String,val company:String,val phone:String,
    val date:String,val total:Long,val paid:Long,val remaining:Long)
data class DebtReport(val query:ReportQuery,val shop:String,val actor:String,val scope:String,val exportedAt:String,
    val rows:List<ReportRow>,val unknownDates:Int=0) {
    val total get()=rows.sumOf { it.total }
    val paid get()=rows.sumOf { it.paid }
    val remaining get()=rows.sumOf { it.remaining }
}
object DebtReports {
    fun build(query:ReportQuery,orders:List<Order>,customers:List<Customer>,shop:String,actor:String,scope:String,exportedAt:String):DebtReport {
        require(!query.from.isAfter(query.to)) { "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc." }
        val people=customers.associateBy { it.id }
        val eligible=orders.filter { it.customerId in people && (query.includeSettled || it.remaining>0) }
        fun date(order:Order)=if(query.basis==ReportDateBasis.DUE) DebtDates.parse(order.dueDate) else order.createdOn?.let(DebtDates::parse)
        val rows=eligible.mapNotNull { order ->
            val date=date(order) ?: return@mapNotNull null
            if(date !in query.from..query.to) return@mapNotNull null
            val customer=people.getValue(order.customerId)
            date to ReportRow(order.id,customer.name,customer.company,customer.phone,DebtDates.display(date),order.total,order.paid,order.remaining)
        }.sortedWith(compareBy<Pair<LocalDate,ReportRow>> { it.first }.thenBy { it.second.customer }.thenBy { it.second.orderId }).map { it.second }
        require(rows.size<=5000) { "Báo cáo vượt 5.000 đơn. Chọn khoảng ngày ngắn hơn để xuất." }
        return DebtReport(query,shop,actor,scope,exportedAt,rows,eligible.count { date(it)==null })
    }
}
