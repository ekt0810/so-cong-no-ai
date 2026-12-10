package com.example.doan24_thu7

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream

/** A5 portrait. Text is embedded as selectable text, including Vietnamese accents. */
internal fun writeReceiptPdf(row: ReceiptRow, out: OutputStream) {
    val p = row.payment
    val document = PdfDocument()
    try {
        val page = document.startPage(PdfDocument.PageInfo.Builder(420,595,1).create())
        val canvas = page.canvas
        val ink = Color.rgb(24,45,61)
        val green = Color.rgb(8,104,92)
        val grey = Color.rgb(79,99,110)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var y = 25f
        fun lines(text: String, size: Float, color: Int = ink, bold: Boolean = false, count: Int = 2) {
            val style = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val layout = StaticLayout.Builder.obtain(text,0,text.length,style,368)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false)
                .setMaxLines(count).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
            canvas.save();canvas.translate(26f,y);layout.draw(canvas);canvas.restore()
            y += layout.height + 5f
        }
        fun field(label: String, value: String, count: Int = 2) {
            lines(label,9f,grey); lines(value,12f,ink,true,count); y += 3f
        }
        paint.color = green; canvas.drawRect(0f,0f,420f,5f,paint)
        lines(p.shop.ifBlank { "Sổ công nợ" },12f,green,true)
        lines(if (row.demo) "Phiếu thu minh họa" else "Phiếu thu",26f,ink,true)
        lines(row.code,10f,grey)
        y += 8f
        field("Khách hàng",row.payer)
        field("Ngày thu  ·  Mã đơn",(p.paidOn ?: "Chưa rõ ngày") + "  ·  " + p.orderId)
        lines("Số tiền đã thu",11f,green)
        lines(vnd(p.amount),24f,green,true)
        y += 5f
        field("Hình thức thanh toán",p.method.label)
        p.balanceAfter?.let { field("Dư nợ của đơn ngay sau lần thu",vnd(it)) }
        field("Người ghi nhận",p.actor.ifBlank { "Chưa ghi nhận" })
        if (p.note.isNotBlank()) field("Nội dung thu",p.note,5)
        document.finishPage(page)
        document.writeTo(out)
    } finally { document.close() }
}
