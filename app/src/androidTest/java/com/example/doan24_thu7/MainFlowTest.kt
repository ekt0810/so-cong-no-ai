package com.example.doan24_thu7

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainFlowTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    @Test fun loginNavigatesThroughAiAndKeepsScreenOnRotation() {
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Tài khoản hoặc email").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Tài khoản hoặc email").performTextReplacement("admin1@gmail.com")
        rule.onNodeWithText("Mật khẩu").performTextReplacement("190305")
        rule.onNodeWithText("Đăng nhập",useUnmergedTree=true).performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Mở Trợ lý AI").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Mở Trợ lý AI").performScrollTo().performClick()
        rule.onNodeWithText("Phân tích tín nhiệm").assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithText("Phân tích tín nhiệm").assertIsDisplayed()
        rule.onNodeWithText("Quét hóa đơn / sổ nợ").performScrollTo().performClick()
        rule.onNodeWithText("Chọn ảnh").assertIsDisplayed()
        rule.onNodeWithText("Cài đặt").performClick()
        rule.onNodeWithText("Tài khoản nhận tiền VietQR").assertIsDisplayed()
    }
}
