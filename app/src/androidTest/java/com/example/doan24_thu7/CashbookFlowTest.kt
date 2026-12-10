package com.example.doan24_thu7

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class CashbookFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun collectFindAndExportSamePayment() {
        val vm=DebtViewModel().apply {
            loginEmail="admin1@gmail.com";loginPassword="190305";login()
            openPayment(orders.first { it.id=="DH-DEMO-1" })
        }
        val output=requireNotNull(rule.activity.getExternalFilesDir(null))
        val pdf=File(output,"v43-receipt.pdf")
        val csv=File(output,"v43-cashbook.csv")
        pdf.writeBytes(byteArrayOf());csv.writeBytes(byteArrayOf())
        Intents.init()
        try {
            fun saveAs(mime:String,file:File) {
                Intents.intending(hasType(mime)).respondWith(ActivityResult(Activity.RESULT_OK,Intent().setData(Uri.fromFile(file))))
            }
            saveAs("application/pdf",pdf);saveAs("text/csv",csv)
            rule.setContent {
                LedgerTheme {
                    Box(Modifier.fillMaxSize().padding(20.dp)) {
                        when(vm.screen) {
                            Screen.PAYMENT -> PaymentScreen(vm)
                            Screen.RECEIPT -> ReceiptScreen(vm)
                            Screen.SEARCH -> LedgerSearchScreen(vm)
                            else -> CashbookScreen(vm)
                        }
                    }
                }
            }
            rule.onNodeWithText("Số tiền khách trả (đ)").performScrollTo().performTextReplacement("500000")
            rule.onNodeWithText("Chuyển khoản").performScrollTo().performClick()
            rule.onNodeWithText("Kiểm tra khoản thu").performScrollTo().performClick()
            rule.onNodeWithText("Sửa lại").performClick()
            rule.runOnIdle { assertEquals(8500000L,vm.selectedOrder()!!.remaining) }
            rule.onNodeWithText("Kiểm tra khoản thu").performClick()
            rule.onNodeWithText("Ghi sổ").performClick()
            rule.waitUntil(6000) { vm.screen==Screen.RECEIPT }
            rule.onNodeWithText("Còn lại sau lần thu · 8.000.000 đ").assertExists()
            rule.onNodeWithText("Lưu phiếu thu PDF").performScrollTo().performClick()
            rule.waitUntil(8000) { pdf.length()>800 }
            val descriptor=ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(descriptor).use { renderer -> assertEquals(1,renderer.pageCount) }
            rule.onNodeWithText("Xem sổ thu tiền").performScrollTo().performClick()
            rule.onNodeWithText("Hôm nay").performClick()
            rule.onNodeWithContentDescription("Tên khách, mã đơn hoặc mã phiếu").performTextInput("hung")
            rule.onNodeWithText("Xuất CSV").performClick()
            rule.waitUntil(8000) { csv.readText().contains("500000") }
            assertTrue(csv.readText().contains(vm.receiptId))
            rule.runOnIdle { vm.open(Screen.SEARCH) }
            rule.onNodeWithContentDescription("Tên, điện thoại hoặc mã giao dịch").performTextInput(vm.receiptId)
            rule.onNodeWithText("Nguyễn Văn Hùng").performClick()
            rule.runOnIdle { assertEquals(Screen.RECEIPT,vm.screen) }
            val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
            File(output,"v43-receipt.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        } finally { Intents.release() }
    }
}
