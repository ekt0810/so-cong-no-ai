package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CrossFeatureTest {
    private val day=LocalDate.of(2026,11,19)
    private class Store(var data:DebtSnapshot):DebtRepository {
        var fail=false
        override fun load()=data
        override fun save(data:DebtSnapshot) { if(fail) error("disk full");this.data=data }
    }
    private fun login(vm:DebtViewModel,admin:Boolean=true) {
        vm.loginEmail=if(admin) "admin1@gmail.com" else "nv1@gmail.com";vm.loginPassword="190305";vm.login()
    }
    private fun vm(store:Store=Store(DemoData.create(day)))=DebtViewModel(store){day}.also { login(it) }
    private fun draft(vm:DebtViewModel,id:String=vm.customers.first().id) {
        vm.openNewOrder(id);vm.formItems[0]=DraftLine("Hàng kiểm thử","2","100000");vm.orderReviewed=true
    }
    @Test fun aiCustomerSelectionCannotReassignNewOrderDraft()=runBlocking {
        val vm=vm();val customer=vm.customers.first();draft(vm,customer.id)
        vm.open(Screen.AI_REMINDER);vm.selectedCustomerId=vm.customers[1].id;vm.back();vm.saveOrder()
        assertEquals(customer.id,vm.orders.first().customerId)
        assertEquals(customer.name,vm.orders.first().customerName)
    }
    @Test fun aiCustomerSelectionCannotMoveAnExistingOrderOrItsPayments()=runBlocking {
        val vm=vm();val original=vm.orders.first { it.paid>0 };val payments=vm.payments.toList()
        vm.openEditOrder(original);vm.orderReviewed=true
        vm.open(Screen.AI_SCORING);vm.selectedCustomerId=vm.customers.first { it.id!=original.customerId }.id
        vm.back();vm.saveOrder()
        assertEquals(original.customerId,vm.orders.first { it.id==original.id }.customerId)
        assertEquals(payments,vm.payments.toList())
    }
    @Test fun restoreClosesReviewedDraftAndCannotRecreateItInAnotherLedger()=runBlocking {
        val vm=vm();draft(vm)
        val other=Customer("NEW","Khách mới","0900000001","",1000000,true)
        val backup=SnapshotCodec.encode(DebtSnapshot(listOf(other),emptyList(),emptyList()))
        assertTrue(vm.restoreBackup(backup))
        assertEquals(Screen.HOME,vm.screen);assertFalse(vm.orderReviewed)
        vm.saveOrder();assertTrue(vm.orders.isEmpty())
    }
    @Test fun resetDemoInvalidatesPendingReviewAndNavigationHistory()=runBlocking {
        val vm=vm();draft(vm);vm.open(Screen.AI_REMINDER)
        assertTrue(vm.resetDemo());assertFalse(vm.orderReviewed);assertFalse(vm.canGoBack)
        val count=vm.orders.size;vm.saveOrder();assertEquals(count,vm.orders.size)
    }
    @Test fun changingAccountCannotReusePreviousUsersConfirmedDraft()=runBlocking {
        val vm=vm();draft(vm);val count=vm.orders.size
        vm.logout();login(vm,false);vm.open(Screen.ORDER_FORM);vm.saveOrder()
        vm.logout();login(vm,true)
        assertEquals(count,vm.orders.size);assertFalse(vm.orderReviewed)
    }
    @Test fun successfulSaveConsumesReviewAndCannotBeRepeated()=runBlocking {
        val vm=vm();draft(vm);val count=vm.orders.size
        vm.saveOrder();vm.saveOrder();assertEquals(count+1,vm.orders.size)
        assertFalse(vm.orderReviewed)
    }
    @Test fun failedSaveKeepsDraftForRetryWithoutDuplicateDebt()=runBlocking {
        val store=Store(DemoData.create(day));val vm=vm(store);draft(vm);val count=vm.orders.size
        store.fail=true;vm.saveOrder();assertEquals(count,vm.orders.size);assertTrue(vm.orderReviewed)
        store.fail=false;vm.saveOrder();vm.saveOrder();assertEquals(count+1,vm.orders.size)
        assertEquals(vm.orders.toList(),store.data.orders)
    }
    @Test fun ocrOrderPartialPaymentSettlementAiAndReloadStayConsistent()=runBlocking {
        val c=Customer("ONLY","Khách kiểm thử","0900000001","",1000000,true)
        val store=Store(DebtSnapshot(listOf(c),emptyList(),emptyList()));val vm=vm(store)
        vm.parseOcr("Khách hàng: Khách kiểm thử\nSĐT: 0900000001\nHàng | 2 | 100000\nTổng tiền: 200000\nĐã trả: 20000\nHạn trả: 18/11/2026")
        vm.ocrReviewed=true;vm.applyReviewedOcr();vm.orderReviewed=true;vm.saveOrder()
        val order=vm.orders.single();assertEquals(180000L,vm.debtOf(c.id))
        vm.refreshIntelligence();assertTrue(vm.intelligence.actions.any { it.customerId==c.id })
        vm.openPayment(order);vm.paymentText="30000";vm.pay(false)
        assertEquals(150000L,vm.debtOf(c.id));assertFalse(vm.intelligenceReady)
        assertTrue(ReminderComposer.compose(c,vm.orders,vm.bank,ReminderTone.FRIENDLY,day).contains("150.000"))
        vm.pay(true);vm.refreshIntelligence()
        assertEquals(0L,vm.debtOf(c.id));assertTrue(vm.intelligence.actions.none { it.customerId==c.id })
        assertFalse(vm.buzzerOn());assertEquals(200000L,vm.payments.sumOf { it.amount })
        val reloaded=SnapshotCodec.decode(SnapshotCodec.encode(store.data))
        assertEquals(vm.payments.toList(),reloaded.payments);assertEquals(0L,reloaded.orders.single().remaining)
    }
    @Test fun staffIsDeniedEveryAdministrativeMutation()=runBlocking {
        val vm=vm();val backup=vm.exportBackup();vm.logout();login(vm,false)
        val before=SnapshotCodec.decode(backup)
        vm.custName="X";vm.custPhone="0900000009";vm.custLimit="1000";vm.saveCustomer()
        vm.deleteCustomer(vm.customers.first().id);vm.deleteOrder(vm.orders.first().id)
        assertFalse(vm.restoreBackup(backup));assertFalse(vm.resetDemo())
        assertFalse(vm.saveBank(BankSettings("970436","000000000","DEMO")))
        val c=vm.customers.first();assertFalse(vm.applyLimit(c.id,vm.assess(c).suggestedLimit))
        val device=vm.device;vm.devSsid="forbidden";vm.saveDevice();assertEquals(device,vm.device)
        vm.logout();login(vm,true)
        assertEquals(before.customers,vm.customers.toList());assertEquals(before.orders.map { it.id },vm.orders.map { it.id })
        assertEquals(before.payments,vm.payments.toList())
    }
    @Test fun unknownEditedOrderCannotBeSilentlySavedAsNew()=runBlocking {
        val vm=vm();draft(vm);vm.editingOrderId="missing-order";val count=vm.orders.size
        vm.saveOrder();assertEquals(count,vm.orders.size)
    }
    @Test fun backupPreviewCannotOverwritePaymentCommittedAfterPreview()=runBlocking {
        val vm=vm();val backup=vm.exportBackup();val revision=vm.dataRevision
        val order=vm.orders.first { it.remaining>1000 };vm.openPayment(order);vm.paymentText="1000";vm.pay(false)
        val after=vm.exportBackup()
        assertFalse(vm.restoreBackup(backup,revision));assertEquals(after,vm.exportBackup())
    }
    @Test fun analysisFromPreviousLoginCannotReplaceCurrentSession()=runBlocking {
        val vm=vm();val running=async(start=CoroutineStart.UNDISPATCHED) { vm.refreshIntelligence() }
        vm.logout();login(vm);running.await()
        assertFalse(vm.intelligenceReady);assertTrue(vm.intelligence.actions.isEmpty())
        vm.refreshIntelligence();assertTrue(vm.intelligenceReady)
    }
    @Test fun restoreStartedBeforeLogoutCannotCommitAfterRelogin()=runBlocking {
        val vm=vm();val backup=SnapshotCodec.encode(DebtSnapshot(emptyList(),emptyList(),emptyList()))
        val before=vm.orders.toList()
        val running=async(start=CoroutineStart.UNDISPATCHED) { vm.restoreBackup(backup) }
        vm.logout();login(vm);assertFalse(running.await());assertEquals(before,vm.orders.toList())
    }
    @Test fun savingManualOrderDoesNotDiscardUnrelatedOcrResult()=runBlocking {
        val vm=vm();draft(vm)
        vm.parseOcr("Khách hàng: Nguyễn Văn Hùng\nTổng tiền: 123456\nĐã trả: 0\nHạn trả: 20/11/2026")
        val detected=vm.ocrDraft;vm.saveOrder();assertEquals(detected,vm.ocrDraft)
    }
    @Test fun changingOcrDraftCustomerKeepsDuplicateDetectionBoundToSavedCustomer()=runBlocking {
        val vm=vm();val target=vm.customers[1].id
        val text="Khách hàng: Nguyễn Văn Hùng\nSĐT: 0908412889\nHàng | 1 | 200000\nTổng tiền: 200000\nĐã trả: 0\nHạn trả: 20/11/2026"
        val before=vm.orders.size
        vm.parseOcr(text);vm.ocrReviewed=true;vm.applyReviewedOcr()
        vm.selectOrderCustomer(target);vm.orderReviewed=true;vm.saveOrder()
        assertEquals(target,vm.orders.first().customerId)
        vm.parseOcr(text);vm.ocrCustomerId=target;vm.ocrReviewed=true;vm.applyReviewedOcr()
        vm.orderReviewed=true;vm.saveOrder()
        assertEquals(before+1,vm.orders.size);assertTrue(vm.message!!.contains("đã tạo đơn"))
    }
}
