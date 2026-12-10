package com.example.doan24_thu7

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AiDeviceTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun realMlKitReadsImageAndExtractsDebt(): Unit = runBlocking {
        val bitmap=Bitmap.createBitmap(1500,1000,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.drawColor(Color.WHITE)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.BLACK;textSize=48f;typeface=android.graphics.Typeface.MONOSPACE }
        val lines=listOf("HOA DON CONG NO", "Khach hang: Nguyen Van Hung", "SDT: 0908412889", "Tong tien: 3850000", "Da tra: 500000", "Han tra: 20/11/2026")
        lines.forEachIndexed { i,line -> canvas.drawText(line,50f,100f+i*110f,paint) }
        val file=File(context.cacheDir,"ocr-device-test.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
        val text=AndroidAiServices.recognize(context,Uri.fromFile(file))
        File(context.getExternalFilesDir(null),"ocr-actual-result.txt").writeText(text)
        val draft=InvoiceParser.parse(text)
        assertTrue(text.contains("3850000"));assertEquals(3_850_000L,draft.total)
        assertEquals(500_000L,draft.prepaid);assertEquals("20/11/2026",draft.dueDate)
        assertEquals("0908412889",draft.phone)
    }

    @Test fun generatedQrCanBeDecodedByIndependentReader() {
        val payload=VietQr.payload(BankSettings("970436","000000000","DEMO ONLY"),3850000,"THU NO KH014")
        val bitmap=AndroidAiServices.qrBitmap(payload)
        val pixels=IntArray(bitmap.width*bitmap.height)
        bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
        val decoded=MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width,bitmap.height,pixels))))
        assertEquals(payload,decoded.text);bitmap.recycle()
    }

    @Test fun privateRepositorySurvivesReloadWithPaymentLedger() {
        // Use isolated package context storage via a test-only subdirectory wrapper.
        val isolated=object:android.content.ContextWrapper(context) {
            override fun getFilesDir()=File(context.cacheDir,"repository-test").apply { mkdirs() }
        }
        val repository=LocalDebtRepository(isolated)
        val data=DemoData.create()
        repository.save(data)
        assertEquals(data.payments,LocalDebtRepository(isolated).load()!!.payments)
        assertEquals(data.customers,LocalDebtRepository(isolated).load()!!.customers)
    }
}
