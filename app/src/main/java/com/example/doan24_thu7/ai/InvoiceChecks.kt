package com.example.doan24_thu7.ai

import com.example.doan24_thu7.vnd

/** Extra review evidence only. Never modifies an item, a total or the saved ledger. */
object InvoiceChecks {
    fun review(d:OcrDraft):List<String> = buildList {
        if (d.items.isEmpty() || d.items.size>50) {
            add("Cần từ 1 đến 50 mặt hàng trước khi chuyển sang đơn.")
            return@buildList
        }
        val seen=mutableMapOf<Triple<String,Long,Long>,Int>()
        var sum=0L
        var complete=true
        d.items.forEachIndexed { i,row ->
            val name=normalizeText(row.name.trim()).replace(Regex("\\s+")," ")
            val q=row.quantity.toLongOrNull()
            val p=MoneyInput.parse(row.unitPrice)
            if(name.isBlank() || q==null || q !in 1L..100000L || p==null || p !in 1L..MoneyInput.MAX/q) {
                complete=false
                add("Dòng "+(i+1)+": kiểm tra tên, số lượng hoặc đơn giá.")
            } else {
                sum+=q*p
                val first=seen.getOrPut(Triple(name,q,p)) { i+1 }
                if(first!=i+1) add("Dòng "+(i+1)+" giống dòng "+first+". Kiểm tra ảnh trước khi giữ cả hai.")
            }
        }
        if(!complete) return@buildList
        if(sum>MoneyInput.MAX) {
            add("Tổng tiền vượt giới hạn của một đơn.")
            return@buildList
        }
        val declared=d.total
        if(declared!=null && declared in 0..MoneyInput.MAX && declared!=sum) {
            val side=if(sum<declared) "thiếu " else "thừa "
            add("So với hóa đơn, tổng hàng "+side+vnd(kotlin.math.abs(declared-sum))+".")
        }
        val advance=d.prepaid ?: 0L
        if(advance !in 0..sum) add("Tiền trả trước không hợp lệ so với tổng hàng.")
    }
}
