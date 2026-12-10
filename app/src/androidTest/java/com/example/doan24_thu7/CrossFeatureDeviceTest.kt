package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CrossFeatureDeviceTest {
    @get:Rule val rule=createComposeRule()
    private fun signed(admin:Boolean=true)=DebtViewModel().also {
        it.loginEmail=if(admin) "admin1@gmail.com" else "nv1@gmail.com";it.loginPassword="190305";it.login()
    }
    private fun frame(vm:DebtViewModel,body:@Composable ()->Unit) {
        rule.setContent {
            LedgerTheme {
                Scaffold(topBar={TopBar(vm)},containerColor=CanvasBg) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding).padding(horizontal=20.dp)) { body() }
                }
            }
        }
    }
    @Test fun switchingCustomerThroughSettingsDoesNotChangeTheOrderBeingEdited() {
        val vm=signed();val original=vm.customers.first();val other=vm.customers[1]
        vm.openNewOrder(original.id);vm.formItems[0]=DraftLine("Hàng kiểm thử","1","50000");vm.orderReviewed=true
        val before=vm.orders.size
        frame(vm) {
            when(vm.screen) {
                Screen.ORDER_FORM->OrderFormScreen(vm)
                Screen.AI_REMINDER->AiReminderScreen(vm)
                else->HomeScreen(vm)
            }
        }
        rule.onNodeWithContentDescription("Cài đặt ứng dụng").performClick()
        rule.onNodeWithText("Nhắc nợ").performClick()
        rule.onNodeWithText(other.name).performClick()
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithText("${original.name} · ${original.phone}").assertIsDisplayed()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10_000) { !vm.saving }
        rule.runOnIdle { assertEquals(before+1,vm.orders.size);assertEquals(original.id,vm.orders.first().customerId) }
    }
    @Test fun paymentRegeneratesQrAndDraftAndSettlementDisablesSharing() {
        val vm=signed();val c=vm.customers.first()
        runBlocking { vm.saveBank(BankSettings("970436","000000000","DEMO KHONG CHUYEN TIEN")) }
        vm.selectedCustomerId=c.id;vm.reminderTab=0
        val before=vm.debtOf(c.id);val order=vm.orders.first { it.customerId==c.id && it.remaining>1000 }
        frame(vm) { AiReminderScreen(vm) }
        rule.onNodeWithContentDescription("Mã VietQR thanh toán ${vnd(before)}").assertExists()
        rule.runOnIdle { vm.openPayment(order);vm.paymentText="1000";vm.submit { vm.pay(false) } }
        rule.waitUntil(10_000) { !vm.saving }
        rule.onNodeWithContentDescription("Mã VietQR thanh toán ${vnd(before)}").assertDoesNotExist()
        rule.onNodeWithContentDescription("Mã VietQR thanh toán ${vnd(before-1000)}").assertExists()
        rule.onNodeWithText("Bản nháp nhắc nợ").performScrollTo()
            .assertTextContains(vnd(before-1000),substring=true)
        rule.runOnIdle { vm.submit {
            vm.orders.filter { it.customerId==c.id && it.remaining>0 }.toList().forEach { vm.openPayment(it);vm.pay(true) }
        } }
        rule.waitUntil(10_000) { !vm.saving }
        rule.onNodeWithText("Chia sẻ tin nhắn và VietQR").performScrollTo().assertIsNotEnabled()
        rule.runOnIdle { assertEquals(0L,vm.debtOf(c.id)) }
    }
    @Test fun queuedOcrKeepsCustomerIdentityWhileOtherScreensRemainUsable() {
        val vm=signed();val c=vm.customers.first();val context=InstrumentationRegistry.getInstrumentation().targetContext
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        val entered=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>()
        SmartOcr.clearCache()
        val blocker=scope.launch { OcrWork.gate.run { entered.complete(Unit);release.await() } }
        runBlocking { withTimeout(10_000) { entered.await() } }
        vm.reminderTab=1;vm.open(Screen.AI_REMINDER)
        frame(vm) { if(vm.screen==Screen.CUSTOMERS) CustomersScreen(vm) else AiReminderScreen(vm) }
        try {
            rule.runOnIdle { vm.scanOcr(context,DemoDocuments.invoice(context,c,vm.today)) }
            rule.waitUntil(10_000) { OcrWork.gate.load.value.waiting>0 }
            rule.runOnIdle { vm.openTab(Screen.CUSTOMERS) }
            rule.onNodeWithText("Kết nối khách hàng").assertIsDisplayed()
            rule.onNodeWithContentDescription("Tìm tên hoặc số điện thoại").performTextInput("khong-co-khach-93849")
            rule.onNodeWithText("Chưa có khách hàng phù hợp. Thử tìm bằng tên hoặc số điện thoại khác.").assertExists()
            rule.runOnIdle { vm.selectedCustomerId=vm.customers[1].id;vm.openTab(Screen.AI_REMINDER) }
            release.complete(Unit)
            rule.waitUntil(60_000) { !vm.ocrBusy && vm.ocrDraft!=null }
            rule.runOnIdle { assertEquals(c.id,vm.ocrCustomerId);assertFalse(vm.ocrReviewed) }
            rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().assertIsNotEnabled()
        } finally {
            release.complete(Unit);rule.runOnIdle { vm.cancelOcr() };runBlocking { blocker.join() };scope.cancel()
        }
    }
    @Test fun restoringLedgerCancelsQueuedOcrAndDiscardsPreviousDraft() {
        val vm=signed();val context=InstrumentationRegistry.getInstrumentation().targetContext
        val uri=DemoDocuments.invoice(context,vm.customers.first(),vm.today)
        vm.openNewOrder();vm.formItems[0]=DraftLine("Cũ","1","1000");vm.orderReviewed=true
        val next=Customer("NEW","Khách sau khôi phục","0900000009","",1000000,true)
        val backup=SnapshotCodec.encode(DebtSnapshot(listOf(next),emptyList(),emptyList()))
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        val entered=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>()
        SmartOcr.clearCache()
        val blocker=scope.launch { OcrWork.gate.run { entered.complete(Unit);release.await() } }
        runBlocking { withTimeout(10_000) { entered.await() } }
        frame(vm) { HomeScreen(vm) }
        try {
            rule.runOnIdle { vm.scanOcr(context,uri) }
            rule.waitUntil(10_000) { OcrWork.gate.load.value.waiting>0 }
            rule.runOnIdle { vm.submit { vm.restoreBackup(backup) } }
            rule.waitUntil(10_000) { !vm.saving }
            release.complete(Unit)
            rule.waitUntil(30_000) { OcrWork.gate.load.value.running==0 && OcrWork.gate.load.value.waiting==0 }
            rule.runOnIdle {
                assertNull(vm.ocrDraft);assertEquals("",vm.ocrRaw);assertFalse(vm.ocrReviewed)
                assertFalse(vm.orderReviewed);assertFalse(vm.canGoBack);assertTrue(vm.orders.isEmpty())
                assertEquals(listOf(next),vm.customers.toList());assertEquals(Screen.HOME,vm.screen)
            }
        } finally {
            release.complete(Unit);rule.runOnIdle { vm.cancelOcr() };runBlocking { blocker.join() };scope.cancel()
        }
    }
    @Test fun staffNavigationNeverExposesAdministrativeActions() {
        val vm=signed(false);vm.openTab(Screen.CUSTOMERS)
        frame(vm) {
            when(vm.screen) { Screen.CUSTOMERS->CustomersScreen(vm);Screen.AI_SCORING->AiScoringScreen(vm);else->AiReminderScreen(vm) }
        }
        rule.onNodeWithText("+ Thêm khách hàng").assertDoesNotExist()
        rule.runOnIdle { vm.openTab(Screen.AI_SCORING) }
        rule.onNodeWithText("Xem và áp dụng gợi ý").assertDoesNotExist()
        rule.onNodeWithContentDescription("Cài đặt ứng dụng").performClick()
        rule.onNodeWithText("Tài khoản nhận tiền VietQR").assertIsDisplayed()
        rule.onNodeWithText("Lưu cấu hình VietQR").assertDoesNotExist()
        rule.onNodeWithText("Chọn bản sao lưu để khôi phục").assertDoesNotExist()
    }
}
