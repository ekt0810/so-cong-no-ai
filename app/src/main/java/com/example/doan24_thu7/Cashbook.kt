package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import java.io.Writer
import java.time.LocalDate

internal enum class CashPeriod(val label: String) {
    TODAY("Hôm nay"), WEEK("7 ngày"), MONTH("Tháng này"), ALL("Toàn bộ");

    fun includes(day: LocalDate?, today: LocalDate): Boolean = when (this) {
        ALL -> true
        TODAY -> day == today
        WEEK -> day != null && !day.isBefore(today.minusDays(6)) && !day.isAfter(today)
        MONTH -> day != null && day.year == today.year && day.month == today.month && !day.isAfter(today)
    }
}

internal data class ReceiptRow(val payment: PaymentRecord, val payer: String, val day: LocalDate?, val demo: Boolean) {
    val code get() = "PT-" + payment.id
    val keywords = normalizeText(listOf(payer, payment.orderId, code).joinToString(" "))
}

internal fun receiptRows(orders: List<Order>, payments: List<PaymentRecord>, demo: Boolean): List<ReceiptRow> {
    val ordersById = orders.associateBy { it.id }
    return payments.asReversed().mapNotNull { p ->
        val order = ordersById[p.orderId] ?: return@mapNotNull null
        ReceiptRow(p, p.payer.ifBlank { order.customerName }, p.paidOn?.let(DebtDates::parse), demo)
    }.sortedByDescending { it.day }
}

internal fun filterReceipts(rows: List<ReceiptRow>, today: LocalDate, period: CashPeriod,
                            query: String, method: PaymentMethod?): List<ReceiptRow> {
    val terms = normalizeText(query.trim()).split(Regex("\\s+")).filter(String::isNotBlank)
    return rows.filter { period.includes(it.day, today) && (method == null || it.payment.method == method) &&
        terms.all(it.keywords::contains) }
}

internal fun writeCashCsv(rows: List<ReceiptRow>, out: Writer) {
    fun cell(text: String): String {
        val value = text.replace(Regex("[\\r\\n\\t]"), " ")
        val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
    out.write("\uFEFFMã phiếu,Ngày thu,Khách hàng,Mã đơn,Hình thức,Số tiền VND,Dư sau thu VND,Người ghi nhận,Ghi chú,Dữ liệu\r\n")
    for (row in rows) {
        val p = row.payment
        out.write(listOf(cell(row.code),cell(p.paidOn.orEmpty()),cell(row.payer),cell(p.orderId),cell(p.method.label),
            p.amount.toString(),p.balanceAfter?.toString().orEmpty(),cell(p.actor),cell(p.note),cell(if(row.demo) "Minh họa" else "")).joinToString(","))
        out.write("\r\n")
    }
}
