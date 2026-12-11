package com.example.doan24_thu7.ai

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit
import java.text.Normalizer
import java.util.Locale

object DebtDates {
    private val format = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
    fun today(): LocalDate = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))
    fun parse(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim(), format) }.getOrNull()
    fun display(date: LocalDate): String = date.format(format)
    fun overdue(due: String, today: LocalDate = today()): Int = parse(due)?.let {
        ChronoUnit.DAYS.between(it, today).toInt()
    } ?: 0
}

fun normalizeText(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace('đ', 'd').replace('Đ', 'D').lowercase(Locale.ROOT)

fun normalizePhone(text:String):String {
    val digits=text.filter(Char::isDigit)
    return if(digits.length==11 && digits.startsWith("84")) "0"+digits.drop(2) else digits
}

/** Amounts are integer VND. Reject ambiguous decimals and malformed separators. */
object MoneyInput {
    const val MAX = 999_999_999_999L
    fun parse(raw: String): Long? {
        val text = normalizeText(raw).trim().replace(Regex("\\s*(vnd|dong|d|₫)\\s*$"), "").trim()
        if (text.matches(Regex("\\d{1,12}"))) return text.toLongOrNull()?.takeIf { it <= MAX }
        if (text.matches(Regex("\\d{1,3}([., ]\\d{3})+"))) {
            val separators = text.filter { !it.isDigit() }.toSet()
            if (separators.size != 1) return null
            return text.filter(Char::isDigit).toLongOrNull()?.takeIf { it <= MAX }
        }
        val match = Regex("(\\d+(?:[.,]\\d{1,3})?)\\s*(k|nghin|ngan|tr|trieu)").matchEntire(text) ?: return null
        val scale = if (match.groupValues[2] in listOf("k", "nghin", "ngan")) 1_000L else 1_000_000L
        return runCatching {
            match.groupValues[1].replace(',', '.').toBigDecimal().multiply(scale.toBigDecimal()).longValueExact()
        }.getOrNull()?.takeIf { it in 0..MAX }
    }
}

data class PaymentRecord(
    val id: String,
    val orderId: String,
    val amount: Long,
    // null means an opening balance with no known payment date; never invent timely history.
    val paidOn: String?,
    val note: String = "",
    val actor: String = "",
    val voidedAt: String = "",
    val voidedBy: String = "",
    val voidReason: String = ""
) { val isVoided: Boolean get() = voidedAt.isNotBlank() }

enum class RiskLevel(val label: String) {
    LOW("Rủi ro thấp"), MEDIUM("Cần theo dõi"), HIGH("Rủi ro cao"), UNKNOWN("Chưa đủ lịch sử")
}

data class RiskFeatures(
    val lateRate: Double,
    val meanDelay: Double,
    val overdueShare: Double,
    val utilization: Double,
    val thinHistory: Double
) { fun vector() = doubleArrayOf(lateRate, meanDelay, overdueShare, utilization, thinHistory) }

data class CreditAssessment(
    val score: Int,
    val lateProbability: Double,
    val level: RiskLevel,
    val evidenceCount: Int,
    val unknownCount: Int,
    val features: RiskFeatures,
    val reasons: List<String>,
    val suggestedLimit: Long,
    val availableCredit: Long,
    val outstanding: Long,
    val maxOverdueDays: Int,
    val limitReason: String,
    val assessedOn: String
)

data class BankSettings(
    val bankBin: String = "",
    val accountNumber: String = "",
    val accountName: String = "",
    val shopName: String = "Cửa hàng",
    val template: String = "compact2"
) {
    fun validationError(): String? = when {
        !bankBin.matches(Regex("\\d{6}")) -> "Mã BIN ngân hàng phải gồm 6 chữ số."
        !accountNumber.matches(Regex("[A-Za-z0-9]{1,19}")) -> "Số tài khoản gồm 1–19 chữ hoặc số."
        accountName.trim().isEmpty() -> "Nhập tên chủ tài khoản nhận tiền."
        shopName.trim().isEmpty() -> "Nhập tên cửa hàng."
        !template.matches(Regex("[A-Za-z0-9_]{1,64}")) -> "Mã mẫu VietQR không hợp lệ."
        else -> null
    }
}

data class AuditEntry(val at: String, val actor: String, val action: String, val detail: String)

data class DraftLine(val name: String = "", val quantity: String = "1", val unitPrice: String = "")

data class OcrDraft(
    val rawText: String,
    val customerName: String = "",
    val phone: String = "",
    val dueDate: String = "",
    val items: List<DraftLine> = emptyList(),
    val total: Long? = null,
    val prepaid: Long? = null,
    val warnings: List<String> = emptyList(),
    val source: String = "OCR trên thiết bị",
    val address: String = "",
    val company: String = "",
    val taxCode: String = "",
    val email: String = "",
    val unresolvedLines: List<String> = emptyList(),
    val acknowledgedLines: Set<String> = emptySet(),
    val itemEvidence:List<String> = emptyList(),
    val comparisonText:String = ""
)

enum class ReminderTone(val label: String) {
    FRIENDLY("Thân thiện"), FORMAL("Trang trọng"), FIRM("Nhắc rõ hạn")
}
