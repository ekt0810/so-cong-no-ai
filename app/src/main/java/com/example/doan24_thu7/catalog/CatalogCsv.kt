package com.example.doan24_thu7.catalog

import com.example.doan24_thu7.ai.MoneyInput
import java.util.Locale
import java.util.UUID

object CatalogCsv {
    const val MAX_BYTES=1_000_000
    val headers=listOf("sku","name","unit","unitPrice","aliases","active")
    const val example="sku,name,unit,unitPrice,aliases,active\nXM01,Xi măng,bao,90000,ximang,true\nG01,Gạch,viên,1500,gach,true"
    fun parse(raw:String):List<Product> {
        require(raw.toByteArray(Charsets.UTF_8).size<=MAX_BYTES) { "CSV tối đa 1 MB" }
        val text=raw.removePrefix("\uFEFF")
        val separator=if(text.substringBefore('\n').count { it==';' }==5) ';' else ','
        val rows=mutableListOf<List<String>>();val row=mutableListOf<String>();val cell=StringBuilder()
        var quoted=false;var closed=false;var i=0
        fun endCell() { row+=cell.toString();cell.clear();closed=false;require(row.size<=6) { "CSV có quá 6 cột" } }
        fun endRow() { endCell();if(row.any { it.isNotBlank() }) rows+=row.toList();row.clear();require(rows.size<=5001) { "Tối đa 5.000 mặt hàng" } }
        while(i<text.length) {
            val c=text[i]
            if(quoted) {
                if(c=='"') { if(i+1<text.length && text[i+1]=='"') { cell.append('"');i++ } else { quoted=false;closed=true } }
                else cell.append(c)
            } else when(c) {
                '"' -> { require(cell.isEmpty() && !closed) { "Dấu ngoặc kép CSV không hợp lệ" };quoted=true }
                separator -> endCell()
                '\n','\r' -> { endRow();if(c=='\r' && i+1<text.length && text[i+1]=='\n') i++ }
                else -> { require(!closed || c==' ' || c=='\t') { "Ký tự thừa sau ô CSV" };if(!closed) cell.append(c) }
            }
            require(cell.length<=2000) { "Một ô CSV quá dài" };i++
        }
        require(!quoted) { "CSV thiếu dấu ngoặc kép đóng" }
        if(cell.isNotEmpty() || row.isNotEmpty() || closed) endRow()
        require(rows.isNotEmpty() && rows.first().map { it.trim().lowercase(Locale.ROOT) }==headers.map { it.lowercase(Locale.ROOT) }) {
            "Dòng đầu cần: ${headers.joinToString(",")}"
        }
        require(rows.size>1) { "CSV chưa có mặt hàng" }
        val products=rows.drop(1).mapIndexed { index,values ->
            require(values.size==6) { "Dòng ${index+2}: cần đủ 6 cột" }
            val v=values.map(String::trim)
            val active=when(v[5].lowercase(Locale.ROOT)) { "true","1"->true;"false","0"->false;else->error("Dòng ${index+2}: active phải là true/false") }
            val p=Product(UUID.randomUUID().toString(),v[0].uppercase(Locale.ROOT),v[1],v[2],MoneyInput.parse(v[3]) ?: 0,active,v[4])
            require(p.validationError()==null) { "Dòng ${index+2}: ${p.validationError()}" }
            p
        }
        require(products.map { it.sku }.distinct().size==products.size) { "CSV có SKU trùng; chưa nhập dòng nào" }
        return products
    }
    fun merge(current:List<Product>,incoming:List<Product>,overwrite:Boolean):List<Product> {
        require(incoming.isNotEmpty() && incoming.size<=5000 && incoming.all { it.validationError()==null }) { "Danh mục nhập không hợp lệ" }
        fun key(p:Product)=p.sku.uppercase(Locale.ROOT)
        require(incoming.map(::key).distinct().size==incoming.size) { "Danh mục nhập có SKU trùng" }
        val existing=current.associateBy(::key)
        require(overwrite || incoming.none { key(it) in existing }) { "SKU đã tồn tại; bật cập nhật SKU nếu muốn thay giá/thông tin" }
        val merged=current.associateBy(::key).toMutableMap()
        incoming.forEach { p->merged[key(p)]=p.copy(id=existing[key(p)]?.id ?: p.id) }
        require(merged.size<=5000 && merged.values.map { it.id }.distinct().size==merged.size) { "Danh mục vượt giới hạn hoặc trùng mã bản ghi" }
        return merged.values.toList()
    }
}
