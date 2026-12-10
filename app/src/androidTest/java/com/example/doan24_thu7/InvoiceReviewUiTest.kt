package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class InvoiceReviewUiTest {
    @get:Rule val rule=createComposeRule()
    @Test fun correctUnresolvedRowThenOnlyFinalOrderConfirmationCreatesDebt() {
        val vm=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login();it.reminderTab=1;it.open(Screen.AI_REMINDER) }
        vm.parseOcr("Khach hang: Nguyen Van Hung\nSDT: 0908412889\nTen hang | SL | Don gia | Thanh tien\nXi mang I2|85000|170000\nGach ong|10|1200|12000\nTong tien: 182000\nDa tra: 0\nHan tra: 20/12/2026")
        val before=vm.orders.size;val people=vm.customers.size
        assertEquals(1,vm.ocrDraft!!.unresolvedLines.size)
        rule.setContent { LedgerTheme { Surface(Modifier.fillMaxSize(),color=CanvasBg,contentColor=TextMain) {
            Box(Modifier.padding(16.dp)) { if(vm.screen==Screen.ORDER_FORM) OrderFormScreen(vm) else AiReminderScreen(vm) }
        } } }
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
}
