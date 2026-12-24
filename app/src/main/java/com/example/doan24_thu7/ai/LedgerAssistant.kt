package com.example.doan24_thu7.ai

import com.example.doan24_thu7.Customer
import java.time.LocalDate
import kotlin.math.ln
import kotlin.math.sqrt

/** Closed set of read-only store questions. No generated money or remote queries. */
enum class Question(val label:String, val examples:List<String>) {
    BALANCE("Tổng dư nợ", listOf("tổng dư nợ bao nhiêu","khách còn nợ bao nhiêu","tổng tiền phải thu","ai còn nợ","dư nợ hiện tại")),
    LATE("Nợ quá hạn", listOf("ai đang quá hạn","ai đang trễ hạn","khách nào quá hạn","bao nhiêu tiền đã quá hạn","nợ quá hạn bao nhiêu")),
    TODAY("Đến hạn hôm nay", listOf("hôm nay đến hạn","hôm nay ai đến hạn","hôm nay cần thu bao nhiêu","ai phải trả hôm nay")),
    WEEK("7 ngày tới", listOf("sắp đến hạn","bảy ngày tới","đến hạn trong 7 ngày tới","tuần tới phải thu bao nhiêu")),
    CASH("Đã thu hôm nay", listOf("hôm nay đã thu bao nhiêu","hôm nay thu được bao nhiêu","tiền đã nhận hôm nay","phiếu thu hôm nay")),
    LIMIT("Phần vượt hạn mức", listOf("ai vượt hạn mức","vượt hạn mức bao nhiêu","khách nào vượt hạn mức")),
    RISK("Dư nợ nhóm rủi ro cao", listOf("nợ rủi ro cao","ai rủi ro cao","khách nào có nguy cơ trễ hạn cao","nhóm rủi ro cao"))
}
data class AnswerRow(val customerId:String,val name:String,val amount:Long)
data class LedgerAnswer(val total:Long,val count:Int,val rows:List<AnswerRow>)

object LedgerAssistant {
    private fun words(s:String) = normalizeText(s).replace(Regex("[^a-z0-9 ]")," ")
        .split(Regex("\\s+")).filter { it.isNotBlank() && it !in setOf("cho","toi","xem","la","vay","nhe","xin","biet") }

    private fun terms(w:List<String>) = (w + w.zipWithNext { a,b -> "$a $b" }).toSet()
    private val samples = Question.entries.flatMap { q -> (q.examples+q.label).map { q to terms(words(it)) } }
    private val idf = samples.flatMap { it.second }.groupingBy { it }.eachCount()
        .mapValues { (_,count) -> 1.0 + ln((samples.size+1.0)/(count+1.0)) }

    private fun vector(features:Set<String>):Map<String,Double> {
        val raw=features.associateWith { (idf[it] ?: 1.0) * if(' ' in it) 1.5 else 1.0 }
        val norm=sqrt(raw.values.sumOf { it*it }).coerceAtLeast(1.0)
        return raw.mapValues { it.value/norm }
    }
    private val fitted = samples.map { it.first to vector(it.second) }.groupBy({it.first},{it.second})

    // Binary TF-IDF for words and adjacent pairs. Reject unfamiliar or ambiguous input.
    fun classify(text:String):Question? {
        if(text.length>140) return null
        val w=words(text)
        if(w.size<2 || w.any { it !in idf }) return null
        val features=terms(w)
        // Accent folding makes "qua" in "hôm qua" indistinguishable from "quá".
        // Reject unsupported time ranges before similarity can map them to today's receipts.
        if ("hom qua" in features || "tuan qua" in features) return null
        val cash = features.any { it in setOf("da thu","da nhan","phieu thu","thu duoc") }
        if (cash && "hom nay" !in features) return null
        if ("hom nay" in features && ("7" in features || "bay" in features || "tuan" in features)) return null
        val query=vector(features)
        val ranked=fitted.map { (kind,examples) ->
            kind to examples.maxOf { doc -> query.entries.sumOf { (t,v) -> v*(doc[t] ?: 0.0) } }
        }.sortedByDescending { it.second }
        val best=ranked.first()
        if ((best.first==Question.CASH) != cash) return null
        return best.first.takeIf { best.second >= .52 && best.second - ranked[1].second >= .10 }
    }

    fun factors(a:CreditAssessment):List<Pair<String,Double>> {
        val names=listOf("Tỷ lệ trả trễ","Số ngày trễ","Tỷ trọng nợ quá hạn","Sử dụng hạn mức","Thiếu lịch sử")
        return a.features.vector().mapIndexed { i,value -> names[i] to value*CreditModel.WEIGHTS[i] }
            .sortedByDescending { it.second }
    }

    // Query the same authorized customers and immutable ledger snapshot used by AI today.
    fun summarize(q:Question, scope:List<Customer>, index:LedgerIndex, day:LocalDate,
                  scores:Map<String,CreditAssessment> = emptyMap()):LedgerAnswer {
        val rows=scope.mapNotNull { c ->
            val debt=index.debtByCustomer[c.id] ?: 0L
            val amount=when(q) {
                Question.BALANCE -> debt
                Question.LIMIT -> (debt-c.creditLimit).coerceAtLeast(0L)
                Question.CASH -> index.payments(c.id).filter { it.paidOn?.let(DebtDates::parse)==day }.sumOf { it.amount }
                Question.RISK -> {
                    val a=scores[c.id] ?: CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day)
                    if(a.level==RiskLevel.HIGH && a.evidenceCount>=3) debt else 0L
                }
                else -> index.orders(c.id).sumOf { o ->
                    val days=DebtDates.overdue(o.dueDate,day)
                    val match=when(q) {
                        Question.LATE -> days>0
                        Question.TODAY -> days==0
                        Question.WEEK -> days in -7..-1
                        else -> false
                    }
                    if(match) o.remaining else 0L
                }
            }
            if(amount>0) AnswerRow(c.id,c.name,amount) else null
        }
        val top=rows.sortedWith(compareByDescending<AnswerRow>{it.amount}.thenBy{it.customerId}).take(3)
        return LedgerAnswer(rows.sumOf { it.amount },rows.size,top)
    }
}
