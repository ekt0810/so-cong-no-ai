package com.example.doan24_thu7.ai

import kotlin.math.abs

data class OcrCell(val text:String,val x:Float,val y:Float,val height:Float)

object OcrLayout {
    fun text(cells:List<OcrCell>):String {
        val rows=mutableListOf<MutableList<OcrCell>>()
        cells.filter { it.text.isNotBlank() }.sortedBy { it.y }.forEach { cell ->
            val row=rows.lastOrNull()
            if(row!=null && abs(row.map { it.y }.average()-cell.y)<minOf(row.maxOf { it.height },cell.height)*.55)
                row.add(cell) else rows.add(mutableListOf(cell))
        }
        return rows.joinToString("\n") { row ->
            val sorted=row.sortedBy { it.x }
            val isLabel=Regex("^(khach|ten khach|ho ten|dia chi|cong ty|ma so thue|mst|email|sdt|dien thoai|tong|thanh tien|da tra|da thanh toan|tra truoc|han|hen|ngay)").containsMatchIn(normalizeText(sorted.first().text))
            sorted.joinToString(if(isLabel) " " else " | ") { it.text }
        }
    }
}
