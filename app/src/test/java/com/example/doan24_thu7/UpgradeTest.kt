package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class UpgradeTest {
    private val day=LocalDate.of(2026,12,5)
    private class Store(var data:DebtSnapshot):DebtRepository {
        override fun load()=data
        override fun save(data:DebtSnapshot) { this.data=data }
    }
    private fun login(vm:DebtViewModel,email:String="admin1@gmail.com") { vm.loginEmail=email;vm.loginPassword="190305";vm.login() }
    private fun vm(store:Store=Store(DemoData.create(day)))=DebtViewModel(store){day}.also { login(it) }
    private val customer=Customer("C","Nguyễn Thị Ánh","0900000001","Hà Nội",1000000,true,company="Công ty Ánh Dương")
    private fun order(id:String="O",due:LocalDate=day,total:Long=200000,paid:Long=0,created:String?=DebtDates.display(day.minusDays(10)))=
        Order(id,customer.id,customer.name,customer.phone,DebtDates.display(due),listOf(OrderItem("Xi măng",2,total/2)),total,paid,DebtDates.overdue(DebtDates.display(due),day),created)

    @Test fun legacyVersionOneReadsWithoutInventingCompanyAssignmentOrCreatedDate() {
        val json=JSONObject(SnapshotCodec.encode(DebtSnapshot(listOf(customer),listOf(order()),emptyList())))
        json.put("version",1);json.remove("deviceConfig")
        json.getJSONArray("orders").getJSONObject(0).remove("createdOn")
        val c=json.getJSONArray("customers").getJSONObject(0)
        listOf("company","taxCode","email","companyAddress","note","assignedTo").forEach { c.remove(it) }
        val result=SnapshotCodec.decode(json.toString())
        assertEquals("",result.customers.single().company);assertEquals("",result.customers.single().assignedTo)
        assertNull(result.orders.single().createdOn);assertEquals(DeviceConfig(),result.deviceConfig)
    }
    @Test fun businessFieldsAndAssignmentSurviveSaveExportAndReload()=runBlocking {
        val store=Store(DemoData.create(day));val vm=vm(store)
        vm.openEditCustomer(vm.customers.first());vm.custCompany="Công ty Ánh Dương";vm.custTaxCode="0123456789-001"
        vm.custEmail="anh@example.com";vm.custCompanyAddress="21 Nguyễn Trãi";vm.custNote="Gọi trước khi giao"
        vm.custAssignedTo="nv2@gmail.com";vm.saveCustomer()
        val result=SnapshotCodec.decode(vm.exportBackup()).customers.first()
        assertEquals("Công ty Ánh Dương",result.company)
        assertEquals("0123456789-001",result.taxCode);assertEquals("anh@example.com",result.email)
        assertEquals("nv2@gmail.com",result.assignedTo);assertEquals("Gọi trước khi giao",result.note)
        assertEquals(result,store.data.customers.first())
    }
    @Test fun invalidBusinessFieldsDoNotCommit()=runBlocking {
        val vm=vm();val before=vm.customers.toList();vm.openEditCustomer(before.first())
        vm.custEmail="not-email";vm.saveCustomer();assertEquals(before,vm.customers.toList())
        vm.custEmail="";vm.custTaxCode="abc";vm.saveCustomer();assertEquals(before,vm.customers.toList())
        vm.custTaxCode="";vm.custAssignedTo="unknown";vm.saveCustomer();assertEquals(before,vm.customers.toList())
    }
    @Test fun twoStaffAccountsReceiveDifferentAssignedCustomersAndNoAdminSetupAction()=runBlocking {
        val vm=vm();vm.logout();login(vm,"nv1@gmail.com");vm.refreshIntelligence()
        assertEquals(listOf("KH-019"),vm.aiCustomers().map { it.id })
        assertTrue(vm.intelligence.actions.any { it.customerId=="KH-019" })
        assertTrue(vm.intelligence.actions.none { it.kind==AiActionKind.BANK_SETUP })
        vm.logout();login(vm,"nv2@gmail.com");vm.refreshIntelligence()
        assertEquals(listOf("KH-021"),vm.aiCustomers().map { it.id })
        assertTrue(vm.intelligence.actions.none { it.customerId=="KH-019" })
        vm.setAiScope(true);assertFalse(vm.aiAllCustomers)
    }
    @Test fun reviewingAnActionDoesNotHideItForAnotherAccount()=runBlocking {
        val vm=vm();vm.setAiScope(true);vm.refreshIntelligence()
        val action=vm.intelligence.actions.first { it.customerId=="KH-019" }
        vm.acknowledge(action);vm.refreshIntelligence();assertTrue(vm.intelligence.actions.none { it.key==action.key })
        vm.logout();login(vm,"nv1@gmail.com");vm.refreshIntelligence()
        assertTrue(vm.intelligence.actions.any { it.key==action.key })
    }
    @Test fun changingScopeInvalidatesInFlightAnalysis()=runBlocking {
        val vm=vm();val job=async(start=CoroutineStart.UNDISPATCHED) { vm.refreshIntelligence() }
        vm.setAiScope(true);job.await();assertFalse(vm.intelligenceReady)
        vm.refreshIntelligence();assertEquals(5,vm.intelligence.customerCount)
    }
    @Test fun oledShowsDueTodayAndOverdueAndClearsAfterSettlement() {
        val orders=listOf(order(),order("FUTURE",day.plusDays(1)))
        val active=DeviceEngine.project(listOf(customer),orders,emptyList(),day,LocalTime.NOON,"21:00 - 07:00",false)
        assertEquals(200000L,active.debts.single().amount);assertTrue(active.ledOn);assertTrue(active.buzzerOn)
        val settled=DeviceEngine.project(listOf(customer),orders.map { it.copy(paid=it.total) },emptyList(),day,LocalTime.NOON,"21:00 - 07:00",false)
        assertTrue(settled.debts.isEmpty());assertFalse(settled.ledOn);assertFalse(settled.buzzerOn)
    }
    @Test fun quietHoursAndSnoozeOnlyDisableBuzzerNotLed() {
        val quiet=DeviceEngine.project(listOf(customer),listOf(order()),emptyList(),day,LocalTime.of(23,0),"21:00 - 07:00",false)
        assertTrue(quiet.ledOn);assertFalse(quiet.buzzerOn);assertTrue(quiet.quiet)
        assertTrue(DeviceEngine.isQuiet("21:00 - 07:00",LocalTime.of(21,0)))
        assertFalse(DeviceEngine.isQuiet("21:00 - 07:00",LocalTime.of(7,0)))
        assertFalse(DeviceEngine.isQuiet("00:00 - 00:00",LocalTime.NOON))
        assertNotNull(DeviceConfig(quietHours="99:00 - 07:00").validationError())
        val snoozed=DeviceEngine.project(listOf(customer),listOf(order()),emptyList(),day,LocalTime.NOON,"21:00 - 07:00",true)
        assertTrue(snoozed.ledOn);assertFalse(snoozed.buzzerOn)
    }
    @Test fun offlineDisplayFreezesThenReconnectsToPaidBalance()=runBlocking {
        val store=Store(DebtSnapshot(listOf(customer),listOf(order()),emptyList()));val vm=vm(store)
        vm.toggleWifi();assertTrue(vm.deviceOutput().ledOn)
        vm.openPayment(vm.orders.single());vm.pay(true)
        assertTrue(vm.deviceOutput().ledOn);assertEquals(1,vm.device.pending.size)
        vm.toggleWifi();assertFalse(vm.deviceOutput().ledOn);assertTrue(vm.device.pending.isEmpty())
    }
    @Test fun disabledCustomerNeverTriggersDeviceAndSettingsPersist()=runBlocking {
        assertFalse(DeviceEngine.project(listOf(customer.copy(iotAlert=false)),listOf(order()),emptyList(),day,LocalTime.NOON,"21:00 - 07:00",false).ledOn)
        val store=Store(DemoData.create(day));val vm=vm(store);vm.devQuiet="22:00 - 06:00";vm.devSsid="CuaHang";vm.saveDevice()
        val reloaded=vm(store);assertEquals("CuaHang",reloaded.device.ssid);assertEquals("22:00 - 06:00",reloaded.device.quietHours)
    }
    private fun report(query:ReportQuery,orders:List<Order>)=DebtReports.build(query,orders,listOf(customer),"Cửa hàng","admin1@gmail.com","Toàn cửa hàng","05/12/2026 14:00")
    @Test fun pdfDateRangeIsInclusiveAndTotalsMatchFilteredLedger() {
        val result=report(ReportQuery(day.minusDays(1),day),listOf(order("A",day.minusDays(1),200000,50000),order("B"),order("C",day.plusDays(1))))
        assertEquals(listOf("A","B"),result.rows.map { it.orderId });assertEquals(350000L,result.remaining);assertEquals(50000L,result.paid)
    }
    @Test fun pdfCreatedDateDoesNotUseDueDateForLegacyOrders() {
        val result=report(ReportQuery(day.minusDays(10),day,ReportDateBasis.CREATED),listOf(order(),order("OLD",created=null)))
        assertEquals(1,result.rows.size);assertEquals(1,result.unknownDates)
    }
    @Test fun reportExcludesSettledByDefaultAndCanIncludeThem() {
        val settled=order(paid=200000)
        assertTrue(report(ReportQuery(day,day),listOf(settled)).rows.isEmpty())
        assertEquals(1,report(ReportQuery(day,day,includeSettled=true),listOf(settled)).rows.size)
        assertTrue(report(ReportQuery(day.minusYears(1),day.minusYears(1)),listOf(order())).rows.isEmpty())
    }
    @Test(expected=IllegalArgumentException::class) fun reversedReportDatesRejected() { report(ReportQuery(day,day.minusDays(1)),emptyList()) }
    @Test fun itemAssistantExtractsExplicitPricesAndRejectsAmbiguousOrMissingAmounts() {
        val parsed=ItemAssistant.extract("Xi măng | 2 | 90.000\nGạch 100 viên giá 1.500")
        assertTrue(parsed.errors.isEmpty());assertEquals(330000L,parsed.items.sumOf { it.qty*it.unitPrice })
        listOf("Xi măng 2 bao","Gạch | 0 | 1000","Gạch | 2 | -500","Gạch | 2 | 1.23","Cát 2.5 m3 giá 200000").forEach {
            assertTrue("Must reject $it",ItemAssistant.extract(it).errors.isNotEmpty())
        }
    }
    @Test fun itemRecommendationsUseOnlySelectedCustomersHistoryAndRevealPriceVariation() {
        val orders=listOf(order(),order("B",total=300000),order("C").copy(customerId="OTHER",items=listOf(OrderItem("Không thuộc khách",1,100))))
        val result=ItemAssistant.suggest(customer.id,orders).single()
        assertEquals("Xi măng",result.item.name);assertEquals(2,result.evidence);assertEquals(2,result.priceVariants)
        assertEquals(1,result.item.qty)
    }
    @Test fun savedOrderHasCreatedDateAndEditingDoesNotChangeIt()=runBlocking {
        val vm=vm();vm.openNewOrder();vm.formItems[0]=DraftLine("Hàng mới","2","1000");vm.orderReviewed=true;vm.saveOrder()
        val order=vm.orders.first();assertEquals(DebtDates.display(day),order.createdOn)
        vm.openEditOrder(order);vm.orderReviewed=true;vm.saveOrder();assertEquals(order.createdOn,vm.orders.first().createdOn)
    }
}
