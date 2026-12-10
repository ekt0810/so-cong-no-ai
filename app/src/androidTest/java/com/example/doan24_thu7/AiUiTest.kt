package com.example.doan24_thu7

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AiUiTest {
    @get:Rule val rule=createComposeRule()
    @Composable private fun TestFrame(content: @Composable () -> Unit) {
        LedgerTheme {
            Surface(Modifier.fillMaxSize(),color=CanvasBg,contentColor=TextMain) {
                Box(Modifier.padding(16.dp)) { content() }
            }
        }
    }
    private fun signedVm(): DebtViewModel = DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private fun screenshot(name: String) {
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        val dir=InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)!!
        File(dir,name).outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
    }
    @Test fun scoringShowsRealAssessmentAndRequiresLimitConfirmation() {
        val vm=signedVm()
        rule.setContent { TestFrame { AiScoringScreen(vm) } }
        rule.onNodeWithText("Phân tích tín nhiệm").assertIsDisplayed()
        screenshot("ai-scoring.png")
        rule.onNodeWithText("Xem và áp dụng gợi ý").performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận hạn mức").assertIsDisplayed()
        rule.onNodeWithText("Áp dụng",useUnmergedTree=true).performClick()
        rule.waitUntil(10_000) { !vm.saving }
        rule.runOnIdle { assertTrue(vm.audit.any { it.action=="APPLY_LIMIT" }) }
    }
    @Test fun reminderDisplaysActualQrAndEditableDraft() {
        val vm=signedVm()
        runBlocking { vm.saveBank(BankSettings("970436","000000000","DEMO KHONG CHUYEN TIEN","Cửa hàng demo")) }
        rule.setContent { TestFrame { AiReminderScreen(vm) } }
        rule.onNodeWithContentDescription("Mã VietQR thanh toán ${vnd(vm.debtOf(vm.selectedCustomerId))}").assertExists()
        screenshot("ai-reminder-vietqr.png")
        rule.onNodeWithText("Bản nháp nhắc nợ").performScrollTo().performTextReplacement("Ban nhap da chinh sua")
        rule.onNodeWithText("Ban nhap da chinh sua").assertExists()
    }
    @Test fun ocrReviewPrefillsButOnlyConfirmationWritesOrder() {
        val vm=signedVm();vm.reminderTab=1
        vm.parseOcr("Khach hang: Nguyen Van Hung\nSDT: 0908412889\nHang | 1 | 3850000\nTong tien: 3850000\nDa tra: 500000\nHan tra: 20/11/2026")
        vm.open(Screen.AI_REMINDER)
        val before=vm.orders.size
        rule.setContent { TestFrame {
            if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm)
        } }
        screenshot("ai-ocr-review.png")
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(before,vm.orders.size) }
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10_000) { !vm.saving }
        rule.runOnIdle { assertEquals(before+1,vm.orders.size);assertEquals(3_350_000L,vm.orders.first().remaining) }
    }

    @Test fun photoPreviewSurvivesReplacingImage() {
        val vm=signedVm();vm.reminderTab=1
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        fun makeImage(name:String,color:Int):String {
            val bmp=android.graphics.Bitmap.createBitmap(300,400,android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(color)
            val file=File(context.cacheDir,name)
            file.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) };bmp.recycle()
            return android.net.Uri.fromFile(file).toString()
        }
        val first=makeImage("preview1.png",android.graphics.Color.WHITE)
        val second=makeImage("preview2.png",android.graphics.Color.LTGRAY)
        rule.setContent { TestFrame { AiReminderScreen(vm) } }
        rule.runOnIdle { vm.ocrUri=first }
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Ảnh chứng từ gốc để đối chiếu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Ảnh chứng từ gốc để đối chiếu").captureToImage()
        rule.runOnIdle { vm.ocrUri=second }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Ảnh chứng từ gốc để đối chiếu").captureToImage()
    }

    @Test fun galleryResultRunsRealOcrIntoReviewScreen() {
        val vm=signedVm();vm.reminderTab=1
        vm.useOfflineDocumentOcr=false
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val file=File(context.cacheDir,"gallery-receipt.png")
        val bmp=android.graphics.Bitmap.createBitmap(1200,900,android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bmp);canvas.drawColor(android.graphics.Color.WHITE)
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.BLACK;textSize=42f }
        listOf("Khach hang: Nguyen Van Hung","SDT: 0908412889","Tong tien: 3850000","Da tra: 500000","Han tra: 20/11/2026").forEachIndexed { i,line -> canvas.drawText(line,50f,100f+i*130f,paint) }
        file.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) };bmp.recycle()
        androidx.test.espresso.intent.Intents.init()
        try {
            androidx.test.espresso.intent.Intents.intending(androidx.test.espresso.intent.matcher.IntentMatchers.hasAction(android.content.Intent.ACTION_GET_CONTENT))
                .respondWith(android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,android.content.Intent().setData(android.net.Uri.fromFile(file))))
            rule.setContent { TestFrame { AiReminderScreen(vm) } }
            rule.onNodeWithText("Chọn ảnh").performClick()
            rule.waitUntil(20_000) { !vm.ocrBusy && vm.ocrDraft!=null }
            rule.runOnIdle {
                assertEquals(3_850_000L,vm.ocrDraft!!.total)
                assertEquals(500_000L,vm.ocrDraft!!.prepaid)
                assertEquals("KH-014",vm.ocrCustomerId)
            }
            screenshot("ai-ocr-from-image.png")
        } finally { androidx.test.espresso.intent.Intents.release() }
    }
    @Test fun bundledDemoInvoiceRunsOfflineThroughReviewAndSave() {
        val vm=signedVm();vm.reminderTab=1;vm.open(Screen.AI_REMINDER)
        val before=vm.orders.size
        rule.setContent { TestFrame { if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm) } }
        rule.runOnIdle { vm.scanOcr(InstrumentationRegistry.getInstrumentation().targetContext,DemoDocuments.invoice(InstrumentationRegistry.getInstrumentation().targetContext,vm.customers.first(),vm.today)) }
        rule.waitUntil(60_000) { !vm.ocrBusy && vm.ocrDraft!=null }
        rule.runOnIdle { assertEquals(2,vm.ocrDraft!!.items.size);assertEquals(3_850_000L,vm.ocrDraft!!.total) }
        rule.onNodeWithText("Bước 2 · Rà soát kết quả OCR").performScrollTo()
        screenshot("ai-offline-invoice.png")
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(before,vm.orders.size) }
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10_000) { !vm.saving }
        rule.runOnIdle { assertEquals(before+1,vm.orders.size);assertEquals(3_350_000L,vm.orders.first().remaining) }
    }
    @Test fun handwritingDemoRunsBundledVietnameseModel() {
        val vm=signedVm();vm.reminderTab=1
        rule.setContent { TestFrame { AiReminderScreen(vm) } }
        rule.runOnIdle { vm.useVietnameseHandwriting=true;vm.scanOcr(InstrumentationRegistry.getInstrumentation().targetContext,DemoDocuments.handwriting(InstrumentationRegistry.getInstrumentation().targetContext)) }
        rule.waitUntil(60_000) { !vm.ocrBusy && vm.ocrDraft!=null }
        rule.runOnIdle { assertTrue(normalizeText(vm.ocrRaw).contains("ban chat cua thanh cong")) }
        rule.onNodeWithText("Xem / sửa văn bản OCR").performScrollTo().performClick()
        rule.onNodeWithText("Văn bản nhận diện / nhập để kiểm tra").performScrollTo()
        screenshot("ai-handwriting-vietnamese.png")
    }
}
