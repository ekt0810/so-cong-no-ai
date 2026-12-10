package com.example.doan24_thu7

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.catalog.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.*

@Composable
fun CatalogTransferPanel(vm:DebtViewModel) {
    if(!vm.isAdmin) return
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var text by remember { mutableStateOf("") };var preview by remember { mutableStateOf<List<Product>?>(null) }
    var error by remember { mutableStateOf("") };var revision by remember { mutableIntStateOf(0) }
    var owner by remember { mutableLongStateOf(0) };var overwrite by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) };var busy by remember { mutableStateOf(false) }
    fun analyze(value:String) {
        preview=null;confirmed=false;error="";revision=vm.dataRevision
        runCatching { CatalogCsv.parse(value) }.onSuccess { preview=it }.onFailure { error=it.message.orEmpty() }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null && vm.isAdmin && owner==vm.sessionId) scope.launch {
            busy=true
            try {
                val content=withContext(Dispatchers.IO) { requireNotNull(context.contentResolver.openInputStream(uri)).use { stream ->
                    val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true) { val n=stream.read(buffer);if(n<0) break;require(output.size()+n<=CatalogCsv.MAX_BYTES) { "CSV tối đa 1 MB" };output.write(buffer,0,n) }
                    output.toString("UTF-8")
                } }
                if(owner==vm.sessionId && vm.isAdmin) { text=content;analyze(content) }
            } catch(e:CancellationException) { throw e } catch(e:Exception) { error=e.message ?: "Không đọc được CSV" }
            finally { busy=false }
        }
    }
    DisclosureCard("Nhập / xuất danh mục CSV","Nhập nhiều SKU, xem trước rồi xác nhận") {
        Text("UTF-8, 6 cột: sku,name,unit,unitPrice,aliases,active. Mỗi tệp tối đa 1 MB / 5.000 mặt hàng. Không xóa mặt hàng ngoài tệp.",fontSize=12.sp,color=TextMuted)
        OutlinedButton(onClick={owner=vm.sessionId;picker.launch(arrayOf("text/*","application/csv","application/octet-stream"))},enabled=!busy) { Text("Chọn tệp CSV") }
        OutlinedTextField(value=text,onValueChange={if(it.length<=CatalogCsv.MAX_BYTES) { text=it;preview=null;confirmed=false }},label={Text("Nội dung CSV")},modifier=Modifier.fillMaxWidth(),minLines=3,maxLines=7)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick={text=CatalogCsv.example;preview=null;confirmed=false}) { Text("Điền mẫu CSV") }
            Button(onClick={analyze(text)},enabled=!busy && text.isNotBlank()) { Text("Xem trước CSV") }
        }
        if(error.isNotBlank()) Text(error,color=Rose,fontSize=13.sp)
        preview?.let { rows ->
            val conflicts=rows.count { p->vm.products.any { it.sku.equals(p.sku,true) } }
            Text("${rows.size} mặt hàng · ${rows.size-conflicts} SKU mới · $conflicts SKU đã có")
            rows.take(5).forEach { Text("${it.sku} · ${it.name} · ${vnd(it.unitPrice)}/${it.unit}",fontSize=12.sp) }
            if(rows.size>5) Text("… và ${rows.size-5} mặt hàng khác",fontSize=12.sp)
            Row { Checkbox(overwrite,{overwrite=it;confirmed=false});Text("Cập nhật cả SKU đã có (giữ giá đơn cũ)",Modifier.weight(1f).padding(top=10.dp),fontSize=13.sp) }
            Row { Checkbox(confirmed,{confirmed=it});Text("Tôi đã đối chiếu danh mục và giá nhập",Modifier.weight(1f).padding(top=10.dp),fontSize=13.sp) }
            Button(onClick={vm.submit { if(vm.importProducts(rows,overwrite,revision)) { preview=null;confirmed=false;text="" } }},enabled=confirmed && !vm.saving && (conflicts==0 || overwrite)) { Text("Nhập ${rows.size} mặt hàng") }
        }
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        val table=ExportTable("DANH MỤC MẶT HÀNG","",CatalogCsv.headers,vm.products.map { listOf(it.sku,it.name,it.unit,it.unitPrice.toString(),it.aliases,it.active.toString()) },"")
        TableExportButtons(vm,table,"Danh-muc-mat-hang",pdfEnabled=false)
        Text("CSV xuất có bảo vệ ô giống công thức. Nếu tên bắt đầu bằng =, +, -, @, kiểm tra dấu nháy bảo vệ khi nhập lại.",fontSize=11.sp,color=TextMuted)
    }
}
