package com.example.doan24_thu7.ai

import com.example.doan24_thu7.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Immutable indexes shared by screens and automatic analysis; never scan the whole ledger per customer. */
class LedgerIndex(orders: List<Order>, payments: List<PaymentRecord>) {
    val ordersByCustomer = orders.groupBy { it.customerId }
    val paymentsByOrder = payments.filterNot { it.isVoided }.groupBy { it.orderId }
    val debtByCustomer = ordersByCustomer.mapValues { (_, rows) -> rows.sumOf { it.remaining } }
    fun orders(id: String) = ordersByCustomer[id].orEmpty()
    fun payments(id: String) = orders(id).flatMap { paymentsByOrder[it.id].orEmpty() }
}

enum class AiActionKind { OVERDUE, DUE_SOON, HIGH_RISK, OVER_LIMIT, CHECK_HISTORY, BANK_SETUP }
data class AiAction(val key: String, val customerId: String, val title: String, val reason: String,
    val kind: AiActionKind, val priority: Int, val amount: Long, val tone: ReminderTone)
data class IntelligenceReport(
    val actions: List<AiAction> = emptyList(), val customerCount: Int = 0,
    val overdueAmount: Long = 0, val dueNext7Days: Long = 0,
    val insufficientHistory: Int = 0, val analyzedOn: String = "", val elapsedMs: Long = 0,
    val answers: Map<Question, LedgerAnswer> = emptyMap()
)

object IntelligenceEngine {
    fun tone(a: CreditAssessment): ReminderTone = when {
        a.maxOverdueDays >= 7 -> ReminderTone.FIRM
        a.maxOverdueDays > 0 || a.level == RiskLevel.HIGH -> ReminderTone.FORMAL
        else -> ReminderTone.FRIENDLY
    }

    /** Policy recommendations accompany the trained logistic model; they are not new ML predictions. */
    suspend fun analyze(customers: List<Customer>, index: LedgerIndex, bank: BankSettings,
                        today: LocalDate, assessments: Map<String, CreditAssessment>,
                        acknowledged: Set<String>, canConfigureBank: Boolean = true): IntelligenceReport {
        val started = System.nanoTime()
        val actions = mutableListOf<AiAction>()
        var overdue = 0L; var due7 = 0L; var thin = 0
        for (c in customers) {
            currentCoroutineContext().ensureActive()
            val a = assessments[c.id] ?: continue
            if (a.evidenceCount < 3) thin++
            val active = index.orders(c.id).filter { it.remaining > 0 }
            overdue += active.filter { DebtDates.overdue(it.dueDate,today) > 0 }.sumOf { it.remaining }
            due7 += active.filter { DebtDates.overdue(it.dueDate,today) in -7..0 }.sumOf { it.remaining }
            if (a.outstanding == 0L) continue
            val daysUntil = active.mapNotNull { DebtDates.parse(it.dueDate) }
                .minOrNull()?.let { ChronoUnit.DAYS.between(today,it).toInt() } ?: Int.MAX_VALUE
            val recentlyPaid = index.payments(c.id).any {
                it.paidOn?.let(DebtDates::parse)?.let { date -> date in today.minusDays(1)..today } == true
            }
            val (kind, priority, reason) = when {
                a.maxOverdueDays >= 30 -> Triple(AiActionKind.OVERDUE,100,"Quá hạn ${a.maxOverdueDays} ngày; ưu tiên đối chiếu, trao đổi kế hoạch trả và kiểm tra hạn mức.")
                a.maxOverdueDays > 0 -> Triple(AiActionKind.OVERDUE,80,"Quá hạn ${a.maxOverdueDays} ngày. " + if(recentlyPaid) "Vừa ghi nhận thanh toán; đối chiếu số dư còn lại trước khi nhắc." else "Soạn sẵn lời nhắc theo số dư hiện tại.")
                a.outstanding > c.creditLimit -> Triple(AiActionKind.OVER_LIMIT,70,"Dư nợ vượt hạn mức đang áp dụng; quản lý kiểm tra trước đơn tiếp theo.")
                daysUntil <= 3 && !recentlyPaid -> Triple(AiActionKind.DUE_SOON,60,if(daysUntil==0) "Đến hạn hôm nay; đã chuẩn bị bản nháp nhắc nợ." else "Còn $daysUntil ngày đến hạn gần nhất; nhắc nhẹ để khách chủ động.")
                a.level == RiskLevel.HIGH && daysUntil <= 7 && !recentlyPaid -> Triple(AiActionKind.HIGH_RISK,50,"Mô hình thử nghiệm báo rủi ro cao và có đơn đến hạn trong 7 ngày; cần kiểm tra lịch sử.")
                a.unknownCount > 0 -> Triple(AiActionKind.CHECK_HISTORY,20,"Có ${a.unknownCount} đơn tất toán thiếu ngày thanh toán; bổ sung bằng chứng trước khi tin vào gợi ý.")
                else -> continue
            }
            // A payment, a new day or a changed classification revives a materially changed action.
            val key = "${today};${c.id};${a.outstanding};${kind.name};${a.maxOverdueDays}"
            if(key !in acknowledged) actions += AiAction(key,c.id,c.name,reason,kind,priority,a.outstanding,tone(a))
        }
        if (canConfigureBank && bank.validationError()!=null && actions.any { it.kind != AiActionKind.CHECK_HISTORY }) {
            val key="$today;BANK_SETUP"
            if(key !in acknowledged) actions += AiAction(key,"","Hoàn tất tài khoản VietQR",
                "Có khoản cần theo dõi nhưng chưa đủ thông tin nhận tiền. Quản lý cấu hình để bản nháp có mã QR.",
                AiActionKind.BANK_SETUP,40,0,ReminderTone.FRIENDLY)
        }
        val answers = Question.entries.associateWith { kind ->
            currentCoroutineContext().ensureActive()
            LedgerAssistant.summarize(kind, customers, index, today, assessments)
        }
        return IntelligenceReport(actions.sortedWith(compareByDescending<AiAction> { it.priority }
            .thenByDescending { it.amount }.thenBy { it.customerId }),customers.size,overdue,due7,thin,
            DebtDates.display(today),(System.nanoTime()-started)/1_000_000,answers)
    }
}
