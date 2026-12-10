package com.example.doan24_thu7.reports

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.doan24_thu7.ai.DebtDates
import java.io.OutputStream
import java.text.NumberFormat
import java.util.Locale

/** Native vector PDF: Vietnamese Unicode text, A4 landscape, bounded rows and repeated table headings. */
object DebtPdfWriter {
    private val ink=Color.rgb(23,47,58)
    private val muted=Color.rgb(85,103,110)
    private fun money(value:Long)=NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(value)
    fun write(report:DebtReport,stream:OutputStream) {
        val document=PdfDocument()
        val rowsPerPage=8
        val chunks=report.rows.chunked(rowsPerPage).ifEmpty { listOf(emptyList()) }
        try {
            chunks.forEachIndexed { index,rows ->
                val page=document.startPage(PdfDocument.PageInfo.Builder(842,595,index+1).create())
                val canvas=page.canvas
                val paint=Paint(Paint.ANTI_ALIAS_FLAG)
                fun text(value:String,x:Float,y:Float,size:Float=10f,bold:Boolean=false,color:Int=ink,right:Boolean=false) {
                    paint.color=color;paint.textSize=size;paint.typeface=if(bold) Typeface.create("sans-serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL)
                    paint.textAlign=if(right) Paint.Align.RIGHT else Paint.Align.LEFT
                    canvas.drawText(value,x,y,paint)
                }
                fun fitted(value:String,max:Float):String {
                    if(paint.measureText(value)<=max) return value
                    var end=value.length
                    while(end>0 && paint.measureText(value.take(end)+"…")>max) end--
                    return value.take(end)+"…"
                }
                fun leftCell(value:String,x:Float,y:Float,width:Float,bold:Boolean=false) {
                    paint.textSize=9f;paint.typeface=Typeface.create("sans-serif",if(bold) Typeface.BOLD else Typeface.NORMAL)
                    text(fitted(value,width),x,y,9f,bold)
                }
                paint.color=Color.rgb(13,112,103);canvas.drawRect(32f,28f,810f,33f,paint)
                text("BÁO CÁO CÔNG NỢ",32f,62f,21f,true)
                leftCell(report.shop,32f,80f,770f)
                text("${report.query.basis.label}: ${DebtDates.display(report.query.from)} - ${DebtDates.display(report.query.to)}",32f,100f)
                text("${report.scope} · ${if(report.query.includeSettled) "Gồm đơn đã tất toán" else "Chỉ đơn còn nợ"}",32f,116f,9f,color=muted)
                text("Số dư tại lúc xuất ${report.exportedAt}; không phải số dư lịch sử tại ngày lọc.",32f,132f,9f,color=muted)
                text("${report.rows.size} đơn  |  Tổng: ${money(report.total)}  |  Đã thu: ${money(report.paid)}  |  Còn nợ: ${money(report.remaining)} VND",32f,154f,11f,true)
                paint.color=Color.rgb(228,242,238);canvas.drawRect(32f,168f,810f,192f,paint)
                text("KHÁCH HÀNG / CÔNG TY",40f,184f,9f,true)
                text("MÃ ĐƠN",251f,184f,9f,true)
                text("NGÀY LỌC",359f,184f,9f,true)
                text("TỔNG TIỀN",555f,184f,9f,true,right=true)
                text("ĐÃ THU",677f,184f,9f,true,right=true)
                text("CÒN NỢ",801f,184f,9f,true,right=true)
                rows.forEachIndexed { rowIndex,row ->
                    val top=192f+rowIndex*40f
                    if(rowIndex%2==1) { paint.color=Color.rgb(246,249,250);canvas.drawRect(32f,top,810f,top+40f,paint) }
                    leftCell(row.customer,40f,top+13f,200f,true)
                    leftCell(row.company.ifBlank { row.phone },40f,top+27f,200f)
                    leftCell(row.orderId,251f,top+18f,100f)
                    text(row.date,359f,top+18f,9f)
                    text(money(row.total),555f,top+18f,9f,right=true)
                    text(money(row.paid),677f,top+18f,9f,right=true)
                    text(money(row.remaining),801f,top+18f,9f,true,right=true)
                }
                if(rows.isEmpty()) text("Không có đơn hàng phù hợp với bộ lọc.",40f,220f,11f,color=muted)
                val note=if(report.unknownDates>0) "${report.unknownDates} đơn thiếu ngày tạo trong dữ liệu cũ, không đưa vào bộ lọc ngày tạo." else "Đơn vị: VND. Các cột đã thu và còn nợ lấy từ sổ tại thời điểm xuất."
                text(note,32f,539f,9f,color=muted)
                leftCell("Người xuất: ${report.actor}",32f,558f,650f)
                text("Trang ${index+1}/${chunks.size}",810f,558f,9f,color=muted,right=true)
                document.finishPage(page)
            }
            document.writeTo(stream)
        } finally { document.close() }
    }
}
