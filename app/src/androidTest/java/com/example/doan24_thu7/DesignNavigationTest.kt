package com.example.doan24_thu7

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Exercises the new entry points against the real activity, repository and navigation. */
@RunWith(AndroidJUnit4::class)
class DesignNavigationTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun shot(name:String) {
        rule.waitForIdle()
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),"v4-$name.png")
            .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    private fun login() {
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty() }
        shot("login")
        rule.onNodeWithText("Email").performTextInput("admin1@gmail.com")
        rule.onNodeWithText("Mật khẩu").performTextInput("190305")
        rule.onNodeWithText("Đăng nhập",useUnmergedTree=true).performScrollTo().performClick()
        rule.onNodeWithText("TỔNG CÒN PHẢI THU").assertIsDisplayed()
    }
    private fun tab(label:String) { rule.onNodeWithContentDescription("Đi đến $label").performClick() }

    @Test fun redesignedNavigationKeepsLedgerAndAllAiEntryPoints() {
        login();shot("home")
        rule.onNodeWithText("Quét OCR").performScrollTo().performClick()
        rule.onNodeWithText("Chọn ảnh").assertIsDisplayed();shot("ocr")
        rule.onNodeWithText("Cài đặt").performClick()
        rule.onNodeWithText("Tài khoản nhận tiền VietQR").assertIsDisplayed()
        tab("Khách hàng")
        rule.onNodeWithText("Kết nối khách hàng").assertIsDisplayed();shot("customers")
        rule.onNodeWithContentDescription("Tìm tên hoặc số điện thoại").performTextInput("khong-co-khach-93849")
        rule.onNodeWithText("Chưa có khách hàng phù hợp. Thử tìm bằng tên hoặc số điện thoại khác.").assertExists()
        tab("Đơn hàng");rule.onNodeWithText("Sổ giao dịch").assertIsDisplayed();shot("orders")
        tab("Trợ lý AI");rule.onNodeWithText("Hôm nay nên xử lý gì?").assertIsDisplayed();shot("today")
        rule.onNodeWithText("Tín nhiệm").performClick()
        rule.onNodeWithText("Phân tích tín nhiệm").assertIsDisplayed();shot("scoring")
        rule.onNodeWithText("Soạn nhắc nợ & VietQR").performScrollTo().performClick()
        rule.onNodeWithText("Nhắc nợ tinh tế").assertIsDisplayed();shot("reminder")
        tab("Cảnh báo");rule.onNodeWithText("Theo dõi khoản cần thu").assertIsDisplayed();shot("alerts")
        tab("Tổng quan")
        rule.onNodeWithText("Báo cáo").performScrollTo().performClick()
        rule.onNodeWithText("Bức tranh công nợ").assertIsDisplayed();shot("stats")
        tab("Tổng quan")
        rule.onNodeWithText("Thiết bị ESP32").performScrollTo().performClick()
        rule.onNodeWithText("Ghép ESP32 qua Wi-Fi").performScrollTo().performClick()
        rule.onNodeWithText("IP của ESP32").assertExists()
    }

    @Test fun dashboardAmountsOpenMatchingOrderFilters() {
        login()
        rule.onNodeWithText("Đến hạn / quá hạn").performScrollTo().performClick()
        rule.onNodeWithText("Đến hạn / quá hạn").assertIsSelected()
        tab("Tổng quan")
        rule.onNodeWithText("Chưa đến hạn").performScrollTo().performClick()
        rule.onNodeWithText("Chưa đến hạn").assertIsSelected()
        tab("Đơn hàng")
        rule.onNodeWithText("Tất cả").assertIsSelected()
    }

    @Test fun profileMenuAndBackNavigationRemainAvailable() {
        login()
        rule.onNodeWithText("Tạo đơn").performScrollTo().performClick()
        rule.onNodeWithText("Xác nhận và lưu đơn").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithText("TỔNG CÒN PHẢI THU").assertIsDisplayed()
        rule.onNodeWithContentDescription("Tài khoản").performClick()
        rule.onNodeWithText("Đăng xuất").performClick()
        rule.onNodeWithText("Email").assertExists()
    }
}
