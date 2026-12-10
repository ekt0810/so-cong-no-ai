package com.example.doan24_thu7

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.doan24_thu7.ai.*
import java.io.ByteArrayOutputStream
import org.json.JSONArray

@Composable
fun CustomerQrScreen(vm: DebtViewModel) {
    val c=vm.selectedCustomer() ?: return
    val context=LocalContext.current
    val debt=vm.debtOf(c.id)
    var amountText by rememberSaveable(c.id,debt) { mutableStateOf(if(debt>0) debt.toString() else "") }
    val amount=if(amountText.isBlank()) 0L else MoneyInput.parse(amountText)?.takeIf { it>0 }
    val bank=vm.bank
    val reference=ReminderComposer.reference(c)
    val bankName=remember(bank.bankBin) { runCatching {
        val banks=JSONArray(context.assets.open("banks.json").bufferedReader().use { it.readText() })
        (0 until banks.length()).map { banks.getJSONObject(it) }.firstOrNull { it.getString("bin")==bank.bankBin }?.getString("shortName")
    }.getOrNull() ?: "BIN ${bank.bankBin}" }
    val bitmap=remember(bank,amount,reference) {
        if(bank.validationError()==null && amount!=null) AndroidAiServices.qrBitmap(VietQr.payload(bank,amount,reference)) else null
    }
    DisposableEffect(bitmap) { onDispose { bitmap?.recycle() } }
    var exportBytes by remember { mutableStateOf<ByteArray?>(null) }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if(uri!=null) runCatching {
            val bytes=requireNotNull(exportBytes)
            requireNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(bytes) }
        }.onSuccess { vm.toast("Đã lưu ảnh VietQR") }.onFailure { vm.toast("Không lưu được ảnh VietQR. Hãy thử lại.") }
        exportBytes=null
    }
    Page {
        ScreenIntro("VietQR thanh toán","Mỗi khách một nội dung chuyển khoản để đối chiếu khoản thu.",Icons.Default.CheckCircle)
        if(vm.demoData) InfoBanner("Sổ đang dùng dữ liệu minh họa. QR chuyển tiền thật; hãy kiểm tra số tiền cần thu trước khi sử dụng.",Amber)
        CustomerPicker(vm,c.id,showPhone=true) { vm.selectedCustomerId=it }
        AppCard {
            Text("Khách thanh toán: ${c.name}",fontWeight=FontWeight.Bold)
            Text("${c.id} · ${c.phone}",color=TextMuted)
            Text("Dư nợ hiện tại: ${vnd(debt)}",color=if(debt>0) Amber else Teal)
            AppField("Số tiền chuyển (đ) · để trống nếu người trả tự nhập",amountText,keyboard=KeyboardType.Number) { amountText=it }
            if(amount==null) Text("Nhập số tiền nguyên dương hợp lệ.",color=Rose)
            if(amount==0L) Text("Chưa ấn định số tiền. Người trả nhập số tiền khi quét QR.",color=TextMuted)
            else if(amount!=null && amount!=debt) Text("QR dùng số tiền bạn nhập: ${vnd(amount)}.",color=Amber)
            if(bitmap!=null) {
                Image(bitmap.asImageBitmap(),"VietQR thật cho ${c.id}",Modifier.fillMaxWidth().height(280.dp),contentScale=ContentScale.Fit)
                Text("Người nhận: ${bank.accountName}",fontWeight=FontWeight.Bold)
                Text("$bankName · ${bank.accountNumber}")
                Text("Nội dung: $reference")
                InfoBanner("Đây là tài khoản cửa hàng nhận tiền. Kiểm tra đúng người nhận trên ứng dụng ngân hàng trước khi chuyển.")
            } else if(bank.validationError()!=null) {
                InfoBanner("Cần cấu hình đầy đủ tài khoản cửa hàng để tạo VietQR.",Amber)
                TextButton(onClick={vm.reminderTab=2;vm.open(Screen.AI_REMINDER)}) { Text("Cài đặt tài khoản nhận tiền") }
            }
        }
        Button(onClick={runCatching {
            AndroidAiServices.share(context,"Thanh toán cho ${c.name} (${c.id})\n${if(amount==0L) "Người trả nhập số tiền" else vnd(amount ?: 0)}\nNgười nhận: ${bank.accountName} · $bankName · ${bank.accountNumber}\nNội dung: $reference",bitmap)
        }.onFailure { vm.toast("Không mở được ứng dụng chia sẻ") }},enabled=bitmap!=null,modifier=Modifier.fillMaxWidth()) { Text("Chia sẻ VietQR") }
        OutlinedButton(onClick={
            exportBytes=ByteArrayOutputStream().use { out -> bitmap!!.compress(Bitmap.CompressFormat.PNG,100,out);out.toByteArray() }
            export.launch("VietQR-${c.id}.png")
        },enabled=bitmap!=null,modifier=Modifier.fillMaxWidth()) { Text("Lưu ảnh VietQR") }
        Text("Sau khi kiểm tra tiền đã vào tài khoản, mở đơn hàng và ghi nhận khoản thu. Quét hoặc chia sẻ QR không làm thay đổi công nợ.",color=TextMuted)
    }
}
