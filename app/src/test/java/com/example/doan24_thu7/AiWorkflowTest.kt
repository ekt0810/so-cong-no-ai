package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class AiWorkflowTest {
    private val today=LocalDate.of(2026,11,11)
    private class MemoryStore(var data: DebtSnapshot?): DebtRepository {
        var fail=false
        override fun load()=data
        override fun save(data: DebtSnapshot) { if(fail) error("disk full");this.data=data }
    }
    private fun login(vm: DebtViewModel,admin: Boolean=true) { vm.loginEmail=if(admin) "admin1@gmail.com" else "nv1@gmail.com";vm.loginPassword="190305";vm.login() }
    @Test fun paymentPersistsAndRecomputesDebt() = runBlocking {
        val store=MemoryStore(DemoData.create(today));val vm=DebtViewModel(store){today};login(vm)
        val o=vm.orders.first { it.remaining>0 };val count=vm.payments.size;vm.openPayment(o);vm.paymentText="100000";vm.pay(false)
        assertEquals(o.paid+100000,vm.selectedOrder()!!.paid);assertEquals(count+1,vm.payments.size)
        val reopened=DebtViewModel(store){today};login(reopened);assertEquals(vm.orders.toList(),reopened.orders.toList());assertEquals(vm.payments.toList(),reopened.payments.toList())
    }
    @Test fun overpaymentIsRejectedWithoutChangingLedger() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm);val o=vm.orders.first { it.remaining>0 };vm.openPayment(o)
        val before=vm.payments.toList();vm.paymentText=(o.remaining+1).toString();vm.pay(false)
        assertEquals(before,vm.payments);assertEquals(o,vm.selectedOrder())
    }
    @Test fun storageFailureDoesNotShowSuccessfulPayment() = runBlocking {
        val store=MemoryStore(DemoData.create(today));val vm=DebtViewModel(store){today};login(vm)
        val o=vm.orders.first { it.remaining>0 };vm.openPayment(o);store.fail=true;vm.pay(true)
        assertEquals(o,vm.selectedOrder());assertEquals(Screen.PAYMENT,vm.screen);assertTrue(vm.message!!.contains("thất bại"))
    }
    @Test fun staffCannotApplyCreditLimitOrChangeBank() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm,false);val c=vm.customers.first();val old=c.creditLimit
        assertFalse(vm.applyLimit(c.id,vm.assess(c).suggestedLimit));assertEquals(old,vm.customers.first().creditLimit)
        assertFalse(vm.saveBank(BankSettings("970436","000000000","TEST")))
    }
    @Test fun ocrOnlyPrefillsAndNeedsExplicitReviewBeforePersistence() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm);val before=vm.orders.size
        vm.parseOcr("Khách hàng: Nguyễn Văn Hùng\nSĐT: 0908412889\nHàng | 2 | 100000\nTổng tiền: 200000\nĐã trả: 0\nHạn trả: 20/11/2026")
        vm.applyReviewedOcr();assertEquals(Screen.HOME,vm.screen)
        vm.ocrReviewed=true;vm.applyReviewedOcr();assertEquals(Screen.ORDER_FORM,vm.screen);assertEquals(before,vm.orders.size)
        vm.saveOrder();assertEquals(before,vm.orders.size)
        vm.orderReviewed=true;vm.saveOrder();assertEquals(before+1,vm.orders.size)
        assertEquals(200_000L,vm.orders.first().total);assertEquals("KH-014",vm.orders.first().customerId)
    }
    @Test fun duplicateOcrCannotCreateTwoDebts() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm)
        val text="Khách hàng: Nguyễn Văn Hùng\nSĐT: 0908412889\nHàng | 1 | 200000\nTổng tiền: 200000\nĐã trả: 0\nHạn trả: 20/11/2026"
        val before=vm.orders.size
        repeat(2) { vm.parseOcr(text);vm.ocrReviewed=true;vm.applyReviewedOcr();vm.orderReviewed=true;vm.saveOrder() }
        assertEquals(before+1,vm.orders.size);assertTrue(vm.message!!.contains("đã tạo đơn"))
    }
    @Test fun staffCanCreateAnOrderButCannotEditExistingOne() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm,false);vm.openNewOrder()
        vm.formItems[0]=DraftLine("Test","1","1000");vm.orderReviewed=true
        val before=vm.orders.size;vm.saveOrder();assertEquals(before+1,vm.orders.size)
        vm.openEditOrder(vm.orders.first());assertFalse(vm.screen==Screen.ORDER_FORM)
    }
    @Test fun unknownOcrCustomerIsNotSilentlyAssigned() = runBlocking {
        val vm=DebtViewModel(null){today};login(vm);vm.parseOcr("Khách hàng: Người chưa tồn tại\nTổng tiền: 1000")
        assertEquals("",vm.ocrCustomerId);vm.ocrReviewed=true;vm.applyReviewedOcr();assertFalse(vm.screen==Screen.ORDER_FORM)
    }
    @Test fun changingDayRecalculatesDueState() = runBlocking {
        var day=today;val vm=DebtViewModel(null){day};login(vm);val o=vm.orders.first { it.daysOverdue==0 }
        day=day.plusDays(1);vm.refreshDate();assertEquals(1,vm.orders.first { it.id==o.id }.daysOverdue)
    }
    @Test fun corruptedStorageIsNotOverwrittenByDemoData() = runBlocking {
        var saves=0
        val store=object:DebtRepository { override fun load():DebtSnapshot?=error("corrupt");override fun save(data:DebtSnapshot){saves++} }
        val vm=DebtViewModel(store){today};assertNotNull(vm.storageError);assertEquals(0,saves);assertTrue(vm.orders.isEmpty())
    }
}
