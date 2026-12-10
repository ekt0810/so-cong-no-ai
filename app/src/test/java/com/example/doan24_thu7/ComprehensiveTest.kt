package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.catalog.*
import com.example.doan24_thu7.data.*
import com.example.doan24_thu7.iot.*
import com.example.doan24_thu7.notifications.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ComprehensiveTest {
    private val day=LocalDate.of(2026,12,5)
    private val product=Product("P1","XM01","Xi măng","bao",90000,aliases="xi mang,ximang")
    private class Store(var data:DebtSnapshot):DebtRepository { override fun load()=data;override fun save(data:DebtSnapshot) { this.data=data } }
    private fun vm(store:Store=Store(DemoData.create(day)))=DebtViewModel(store){day}.also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    @Test fun productRoundTripAndVersionTwoCompatibility() {
        val data=DemoData.create(day).copy(products=listOf(product));val json=SnapshotCodec.encode(data)
        assertEquals(listOf(product),SnapshotCodec.decode(json).products)
        val old=JSONObject(json).put("version",2);old.remove("products")
        assertTrue(SnapshotCodec.decode(old.toString()).products.isEmpty())
    }
    @Test fun catalogPreservesHistoricalOrderPriceAndRejectsDuplicateSku()=runBlocking {
        val vm=vm();val orders=vm.orders.toList();assertTrue(vm.saveProduct(product))
        assertFalse(vm.saveProduct(product.copy(id="OTHER",sku="xm01")))
        assertTrue(vm.saveProduct(product.copy(unitPrice=120000)))
        assertEquals(orders,vm.orders.toList())
    }
    @Test fun staffCannotEditCatalog()=runBlocking {
        val vm=vm();vm.logout();vm.loginEmail="nv1@gmail.com";vm.loginPassword="190305";vm.login()
        assertFalse(vm.saveProduct(product));assertTrue(vm.products.isEmpty())
    }
    @Test fun addingCatalogItemUsesCurrentPriceAndResetsOrderReview()=runBlocking {
        val vm=vm();vm.saveProduct(product);vm.openNewOrder();vm.orderReviewed=true
        vm.addProductToOrder(product);assertEquals(90000L,vm.draftTotal());assertFalse(vm.orderReviewed)
        vm.saveProduct(product.copy(unitPrice=120000));vm.addProductToOrder(product)
        assertEquals(1,vm.formItems.size)
    }
    @Test fun inactiveProductsCannotBeUsedForOrdersOrAiPriceInference()=runBlocking {
        val vm=vm();val inactive=product.copy(active=false);vm.saveProduct(inactive);vm.openNewOrder()
        vm.addProductToOrder(inactive);assertEquals(0L,vm.draftTotal())
        assertTrue(ItemAssistant.extract("XM01 | 2",listOf(inactive)).errors.isNotEmpty())
    }
    @Test fun aiResolvesSkuAliasAndUnitAndDisclosesCatalogPrice() {
        listOf("XM01 | 2","ximang x 2","2 bao xi măng").forEach { text ->
            val result=ItemAssistant.extract(text,listOf(product));assertTrue(text,result.errors.isEmpty())
            assertEquals(180000L,result.items.single().qty*result.items.single().unitPrice);assertEquals(1,result.notes.size)
        }
    }
    @Test fun ambiguousAliasesNeverChooseAnArbitraryPrice() {
        val other=product.copy(id="P2",sku="XM02",name="Xi măng khác",unitPrice=110000,aliases="ximang")
        assertTrue(ItemAssistant.extract("ximang | 2",listOf(product,other)).errors.isNotEmpty())
    }
    @Test fun explicitPriceOverridesCatalogButStillNeedsUiReview() {
        val result=ItemAssistant.extract("Xi măng | 2 | 95k",listOf(product))
        assertEquals(95000L,result.items.single().unitPrice);assertTrue(result.notes.isEmpty())
    }
    @Test fun invalidProductAndSkuRejectedByBackup() {
        val data=DemoData.create(day)
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(products=listOf(product,product.copy(id="P2")))) }.isFailure)
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(products=listOf(product.copy(unitPrice=0)))) }.isFailure)
    }
    @Test fun fractionalAndOverflowJsonNumbersAreRejectedWithoutTruncation() {
        val data=DemoData.create(day)
        val j=JSONObject(SnapshotCodec.encode(data));j.getJSONArray("customers").getJSONObject(0).put("creditLimit",12.5)
        assertTrue(runCatching { SnapshotCodec.decode(j.toString()) }.isFailure)
        val k=JSONObject(SnapshotCodec.encode(data));k.getJSONArray("orders").getJSONObject(0).getJSONArray("items").getJSONObject(0).put("qty",4294967297L)
        assertTrue(runCatching { SnapshotCodec.decode(k.toString()) }.isFailure)
    }
    @Test fun corruptedLedgerCannotBeWrittenAtomically() {
        val data=DemoData.create(day)
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(payments=emptyList())) }.isFailure)
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(customers=data.customers+data.customers.first())) }.isFailure)
    }
    @Test fun paymentConfirmationRejectsStaleRevisionAndDoesNotChangeAnotherOrder()=runBlocking {
        val vm=vm();val order=vm.orders.first { it.remaining>1000 };val rev=vm.dataRevision
        vm.payAmount(order.id,1000,rev);val after=vm.orders.toList()
        vm.payAmount(order.id,1000,rev);assertEquals(after,vm.orders.toList())
    }
    @Test fun cashReportUsesPaymentDateAndExactCustomerScope() {
        val data=DemoData.create(day);val order=data.orders.first()
        val payments=listOf(PaymentRecord("A",order.id,500,DebtDates.display(day)),PaymentRecord("B",order.id,800,DebtDates.display(day.minusDays(1))),PaymentRecord("U",order.id,900,null))
        val report=LedgerAnalytics.cash(day,day,data.orders,payments,data.customers)
        assertEquals(500L,report.total);assertEquals(900L,report.unknownDateAmount)
        assertEquals(0L,LedgerAnalytics.cash(day,day,data.orders,payments,data.customers.filterNot { it.id==order.customerId }).total)
    }
    @Test fun ageBucketsPartitionAllOutstandingExactlyOnce() {
        val base=DemoData.create(day).orders.first();val delays=listOf(-1,0,1,7,8,30,31,90,91)
        val orders=delays.mapIndexed { i,d->base.copy(id="O$i",dueDate=DebtDates.display(day.minusDays(d.toLong())),total=1000,paid=0) }
        val buckets=LedgerAnalytics.aging(orders,day)
        assertEquals(listOf(1,1,2,2,2,1),buckets.map { it.count });assertEquals(9000L,buckets.sumOf { it.amount })
    }
    @Test fun csvQuotesNewlinesAndProtectsFormulaLikeCustomerNames() {
        val table=ExportTable("","",listOf("Name","Value"),listOf(listOf("=SUM(A1)","a,\"b\"\nc")),"")
        val csv=String(TableExporter.csv(table),Charsets.UTF_8)
        assertTrue(csv.startsWith("\uFEFF"));assertTrue(csv.contains("\"'=SUM(A1)\""));assertTrue(csv.contains("a,\"\"b\"\"\nc"))
    }
    @Test fun dailyReminderSelectsAssignedScopeAndSuppressesSettledOrders() {
        val data=DemoData.create(day)
        val admin=DebtReminders.digest(data,"admin1@gmail.com",true,day)
        val staff=DebtReminders.digest(data,"nv1@gmail.com",false,day)
        assertEquals(3,admin.count);assertEquals(1,staff.count)
        assertEquals(0,DebtReminders.digest(data.copy(orders=data.orders.map { it.copy(paid=it.total) }),"admin1@gmail.com",true,day).count)
    }
    @Test fun reminderScheduleAlwaysTargetsNextNineAm() {
        val morning=day.atTime(8,0).atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        assertEquals(day,DebtReminders.nextTrigger(morning).toLocalDate())
        assertEquals(day.plusDays(1),DebtReminders.nextTrigger(morning.withHour(10)).toLocalDate())
    }
    @Test fun lanRejectsPublicHostsHostnamesUrlsAndInvalidPortsAtBoundary() {
        listOf("8.8.8.8","127.0.0.1","example.com","192.168.1.1/path","172.32.0.1","10.0.0.999").forEach { assertFalse(it,Esp32Protocol.validHost(it)) }
        listOf("10.0.2.2","192.168.1.145","172.16.1.2","172.31.0.1").forEach { assertTrue(it,Esp32Protocol.validHost(it)) }
    }
    @Test fun lanFullSnapshotIsBoundedAndClearsStateAfterSettlement() {
        val output=DeviceOutput((1..20).map { OledDebt("C$it","Khách $it",100,false) },ledOn=true,buzzerOn=true)
        val active=JSONObject(Esp32Protocol.payload(output,"admin1","REQ-1"))
        assertEquals(10,active.getJSONArray("debts").length());assertEquals("REQ-1",active.getString("requestId"))
        val clear=JSONObject(Esp32Protocol.payload(DeviceOutput(),"admin1","REQ-2"))
        assertFalse(clear.getBoolean("led"));assertFalse(clear.getBoolean("buzzer"));assertEquals(0,clear.getJSONArray("debts").length())
    }
}
