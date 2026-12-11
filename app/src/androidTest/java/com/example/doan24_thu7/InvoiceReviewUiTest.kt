package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class InvoiceReviewUiTest {
    @get:Rule val rule=createComposeRule()
    private fun shot(name:String,dialog:Boolean=false) {
        val node=if(dialog) rule.onNode(isDialog()) else rule.onRoot()
        val bitmap=node.captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    @Test fun correctUnresolvedRowThenOnlyFinalOrderConfirmationCreatesDebt() {
        val vm=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login();it.reminderTab=1;it.open(Screen.AI_REMINDER) }
        vm.parseOcr("Khach hang: Nguyen Van Hung\nSDT: 0908412889\nTen hang | SL | Don gia | Thanh tien\nXi mang I2|85000|170000\nGach ong|10|1200|12000\nTong tien: 182000\nDa tra: 0\nHan tra: 20/12/2026")
        val before=vm.orders.size;val people=vm.customers.size
        assertEquals(1,vm.ocrDraft!!.unresolvedLines.size)
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg,contentColor=TextMain) {
            Box(Modifier.padding(16.dp)) { if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm) }
        } } }
        rule.onNodeWithText("Đối chiếu dòng chưa rõ · 1 còn lại").performScrollTo().performClick()
        rule.onNodeWithText("Chuyển dòng này thành mặt hàng").performScrollTo().performClick()
        rule.onNodeWithText("Tên hàng OCR 2").performScrollTo().performTextReplacement("Xi mang")
        rule.onNodeWithText("Số lượng OCR 2").performScrollTo().performTextReplacement("2")
        rule.onNodeWithText("Đơn giá OCR 2").performScrollTo().performTextReplacement("85000")
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.waitUntil(10000) { vm.screen==Screen.ORDER_FORM && !vm.saving }
        rule.runOnIdle { assertEquals(before,vm.orders.size);assertEquals(people,vm.customers.size);assertEquals(182000L,vm.draftTotal()) }
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().assertIsNotEnabled()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().performClick()
        rule.waitUntil(10000) { !vm.saving }
        rule.runOnIdle { assertEquals(before+1,vm.orders.size);assertEquals(182000L,vm.orders.first().remaining);assertEquals(2,vm.orders.first().items.size) }
    }
    @Test fun screenshotMetadataAndNameCorrectionAllowDraftWithoutExtraCards() {
        val vm=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login();it.reminderTab=1;it.open(Screen.AI_REMINDER) }
        vm.parseOcr("CA HÀNG: MINH AN\nKhách hàng: Dng Quc Bo\nSĐT: 0918776554\nĐịa chỉ: 88 Nguyễn Ảnh Thủ, Q.12\nMặt hàng | Ddn giá | Thành tin\nNước mắm Nam Ngư | 4 | 52000 | 208000\nTổng tiền: 208000\nĐã trả: 0\nHạn trả: 18/12/2026")
        val before=vm.orders.size
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) { Box(Modifier.padding(16.dp)) {
            if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm)
        } } } }
        rule.onNodeWithText("Công ty OCR").assertDoesNotExist()
        rule.onNodeWithText("Chuyển dòng này thành mặt hàng").assertDoesNotExist()
        rule.onNodeWithText("Dùng tên trong hồ sơ").performScrollTo().performClick()
        rule.onNodeWithText("Tên khách hàng OCR").assertTextContains("Đặng Quốc Bảo",substring=true)
        rule.onNodeWithText("Địa chỉ OCR").performScrollTo()
        shot("v74-customer-review.png")
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.waitUntil(10000) { vm.screen==Screen.ORDER_FORM && !vm.saving }
        rule.runOnIdle { assertEquals(before,vm.orders.size);assertEquals(208000L,vm.draftTotal());assertEquals("KH-019",vm.orderCustomerId) }
    }
    @Test fun globalReviewOpensCompactBulkConfirmationAndThenAllowsDraft() {
        val vm=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login();it.reminderTab=1;it.open(Screen.AI_REMINDER) }
        vm.parseOcr("Khách hàng: Nguyễn Văn Hùng\nSĐT: 0908412889\nNước mắm | 4 | 52000 | 208000\nNƯớc mắm Nam Ngu | J4 5 6 | 52.000 d | 208.000 d\nTổng tiền: 208000\nĐã trả: 0\nHạn trả: 18/12/2026")
        val before=vm.orders.size
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg) { Box(Modifier.padding(16.dp)) {
            if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm)
        } } } }
        rule.onNodeWithText("Chuyển dòng này thành mặt hàng").assertDoesNotExist()
        rule.onAllNodes(isToggleable()).onLast().performScrollTo().performClick()
        rule.onNodeWithText("Đối chiếu các dòng còn lại").assertExists()
        shot("v74-lines-dialog.png",dialog=true)
        rule.runOnIdle { assertFalse(vm.ocrReviewed);assertEquals(before,vm.orders.size) }
        rule.onNodeWithText("Xác nhận đã đối chiếu 1 dòng").performClick()
        rule.onNodeWithText("Điền vào đơn để kiểm tra").performScrollTo().performClick()
        rule.waitUntil(10000) { vm.screen==Screen.ORDER_FORM && !vm.saving }
        rule.runOnIdle { assertEquals(before,vm.orders.size);assertEquals(1,vm.formItems.size);assertEquals(208000L,vm.draftTotal()) }
    }

}
