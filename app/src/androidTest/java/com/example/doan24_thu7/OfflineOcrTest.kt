package com.example.doan24_thu7

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doan24_thu7.ai.*
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OfflineOcrTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun bundledModelReadsInvoicePixelsAndExtractsMoney()=runBlocking {
        val vm=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
        val uri=DemoDocuments.invoice(context,vm.customers.first(),vm.today)
        val result=OfflineDocumentOcr.recognize(context,uri)
        val draft=InvoiceParser.parse(result.text)
        File(context.getExternalFilesDir(null),"offline-invoice.txt").writeText(result.toString())
        assertTrue(result.lineCount>=5)
        assertEquals(3_850_000L,draft.total)
        assertEquals(500_000L,draft.prepaid)
        assertEquals(DebtDates.display(vm.today.plusDays(10)),draft.dueDate)
        assertEquals(vm.customers.first().phone,draft.phone)
        assertEquals(2,draft.items.size)
    }
    @Test fun realHandwritingSamplesProduceMeasuredText()=runBlocking {
        val samples=listOf(
            0 to "Bản chất của thành công",
            4 to "mọi người nể phục? Vậy thì bạn hãy dành chút thời gian để lắng mình suy ngẫm.",
            5 to "Cuộc sống sẽ chỉ cho bạn có những người đạt được thành công theo một",
            6 to "Cách giản dị đến bất ngờ")
        val report=JSONArray()
        for((index,expected) in samples) {
            val name="handwriting-%02d.png".format(index)
            val file=File(context.cacheDir,name)
            InstrumentationRegistry.getInstrumentation().context.assets.open(name).use { src -> file.outputStream().use { src.copyTo(it) } }
            val result=VietnameseHandwritingOcr.recognize(context,Uri.fromFile(file))
            val a=expected.lowercase().replace(Regex("\\s+")," ").trim()
            val b=result.text.lowercase().replace(Regex("\\s+")," ").trim()
            val distance=editDistance(a,b)
            report.put(JSONObject().put("sample",name).put("expected",expected).put("recognized",result.text)
                .put("characters",a.length).put("edits",distance).put("cer",distance.toDouble()/a.length)
                .put("milliseconds",result.elapsedMs))
            assertTrue("No text for "+name,result.text.isNotBlank())
        }
        File(context.getExternalFilesDir(null),"handwriting-evaluation.json").writeText(report.toString(2))
        val edits=(0 until report.length()).sumOf { report.getJSONObject(it).getInt("edits") }
        val chars=(0 until report.length()).sumOf { report.getJSONObject(it).getInt("characters") }
        assertTrue("Regression on four fixed handwriting samples: "+edits.toDouble()/chars,edits.toDouble()/chars<.25)
    }
    private fun editDistance(a:String,b:String):Int {
        var previous=IntArray(b.length+1) { it }
        a.forEachIndexed { i,x ->
            val next=IntArray(b.length+1);next[0]=i+1
            b.forEachIndexed { j,y -> next[j+1]=minOf(next[j]+1,previous[j+1]+1,previous[j]+if(x==y)0 else 1) }
            previous=next
        }
        return previous.last()
    }
    @Test fun detectsTwoHandwrittenLinesInPage()=runBlocking {
        val page=android.graphics.Bitmap.createBitmap(1500,1100,android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(page);canvas.drawColor(android.graphics.Color.WHITE)
        for((i,n) in listOf(0,6).withIndex()) {
            val bmp=InstrumentationRegistry.getInstrumentation().context.assets.open("handwriting-%02d.png".format(n)).use { android.graphics.BitmapFactory.decodeStream(it) }
            canvas.drawBitmap(bmp,null,android.graphics.Rect(80,80+i*350,1380,80+i*350+230),null);bmp.recycle()
        }
        val file=File(context.cacheDir,"two-handwriting-lines.png")
        file.outputStream().use { page.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) };page.recycle()
        val result=VietnameseHandwritingOcr.recognize(context,Uri.fromFile(file))
        File(context.getExternalFilesDir(null),"handwriting-page.txt").writeText(result.toString())
        assertEquals(2,result.lineCount)
        val expected=normalizeText("Bản chất của thành công\nCách giản dị đến bất ngờ")
        val actual=normalizeText(result.text)
        assertTrue("Page recognition must retain both lines with CER < 15%: "+result.text,
            editDistance(expected,actual).toDouble()/expected.length<.15)
    }
    @Test fun blankLineDoesNotInventDebtText()=runBlocking {
        val page=android.graphics.Bitmap.createBitmap(600,100,android.graphics.Bitmap.Config.ARGB_8888)
        page.eraseColor(android.graphics.Color.WHITE)
        val file=File(context.cacheDir,"blank-line.png")
        file.outputStream().use { page.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) };page.recycle()
        assertTrue(VietnameseHandwritingOcr.recognize(context,Uri.fromFile(file)).text.isBlank())
    }
}
