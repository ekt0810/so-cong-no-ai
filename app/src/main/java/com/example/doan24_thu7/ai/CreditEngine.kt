package com.example.doan24_thu7.ai

import com.example.doan24_thu7.Customer
import com.example.doan24_thu7.Order
import java.time.LocalDate
import kotlin.math.exp
import kotlin.math.roundToInt

/** Deterministic feature extraction and logistic inference, with no Android/network dependency. */
object CreditEngine {
    fun assess(customer: Customer, allOrders: List<Order>, payments: List<PaymentRecord>,
               today: LocalDate = DebtDates.today()): CreditAssessment {
        val orders = allOrders.filter { it.customerId == customer.id }
        val debt = orders.sumOf { it.remaining }
        val active = orders.filter { it.remaining > 0 }
        val overdue = active.filter { DebtDates.overdue(it.dueDate, today) > 0 }
        val maxDays = overdue.maxOfOrNull { DebtDates.overdue(it.dueDate, today) } ?: 0
        val delays = mutableListOf<Int>()
        var unknown = 0
        val paymentsByOrder = payments.filterNot { it.isVoided }.groupBy { it.orderId }
        orders.filter { it.remaining == 0L && it.total > 0 }.forEach { order ->
            val ledger = paymentsByOrder[order.id].orEmpty()
            val due = DebtDates.parse(order.dueDate)
            if (due == null || ledger.sumOf { it.amount } != order.total ||
                ledger.any { it.paidOn == null || DebtDates.parse(it.paidOn) == null || DebtDates.parse(it.paidOn)!! > today }) {
                unknown++
            } else {
                val settled = ledger.maxOf { DebtDates.parse(it.paidOn!!)!! }
                delays += java.time.temporal.ChronoUnit.DAYS.between(due, settled).toInt().coerceAtLeast(0)
            }
        }
        val lateCount = delays.count { it > 0 }
        val lateRate = (lateCount + 1.0) / (delays.size + 2.0) // Laplace smoothing
        val meanDelay = if (delays.isEmpty()) 0.0 else (delays.average() / 30).coerceIn(0.0, 1.0)
        val share = if (debt == 0L) 0.0 else overdue.sumOf { it.remaining }.toDouble() / debt
        val usage = if (customer.creditLimit <= 0L) { if (debt > 0) 1.0 else 0.0 }
                    else (debt.toDouble() / customer.creditLimit / 2).coerceIn(0.0, 1.0)
        val features = RiskFeatures(lateRate, meanDelay, share, usage, 1 - delays.size.coerceAtMost(10) / 10.0)
        val z = CreditModel.INTERCEPT + features.vector().zip(CreditModel.WEIGHTS.toList()).sumOf { (a,b) -> a*b }
        val probability = 1 / (1 + exp(-z))
        val level = when {
            delays.size < 3 -> RiskLevel.UNKNOWN
            probability >= .55 -> RiskLevel.HIGH
            probability >= .25 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        val ids = orders.map { it.id }.toSet()
        val paid90 = payments.filter {
            val date = it.paidOn?.let(DebtDates::parse)
            !it.isVoided && it.orderId in ids && date != null && date > today.minusDays(90) && date <= today
        }.sumOf { it.amount }
        val factor = when (level) { RiskLevel.LOW -> 1.5; RiskLevel.MEDIUM -> 1.0; RiskLevel.HIGH -> .5; RiskLevel.UNKNOWN -> .5 }
        val base = (paid90 / 3.0 * factor).toLong().coerceIn(0, 50_000_000)
        val limit = when {
            maxDays >= 30 -> 0L
            delays.size < 3 -> minOf(1_000_000L, maxOf(500_000L, base))
            else -> (base / 100_000) * 100_000
        }
        val explanation = when {
            maxDays >= 30 -> "Có nợ quá hạn từ 30 ngày: đề xuất tạm dừng cấp thêm nợ, quản lý xem xét."
            delays.size < 3 -> "Chưa đủ 3 đơn tất toán có ngày trả: hạn mức khởi đầu tối đa 1 triệu đồng."
            else -> "Tiền đã thu trong 90 ngày / 3 × hệ số $factor; làm tròn xuống 100.000 đ, trần 50 triệu."
        }
        val reasons = buildList {
            add("${delays.size} đơn tất toán có đủ lịch sử; $lateCount đơn trả trễ.")
            if (unknown > 0) add("$unknown đơn thiếu ngày trả, không dùng làm bằng chứng trả đúng hạn.")
            if (overdue.isNotEmpty()) add("${overdue.size} đơn đang quá hạn; lâu nhất $maxDays ngày.")
            else add("Hiện không có dư nợ quá hạn.")
            add("Dư nợ sử dụng ${(usage * 200).roundToInt()}% hạn mức đang áp dụng (hiển thị tối đa 200%).")
            if (delays.size < 3) add("Ít dữ liệu: cần quản lý kiểm tra thủ công trước khi áp dụng hạn mức.")
        }
        return CreditAssessment(((1-probability)*100).roundToInt().coerceIn(0,100), probability, level,
            delays.size, unknown, features, reasons, limit, (limit-debt).coerceAtLeast(0), debt,
            maxDays, explanation, DebtDates.display(today))
    }
}
