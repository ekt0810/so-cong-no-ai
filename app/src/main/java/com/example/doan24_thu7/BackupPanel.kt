package com.example.doan24_thu7

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.data.SnapshotCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupPanel(vm: DebtViewModel) {
    if(!vm.isAdmin) return
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var pending by remember { mutableStateOf<String?>(null) }
    var pendingRevision by remember { mutableIntStateOf(0) }
    var description by remember { mutableStateOf("") }
    var reset by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) {
            val snapshot=vm.exportBackup()
            scope.launch {
                busy=true
                try {
                    withContext(Dispatchers.IO) { requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(snapshot) } }
                    vm.toast("Đã xuất bản sao lưu JSON")
                } catch(e:Exception) { vm.toast("Không xuất được tệp: "+e.message.orEmpty()) }
                finally { busy=false }
            }
        }
    }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            busy=true
            val revision=vm.dataRevision
            try {
                val text=withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                        val output=java.io.ByteArrayOutputStream()
                        val buffer=ByteArray(8192)
                        while(true) {
                            val count=input.read(buffer)
                            if(count<0) break
                            require(output.size()+count<=SnapshotCodec.MAX_BYTES)
                            output.write(buffer,0,count)
                        }
                        output.toString("UTF-8")
                    }
                }
                val data=withContext(Dispatchers.Default) { SnapshotCodec.decode(text) }
                description="Tệp gồm "+data.customers.size+" khách hàng, "+data.orders.size+" đơn, "+data.payments.size+" lần thu tiền."
                pending=text
                pendingRevision=revision
            } catch(e:Exception) { vm.toast("Không đọc được bản sao lưu hợp lệ. Dữ liệu hiện tại chưa thay đổi.") }
            finally { busy=false }
        }
    }
    SectionTitle("Dữ liệu và buổi demo")
    Text("Xuất bản sao lưu trước khi khôi phục hoặc đặt lại demo. Tệp JSON chứa khách hàng, đơn, lịch sử thu tiền và cấu hình nhận tiền.",fontSize=13.sp,color=TextMuted)
    OutlinedButton(onClick={export.launch("doan24-backup.json")},enabled=!busy) { Text("Xuất bản sao lưu") }
    OutlinedButton(onClick={restore.launch(arrayOf("application/json","text/plain"))},enabled=!busy) { Text("Chọn bản sao lưu để khôi phục") }
    if(vm.demoData) OutlinedButton(onClick={reset=true},enabled=!busy) { Text("Đặt lại dữ liệu demo") }
    if(busy) LinearProgressIndicator()
    if(pending!=null) AlertDialog(onDismissRequest={pending=null},
        title={Text("Xác nhận khôi phục dữ liệu")},
        text={Text(description+"\nThao tác này thay thế toàn bộ dữ liệu hiện tại. Hãy xuất bản sao lưu trước nếu cần giữ lại.")},
        confirmButton={TextButton(onClick={pending?.let { backup -> val revision=pendingRevision;vm.submit { vm.restoreBackup(backup,revision) } };pending=null}) { Text("Thay thế bằng bản sao lưu") }},
        dismissButton={TextButton(onClick={pending=null}) { Text("Hủy") }})
    if(reset) AlertDialog(onDismissRequest={reset=false},
        title={Text("Đặt lại bộ demo")},
        text={Text("Các thay đổi trong bộ demo sẽ được thay bằng dữ liệu mẫu theo ngày hiện tại. Cấu hình ngân hàng được giữ lại. Xuất bản sao lưu trước nếu cần giữ dữ liệu.")},
        confirmButton={TextButton(onClick={vm.submit { vm.resetDemo() };reset=false}) { Text("Đặt lại") }},
        dismissButton={TextButton(onClick={reset=false}) { Text("Hủy") }})
}
