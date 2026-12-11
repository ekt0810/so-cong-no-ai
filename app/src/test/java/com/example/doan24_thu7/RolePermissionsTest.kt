package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RolePermissionsTest {
    private class Store(var data:DebtSnapshot=DemoData.create()):DebtRepository {
        override fun load()=data
        override fun save(data:DebtSnapshot) { this.data=data }
    }
    private fun sign(vm:DebtViewModel,email:String) { vm.loginEmail=email;vm.loginPassword="190305";vm.login() }
    @Test fun anonymousCannotReadLedgerOrOpenPrivateScreens() {
        val vm=DebtViewModel();assertTrue(vm.customers.isEmpty());assertTrue(vm.orders.isEmpty());assertTrue(vm.payments.isEmpty());assertTrue(vm.audit.isEmpty())
        Screen.entries.filter { it!=Screen.LOGIN }.forEach { assertFalse(it.name,AccessPolicy.canOpen(null,it)) }
    }
    @Test fun staffOnlySeesAssignedCustomersOrdersAndReceipts() {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"nv1@gmail.com")
        assertEquals(store.data.customers.filter { it.assignedTo=="nv1@gmail.com" },vm.customers)
        assertTrue(vm.customers.isNotEmpty());val ids=vm.customers.map { it.id }.toSet()
        assertTrue(vm.orders.all { it.customerId in ids });assertTrue(vm.payments.all { p -> vm.orders.any { it.id==p.orderId } })
        val hidden=store.data.customers.first { it.id !in ids }
        assertEquals(0L,vm.debtOf(hidden.id));vm.selectedCustomerId=hidden.id;assertNull(vm.selectedCustomer())
        vm.openNewOrder(hidden.id);assertNotEquals(Screen.ORDER_FORM,vm.screen)
        vm.openPayment(store.data.orders.first { it.customerId==hidden.id });assertNotEquals(Screen.PAYMENT,vm.screen)
    }
    @Test fun craftedPaymentIdOutsideScopeDoesNotChangeAnyData()=runBlocking {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"nv1@gmail.com")
        val hidden=store.data.orders.first { !vm.canAccessCustomer(it.customerId) && it.remaining>0 }
        val before=store.data;vm.payAmount(hidden.id,1000,vm.dataRevision)
        assertEquals(before,store.data)
    }
    @Test fun staffPaymentPreservesOtherCustomersAndEntireLedger()=runBlocking {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"nv1@gmail.com")
        val before=store.data;val own=vm.orders.first { it.remaining>1000 }
        vm.payAmount(own.id,1000,vm.dataRevision)
        assertEquals(before.customers,store.data.customers);assertEquals(before.orders.size,store.data.orders.size)
        assertEquals(before.orders.filter { it.id!=own.id },store.data.orders.filter { it.id!=own.id })
        assertEquals(before.payments.size+1,store.data.payments.size)
    }
    @Test fun staffOrderCannotDropHiddenRowsFromSnapshot()=runBlocking {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"nv1@gmail.com");val before=store.data
        vm.openNewOrder(vm.customers.first().id);vm.formItems.clear();vm.formItems.add(DraftLine("Hàng","1","1000"));vm.orderReviewed=true
        vm.saveOrder();assertEquals(before.orders.size+1,store.data.orders.size)
        assertTrue(store.data.orders.containsAll(before.orders));assertEquals(before.customers,store.data.customers);assertEquals(before.payments,store.data.payments)
    }
    @Test fun adminOnlyScreensAndDeviceMutationsAreDeniedToStaff() {
        val vm=DebtViewModel();sign(vm,"nv1@gmail.com");val before=vm.device
        for(screen in listOf(Screen.AUDIT,Screen.CUSTOMER_FORM,Screen.DEVICE,Screen.DEVICE_OFFLINE)) {
            vm.open(screen);assertNotEquals(screen,vm.screen);vm.openTab(screen);assertNotEquals(screen,vm.screen)
        }
        vm.toggleSnooze();vm.toggleWifi();vm.sendEarlyWarning();assertEquals(before,vm.device)
    }
    @Test fun roleIsLoadedFromAccountAndSessionSwitchClearsSelection() {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"admin1@gmail.com")
        assertEquals(store.data.customers.size,vm.customers.size);vm.openNewOrder(store.data.customers.first().id)
        vm.logout();assertTrue(vm.customers.isEmpty());assertTrue(vm.formItems.all { it.name.isBlank() })
        sign(vm,"nv2@gmail.com");assertFalse(vm.isAdmin);assertEquals(Role.STAFF,vm.currentUser!!.role)
        assertTrue(vm.customers.all { it.assignedTo=="nv2@gmail.com" });assertTrue(vm.canAccessCustomer(vm.selectedCustomerId))
    }
    @Test fun noAssignmentMeansEmptyScopeWithoutAccessToUnassignedRows() {
        val store=Store(DemoData.create().let { it.copy(customers=it.customers.map { c->c.copy(assignedTo="") }) })
        val vm=DebtViewModel(store);sign(vm,"nv1@gmail.com")
        assertTrue(vm.customers.isEmpty());assertTrue(vm.orders.isEmpty());assertTrue(vm.payments.isEmpty())
    }
    @Test fun staffAcknowledgementPersistsWithoutExposingAudit()=runBlocking {
        val vm=DebtViewModel();sign(vm,"nv1@gmail.com");vm.refreshIntelligence()
        val action=vm.intelligence.actions.first();vm.acknowledge(action);vm.refreshIntelligence()
        assertFalse(vm.intelligence.actions.any { it.key==action.key });assertTrue(vm.audit.isEmpty())
    }
    @Test fun staffDuplicateOcrIsRejectedUsingPrivateAudit()=runBlocking {
        val vm=DebtViewModel();sign(vm,"nv1@gmail.com");val c=vm.customers.first();val before=vm.orders.size
        val text="Khách hàng: ${c.name}\nSĐT: ${c.phone}\nHàng | 1 | 1000\nTổng tiền: 1000\nĐã trả: 0\nHạn trả: ${DebtDates.display(vm.today.plusDays(7))}"
        repeat(2) { vm.parseOcr(text);vm.ocrReviewed=true;vm.applyReviewedOcr();vm.orderReviewed=true;vm.saveOrder() }
        assertEquals(before+1,vm.orders.size);assertTrue(vm.message!!.contains("đã tạo đơn"))
    }

    @Test fun usernameAccountsAcceptPasswordOneAndKeepStaffScope() {
        val vm=DebtViewModel()
        for(name in listOf("user1","user2","user3")) {
            vm.loginEmail=" ${name.uppercase()} ";vm.loginPassword="1";vm.login()
            assertEquals(name,vm.currentUser!!.email);assertEquals(Role.STAFF,vm.currentUser!!.role)
            assertFalse(vm.isAdmin);assertTrue(vm.customers.isEmpty());vm.open(Screen.AUDIT);assertNotEquals(Screen.AUDIT,vm.screen)
            vm.logout()
        }
    }
    @Test fun usernameAccountRejectsWrongPassword() {
        val vm=DebtViewModel();vm.loginEmail="user1";vm.loginPassword="190305";vm.login()
        assertFalse(vm.isLoggedIn);assertNotNull(vm.loginError)
    }
    @Test fun adminCanAssignExistingCustomerToNewUsernameAndPersist()=runBlocking {
        val store=Store();val vm=DebtViewModel(store);sign(vm,"admin1@gmail.com");val c=vm.customers.first()
        vm.openEditCustomer(c);vm.custAssignedTo="user3";vm.saveCustomer()
        assertEquals("user3",store.data.customers.first { it.id==c.id }.assignedTo)
        val reopened=DebtViewModel(store);reopened.loginEmail="user3";reopened.loginPassword="1";reopened.login()
        assertEquals(listOf(c.id),reopened.customers.map { it.id })
        assertTrue(reopened.orders.all { it.customerId==c.id })
    }

}
