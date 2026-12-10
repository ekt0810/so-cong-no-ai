package com.example.doan24_thu7.data

import com.example.doan24_thu7.ai.*

/** Validate before both atomic writes and restores. Never normalize corrupt money into apparently valid totals. */
object LedgerValidator {
    fun validate(s:DebtSnapshot) {
        require(s.customers.size<=5000 && s.orders.size<=20000 && s.payments.size<=50000 && s.products.size<=5000 && s.audit.size<=5000) { "Vượt giới hạn dữ liệu cục bộ." }
        fun ids(values:List<String>) { require(values.all { it.isNotBlank() && it.length<=100 } && values.distinct().size==values.size) { "Mã bản ghi trống hoặc trùng." } }
        ids(s.customers.map { it.id });ids(s.orders.map { it.id });ids(s.payments.map { it.id });ids(s.products.map { it.id })
        require(s.products.all { it.validationError()==null }) { "Danh mục mặt hàng không hợp lệ." }
        require(s.products.map { it.sku.lowercase() }.distinct().size==s.products.size) { "SKU mặt hàng bị trùng." }
        require(s.customers.all { c -> c.name.isNotBlank() && c.creditLimit in 0..MoneyInput.MAX &&
            listOf(c.name,c.phone,c.address,c.company,c.taxCode,c.email,c.companyAddress,c.note,c.assignedTo).all { it.length<=2000 } })
        val customerIds=s.customers.map { it.id }.toSet();val orderIds=s.orders.map { it.id }.toSet()
        require(s.payments.all { it.orderId in orderIds && it.amount in 1..MoneyInput.MAX && (it.paidOn==null || DebtDates.parse(it.paidOn)!=null) }) { "Khoản thu không hợp lệ." }
        require(s.payments.all { p ->
            p.note.length<=2000 && p.actor.length<=200 && p.voidReason.length<=500 && p.voidedBy.length<=200 &&
            if(p.isVoided) runCatching { java.time.Instant.parse(p.voidedAt) }.isSuccess && p.voidedBy.isNotBlank() && p.voidReason.trim().length>=5
            else p.voidedAt.isEmpty() && p.voidedBy.isEmpty() && p.voidReason.isEmpty()
        }) { "Thông tin hủy khoản thu không hợp lệ." }
        val paid=s.payments.filterNot { it.isVoided }.groupBy { it.orderId }.mapValues { (_,rows)->rows.fold(0L) { sum,p -> Math.addExact(sum,p.amount) } }
        require(s.orders.all { o ->
            o.customerId in customerIds && o.total in 1..MoneyInput.MAX && o.paid in 0..o.total &&
                DebtDates.parse(o.dueDate)!=null && (o.createdOn==null || DebtDates.parse(o.createdOn)!=null) &&
                o.items.size in 1..50 && o.items.all { it.name.isNotBlank() && it.name.length<=2000 && it.qty in 1..100000 && it.unitPrice in 1..MoneyInput.MAX/it.qty } &&
                o.items.fold(0L) { sum,i -> Math.addExact(sum,Math.multiplyExact(i.qty.toLong(),i.unitPrice)) }==o.total &&
                (paid[o.id] ?: 0L)==o.paid
        }) { "Tổng đơn hoặc lịch sử thu không khớp." }
        require(s.deviceConfig.validationError()==null)
    }
}
