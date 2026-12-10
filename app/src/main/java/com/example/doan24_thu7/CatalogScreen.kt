package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.catalog.*
import java.util.UUID

@Composable
fun CatalogScreen(vm:DebtViewModel) {
    var query by remember { mutableStateOf("") };var showInactive by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    val rows=vm.products.filter { (showInactive || it.active) && (query.isBlank() || it.names().any { name->normalizeText(query.trim()) in name }) }.sortedBy { normalizeText(it.name) }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=16.dp)) {
        item { SectionTitle("Danh mục mặt hàng · ${rows.size}")
            Text("Giá tham khảo dùng khi tạo đơn và phân tích mô tả. Thay giá danh mục không đổi đơn đã lưu.",color=TextMuted,fontSize=13.sp) }
        item { SearchField("Tìm SKU hoặc tên mặt hàng",query) { query=it.take(100) } }
        if(vm.isAdmin) item { CatalogTransferPanel(vm) }
        item { Row { Checkbox(showInactive,{showInactive=it});Text("Hiện cả mặt hàng ngừng bán",Modifier.padding(top=12.dp)) } }
        if(vm.isAdmin) item { Button(onClick={editing=Product(UUID.randomUUID().toString(),"","","cái",0)},modifier=Modifier.fillMaxWidth()) { Text("+ Thêm mặt hàng vào danh mục") } }
        if(rows.isEmpty()) item { EmptyText("Chưa có mặt hàng phù hợp. Quản lý có thể thêm SKU, giá, đơn vị và tên gọi khác.") }
        items(rows,key={it.id}) { product -> AppCard {
            Text(product.name,fontWeight=FontWeight.Bold)
            Text("${product.sku} · ${vnd(product.unitPrice)}/${product.unit}",color=Teal)
            if(product.aliases.isNotBlank()) Text("Tên khác: ${product.aliases}",color=TextMuted,fontSize=12.sp)
            if(!product.active) StatusPill("Ngừng bán",Amber)
            if(vm.isAdmin) OutlinedButton(onClick={editing=product}) { Text("Sửa ${product.sku}") }
        } }
    }
    editing?.let { product -> ProductEditor(product,onDismiss={editing=null},onSave={value->vm.submit { if(vm.saveProduct(value)) editing=null }}) }
}

@Composable
private fun ProductEditor(product:Product,onDismiss:()->Unit,onSave:(Product)->Unit) {
    var sku by remember(product.id) { mutableStateOf(product.sku) };var name by remember(product.id) { mutableStateOf(product.name) }
    var unit by remember(product.id) { mutableStateOf(product.unit) };var price by remember(product.id) { mutableStateOf(if(product.unitPrice>0) product.unitPrice.toString() else "") }
    var aliases by remember(product.id) { mutableStateOf(product.aliases) };var active by remember(product.id) { mutableStateOf(product.active) }
    val draft=product.copy(sku=sku.trim().uppercase(),name=name.trim(),unit=unit.trim(),unitPrice=MoneyInput.parse(price) ?: 0,aliases=aliases.trim(),active=active)
    AlertDialog(onDismissRequest=onDismiss,title={Text("Thông tin mặt hàng")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        AppField("SKU",sku) { sku=it.take(40) };AppField("Tên mặt hàng",name) { name=it.take(200) }
        AppField("Đơn vị tính",unit) { unit=it.take(20) };AppField("Giá bán (đ)",price,keyboard=KeyboardType.Number) { price=it.take(30) }
        AppField("Tên gọi khác, cách nhau dấu phẩy",aliases) { aliases=it.take(500) }
        Row { Checkbox(active,{active=it});Text("Đang bán",Modifier.padding(top=12.dp)) }
        draft.validationError()?.let { Text(it,color=Amber,fontSize=12.sp) }
    }},confirmButton={TextButton(onClick={onSave(draft)},enabled=draft.validationError()==null) { Text("Lưu mặt hàng") }},dismissButton={TextButton(onClick=onDismiss) { Text("Hủy") }})
}

@Composable
fun CatalogPickerPanel(vm:DebtViewModel) {
    var query by remember { mutableStateOf("") }
    DisclosureCard("Chọn từ danh mục","${vm.products.count { it.active }} mặt hàng đang bán") {
        AppField("Tìm mặt hàng để thêm",query) { query=it.take(100) }
        val found=ProductCatalog.search(query,vm.products)
        if(found.isEmpty()) Text("Chưa có mặt hàng phù hợp. Có thể nhập tay hoặc dùng trợ lý bên dưới.",color=TextMuted,fontSize=12.sp)
        found.take(12).forEach { product ->
            OutlinedButton(onClick={vm.addProductToOrder(product)},modifier=Modifier.fillMaxWidth()) { Text("${product.name} · ${vnd(product.unitPrice)}/${product.unit}") }
        }
        if(found.size>12) Text("Có ${found.size} kết quả; nhập thêm tên hoặc SKU để thu hẹp.",fontSize=12.sp)
    }
}
