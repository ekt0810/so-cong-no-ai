package com.example.doan24_thu7.reports

import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.*
import java.time.LocalDate

data class AgingBucket(val label:String,val count:Int,val amount:Long)
data class CashEntry(val id:String,val date:String,val orderId:String,val customer:String,val amount:Long,val actor:String,val note:String)
data class CashReport(val from:LocalDate,val to:LocalDate,val entries:List<CashEntry>,val unknownDateAmount:Long,val voidedCount:Int=0) {
    val total get()=entries.sumOf { it.amount }
    val byDay get()=entries.groupBy { it.date }.mapValues { (_,v)->v.sumOf { it.amount } }
}
object LedgerAnalytics {
    fun aging(orders:List<Order>,today:LocalDate):List<AgingBucket> {
        val bands=listOf("Chưa đến hạn","Đến hạn hôm nay","Quá hạn 1–7 ngày","Quá hạn 8–30 ngày","Quá hạn 31–90 ngày","Quá hạn trên 90 ngày")
        val groups=orders.filter { it.remaining>0 }.groupBy { o->val d=DebtDates.overdue(o.dueDate,today);when { d<0->0;d==0->1;d<=7->2;d<=30->3;d<=90->4;else->5 } }
        return bands.mapIndexed { i,label->AgingBucket(label,groups[i].orEmpty().size,groups[i].orEmpty().sumOf { it.remaining }) }
    }
    fun cash(from:LocalDate,to:LocalDate,orders:List<Order>,payments:List<PaymentRecord>,customers:List<Customer>):CashReport {
        require(from<=to) { "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc." }
        val ids=customers.map { it.id }.toSet();val allowed=orders.filter { it.customerId in ids }.associateBy { it.id }
        val relevant=payments.filter { it.orderId in allowed && !it.isVoided }
        val entries=relevant.mapNotNull { p->
            val day=p.paidOn?.let(DebtDates::parse) ?: return@mapNotNull null
            if(day !in from..to) return@mapNotNull null
            CashEntry(p.id,DebtDates.display(day),p.orderId,allowed.getValue(p.orderId).customerName,p.amount,p.actor,p.note)
        }.sortedWith(compareBy<CashEntry> { DebtDates.parse(it.date) }.thenBy { it.id })
        return CashReport(from,to,entries,relevant.filter { it.paidOn==null }.sumOf { it.amount },
            payments.count { it.orderId in allowed && it.isVoided && it.paidOn?.let(DebtDates::parse)?.let { d->d in from..to }==true })
    }
}
