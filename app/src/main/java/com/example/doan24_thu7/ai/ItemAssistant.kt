package com.example.doan24_thu7.ai

import com.example.doan24_thu7.*
import com.example.doan24_thu7.catalog.*

data class ItemExtraction(val items:List<OrderItem> = emptyList(),val errors:List<String> = emptyList(),val notes:List<String> = emptyList())
data class ItemSuggestion(val item:OrderItem,val evidence:Int,val priceVariants:Int)

/** Offline assistant: explicit-field extraction plus recommendations from the selected customer's ledger.
 * It never guesses missing prices and does not claim to call a generative model. */
object ItemAssistant {
    private val natural=Regex("^(.+?)\\s+(?:x\\s*)?(\\d+)\\s*(?:(?:bao|viên|vien|cái|cai|thùng|thung|chiếc|chiec|bộ|bo|kg|m2|m3|m²|m³|m|lít|lit)\\s+)?(?:đơn giá|don gia|giá|gia|@)\\s*[:=]?\\s*(.+)$",RegexOption.IGNORE_CASE)
    fun extract(text:String,products:List<Product> = emptyList()):ItemExtraction {
        if(text.length>10000) return ItemExtraction(errors=listOf("Mô tả tối đa 10.000 ký tự."))
        val lines=text.lines().flatMap { it.split(';') }.map(String::trim).filter(String::isNotBlank)
        if(lines.isEmpty() || lines.size>50) return ItemExtraction(errors=listOf("Nhập từ 1 đến 50 dòng mặt hàng."))
        val items=mutableListOf<OrderItem>();val errors=mutableListOf<String>();val notes=mutableListOf<String>()
        lines.forEachIndexed { index,line ->
            var fields=if('|' in line) line.split('|').map(String::trim) else natural.matchEntire(line)?.groupValues?.drop(1).orEmpty()
            if(fields.isEmpty()) {
                val compact=Regex("^(.+?)\\s+[x×]\\s*(\\d+)$",RegexOption.IGNORE_CASE).matchEntire(line)
                if(compact!=null) fields=listOf(compact.groupValues[1],compact.groupValues[2])
                else products.filter { it.active }.forEach { p ->
                    val units="(?:"+Regex.escape(p.unit)+")"
                    val match=Regex("^(\\d+)\\s+"+units+"\\s+(.+)$",RegexOption.IGNORE_CASE).matchEntire(line)
                    if(match!=null && ProductCatalog.match(match.groupValues[2],products)?.id==p.id) fields=listOf(match.groupValues[2],match.groupValues[1])
                }
            }
            if(fields.size==2) {
                val product=ProductCatalog.match(fields[0],products)
                if(product!=null) {
                    fields=listOf(product.name,fields[1],product.unitPrice.toString())
                    notes+="Dòng ${index+1}: lấy giá ${product.unitPrice} đ/${product.unit} từ danh mục ${product.sku}; kiểm tra giá trước khi thêm."
                }
            }
            val qty=fields.getOrNull(1)?.toIntOrNull()
            val price=fields.getOrNull(2)?.let(MoneyInput::parse)
            if(fields.size!=3 || fields[0].isBlank() || fields[0].length>200 || qty==null || qty !in 1..100000 ||
                price==null || price<=0 || price>MoneyInput.MAX/qty ||
                ('|' !in line && Regex("\\d+[.,]\\d+\\s*(bao|viên|vien|cái|cai|kg|m|thùng|thung)",RegexOption.IGNORE_CASE).containsMatchIn(line))) {
                errors += "Dòng ${index+1}: cần tên hàng, số lượng nguyên và đơn giá rõ ràng. Ví dụ: Xi măng | 2 | 90000."
            } else items+=OrderItem(fields[0].trim(),qty,price)
        }
        if(items.sumOf { it.qty*it.unitPrice }>MoneyInput.MAX) errors += "Tổng tiền vượt giới hạn của một đơn hàng."
        return ItemExtraction(items,errors,notes)
    }
    fun suggest(customerId:String,orders:List<Order>):List<ItemSuggestion> = orders.filter { it.customerId==customerId }
        .flatMap { it.items }.filter { !normalizeText(it.name).contains("minh hoa") && !normalizeText(it.name).contains("kiem tra lai") }
        .groupBy { normalizeText(it.name.trim()) }.map { (_,items) ->
            val common=items.groupBy { it.unitPrice }.entries.sortedWith(compareByDescending<Map.Entry<Long,List<OrderItem>>> { it.value.size }.thenBy { it.key }).first()
            ItemSuggestion(common.value.first().copy(qty=1),items.size,items.map { it.unitPrice }.distinct().size)
        }.sortedWith(compareByDescending<ItemSuggestion> { it.evidence }.thenBy { it.item.name }).take(6)
}
