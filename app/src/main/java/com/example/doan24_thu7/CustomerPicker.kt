package com.example.doan24_thu7

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.doan24_thu7.ai.normalizeText

/** The selector composes only visible customer chips, including large restored ledgers. */
@Composable
fun CustomerPicker(vm:DebtViewModel,selected:String,showPhone:Boolean=false,onSelected:(String)->Unit) {
    var query by remember { mutableStateOf("") }
    if(vm.customers.size>10) OutlinedTextField(query,{query=it.take(120)},label={Text("Tìm khách để chọn")},singleLine=true,modifier=Modifier.fillMaxWidth())
    val rows=remember(query,vm.dataRevision) {
        val needle=normalizeText(query.trim())
        vm.customers.filter { needle.isBlank() || normalizeText(it.name).contains(needle) || it.phone.contains(needle) }
    }
    LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        items(rows,key={it.id}) { c -> FilterChip(selected=selected==c.id,onClick={onSelected(c.id)},label={Text(if(showPhone) "${c.name} · ${c.phone}" else c.name)}) }
    }
    if(rows.isEmpty()) Text("Không tìm thấy khách phù hợp.",color=TextMuted)
}
