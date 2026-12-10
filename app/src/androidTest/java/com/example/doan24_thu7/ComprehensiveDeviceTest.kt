package com.example.doan24_thu7

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.catalog.*
import com.example.doan24_thu7.data.*
import com.example.doan24_thu7.iot.*
import com.example.doan24_thu7.notifications.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ComprehensiveDeviceTest {
    @get:Rule val rule=createComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val product=Product("P1","XM01","Xi măng","bao",90000,aliases="ximang")
    private fun signed()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private fun frame(vm:DebtViewModel,body:@Composable ()->Unit) {
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) {
            LaunchedEffect(vm.dataRevision,vm.currentUser?.email,vm.aiAllCustomers) { vm.refreshIntelligence() }
            Box(Modifier.fillMaxSize().padding(16.dp)) { body() }
        } } }
    }
    private fun shot(name:String) {
        rule.waitForIdle();File(context.getExternalFilesDir(null),"v6-$name.png").outputStream().use {
            if(name=="payment-confirm") requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG,100,it)
            else rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    private fun grant(name:String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("pm grant ${context.packageName} $name").use {
            java.io.FileInputStream(it.fileDescriptor).readBytes()
        }
    }
    @Test fun catalogCreatesSearchableProductAndOrderPickerUsesIt() {
        val vm=signed();vm.open(Screen.CATALOG);frame(vm) { if(vm.screen==Screen.CATALOG) CatalogScreen(vm) else OrderFormScreen(vm) }
        rule.onNodeWithText("+ Thêm mặt hàng vào danh mục").performClick()
        rule.onNodeWithText("SKU").performTextInput("XM01")
        rule.onNodeWithText("Tên mặt hàng").performTextInput("Xi măng")
        rule.onNodeWithText("Đơn vị tính").performTextReplacement("bao")
        rule.onNodeWithText("Giá bán (đ)").performTextInput("90000")
        rule.onNodeWithText("Lưu mặt hàng").performClick();rule.waitUntil(10000) { !vm.saving && vm.products.size==1 }
        rule.onNodeWithContentDescription("Tìm SKU hoặc tên mặt hàng").performTextInput("XM01")
        rule.onNodeWithText("Xi măng").assertIsDisplayed();shot("catalog")
        rule.runOnIdle { vm.openNewOrder() }
        rule.onNodeWithText("Chọn từ danh mục").performScrollTo().performClick()
        rule.onNodeWithText("Xi măng · 90.000 đ/bao").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(90000L,vm.draftTotal());assertFalse(vm.orderReviewed) }
    }
    @Test fun aiUsesCatalogPriceWithVisibleSourceAndReview() {
        val vm=signed();runBlocking { vm.saveProduct(product) };vm.openNewOrder();frame(vm) { OrderFormScreen(vm) }
        rule.onNodeWithText("Mở trợ lý mặt hàng").performScrollTo().performClick()
        rule.onNodeWithText("Mô tả mặt hàng").performScrollTo().performTextInput("XM01 | 2")
        rule.onNodeWithText("Phân tích mặt hàng").performScrollTo().performClick()
        rule.onNodeWithText("Dòng 1: lấy giá 90000 đ/bao từ danh mục XM01; kiểm tra giá trước khi thêm.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Thêm 1 mặt hàng vào đơn").performScrollTo().assertIsNotEnabled();shot("ai-catalog")
    }
    @Test fun paymentRequiresConfirmationAndCancelLeavesLedgerUntouched() {
        val vm=signed();val order=vm.orders.first { it.remaining>1000 };vm.openPayment(order);vm.paymentText="1000"
        frame(vm) { PaymentScreen(vm) }
        rule.onNodeWithText("Thu số tiền trên").performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận đã nhận tiền").assertIsDisplayed();assertEquals(order.paid,vm.selectedOrder()!!.paid);shot("payment-confirm")
        rule.onNodeWithText("Kiểm tra lại").performClick();assertEquals(order.paid,vm.selectedOrder()!!.paid)
        rule.onNodeWithText("Thu số tiền trên").performClick();rule.onNodeWithText("Đã nhận tiền, ghi vào sổ").performClick()
        rule.waitUntil(10000) { !vm.saving };assertEquals(order.paid+1000,vm.selectedOrder()!!.paid)
    }
    @Test fun auditRendersActorAndActionAndSupportsSearch() {
        val vm=signed();runBlocking { vm.saveProduct(product) };frame(vm) { AuditScreen(vm) }
        rule.onNodeWithContentDescription("Tìm người thực hiện, mã đơn hoặc thao tác").performTextInput("XM01")
        rule.onNodeWithText("Cập nhật danh mục").assertExists();rule.onNodeWithText("admin1@gmail.com").assertExists();shot("audit")
    }
    @Test fun dailyCashCsvButtonWritesRealUtf8File() {
        val vm=signed();val order=vm.orders.first { it.remaining>1000 };runBlocking { vm.payAmount(order.id,1000,vm.dataRevision) }
        val file=File(context.getExternalFilesDir(null),"v6-cash.csv");file.delete()
        androidx.test.espresso.intent.Intents.init()
        try {
            androidx.test.espresso.intent.Intents.intending(androidx.test.espresso.intent.matcher.IntentMatchers.hasAction(android.content.Intent.ACTION_CREATE_DOCUMENT))
                .respondWith(android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,android.content.Intent().setData(android.net.Uri.fromFile(file))))
            frame(vm) { Page { CashFlowPanel(vm) } }
            rule.onNodeWithText("Báo cáo thu tiền").performClick();rule.onNodeWithText("Hôm nay").performClick()
            shot("cashflow");rule.onNodeWithText("Xuất CSV").performScrollTo().performClick()
            rule.waitUntil(10000) { vm.message=="Đã lưu CSV" }
            val text=file.readText();assertTrue(text.startsWith("\uFEFF"));assertTrue(text.contains(order.id));assertTrue(text.contains("1000"))
        } finally { androidx.test.espresso.intent.Intents.release() }
    }
    @Test fun nativeCashflowPdfWrapsLongVietnameseRowsAcrossPages() {
        val table=ExportTable("BÁO CÁO THU TIỀN","Dữ liệu kiểm thử ngày 05/12/2026",listOf("Ngày thu","Mã đơn","Khách hàng","Số tiền VND","Người thu","Ghi chú"),
            (1..30).map { listOf("05/12/2026","DH-TEST-$it","Công ty Vật liệu Xây dựng Ánh Dương Nguyễn Thị Hồng", "150000", "admin1@gmail.com","Đã nhận tiền theo chứng từ và đối chiếu số dư") },"Dữ liệu minh họa · Tổng 4.500.000 VND")
        val file=File(context.getExternalFilesDir(null),"v6-cash-report.pdf");file.outputStream().use { TableExporter.pdf(table,it) }
        ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use { fd->PdfRenderer(fd).use { pdf->
            assertTrue(pdf.pageCount>=3)
            for(index in listOf(0,pdf.pageCount-1)) pdf.openPage(index).use { page->
                val bitmap=Bitmap.createBitmap(page.width*2,page.height*2,Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE)
                page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(context.getExternalFilesDir(null),"v6-cash-pdf-$index.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
            }
        } }
    }
    @Test fun notificationPostsFromPersistedLedgerAndCancelsAfterSettlement() {
        if(android.os.Build.VERSION.SDK_INT>=33) grant("android.permission.POST_NOTIFICATIONS")
        val isolated=object:android.content.ContextWrapper(context) {
            override fun getFilesDir()=File(context.cacheDir,"notification-fixture").apply { mkdirs() }
        }
        val data=DemoData.create();LocalDebtRepository(isolated).save(data)
        DebtReminders.bindAccount(isolated,"admin1@gmail.com",true);DebtReminders.setEnabled(isolated,true)
        try {
            assertTrue(DebtReminders.notifyCurrent(isolated))
            val manager=context.getSystemService(android.app.NotificationManager::class.java)
            rule.waitUntil(5000) { manager.activeNotifications.any { it.id==DebtReminders.NOTIFICATION } }
            DebtReminders.setEnabled(isolated,false)
            rule.waitUntil(5000) { manager.activeNotifications.none { it.id==DebtReminders.NOTIFICATION } }
            DebtReminders.setEnabled(isolated,true);assertTrue(DebtReminders.notifyCurrent(isolated))
            rule.waitUntil(5000) { manager.activeNotifications.any { it.id==DebtReminders.NOTIFICATION } }
            // Keep ledger invariant by saving an empty ledger when checking cancellation.
            LocalDebtRepository(isolated).save(DebtSnapshot(emptyList(),emptyList(),emptyList()))
            assertFalse(DebtReminders.notifyCurrent(isolated))
            rule.waitUntil(5000) { manager.activeNotifications.none { it.id==DebtReminders.NOTIFICATION } }
        } finally { DebtReminders.setEnabled(isolated,false);DebtReminders.bindAccount(isolated,"",false) }
    }
    @Test fun lanSocketAckMatchesStateAndSettlementClearsOutputs()=runBlocking {
        if(android.os.Build.VERSION.SDK_INT>=37) grant("android.permission.ACCESS_LOCAL_NETWORK")
        val config=LanConfig(true,"10.0.2.2",8766)
        val active=DeviceOutput(listOf(OledDebt("C","Khách demo",1000,false)),ledOn=true,buzzerOn=true)
        val first=withContext(Dispatchers.IO) { Esp32Protocol.send(config,"demo-device-key-0001",Esp32Protocol.payload(active,"demo","REQ-ACTIVE")) }
        assertTrue(first.led);assertTrue(first.buzzer)
        val clear=withContext(Dispatchers.IO) { Esp32Protocol.send(config,"demo-device-key-0001",Esp32Protocol.payload(DeviceOutput(),"demo","REQ-CLEAR")) }
        assertFalse(clear.led);assertFalse(clear.buzzer);assertEquals("REQ-CLEAR",clear.requestId)
    }
    @Test fun lanRejectsWrongCredentialsMismatchedAckAndOversizedResponse()=runBlocking {
        if(android.os.Build.VERSION.SDK_INT>=37) grant("android.permission.ACCESS_LOCAL_NETWORK")
        val config=LanConfig(true,"10.0.2.2",8766);val payload=Esp32Protocol.payload(DeviceOutput(),"demo")
        for(key in listOf("demo-invalid-key-0001","demo-wrong-ack-0001","demo-bad-state-0001","demo-large-ack-0001")) {
            assertTrue(key,runCatching { withContext(Dispatchers.IO) { Esp32Protocol.send(config,key,payload) } }.isFailure)
        }
    }
    @Test fun lanKeyIsEncryptedAndBridgeCanReloadThenSync()=runBlocking {
        if(android.os.Build.VERSION.SDK_INT>=37) grant("android.permission.ACCESS_LOCAL_NETWORK")
        val bridge=Esp32Bridge(context)
        try {
            bridge.configure(LanConfig(true,"10.0.2.2",8766),"demo-device-key-0001")
            val raw=context.getSharedPreferences("esp32-lan-v6",android.content.Context.MODE_PRIVATE).all.toString()
            assertFalse(raw.contains("demo-device-key-0001"))
            val reloaded=Esp32Bridge(context);assertTrue(reloaded.hasKey)
            reloaded.synchronize(DeviceOutput(),"demo");assertNotNull(reloaded.ack)
        } finally { bridge.configure(LanConfig(false,"192.168.1.145",80),"") }
    }
}
