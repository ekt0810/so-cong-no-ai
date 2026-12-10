package com.example.doan24_thu7

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OcrQrFlowTest {
    @get:Rule val rule=createComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun vm()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    @Composable private fun Frame(content:@Composable ()->Unit) {
        LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg,contentColor=TextMain) { Box(Modifier.padding(16.dp)) { content() } } }
    }
    private fun screenshot(name:String) {
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null),name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    @Test fun oldLedgerGetsReceiverWithoutChangingCustomersOrdersOrPayments() {
        val folder=File(context.cacheDir,"v71-migration-${System.nanoTime()}").apply { mkdirs() }
        val stable=object:android.content.ContextWrapper(context) { override fun getFilesDir()=folder }
        val repository=LocalDebtRepository(stable)
        val seed=DemoData.create()
        val cancelled=seed.payments.first()
        val original=seed.copy(bank=BankSettings(),
            products=com.example.doan24_thu7.catalog.CatalogCsv.parse(com.example.doan24_thu7.catalog.CatalogCsv.example),
            customers=seed.customers.mapIndexed { i,c -> if(i==0) c.copy(company="Công ty kiểm chứng nâng cấp",assignedTo="nv1@gmail.com") else c },
            orders=seed.orders.map { if(it.id==cancelled.orderId) it.copy(paid=it.paid-cancelled.amount) else it },
            payments=seed.payments.map { if(it.id==cancelled.id) it.copy(voidedAt="2026-12-05T08:00:00Z",voidedBy="admin1@gmail.com",voidReason="Kiểm chứng giữ phiếu đã hủy") else it })
        repository.save(original)
        File(context.getExternalFilesDir(null),"v71-upgrade-schema4.json").writeText(SnapshotCodec.encode(original))
        lateinit var loaded:DebtViewModel
        rule.runOnIdle { loaded=DebtViewModel(repository) }
        rule.waitUntil(10_000) { !loaded.storageLoading }
        val saved=repository.load()!!
        assertEquals(ShopPaymentDefaults.bank,saved.bank)
        assertEquals(original.customers,saved.customers);assertEquals(original.orders,saved.orders);assertEquals(original.payments,saved.payments)
        assertEquals(original.products,saved.products);assertEquals(original.deviceConfig,saved.deviceConfig)
        assertTrue(saved.payments.first { it.id==cancelled.id }.isVoided)
        val custom=BankSettings("970436","123456789","EXISTING RECEIVER")
        repository.save(original.copy(bank=custom))
        rule.runOnIdle { loaded=DebtViewModel(repository) }
        rule.waitUntil(10_000) { !loaded.storageLoading }
        assertEquals(custom,repository.load()!!.bank)
    }
    @Test fun newCustomerHasScannableOpenAmountQrAndCanSaveImage() {
        val vm=vm()
        runBlocking {
            vm.saveBank(ShopPaymentDefaults.bank);vm.openNewCustomer()
            vm.custName="Khách mới có QR";vm.custPhone="0931104402";vm.saveCustomer()
        }
        val c=vm.selectedCustomer()!!
        val output=AndroidAiServices.cameraUri(context)
        Intents.init()
        try {
            Intents.intending(hasAction(android.content.Intent.ACTION_CREATE_DOCUMENT)).respondWith(ActivityResult(Activity.RESULT_OK,android.content.Intent().setData(output)))
            rule.setContent { Frame { CustomerQrScreen(vm) } }
            rule.onNodeWithText("Chưa ấn định số tiền. Người trả nhập số tiền khi quét QR.").assertExists()
            rule.onNodeWithContentDescription("VietQR thật cho ${c.id}").performScrollTo()
            screenshot("v71-new-customer-vietqr.png")
            rule.onNodeWithText("Lưu ảnh VietQR").performScrollTo().performClick()
            rule.waitForIdle()
            val bitmap=context.contentResolver.openInputStream(output).use { android.graphics.BitmapFactory.decodeStream(it) }!!
            val pixels=IntArray(bitmap.width*bitmap.height);bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
            val decoded=MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width,bitmap.height,pixels)))).text
            assertEquals(VietQr.payload(ShopPaymentDefaults.bank,0,ReminderComposer.reference(c)),decoded)
            assertEquals(0L,vm.debtOf(c.id));bitmap.recycle()
        } finally { Intents.release() }
    }
    @Test fun cameraResultReadsPixelsIntoSeparateOrderItems() {
        val vm=vm();vm.reminderTab=1;vm.useOfflineDocumentOcr=false
        val source=DemoDocuments.invoice(context,vm.customers.first(),vm.today)
        Intents.init()
        try {
            Intents.intending(hasAction(MediaStore.ACTION_IMAGE_CAPTURE)).respondWithFunction { intent ->
                val output=intent.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT)!!
                context.contentResolver.openInputStream(source)!!.use { input -> context.contentResolver.openOutputStream(output)!!.use { input.copyTo(it) } }
                ActivityResult(Activity.RESULT_OK,null)
            }
            rule.setContent { Frame { AiReminderScreen(vm) } }
            rule.onNodeWithText("Chụp ảnh").performScrollTo().performClick()
            rule.waitUntil(40_000) { !vm.ocrBusy && vm.ocrDraft!=null }
            rule.runOnIdle {
                assertEquals(vm.ocrError,null)
                assertEquals(2,vm.ocrDraft!!.items.size)
                assertEquals(3_850_000L,vm.ocrDraft!!.total)
                assertEquals(vm.customers.first().id,vm.ocrCustomerId)
            }
            rule.onNodeWithText("Bước 2 · Rà soát kết quả OCR").performScrollTo()
            screenshot("v71-camera-ocr-review.png")
        } finally { Intents.release() }
    }
    @Test fun cancelingCameraDoesNotCreateAnOrderOrOcrResult() {
        val vm=vm();vm.reminderTab=1;val before=vm.orders.toList()
        Intents.init()
        try {
            Intents.intending(hasAction(MediaStore.ACTION_IMAGE_CAPTURE)).respondWith(ActivityResult(Activity.RESULT_CANCELED,null))
            rule.setContent { Frame { AiReminderScreen(vm) } }
            rule.onNodeWithText("Chụp ảnh").performScrollTo().performClick()
            rule.runOnIdle { assertNull(vm.ocrDraft);assertFalse(vm.ocrBusy);assertEquals(before,vm.orders.toList()) }
        } finally { Intents.release() }
    }
    @Test fun realCustomerQrIsScannableAndCustomAmountNeverRecordsPayment() {
        val vm=vm();runBlocking { vm.saveBank(ShopPaymentDefaults.bank) }
        val c=vm.customers.first();vm.selectedCustomerId=c.id;val debt=vm.debtOf(c.id)
        rule.setContent { Frame { CustomerQrScreen(vm) } }
        val qr=rule.onNodeWithContentDescription("VietQR thật cho ${c.id}")
        qr.performScrollTo()
        val bitmap=qr.captureToImage().asAndroidBitmap()
        val pixels=IntArray(bitmap.width*bitmap.height);bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
        val decoded=MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width,bitmap.height,pixels)))).text
        assertEquals(VietQr.payload(ShopPaymentDefaults.bank,debt,ReminderComposer.reference(c)),decoded)
        screenshot("v71-customer-vietqr.png")
        rule.onNodeWithText("Số tiền chuyển (đ) · để trống nếu người trả tự nhập").performScrollTo().performTextReplacement("9999")
        rule.runOnIdle { assertEquals(debt,vm.debtOf(c.id));assertEquals(ShopPaymentDefaults.bank,vm.bank) }
        rule.onNodeWithText("Số tiền chuyển (đ) · để trống nếu người trả tự nhập").performTextClearance()
        rule.onNodeWithText("Chưa ấn định số tiền. Người trả nhập số tiền khi quét QR.").assertExists()
    }
    @Test fun addMissingCustomerFromOcrAndConfirmOrderInUi() {
        val vm=vm();vm.reminderTab=1;vm.open(Screen.AI_REMINDER)
        vm.parseOcr("Khách hàng: Khách ảnh thật\nSĐT: 0931104401\nGạch | 2 | 50000\nTổng tiền: 100000\nĐã trả: 0\nHạn trả: 20/12/2026")
        val before=vm.orders.size
        rule.setContent { Frame { when(vm.screen) { Screen.CUSTOMER_FORM->CustomerFormScreen(vm);Screen.ORDER_FORM->OrderFormScreen(vm);else->AiReminderScreen(vm) } } }
        val people=vm.customers.size
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.waitUntil(10_000) { vm.ocrConfirmNew && !vm.saving }
        rule.runOnIdle { assertEquals(people,vm.customers.size);assertEquals(before,vm.orders.size) }
        rule.onNodeWithText("Xác nhận tạo mới").performClick()
        rule.waitUntil(10_000) { vm.screen==Screen.ORDER_FORM && !vm.saving }
        rule.runOnIdle { assertEquals(people+1,vm.customers.size);assertEquals(before,vm.orders.size) }
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10_000) { !vm.saving }
        rule.runOnIdle { assertEquals(before+1,vm.orders.size);assertEquals(100000L,vm.orders.first().remaining) }
    }
}
