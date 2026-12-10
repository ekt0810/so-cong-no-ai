package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.StringWriter
import java.time.LocalDate

class CashbookTest {
    private val today = LocalDate.of(2026,11,26)
    @Test fun legacyLedgerKeepsUnknownsAndReviewedPaymentIsImmutable() = runBlocking {
        val legacy = JSONObject(SnapshotCodec.encode(DemoData.create(today)))
        val array = legacy.getJSONArray("payments")
        for (i in 0 until array.length()) listOf("payer","shop","method","balanceAfter").forEach { array.getJSONObject(i).remove(it) }
        val old = SnapshotCodec.decode(legacy.toString())
        assertTrue(old.payments.all { it.balanceAfter == null && it.method == PaymentMethod.UNRECORDED })
        val repo = object : DebtRepository {
            var data = old
            override fun load() = data
            override fun save(data: DebtSnapshot) { this.data=SnapshotCodec.decode(SnapshotCodec.encode(data)) }
        }
        val vm=DebtViewModel(repo){today}
        vm.loginEmail="nv1@gmail.com";vm.loginPassword="190305";vm.login()
        val order=vm.orders.first { it.remaining>1000 }
        vm.openPayment(order);vm.paymentText="1000"
        vm.pay(false,PaymentMethod.TRANSFER,"Lần 1",order,1000L)
        val saved = repo.data.payments.last()
        assertEquals(order.remaining-1000,saved.balanceAfter)
        assertEquals(order.customerName,saved.payer)
        assertEquals(PaymentMethod.TRANSFER,saved.method)
        assertEquals(saved.id,vm.receiptId)
        vm.paymentText="1000";vm.pay(false,PaymentMethod.CASH,"",order,1000L)
        assertEquals(saved,repo.data.payments.last())
        vm.openPayment(vm.selectedOrder()!!);vm.pay(true)
        assertEquals(saved,repo.load().payments.first { it.id==saved.id })
    }
    @Test fun exactPeriodFiltersRespectUnknownDatesAndCsvUsesFilteredRows() {
        val order=DemoData.create(today).orders.first()
        fun payment(id:String,day:LocalDate?) = PaymentRecord(id,order.id,4000,day?.let(DebtDates::display),
            "=SUM(0), \"thu\"",method=PaymentMethod.CASH,payer="Đỗ An")
        val rows=receiptRows(listOf(order),listOf(payment("a",today.minusDays(6)),payment("b",today.minusDays(7)),
            payment("c",null),payment("d",today.plusDays(1))),false)
        val selected = filterReceipts(rows,today,CashPeriod.WEEK,"do an",PaymentMethod.CASH)
        assertEquals(listOf("a"),selected.map { it.payment.id })
        assertEquals(2,filterReceipts(rows,today,CashPeriod.MONTH,"",null).size)
        assertEquals(4,filterReceipts(rows,today,CashPeriod.ALL,"",null).size)
        val csv=StringWriter().also { writeCashCsv(selected,it) }.toString()
        assertTrue(csv.startsWith("\uFEFF"));assertTrue(csv.contains("\"'=SUM(0), \"\"thu\"\"\""))
        assertFalse(csv.contains("PT-c"));assertTrue(csv.contains("PT-a"))
    }
}
