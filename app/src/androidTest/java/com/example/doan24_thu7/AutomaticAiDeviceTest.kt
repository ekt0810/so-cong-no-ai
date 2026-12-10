package com.example.doan24_thu7

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AutomaticAiDeviceTest {
    @get:Rule val rule=createComposeRule()
    private fun signed()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private fun frame(vm:DebtViewModel,content:@Composable ()->Unit) {
        rule.setContent {
            LedgerTheme {
                Surface(Modifier.fillMaxSize(),color=CanvasBg) {
                    LaunchedEffect(vm.dataRevision) { vm.refreshIntelligence() }
                    content()
                }
            }
        }
    }
    @Test fun automaticQueueReactsToAcknowledgementAndHasReviewableDraft() {
        val vm=signed()
        frame(vm) { AiTodayScreen(vm) }
        rule.waitUntil(10_000) { vm.intelligenceReady }
        rule.onNodeWithText("Hôm nay nên xử lý gì?").assertIsDisplayed()
        val before=vm.intelligence.actions.size
        val first=vm.intelligence.actions.first()
        rule.onAllNodesWithText("Đã xem hôm nay").onFirst().performScrollTo().performClick()
        rule.waitUntil(10_000) { !vm.saving && vm.intelligenceReady && vm.intelligence.actions.size<before }
        rule.runOnIdle { assertFalse(vm.intelligence.actions.any { it.key==first.key }) }
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),"ai-today-v3.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    @Test fun sameImageUsesCacheAndStillRequiresReview()=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val vm=signed();SmartOcr.clearCache()
        val uri=DemoDocuments.invoice(context,vm.customers.first(),vm.today)
        val first=SmartOcr.recognize(context,uri,OcrMode.AUTO,"","") { }
        val count=OcrWork.gate.load.value.completed
        val second=SmartOcr.recognize(context,uri,OcrMode.AUTO,"","") { }
        assertEquals(first.text,second.text);assertTrue(second.cached)
        assertEquals(count,OcrWork.gate.load.value.completed)
        vm.parseOcr(second.text,second.source);assertFalse(vm.ocrReviewed)
        assertEquals(3_850_000L,vm.ocrDraft!!.total)
    }
    @Test fun cancelledOcrDoesNotInstallStaleResultAfterLogout() {
        val vm=signed();val context=InstrumentationRegistry.getInstrumentation().targetContext
        frame(vm) { AiReminderScreen(vm) }
        rule.runOnIdle {
            vm.useVietnameseHandwriting=true
            vm.scanOcr(context,DemoDocuments.handwriting(context))
            vm.logout()
        }
        rule.waitUntil(30_000) { OcrWork.gate.load.value.running==0 && OcrWork.gate.load.value.waiting==0 }
        rule.runOnIdle { assertNull(vm.ocrDraft);assertEquals("",vm.ocrRaw);assertFalse(vm.ocrBusy) }
    }
    @Test fun slowStorageKeepsUiResponsiveAndRejectsDoubleSubmission() {
        val entered=java.util.concurrent.CountDownLatch(1);val release=java.util.concurrent.CountDownLatch(1)
        val original=DemoData.create(DebtDates.today())
        val repository=object:DebtRepository {
            override fun load()=original
            override fun save(data:DebtSnapshot) { entered.countDown();check(release.await(10,java.util.concurrent.TimeUnit.SECONDS)) }
        }
        val vm=DebtViewModel(repository);vm.loginEmail="admin1@gmail.com";vm.loginPassword="190305";vm.login()
        frame(vm) { AiTodayScreen(vm) }
        val order=vm.orders.first { it.remaining>1000 }
        try {
            rule.runOnIdle { vm.openPayment(order);vm.paymentText="1000";vm.submit { vm.pay(false) } }
            assertTrue(entered.await(5,java.util.concurrent.TimeUnit.SECONDS))
            // This would hang if persistence still ran on Android's UI thread.
            rule.runOnIdle { assertTrue(vm.saving);vm.submit { vm.pay(false) } }
            release.countDown();rule.waitUntil(10_000) { !vm.saving }
            rule.runOnIdle { assertEquals(order.paid+1000,vm.selectedOrder()!!.paid) }
        } finally { release.countDown() }
    }
}
