package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class AiDomainTest {
    private val today=LocalDate.of(2026,11,11)
    private val customer=Customer("C1","Khách A","0900000000","",10_000_000,true)
    private fun order(id: String="O1",due: String="01/11/2026",total: Long=1_000_000,paid: Long=0) =
        Order(id,customer.id,customer.name,customer.phone,due,listOf(OrderItem("Hàng",1,total)),total,paid,0)

    @Test fun strictDatesRejectImpossibleAndTrailingText() {
        assertNull(DebtDates.parse("31/02/2026"));assertNull(DebtDates.parse("01/11/2026abc"))
        assertNotNull(DebtDates.parse("29/02/2024"));assertEquals(10,DebtDates.overdue("01/11/2026",today))
        assertEquals(0,DebtDates.overdue("11/11/2026",today));assertEquals(-1,DebtDates.overdue("12/11/2026",today))
    }
    @Test fun vietnameseMoneySupportsGroupsAndUnits() {
        assertEquals(3_850_000L,MoneyInput.parse("3.850.000 đ"));assertEquals(3_850_000L,MoneyInput.parse("3,85 tr"))
        assertEquals(250_000L,MoneyInput.parse("250k"));assertEquals(1_200_000L,MoneyInput.parse("1 200 000 VND"))
    }
    @Test fun invalidMoneyNeverSilentlyLosesCharacters() {
        listOf("-1000","1.2","12..000","1,000.000","abc1000","9999999999999","").forEach { assertNull(it,MoneyInput.parse(it)) }
    }
    @Test fun parserExtractsLabeledInvoiceWithoutInventingMissingFields() {
        val d=InvoiceParser.parse("Khách hàng: Nguyễn Văn Hùng\nSĐT: 0908412889\nXi măng | 2 | 100.000\nTổng tiền: 200.000 đ\nĐã trả: 50.000\nHạn trả: 20/11/2026")
        assertEquals("Nguyễn Văn Hùng",d.customerName);assertEquals("0908412889",d.phone)
        assertEquals(200_000L,d.total);assertEquals(50_000L,d.prepaid);assertEquals("20/11/2026",d.dueDate)
        assertEquals(1,d.items.size);assertTrue(d.warnings.isEmpty())
    }
    @Test fun parserDoesNotMistakeInvoiceDateForDueDateOrPhoneForAmount() {
        val d=InvoiceParser.parse("Ngày lập: 11/11/2026\nSĐT: 0908412889\nChưa rõ tiền")
        assertEquals("",d.dueDate);assertNull(d.total);assertTrue(d.items.isEmpty());assertTrue(d.warnings.isNotEmpty())
    }
    @Test fun parserFlagsMismatchAndImpossibleDate() {
        val d=InvoiceParser.parse("Hàng | 2 | 100.000\nTổng tiền: 300.000\nHạn trả: 31/02/2026")
        assertEquals("",d.dueDate);assertTrue(d.warnings.any { it.contains("không bằng") })
    }
    @Test fun parserTotalNeverInventsAnItem() {
        val d=InvoiceParser.parse("Tổng tiền: 3850000")
        assertTrue(d.items.isEmpty());assertTrue(d.warnings.any { it.contains("Chưa có mặt hàng") })
    }
    @Test fun emptyOcrNeverProducesSampleOrder() {
        val d=InvoiceParser.parse("");assertTrue(d.items.isEmpty());assertNull(d.total);assertEquals("",d.customerName)
    }
    @Test fun newCustomerIsUnknownAndLimited() {
        val a=CreditEngine.assess(customer,emptyList(),emptyList(),today)
        assertEquals(RiskLevel.UNKNOWN,a.level);assertTrue(a.suggestedLimit<=1_000_000);assertEquals(0,a.evidenceCount)
    }
    @Test fun unknownHistoricalDatesAreNotCountedAsOnTime() {
        val o=order(paid=1_000_000)
        val a=CreditEngine.assess(customer,listOf(o),listOf(PaymentRecord("P",o.id,o.total,null)),today)
        assertEquals(0,a.evidenceCount);assertEquals(1,a.unknownCount)
    }
    @Test fun finalPartialPaymentDeterminesSettlementDate() {
        val o=order(paid=1_000_000)
        val a=CreditEngine.assess(customer,listOf(o),listOf(PaymentRecord("P1",o.id,500_000,"25/10/2026"),PaymentRecord("P2",o.id,500_000,"05/11/2026")),today)
        assertEquals(1,a.evidenceCount);assertTrue(a.reasons.first().contains("1 đơn trả trễ"))
    }
    @Test fun futurePaymentsAreExcludedFromEvidence() {
        val o=order(paid=1_000_000)
        val a=CreditEngine.assess(customer,listOf(o),listOf(PaymentRecord("P",o.id,o.total,"12/11/2026")),today)
        assertEquals(0,a.evidenceCount);assertEquals(1,a.unknownCount)
    }
    @Test fun lateHistoryHasHigherRiskThanTimelyHistory() {
        val list=(1..6).map { order(id="O$it",paid=1_000_000) }
        val good=list.map { PaymentRecord("P${it.id}",it.id,it.total,"30/10/2026") }
        val bad=list.map { PaymentRecord("P${it.id}",it.id,it.total,"10/11/2026") }
        assertTrue(CreditEngine.assess(customer,list,good,today).lateProbability<CreditEngine.assess(customer,list,bad,today).lateProbability)
    }
    @Test fun currentlyOverdueDebtIncreasesRiskAndAvailableNeverNegative() {
        val a=CreditEngine.assess(customer,listOf(order(due="20/11/2026")),emptyList(),today)
        val b=CreditEngine.assess(customer,listOf(order(due="01/11/2026")),emptyList(),today)
        assertTrue(a.lateProbability<b.lateProbability);assertTrue(b.availableCredit>=0)
    }
    @Test fun longOverdueSuspendsSuggestedAdditionalCredit() {
        val a=CreditEngine.assess(customer,listOf(order(due="01/10/2026")),emptyList(),today)
        assertEquals(0L,a.suggestedLimit);assertEquals(0L,a.availableCredit)
    }
    @Test fun zeroCreditLimitDoesNotDivideByZero() {
        val a=CreditEngine.assess(customer.copy(creditLimit=0),listOf(order()),emptyList(),today)
        assertTrue(a.lateProbability.isFinite());assertTrue(a.score in 0..100)
    }
    @Test fun remindersUseRemainingBalanceAndDueDates() {
        val text=ReminderComposer.compose(customer,listOf(order(total=1_000_000,paid=400_000)),BankSettings(),ReminderTone.FORMAL,today)
        assertTrue(text.contains("600.000"));assertTrue(text.contains("quá hạn"));assertFalse(text.contains("VietQR:"))
    }
    @Test fun paidCustomerGetsNoPaymentQr() {
        val text=ReminderComposer.compose(customer,listOf(order(paid=1_000_000)),BankSettings(),ReminderTone.FRIENDLY,today)
        assertTrue(text.contains("không còn dư nợ"));assertFalse(text.contains("VietQR"))
    }
    @Test fun quickLinkIsHttpsAndEncodesRecipient() {
        val bank=BankSettings("970436","000000000","NGUYEN VAN A & B")
        val link=ReminderComposer.quickLink(bank,100_000,"THU NO C1")
        assertTrue(link.startsWith("https://img.vietqr.io/"));assertTrue(link.contains("%26"));assertTrue(link.contains("amount=100000"))
    }
    @Test fun qrCrcMatchesStandardCheckVector() { assertEquals("29B1",VietQr.crc16("123456789")) }
    @Test fun qrContainsBankAccountAmountAndValidCrc() {
        val q=VietQr.payload(BankSettings("970436","000000000","TEST"),125000,"THU NO C1")
        assertTrue(q.contains("0006970436"));assertTrue(q.contains("0109000000000"));assertTrue(q.contains("5406125000"))
        assertTrue(q.contains("QRIBFTTA"));assertEquals(VietQr.crc16(q.dropLast(4)),q.takeLast(4))
        var pos=0
        while(pos<q.length) { val length=q.substring(pos+2,pos+4).toInt();pos+=4+length }
        assertEquals(q.length,pos)
    }
    @Test(expected=IllegalArgumentException::class) fun qrRejectsUnconfiguredAccount() { VietQr.payload(BankSettings(),1000,"TEST") }
    @Test(expected=IllegalArgumentException::class) fun qrRejectsNegativeAmount() { VietQr.payload(BankSettings("970436","0","TEST"),-1,"TEST") }
    @Test fun persistenceRoundTripPreservesLedgerAndBank() {
        val data=DemoData.create(today).copy(bank=BankSettings("970436","000000000","TEST"))
        val restored=SnapshotCodec.decode(SnapshotCodec.encode(data))
        assertEquals(data.customers,restored.customers);assertEquals(data.payments,restored.payments)
        assertEquals(data.bank,restored.bank);assertTrue(restored.demo)
    }
    @Test(expected=IllegalArgumentException::class) fun corruptedBalanceIsRejected() {
        val data=DemoData.create(today)
        SnapshotCodec.decode(SnapshotCodec.encode(data.copy(payments=emptyList())))
    }
}
