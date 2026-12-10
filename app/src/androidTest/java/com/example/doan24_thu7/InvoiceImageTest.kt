package com.example.doan24_thu7

import android.graphics.*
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
class InvoiceImageTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun image(style:Int):Uri {
        val bitmap=Bitmap.createBitmap(2000,1500,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.drawColor(Color.WHITE)
        if(style==4) canvas.rotate(2f,1000f,750f)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.BLACK;textSize=42f;typeface=Typeface.create(Typeface.SANS_SERIF,Typeface.NORMAL) }
        if(style==5) {paint.color=Color.DKGRAY;paint.maskFilter=BlurMaskFilter(1f,BlurMaskFilter.Blur.NORMAL)}
        fun line(value:String,y:Float)=canvas.drawText(value,100f,y,paint)
        line("HOA DON BAN HANG",100f)
        line("Khach hang: Khach kiem thu",190f)
        line("SDT: 0931104499",270f)
        line("Dia chi: 12 Duong A",350f)
        if(style in 1..2) {
            val positions=floatArrayOf(100f,300f,1050f,1300f,1600f)
            val headers=if(style==1) listOf("STT","Ten hang","SL","Don gia","Thanh tien") else listOf("STT","Ten hang","Don gia","SL","Thanh tien")
            headers.forEachIndexed { i,text->canvas.drawText(text,positions[i],460f,paint) }
            listOf(listOf("1","Xi mang","2","85000","170000"),listOf("2","Gach ong","10","1200","12000")).forEachIndexed { r,row->
                val values=if(style==1)row else listOf(row[0],row[1],row[3],row[2],row[4])
                values.forEachIndexed { i,text->canvas.drawText(text,positions[i],560f+r*100f,paint) }
            }
        } else {
            line("Ten hang | SL | Don gia | Thanh tien",460f)
            line(if(style==3) "1 | Xi mang | bao | 2 | 85000 | 170000" else "Xi mang | 2 | 85000 | 170000",560f)
            line(if(style==3) "2 | Gach ong | vien | 10 | 1200 | 12000" else "Gach ong | 10 | 1200 | 12000",660f)
        }
        line("Tong tien: 182000",790f);line("Da tra: 20000",880f);line("Han tra: 20/12/2026",970f)
        val file=File(context.cacheDir,"invoice-layout-$style.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
        return Uri.fromFile(file)
    }
    @Test fun sixPixelLayoutsReadBothItemsWithoutUsingTotalAsAnItem()=runBlocking {
        val report=JSONArray()
        for(style in 0..5) {
            val text=AndroidAiServices.recognize(context,image(style))
            val d=InvoiceParser.parse(text)
            report.put(JSONObject().put("style",style).put("raw",text).put("items",d.items.size).put("unresolved",JSONArray(d.unresolvedLines)))
            File(context.getExternalFilesDir(null),"ocr72-image-evaluation.json").writeText(report.toString(2))
            if(style<5) assertEquals("style=$style raw=$text",2,d.items.size)
            else if(d.items.size<2) assertTrue("Blurred row must be visible for review: $text",d.unresolvedLines.isNotEmpty())
            assertEquals("style=$style",182000L,d.total)
            assertEquals("style=$style",20000L,d.prepaid)
            assertEquals("0931104499",d.phone)
            if(d.items.size==2) assertEquals(182000L,d.items.sumOf { it.quantity.toLong()*it.unitPrice.toLong() })
        }
    }
    @Test fun unclearTextRemainsUnresolvedInsteadOfInventingMoney() {
        val d=InvoiceParser.parse("Khach hang: Khach\nSDT: 0931104499\nXi mang PC40\nso luong khong ro\nTong tien: 182000")
        assertTrue(d.items.isEmpty());assertTrue(d.unresolvedLines.any { it.contains("Xi mang PC40") });assertTrue(d.warnings.isNotEmpty())
    }
}
