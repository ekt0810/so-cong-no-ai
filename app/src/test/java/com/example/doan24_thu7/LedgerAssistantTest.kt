package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LedgerAssistantTest {
    private val day = LocalDate.of(2026,12,20)
    private val c = Customer("C","Khách thử","","",1000,true)
    private fun sale(id:String, days:Long, total:Long=100, paid:Long=0, who:Customer=c) =
        Order(id,who.id,who.name,"",DebtDates.display(day.plusDays(days)),
            listOf(OrderItem("A",1,total)),total,paid,0)
    private val hidden=c.copy(id="hidden",name="Ngoài phạm vi")
    private val orders=listOf(sale("old",-1,100,20),sale("now",0),sale("1",1),
        sale("7",7),sale("8",8),sale("paid",-10,100,100),sale("out",-1,99999,0,hidden))
    private val receipts=listOf(PaymentRecord("p","old",20,DebtDates.display(day)),
        PaymentRecord("cancel","old",50,DebtDates.display(day),voidedAt="2026-12-20T04:00:00Z"),
        PaymentRecord("paid","paid",100,null),PaymentRecord("other","out",999,DebtDates.display(day)))
    private val index=LedgerIndex(orders,receipts)
    private fun result(kind:Question) = LedgerAssistant.summarize(kind,listOf(c),index,day)
    @Test fun vietnameseWithAndWithoutAccents() {
        val cases=mapOf("AI đang trễ hạn?" to Question.LATE, "khach nao qua han" to Question.LATE,
            "Tổng dư nợ là bao nhiêu?" to Question.BALANCE, "Đã thu hôm nay" to Question.CASH,
            "Hôm nay đến hạn" to Question.TODAY, "7 ngày tới" to Question.WEEK,
            "ai vượt hạn mức" to Question.LIMIT, "Nợ rủi ro cao" to Question.RISK)
        cases.forEach { (q,k) -> assertEquals(q,k, LedgerAssistant.classify(q)) }
    }
    @Test fun uncertainOrWriteRequestsHaveNoAnswer() {
        listOf("", "?", "mưa ngày mai", "xóa nợ quá hạn", "đã thu hôm qua", "chuyển tiền",
            "hạn","gửi tin nhắc nợ", "đã thu 500000 hôm nay").forEach {
            assertNull(it,LedgerAssistant.classify(it))
        }
    }
    @Test fun rejectMixedTimeWindows() {
        listOf("da thu hom qua","đã thu 7 ngày tới","phiếu thu tuần qua","hôm nay và 7 ngày tới",
            "hôm nay 7 ngày tới").forEach { assertNull(it, LedgerAssistant.classify(it)) }
    }
    @Test fun everyPresetMapsToItsOwnAnswer() {
        Question.entries.forEach { q ->
            (q.examples+q.label).forEach { assertEquals(it,q,LedgerAssistant.classify(it)) }
        }
    }
    @Test fun topThreeNeverTruncateTheTotal() {
        val people=(1..5).map { c.copy(id="C$it") }
        val sales=people.mapIndexed { i,p -> sale("O$i",1,(i+1)*100L,who=p) }
        val r=LedgerAssistant.summarize(Question.WEEK,people,LedgerIndex(sales,emptyList()),day)
        assertEquals(1500L,r.total);assertEquals(5,r.count)
        assertEquals(listOf(500L,400L,300L),r.rows.map { it.amount })
    }
    @Test fun ledgerPartitionsAreDisjointAndScoped() {
        assertEquals(80L,result(Question.LATE).total)
        assertEquals(100L,result(Question.TODAY).total)
        assertEquals(200L,result(Question.WEEK).total)
        assertEquals(480L,result(Question.BALANCE).total)
        assertEquals(listOf(c.id),result(Question.LATE).rows.map { it.customerId })
    }
    @Test fun cashSkipsVoidsUnknownDatesAndHiddenCustomers() = assertEquals(20L,result(Question.CASH).total)
    @Test fun excessMeansOnlyThePortionAboveTheLimit() {
        val r=LedgerAssistant.summarize(Question.LIMIT,listOf(c.copy(creditLimit=400)),index,day)
        assertEquals(80L,r.total)
    }
    @Test fun insufficientHistoryDoesNotPredictHighRisk() = assertEquals(0L,result(Question.RISK).total)
    @Test fun explanationsReconstructTheModel() {
        val a=CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day)
        val parts=LedgerAssistant.factors(a)
        assertEquals(5,parts.size)
        val z=CreditModel.INTERCEPT+parts.sumOf { it.second }
        assertEquals(a.lateProbability,1.0/(1.0+kotlin.math.exp(-z)),1e-10)
    }
    @Test fun emptyScopeIsAlwaysEmpty() {
        Question.entries.forEach { assertEquals(0L,LedgerAssistant.summarize(it,emptyList(),index,day).total) }
    }
    @Test fun updatingCashInvalidatesAnswers()=runBlocking {
        val vm=DebtViewModel(null){day}
        vm.loginEmail="admin1@gmail.com"; vm.loginPassword="190305";vm.login()
        vm.setAiScope(true); vm.refreshIntelligence()
        val old=vm.intelligence.answers.getValue(Question.BALANCE).total
        val o=vm.orders.first { it.remaining>=1000 }
        vm.payAmount(o.id,1000,vm.dataRevision)
        assertFalse(vm.intelligenceReady)
        vm.refreshIntelligence()
        assertEquals(old-1000,vm.intelligence.answers.getValue(Question.BALANCE).total)
    }
}
