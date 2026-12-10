package com.example.doan24_thu7.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import com.example.doan24_thu7.Customer
import java.io.File
import java.time.LocalDate

object DemoDocuments {
    /** The OCR engine reads these pixels. No pre-filled OCR answer. */
    fun invoice(context: Context, customer: Customer, today: LocalDate): Uri {
        val bitmap=Bitmap.createBitmap(1400,1000,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.drawColor(Color.WHITE)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.BLACK; textSize=38f }
        val lines=listOf("HOA DON MAU - DU LIEU MINH HOA",
            "Khach hang: "+normalizeText(customer.name),
            "SDT: "+customer.phone,
            "Han tra: "+DebtDates.display(today.plusDays(10)),
            "Ten hang | SL | Don gia | Thanh tien",
            "Gao | 2 | 1500000 | 3000000",
            "Sua | 5 | 170000 | 850000",
            "Tong tien: 3850000", "Da tra: 500000",
            "Chi dung de thu OCR, khong phai giao dich that.")
        lines.forEachIndexed { i,line -> canvas.drawText(line,50f,85f+i*85f,paint) }
        val file=File(context.cacheDir,"demo-invoice.png")
        try { file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) } }
        finally { bitmap.recycle() }
        return Uri.fromFile(file)
    }
    fun handwriting(context: Context): Uri {
        val file=File(context.cacheDir,"demo-handwriting.png")
        context.assets.open("samples/handwriting-00.png").use { input -> file.outputStream().use { input.copyTo(it) } }
        return Uri.fromFile(file)
    }
}
