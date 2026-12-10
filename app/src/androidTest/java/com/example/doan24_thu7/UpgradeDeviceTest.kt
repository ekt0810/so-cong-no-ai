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
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class UpgradeDeviceTest {
    @get:Rule val rule=createComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun signed()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private fun frame(vm:DebtViewModel,body:@Composable ()->Unit) {
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) {
            LaunchedEffect(vm.dataRevision,vm.currentUser?.email,vm.aiAllCustomers) { vm.refreshIntelligence() }
            Box(Modifier.fillMaxSize().padding(16.dp)) { body() }
        } } }
    }
    private fun shot(name:String) {
        rule.waitForIdle()
        File(context.getExternalFilesDir(null),"v5-$name.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    @Test fun assistantRequiresReviewThenAddsCorrectItemsAndSavesOrder() {
        val vm=signed();vm.openNewOrder();val count=vm.orders.size
        frame(vm) { OrderFormScreen(vm) }
        rule.onNodeWithText("Mở trợ lý mặt hàng").performScrollTo().performClick()
        rule.onNodeWithText("Mô tả mặt hàng").performScrollTo().performTextInput("Xi măng | 2 | 90000\nGạch 100 viên giá 1500")
        rule.onNodeWithText("Phân tích mặt hàng").performScrollTo().performClick()
        rule.onNodeWithText("Thêm 2 mặt hàng vào đơn").performScrollTo().assertIsNotEnabled()
        shot("items-review")
        rule.onAllNodes(isToggleable()).onFirst().performScrollTo().performClick()
        rule.onNodeWithText("Thêm 2 mặt hàng vào đơn").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(2,vm.formItems.size);assertEquals(330000L,vm.draftTotal());assertFalse(vm.orderReviewed) }
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10000) { !vm.saving }
        rule.runOnIdle { assertEquals(count+1,vm.orders.size);assertEquals(330000L,vm.orders.first().total) }
    }
    @Test fun profileFieldsAndAssignmentAreEditableAndPersisted() {
        val vm=signed();vm.openEditCustomer(vm.customers.first())
        frame(vm) { CustomerFormScreen(vm) }
        rule.onNodeWithText("Tên công ty").performScrollTo().performTextReplacement("Công ty Ánh Dương")
        rule.onNodeWithText("Mã số thuế").performScrollTo().performTextInput("0123456789")
        rule.onNodeWithText("Email liên hệ").performScrollTo().performTextInput("anh@example.com")
        rule.onNodeWithText("Địa chỉ công ty").performScrollTo().performTextReplacement("21 Nguyễn Trãi, Hà Nội")
        shot("company")
        rule.onNodeWithText("Nhân viên 2 · nv2@gmail.com").performScrollTo().performClick()
        rule.runOnIdle { vm.submit { vm.saveCustomer() } }
        rule.waitUntil(10000) { !vm.saving }
        rule.runOnIdle { assertEquals("Công ty Ánh Dương",vm.customers.first().company);assertEquals("nv2@gmail.com",vm.customers.first().assignedTo) }
    }
    @Test fun personalScopeSwitchAndUserChangeRefreshRenderedAdvice() {
        val vm=signed();frame(vm) { AiTodayScreen(vm) }
        rule.waitUntil(10000) { vm.intelligenceReady }
        val mine=vm.intelligence.customerCount
        rule.onNodeWithText("Toàn cửa hàng").performClick()
        rule.waitUntil(10000) { vm.intelligenceReady && vm.intelligence.customerCount>mine }
        shot("ai-admin")
        rule.runOnIdle { vm.logout();vm.loginEmail="nv1@gmail.com";vm.loginPassword="190305";vm.login() }
        rule.waitUntil(10000) { vm.intelligenceReady }
        rule.onNodeWithText("Gợi ý cho Nhân viên 1").assertExists()
        rule.onNodeWithText("Toàn cửa hàng").assertDoesNotExist()
        rule.runOnIdle { assertEquals(1,vm.intelligence.customerCount);assertTrue(vm.intelligence.actions.all { it.customerId=="KH-019" }) }
        shot("ai-staff")
    }
    @Test fun oledDisplaysDebtAndAiAndClearsLedWhenAllDueOrdersArePaid() {
        val vm=signed();frame(vm) { DeviceScreen(vm) }
        rule.waitUntil(10000) { vm.intelligenceReady }
        rule.onNodeWithText("ESP32 · mô phỏng OLED").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("LED bật").performScrollTo().assertIsDisplayed();shot("oled")
        rule.runOnIdle { assertTrue(vm.deviceOutput().tasks.isNotEmpty());vm.submit {
            vm.overdueOrders().toList().forEach { vm.openPayment(it);vm.pay(true) }
        } }
        rule.waitUntil(10000) { !vm.saving && vm.intelligenceReady }
        rule.onNodeWithText("LED tắt").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Còi tắt").assertExists()
    }
    @Test fun reportPanelValidatesDatesAndShowsCorrectScope() {
        val vm=signed();frame(vm) { StatsScreen(vm) }
        rule.onNodeWithText("Xuất công nợ theo ngày").performScrollTo().performClick()
        rule.onNodeWithText("Từ ngày dd/MM/yyyy").performScrollTo().performTextReplacement("31/02/2026")
        rule.onNodeWithText("Lưu báo cáo PDF").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Từ ngày dd/MM/yyyy").performScrollTo().performTextReplacement(DebtDates.display(vm.today.minusDays(30)))
        rule.onNodeWithText("Lưu báo cáo PDF").performScrollTo().assertIsEnabled()
        shot("pdf-panel")
    }
    @Test fun nativePdfExportsVietnameseMultiPageAndEmptyReports() {
        val vm=signed();val original=vm.orders.first()
        val orders=(1..19).map { original.copy(id="DH-TEST-$it",dueDate=DebtDates.display(vm.today),total=200000,paid=50000,items=listOf(OrderItem("Xi măng",2,100000))) }
        val report=DebtReports.build(ReportQuery(vm.today,vm.today),orders,vm.customers,"Cửa hàng Ánh Dương","admin1@gmail.com","Dữ liệu kiểm thử",DebtDates.display(vm.today)+" 14:00:00")
        val file=File(context.getExternalFilesDir(null),"v5-report.pdf")
        file.outputStream().use { DebtPdfWriter.write(report,it) }
        ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { renderer ->
            assertEquals(3,renderer.pageCount)
            listOf(0,2).forEach { index -> renderer.openPage(index).use { page ->
                val bitmap=Bitmap.createBitmap(page.width*2,page.height*2,Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE);page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(context.getExternalFilesDir(null),"v5-pdf-page-${index+1}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
                bitmap.recycle()
            } }
        } }
        val empty=File(context.getExternalFilesDir(null),"v5-report-empty.pdf")
        empty.outputStream().use { DebtPdfWriter.write(report.copy(rows=emptyList()),it) }
        ParcelFileDescriptor.open(empty,ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { assertEquals(1,it.pageCount) } }
    }
    @Test fun savePdfButtonWritesToDestinationReturnedByAndroidDocumentPicker() {
        val vm=signed()
        val destination=File(context.getExternalFilesDir(null),"v5-ui-export.pdf")
        destination.delete()
        androidx.test.espresso.intent.Intents.init()
        try {
            androidx.test.espresso.intent.Intents.intending(androidx.test.espresso.intent.matcher.IntentMatchers.hasAction(android.content.Intent.ACTION_CREATE_DOCUMENT))
                .respondWith(android.app.Instrumentation.ActivityResult(android.app.Activity.RESULT_OK,
                    android.content.Intent().setData(android.net.Uri.fromFile(destination))))
            frame(vm) { StatsScreen(vm) }
            rule.onNodeWithText("Xuất công nợ theo ngày").performScrollTo().performClick()
            rule.onNodeWithText("Từ ngày dd/MM/yyyy").performScrollTo().performTextReplacement(DebtDates.display(vm.today.minusDays(90)))
            rule.onNodeWithText("Lưu báo cáo PDF").performScrollTo().performClick()
            rule.waitUntil(15000) { vm.message?.startsWith("Đã xuất PDF")==true }
            assertTrue(destination.length()>1000)
            assertEquals("%PDF-",String(destination.readBytes().copyOfRange(0,5)))
            ParcelFileDescriptor.open(destination,ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { assertTrue(it.pageCount>=1) } }
        } finally { androidx.test.espresso.intent.Intents.release() }
    }
}
