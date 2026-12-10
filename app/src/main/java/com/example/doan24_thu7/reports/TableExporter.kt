package com.example.doan24_thu7.reports

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

data class ExportTable(val title:String,val subtitle:String,val headers:List<String>,val rows:List<List<String>>,val footer:String)
object TableExporter {
    fun csv(table:ExportTable):ByteArray {
        fun cell(value:String):String {
            val safe=if(value.trimStart().firstOrNull() in listOf('=','+','-','@') || value.startsWith('\t') || value.startsWith('\r')) "'$value" else value
            return "\""+safe.replace("\"","\"\"")+"\""
        }
        return ("\uFEFF"+(listOf(table.headers)+table.rows).joinToString("\r\n") { it.joinToString(",",transform=::cell) }+"\r\n").toByteArray(Charsets.UTF_8)
    }
    fun pdf(table:ExportTable,out:OutputStream) {
        require(table.headers.size in 1..8 && table.rows.size<=5000)
        val document=PdfDocument();val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        val width=778f/table.headers.size
        var number=0;var page:PdfDocument.Page?=null;var y=0f
        fun draw(text:String,x:Float,top:Float,size:Float=9f,bold:Boolean=false) {
            paint.color=Color.rgb(23,47,58);paint.textSize=size;paint.typeface=Typeface.create("sans-serif",if(bold) Typeface.BOLD else Typeface.NORMAL)
            page!!.canvas.drawText(text,x,top,paint)
        }
        fun lines(text:String):List<String> {
            paint.textSize=9f;paint.typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            var rest=text.replace('\n',' ').replace('\r',' ');val result=mutableListOf<String>()
            while(rest.isNotEmpty() && result.size<4) {
                val count=paint.breakText(rest,true,width-14,null).coerceAtLeast(1)
                val end=if(count<rest.length) rest.lastIndexOf(' ',count).takeIf { it>count/2 } ?: count else count
                result+=rest.take(end);rest=rest.drop(end).trimStart()
            }
            if(rest.isNotEmpty()) result[result.lastIndex]=result.last().dropLast(2)+"…"
            return result.ifEmpty { listOf("") }
        }
        fun closePage() {
            if(page!=null) { draw(table.footer.take(140),32f,552f,8f);draw("Trang $number",750f,575f,9f);document.finishPage(page);page=null }
        }
        fun startPage() {
            closePage();number++;page=document.startPage(PdfDocument.PageInfo.Builder(842,595,number).create())
            paint.color=Color.rgb(13,112,103);page!!.canvas.drawRect(32f,28f,810f,33f,paint)
            draw(table.title,32f,62f,19f,true);draw(table.subtitle.take(140),32f,83f,10f)
            paint.color=Color.rgb(228,242,238);page!!.canvas.drawRect(32f,99f,810f,124f,paint)
            table.headers.forEachIndexed { i,title->draw(title,38f+i*width,116f,9f,true) };y=130f
        }
        try {
            startPage()
            if(table.rows.isEmpty()) draw("Không có giao dịch phù hợp.",38f,y+16f,11f)
            table.rows.forEachIndexed { index,row ->
                require(row.size==table.headers.size)
                val cells=row.map(::lines);val height=cells.maxOf { it.size }*13f+14f
                if(y+height>530f) startPage()
                if(index%2==1) { paint.color=Color.rgb(246,249,250);page!!.canvas.drawRect(32f,y-4,810f,y+height-4,paint) }
                cells.forEachIndexed { column,values->values.forEachIndexed { line,value->draw(value,38f+column*width,y+11+line*13f) } }
                y+=height
            }
            closePage();document.writeTo(out)
        } finally { if(page!=null) document.finishPage(page);document.close() }
    }
}
