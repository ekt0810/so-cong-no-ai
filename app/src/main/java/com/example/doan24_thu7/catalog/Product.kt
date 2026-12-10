package com.example.doan24_thu7.catalog

import com.example.doan24_thu7.ai.*

data class Product(val id:String,val sku:String,val name:String,val unit:String,val unitPrice:Long,
    val active:Boolean=true,val aliases:String="") {
    fun validationError():String? = when {
        id.isBlank() || id.length>100 -> "Mã mặt hàng không hợp lệ."
        !sku.matches(Regex("[A-Za-z0-9_-]{1,40}")) -> "SKU gồm 1–40 chữ, số, dấu - hoặc _."
        name.isBlank() || name.length>200 -> "Tên hàng cần từ 1 đến 200 ký tự."
        unit.isBlank() || unit.length>20 -> "Đơn vị tính cần từ 1 đến 20 ký tự."
        unitPrice !in 1..MoneyInput.MAX -> "Đơn giá phải lớn hơn 0 và trong giới hạn."
        aliases.length>500 -> "Tên gọi khác tối đa 500 ký tự, phân cách bằng dấu phẩy."
        else -> null
    }
    fun names()=(listOf(name,sku)+aliases.split(',')).map { normalizeText(it.trim()) }.filter { it.isNotEmpty() }
}

object ProductCatalog {
    fun match(name:String,products:List<Product>):Product? {
        val needle=normalizeText(name.trim())
        return products.filter { it.active && needle in it.names() }.singleOrNull()
    }
    fun search(query:String,products:List<Product>):List<Product> {
        val needle=normalizeText(query.trim())
        return products.filter { it.active && (needle.isBlank() || it.names().any { n -> needle in n }) }.sortedBy { normalizeText(it.name) }
    }
}
