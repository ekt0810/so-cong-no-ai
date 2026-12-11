package com.example.doan24_thu7

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DesignLayoutTest {
    @get:Rule val rule=createComposeRule()
    @Test fun enlargedTextAndNarrowScreenKeepPrimaryActionsReachable() {
        val vm=DebtViewModel().also { it.loginEmail="nv1@gmail.com";it.loginPassword="190305";it.login() }
        rule.setContent {
            val density=LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density,1.3f)) {
                LedgerTheme {
                    Surface(color=CanvasBg) {
                        Box(Modifier.width(360.dp).fillMaxHeight().padding(horizontal=20.dp)) { HomeScreen(vm) }
                    }
                }
            }
        }
        rule.onNodeWithText("TỔNG CÒN PHẢI THU").assertIsDisplayed()
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),"v4-large-text.png")
            .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        rule.onNodeWithText("Quét OCR").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(Screen.AI_REMINDER,vm.screen);assertEquals(1,vm.reminderTab) }
        rule.onNodeWithText("Thiết bị ESP32").assertDoesNotExist()
        rule.runOnIdle { vm.open(Screen.DEVICE);assertEquals(Screen.AI_REMINDER,vm.screen) }
    }
}
