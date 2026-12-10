package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class AutoIntelligenceTest {
    private val day=LocalDate.of(2026,11,12)
    private fun vm()=DebtViewModel(null){day}.also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    @Test fun countryPrefixMatchesSameCustomerWithoutGuessingUnknownPhone() {
        val vm=vm();vm.parseOcr("Khách hàng: Nguyễn Văn Hùng\nSĐT: +84 908 412 889\nTổng tiền: 1000")
        assertEquals("KH-014",vm.ocrCustomerId)
        vm.parseOcr("Khách hàng: Nguyễn Văn Hùng\nSĐT: 0912345678\nTổng tiền: 1000")
        assertEquals("",vm.ocrCustomerId)
    }
    @Test fun automaticActionsFollowPaymentAndAcknowledgement()=runBlocking {
        val vm=vm();vm.refreshIntelligence()
        assertTrue(vm.intelligenceReady)
        val first=vm.intelligence.actions.first { it.customerId.isNotBlank() }
        vm.acknowledge(first);assertFalse(vm.intelligenceReady)
        vm.refreshIntelligence();assertFalse(vm.intelligence.actions.any { it.key==first.key })
        vm.orders.filter { it.customerId==first.customerId && it.remaining>0 }.toList().forEach { vm.openPayment(it);vm.pay(true) }
        vm.refreshIntelligence()
        assertFalse(vm.intelligence.actions.any { it.customerId==first.customerId })
        assertEquals(0L,vm.debtOf(first.customerId))
    }
    @Test fun changingDayInvalidatesScoresAndDailyAcknowledgements()=runBlocking {
        var now=day;val vm=DebtViewModel(null){now};vm.loginEmail="admin1@gmail.com";vm.loginPassword="190305";vm.login()
        vm.refreshIntelligence();val action=vm.intelligence.actions.first { it.customerId.isNotBlank() }
        vm.acknowledge(action);vm.refreshIntelligence()
        now=now.plusDays(1);vm.refreshDate();assertFalse(vm.intelligenceReady)
        vm.refreshIntelligence();assertTrue(vm.intelligence.actions.any { it.customerId==action.customerId })
    }
    @Test fun settledCustomersNeverReceiveReminderActions()=runBlocking {
        val c=Customer("c","Khách","0900000000","",1_000_000,true)
        val o=Order("o","c",c.name,c.phone,DebtDates.display(day.minusDays(45)),listOf(OrderItem("A",1,1000)),1000,1000,45)
        val index=LedgerIndex(listOf(o),listOf(PaymentRecord("p","o",1000,DebtDates.display(day))))
        val a=CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day)
        val r=IntelligenceEngine.analyze(listOf(c),index,BankSettings(),day,mapOf(c.id to a),emptySet())
        assertTrue(r.actions.isEmpty());assertEquals(0L,r.overdueAmount)
    }
    @Test fun thinHistoryDoesNotHideSevereObservedOverdue()=runBlocking {
        val c=Customer("c","Khách","0900000000","",1000000,true)
        val o=Order("o","c",c.name,c.phone,DebtDates.display(day.minusDays(45)),listOf(OrderItem("A",1,1000)),1000,0,45)
        val index=LedgerIndex(listOf(o),emptyList());val a=CreditEngine.assess(c,listOf(o),emptyList(),day)
        assertEquals(RiskLevel.UNKNOWN,a.level)
        val r=IntelligenceEngine.analyze(listOf(c),index,BankSettings(),day,mapOf(c.id to a),emptySet())
        assertEquals(100,r.actions.first().priority);assertEquals(ReminderTone.FIRM,r.actions.first().tone)
    }
    @Test fun indexedAssessmentIsEquivalentToFullLedger() {
        val data=DemoData.create(day);val index=LedgerIndex(data.orders,data.payments)
        data.customers.forEach { c -> assertEquals(CreditEngine.assess(c,data.orders,data.payments,day),CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day)) }
    }
    @Test fun boundedGateRejectsBurstAndRetainsCapacityDuringCleanup()=runBlocking {
        val gate=AiWorkGate(maxWaiting=1);val started=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>()
        val first=launch { gate.run { started.complete(Unit);try { awaitCancellation() } finally { withContext(NonCancellable) { release.await() } } } }
        started.await()
        val second=async { gate.run { "second" } };yield()
        try { gate.run { fail("Must not run") };fail("Expected busy") } catch(_:AiBusyException) { }
        first.cancel();yield();assertEquals(1,gate.load.value.running);assertEquals(1,gate.load.value.waiting)
        release.complete(Unit);first.join();assertEquals("second",second.await())
        assertEquals(0,gate.load.value.running);assertEquals(0,gate.load.value.waiting);assertEquals(1,gate.load.value.rejected)
    }
    @Test fun queueTimeoutAndFailureDoNotLeakSlots()=runBlocking {
        val gate=AiWorkGate(1,30);val start=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>()
        val job=launch { gate.run { start.complete(Unit);release.await() } };start.await()
        try { gate.run { fail("Queue must expire") };fail("Expected timeout") } catch(_:AiBusyException) { }
        assertEquals(0,gate.load.value.waiting);release.complete(Unit);job.join()
        try { gate.run { error("engine failed") } } catch(_:IllegalStateException) { }
        assertEquals("recovered",gate.run { "recovered" });assertEquals(0,gate.load.value.running)
    }
    @Test fun fiveThousandCustomersUseIndexedLedgerAndBoundedActions()=runBlocking {
        val customers=(1..5000).map { Customer("c$it","Khách $it","0900000000","",1_000_000,true) }
        val orders=customers.flatMap { c -> (1..4).map { n -> Order("${c.id}-$n",c.id,c.name,c.phone,DebtDates.display(day.minusDays(n.toLong())),listOf(OrderItem("A",1,1000)),1000,0,n) } }
        val start=System.nanoTime();val index=LedgerIndex(orders,emptyList())
        val scores=customers.associate { it.id to CreditEngine.assess(it,index.orders(it.id),emptyList(),day) }
        val result=IntelligenceEngine.analyze(customers,index,BankSettings(),day,scores,emptySet())
        assertEquals(5001,result.actions.size);assertEquals(20_000_000L,result.overdueAmount)
        println("BENCHMARK 5000 customers / 20000 orders: ${(System.nanoTime()-start)/1_000_000} ms on test host")
    }
    @Test fun concurrentPaymentsCannotOverwriteCommittedLedger()=runBlocking {
        val saved=java.util.concurrent.atomic.AtomicReference(DemoData.create(day))
        val entered=CompletableDeferred<Unit>();val release=java.util.concurrent.CountDownLatch(1)
        val repository=object:DebtRepository {
            override fun load()=saved.get()
            override fun save(data:DebtSnapshot) { entered.complete(Unit);release.await();saved.set(data) }
        }
        val vm=DebtViewModel(repository){day};vm.loginEmail="admin1@gmail.com";vm.loginPassword="190305";vm.login()
        val order=vm.orders.first { it.remaining>1000 };vm.openPayment(order);vm.paymentText="1000"
        val first=launch { vm.pay(false) };entered.await()
        val second=launch { vm.pay(false) };yield();release.countDown();joinAll(first,second)
        assertEquals(order.paid+1000,vm.selectedOrder()!!.paid)
        assertEquals(vm.payments.toList(),saved.get().payments)
    }
}
