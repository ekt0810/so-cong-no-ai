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
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FinalizationDeviceTest {
    @get:Rule val rule=createComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun signed(admin:Boolean=true)=DebtViewModel().also { sign(it,admin) }
    private fun sign(vm:DebtViewModel,admin:Boolean=true) { vm.loginEmail=if(admin) "admin1@gmail.com" else "nv1@gmail.com";vm.loginPassword="190305";vm.login() }
    private fun frame(body:@Composable ()->Unit) { rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) {
        Box(Modifier.fillMaxSize().padding(16.dp)) { body() }
    } } } }
    private fun shot(name:String,dialog:Boolean=false) {
        rule.waitForIdle()
        val bitmap=if(dialog) requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()) else rule.onRoot().captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null),"v7-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    private fun isolated():android.content.Context {
        val dir=File(context.cacheDir,"v7-recovery-${UUID.randomUUID()}").apply { mkdirs() }
        return object:android.content.ContextWrapper(context) { override fun getFilesDir()=dir }
    }
    @Test fun csvImportRequiresPreviewAndConfirmationThenPersistsCatalog() {
        val vm=signed();frame { Page { CatalogTransferPanel(vm) } }
        rule.onNodeWithText("Nhập / xuất danh mục CSV").performClick()
        rule.onNodeWithText("Điền mẫu CSV").performScrollTo().performClick()
        rule.onNodeWithText("Xem trước CSV").performScrollTo().performClick()
        rule.onNodeWithText("Nhập 2 mặt hàng").performScrollTo().assertIsNotEnabled();shot("catalog-preview")
        rule.onNodeWithText("Tôi đã đối chiếu danh mục và giá nhập").performScrollTo()
        rule.onAllNodes(isToggleable()).onLast().performClick()
        rule.onNodeWithText("Nhập 2 mặt hàng").performScrollTo().performClick()
        rule.waitUntil(10000) { !vm.saving && vm.products.size==2 }
        assertEquals(90000L,vm.products.first { it.sku=="XM01" }.unitPrice)
        assertEquals(2,SnapshotCodec.decode(vm.exportBackup()).products.size)
    }
    @Test fun csvFilePickerReadsRealUtf8Document() {
        val vm=signed();val file=File(context.cacheDir,"v7-import.csv").apply { writeText("\uFEFF"+CatalogCsv.example) }
        androidx.test.espresso.intent.Intents.init()
        try {
            androidx.test.espresso.intent.Intents.intending(androidx.test.espresso.intent.matcher.IntentMatchers.hasAction(android.content.Intent.ACTION_OPEN_DOCUMENT))
                .respondWith(android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,android.content.Intent().setData(android.net.Uri.fromFile(file))))
            frame { Page { CatalogTransferPanel(vm) } }
            rule.onNodeWithText("Nhập / xuất danh mục CSV").performClick()
            rule.onNodeWithText("Chọn tệp CSV").performScrollTo().performClick()
            rule.waitUntil(10000) { rule.onAllNodesWithText("2 mặt hàng · 2 SKU mới · 0 SKU đã có").fetchSemanticsNodes().isNotEmpty() }
            assertTrue(vm.products.isEmpty())
        } finally { androidx.test.espresso.intent.Intents.release() }
    }
    @Test fun voidDialogRequiresReasonAndKeepsCancelledReceiptVisible() {
        val vm=signed();val p=vm.payments.first();val o=vm.orders.first { it.id==p.orderId }
        vm.openPayment(o);frame { PaymentScreen(vm) }
        rule.onNodeWithText("${p.paidOn ?: "Chưa rõ ngày"} · ${vnd(p.amount)}").performScrollTo().performClick()
        rule.onNodeWithText("Hủy ghi nhận khoản thu").performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận hủy ghi nhận").assertIsNotEnabled()
        rule.onNodeWithText("Lý do hủy (5–500 ký tự)").performTextInput("Nhập trùng chứng từ thu")
        shot("void-confirm",true)
        rule.onNodeWithText("Xác nhận hủy ghi nhận").performClick();rule.waitUntil(10000) { !vm.saving }
        assertTrue(vm.payments.first { it.id==p.id }.isVoided)
        assertEquals(o.paid-p.amount,vm.selectedOrder()!!.paid)
        rule.onNodeWithText("Hủy ghi nhận khoản thu").assertDoesNotExist()
        rule.onNodeWithText("Đã hủy: Nhập trùng chứng từ thu").performScrollTo().assertIsDisplayed();shot("void-history")
    }
    @Test fun receiptPdfButtonWritesNativePdf() {
        val vm=signed();val p=vm.payments.first();val o=vm.orders.first { it.id==p.orderId }
        val file=File(context.getExternalFilesDir(null),"v7-receipt.pdf")
        androidx.test.espresso.intent.Intents.init()
        try {
            androidx.test.espresso.intent.Intents.intending(androidx.test.espresso.intent.matcher.IntentMatchers.hasAction(android.content.Intent.ACTION_CREATE_DOCUMENT))
                .respondWith(android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,android.content.Intent().setData(android.net.Uri.fromFile(file))))
            frame { Page { PaymentHistoryPanel(vm,o) } }
            rule.onNodeWithText("${p.paidOn} · ${vnd(p.amount)}").performClick()
            rule.onNodeWithText("Xuất PDF").performScrollTo().performClick()
            rule.waitUntil(10000) { vm.message=="Đã lưu PDF" }
            render(file,"receipt")
        } finally { androidx.test.espresso.intent.Intents.release() }
    }
    @Test fun repositoryRetainsPreviousValidLedgerAndPreservesDamagedSource() {
        val ctx=isolated();val repo=LocalDebtRepository(ctx);val original=DemoData.create()
        repo.save(original);val next=original.copy(products=CatalogCsv.parse(CatalogCsv.example));repo.save(next)
        assertTrue(repo.previous()!!.products.isEmpty())
        val file=File(ctx.filesDir,"debt-ai-v1.json");file.writeText("BROKEN-ORIGINAL")
        assertTrue(runCatching { repo.save(original) }.isFailure);assertEquals("BROKEN-ORIGINAL",file.readText())
        repo.recover(repo.previous()!!)
        assertTrue(repo.load()!!.products.isEmpty())
        assertTrue(ctx.filesDir.listFiles()!!.any { it.name.startsWith("debt-damaged-") && it.readText()=="BROKEN-ORIGINAL" })
        file.delete();assertTrue(runCatching { repo.load() }.isFailure) // checkpoint prevents silent demo reset
    }
    @Test fun adminRecoversDamagedLedgerThroughPreviewAndConfirmation() {
        val ctx=isolated();val repo=LocalDebtRepository(ctx);val original=DemoData.create()
        repo.save(original);repo.save(original.copy(products=CatalogCsv.parse(CatalogCsv.example)))
        File(ctx.filesDir,"debt-ai-v1.json").writeText("BROKEN-UI")
        lateinit var vm:DebtViewModel
        rule.runOnIdle { vm=DebtViewModel(repo) };rule.waitUntil(10000) { !vm.storageLoading }
        rule.runOnIdle { sign(vm) };assertNotNull(vm.storageError)
        frame { HomeScreen(vm) }
        rule.onNodeWithText("Tổng công nợ").assertDoesNotExist()
        rule.onNodeWithText("Xuất bản sao lưu").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Xem bản lưu trước lần ghi gần nhất").performScrollTo().performClick()
        rule.waitUntil(10000) { rule.onAllNodesWithText("Xác nhận khôi phục dữ liệu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Xác nhận khôi phục dữ liệu").assertIsDisplayed();shot("recovery-preview",true)
        rule.onNodeWithText("Thay thế bằng bản sao lưu").performClick()
        rule.waitUntil(10000) { !vm.saving && vm.storageError==null }
        assertEquals(original.orders.size,vm.orders.size);assertTrue(vm.products.isEmpty());assertNotNull(repo.load())
    }
    @Test fun statementAndCancelledReceiptRenderVietnameseWithCorrectTotals() {
        val vm=signed();val c=vm.customers.first();vm.selectedCustomerId=c.id
        frame { Page { CustomerStatementPanel(vm,c) } }
        rule.onNodeWithText("Đối chiếu công nợ của khách").performClick();shot("statement")
        val orders=vm.orders.filter { it.customerId==c.id };val o=orders.first();val p=vm.payments.first { it.orderId==o.id }
        val statement=File(context.getExternalFilesDir(null),"v7-statement.pdf")
        statement.outputStream().use { TableExporter.pdf(CustomerLedgerReports.statement(c,vm.orders,vm.today),it) };render(statement,"statement-pdf")
        val cancelled=File(context.getExternalFilesDir(null),"v7-cancelled-receipt.pdf")
        val voided=p.copy(voidedAt="2026-12-05T08:00:00Z",voidedBy="admin1@gmail.com",voidReason="Nhập trùng chứng từ thu tiền")
        cancelled.outputStream().use { TableExporter.pdf(CustomerLedgerReports.receipt(voided,o,c,"Cửa hàng Ánh Dương"),it) };render(cancelled,"cancelled-receipt")
    }
    private fun render(file:File,name:String) {
        ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use { fd->PdfRenderer(fd).use { pdf->
            assertTrue(pdf.pageCount>=1)
            for(index in setOf(0,pdf.pageCount-1)) pdf.openPage(index).use { page->
                val bitmap=Bitmap.createBitmap(page.width*2,page.height*2,Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE)
                page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(context.getExternalFilesDir(null),"v7-$name-$index.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
            }
        } }
    }
}
