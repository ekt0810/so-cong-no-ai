package com.example.doan24_thu7

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doan24_thu7.ai.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Composable
fun AiReminderScreen(vm: DebtViewModel) {
    Column {
        Row(Modifier.fillMaxWidth().padding(top=8.dp).clip(RoundedCornerShape(14.dp)).background(CardBg).padding(horizontal=6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Nhắc nợ", "Quét OCR", "Cài đặt").forEachIndexed { i,label ->
                FilterChip(selected=vm.reminderTab==i,onClick={vm.reminderTab=i},modifier=Modifier.weight(1f),
                    label={Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) { Text(label) }},
                    colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Mint,selectedLabelColor=Teal),border=null)
            }
        }
        when(vm.reminderTab) { 0->ReminderPanel(vm);1->OcrPanel(vm);else->AiSettingsPanel(vm) }
    }
}

@Composable
private fun ReminderPanel(vm: DebtViewModel) {
    val c=vm.selectedCustomer() ?: vm.customers.firstOrNull()
    val context=LocalContext.current
    val clipboard=LocalClipboardManager.current
    var manualTone by rememberSaveable(c?.id) { mutableStateOf<ReminderTone?>(null) }
    val suggestedTone=c?.let { IntelligenceEngine.tone(vm.assess(it)) } ?: ReminderTone.FRIENDLY
    val tone=manualTone ?: suggestedTone
    if(c==null) { Page { Text("Chưa có khách hàng.") };return }
    val debt=vm.debtOf(c.id)
    val generated=ReminderComposer.compose(c,vm.orders,vm.bank,tone,vm.today)
    var note by rememberSaveable(c.id,generated) { mutableStateOf(generated) }
    val bitmap=remember(c.id,debt,vm.bank) {
        if(debt>0 && vm.bank.validationError()==null) AndroidAiServices.qrBitmap(VietQr.payload(vm.bank,debt,ReminderComposer.reference(c))) else null
    }
    DisposableEffect(bitmap) { onDispose { bitmap?.recycle() } }
    Page {
        ScreenIntro("Nhắc nợ tinh tế","Bản nháp theo số dư, kèm mã thanh toán VietQR.",Icons.Default.Email)
        if(vm.demoData && bitmap!=null) InfoBanner("Sổ đang dùng dữ liệu minh họa. VietQR dùng tài khoản nhận tiền thật; kiểm tra số tiền trước khi chuyển.",Amber)
        CustomerPicker(vm,c.id) { vm.selectedCustomerId=it }
        AppCard {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                PersonAvatar(c.name)
                Column { Text(c.name,fontWeight=FontWeight.Bold,fontSize=18.sp);Text(c.phone,color=TextMuted,fontSize=12.sp) }
            }
            HorizontalDivider(color=Line)
            Text("Tổng còn phải thu",color=TextMuted,fontSize=12.sp)
            Text(vnd(debt),color=TextMain,fontSize=26.sp,fontWeight=FontWeight.Bold)
            if(bitmap!=null) {
                Image(bitmap.asImageBitmap(),"Mã VietQR thanh toán ${vnd(debt)}",Modifier.fillMaxWidth().heightIn(max=300.dp),contentScale=ContentScale.Fit)
                Text("${vm.bank.accountName} · ${vm.bank.accountNumber}",fontWeight=FontWeight.Bold)
                Text("Ngân hàng BIN ${vm.bank.bankBin} · ${ReminderComposer.reference(c)}",color=TextMuted,fontSize=13.sp)
                Text("Kiểm tra người nhận trên ứng dụng ngân hàng. QR không tự xác nhận tiền đã về.",color=TextMuted,fontSize=12.sp)
            } else if(debt>0) {
                InfoBanner("Chưa cấu hình tài khoản nhận tiền để tạo mã VietQR.",Amber)
                TextButton(onClick={vm.reminderTab=2}) { Text("Cài đặt VietQR") }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=manualTone==null,onClick={manualTone=null},label={Text("Tự chọn giọng văn")})
            ReminderTone.entries.forEach { t -> FilterChip(selected=manualTone==t,onClick={manualTone=t},label={Text(t.label)}) }
        }
        OutlinedTextField(value=note,onValueChange={note=it},label={Text("Bản nháp nhắc nợ")},minLines=5,modifier=Modifier.fillMaxWidth())
        Text("Nội dung được soạn từ số dư và hạn trả thực tế; bạn có thể sửa trước khi chia sẻ.",color=TextMuted,fontSize=12.sp)
        OutlinedButton(onClick={note=generated},modifier=Modifier.fillMaxWidth()) { Text("Soạn lại theo dữ liệu hiện tại") }
        Button(onClick={runCatching { AndroidAiServices.share(context,note,bitmap) }.onFailure { vm.toast("Không mở được ứng dụng chia sẻ") }},enabled=debt>0 && note.isNotBlank(),modifier=Modifier.fillMaxWidth()) { Text("Chia sẻ tin nhắn và VietQR") }
        OutlinedButton(onClick={clipboard.setText(AnnotatedString(note));vm.toast("Đã sao chép bản nháp")},modifier=Modifier.fillMaxWidth()) { Text("Sao chép nội dung") }
        OutlinedButton(onClick={runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:${c.phone.filter { it.isDigit() || it=='+' }}")).putExtra("sms_body",note))
        }.onFailure { vm.toast("Thiết bị chưa có ứng dụng SMS; dùng Sao chép hoặc Chia sẻ.") }},enabled=debt>0,modifier=Modifier.fillMaxWidth()) { Text("Mở bản nháp SMS") }
    }
}

@Composable
private fun OcrPanel(vm: DebtViewModel) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showRaw by rememberSaveable { mutableStateOf(false) }
    var consentCloud by remember { mutableStateOf(false) }
    fun scan(uri: Uri, cloud: Boolean=false) = vm.scanOcr(context,uri,cloud)
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null) scan(uri) }
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if(ok) cameraTarget?.let { scan(Uri.parse(it)) } }
    val preview by produceState<Bitmap?>(null,vm.ocrUri) {
        value=null
        value=vm.ocrUri?.let { withContext(Dispatchers.IO) { runCatching { AndroidAiServices.decodeImage(context,Uri.parse(it)) }.getOrNull() } }
    }
    val previewBitmap=preview
    DisposableEffect(previewBitmap) { onDispose { previewBitmap?.recycle() } }
    if(consentCloud) AlertDialog(onDismissRequest={consentCloud=false},title={Text("Nhận diện chữ viết tay")},
        text={Text("Ảnh đang xem sẽ được gửi đến ${vm.cloudEndpoint} và Google Cloud Vision để nhận diện. Ảnh có thể chứa tên, số điện thoại và công nợ. Chỉ tiếp tục khi được phép xử lý chứng từ này.")},
        confirmButton={TextButton(onClick={consentCloud=false;vm.ocrUri?.let { scan(Uri.parse(it),true) }}){Text("Gửi ảnh để nhận diện")}},
        dismissButton={TextButton(onClick={consentCloud=false}){Text("Hủy")}})
    Page {
        ScreenIntro("Quét hóa đơn và sổ nợ","Chữ in và viết tay tiếng Việt · dùng ngay trên thiết bị.",Icons.Default.Create)
        InfoBanner("01 Chọn / chụp ảnh → 02 Rà soát & ghép khách → 03 Xác nhận lưu đơn")
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=vm.autoOcr && vm.useOfflineDocumentOcr && !vm.useVietnameseHandwriting,
                onClick={vm.autoOcr=true;vm.useOfflineDocumentOcr=true;vm.useVietnameseHandwriting=false},enabled=!vm.ocrBusy,label={Text("Tự động")})
            FilterChip(selected=!vm.autoOcr && vm.useOfflineDocumentOcr && !vm.useVietnameseHandwriting,
                onClick={vm.autoOcr=false;vm.useOfflineDocumentOcr=true;vm.useVietnameseHandwriting=false},enabled=!vm.ocrBusy,label={Text("Hóa đơn")})
            FilterChip(selected=vm.useVietnameseHandwriting,
                onClick={vm.useVietnameseHandwriting=true},enabled=!vm.ocrBusy,label={Text("Viết tay tiếng Việt")})
            FilterChip(selected=!vm.useOfflineDocumentOcr && !vm.useVietnameseHandwriting,
                onClick={vm.useOfflineDocumentOcr=false;vm.useVietnameseHandwriting=false},enabled=!vm.ocrBusy,label={Text("Chữ in nhanh")})
        }
        if(preview==null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardBg)
            .border(1.dp,Line,RoundedCornerShape(20.dp)).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            IconTile(Icons.Default.Add,Indigo,Modifier.size(52.dp))
            Text("Đưa chứng từ vào sổ trong vài bước",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
            Text("Chụp thẳng, đủ sáng và thấy rõ số tiền.",color=TextMuted,fontSize=12.sp)
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick={runCatching { picker.launch("image/*") }.onFailure { vm.ocrError="Không mở được thư viện ảnh. Hãy thử Chụp ảnh." }},enabled=!vm.ocrBusy,modifier=Modifier.weight(1f).heightIn(min=48.dp)) { Text("Chọn ảnh") }
            OutlinedButton(onClick={runCatching {
                val uri=AndroidAiServices.cameraUri(context);cameraTarget=uri.toString();camera.launch(uri)
            }.onFailure { vm.ocrError="Không mở được camera. Hãy chọn ảnh từ thư viện." }},enabled=!vm.ocrBusy,modifier=Modifier.weight(1f).heightIn(min=48.dp)) { Text("Chụp ảnh") }
        }
        preview?.let { Image(it.asImageBitmap(),"Ảnh chứng từ gốc để đối chiếu",Modifier.fillMaxWidth().heightIn(max=240.dp),contentScale=ContentScale.Fit) }
        if(vm.ocrBusy) {
            LinearProgressIndicator(modifier=Modifier.fillMaxWidth());Text(vm.ocrStatus)
            TextButton(onClick={vm.cancelOcr()}) { Text("Dừng nhận diện") }
        }
        vm.ocrError?.let { Text(it,color=Rose) }
        if(vm.ocrUri!=null) {
            OutlinedButton(onClick={scan(Uri.parse(vm.ocrUri))},enabled=!vm.ocrBusy,modifier=Modifier.fillMaxWidth()) { Text("Quét lại trên thiết bị") }
            if(vm.cloudEndpoint.isNotBlank() && vm.cloudToken.isNotBlank())
                OutlinedButton(onClick={consentCloud=true},enabled=!vm.ocrBusy,modifier=Modifier.fillMaxWidth()) { Text("Thử thêm OCR máy chủ đã cấu hình") }
        }
        TextButton(onClick={showRaw=!showRaw}) { Text(if(showRaw) "Ẩn văn bản OCR" else "Xem / sửa văn bản OCR") }
        if(showRaw) {
            OutlinedTextField(value=vm.ocrRaw,onValueChange={vm.ocrRaw=it;vm.ocrDraft=null;vm.ocrReviewed=false},label={Text("Văn bản nhận diện / nhập để kiểm tra")},minLines=4,maxLines=8,modifier=Modifier.fillMaxWidth(),enabled=!vm.ocrBusy)
            OutlinedButton(onClick={vm.parseOcr(vm.ocrRaw,"Văn bản đã kiểm tra / chỉnh sửa");showRaw=false},enabled=vm.ocrRaw.isNotBlank() && !vm.ocrBusy,modifier=Modifier.fillMaxWidth()) { Text("Phân tích văn bản") }
            if(vm.ocrDiagnostics.isNotBlank()) Text(vm.ocrDiagnostics,color=TextMuted,fontSize=12.sp)
        }
        vm.ocrDraft?.let { d ->
            SectionTitle("Bước 2 · Rà soát kết quả OCR")
            AppCard {
                Text(d.source,color=TextMuted,fontSize=12.sp)
                Text("Tên đọc được: ${d.customerName.ifBlank { "Chưa rõ" }}")
                Text("SĐT: ${d.phone.ifBlank { "Chưa rõ" }}")
                Text("Hạn trả: ${d.dueDate.ifBlank { "Cần nhập" }}")
                Text("Tổng: ${d.total?.let(::vnd) ?: "Cần đối chiếu"}")
                Text("Đã trả: ${d.prepaid?.let(::vnd) ?: "Cần nhập"}")
                d.items.forEach { Text("${it.name} · ${it.quantity} × ${MoneyInput.parse(it.unitPrice)?.let(::vnd) ?: it.unitPrice}",fontSize=13.sp) }
                d.warnings.forEach { Text("• $it",color=Amber,fontSize=13.sp) }
            }
            SectionTitle("Gắn vào hồ sơ khách hàng")
            Text("Xác nhận người nhận nợ theo tên và số điện thoại.",color=TextMuted,fontSize=12.sp)
            CustomerPicker(vm,vm.ocrCustomerId,showPhone=true) { vm.ocrCustomerId=it;vm.ocrReviewed=false }
            if(vm.ocrCustomerId.isBlank()) Text("Chưa xác định duy nhất khách hàng. Cần chọn thủ công.",color=Rose)
            vm.customers.find { it.id==vm.ocrCustomerId }?.let { matched ->
                InfoBanner("Đã ghép: ${matched.name} · ${matched.phone}. Hãy đối chiếu với ảnh gốc.")
            }
            if(vm.isAdmin) OutlinedButton(onClick={vm.openCustomerFromOcr()},enabled=!vm.ocrBusy,modifier=Modifier.fillMaxWidth()) { Text("+ Thêm khách hàng từ chứng từ") }
            else Text("Nếu chưa có hồ sơ, nhờ quản lý thêm khách hàng rồi chọn lại.",color=TextMuted,fontSize=12.sp)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Checkbox(checked=vm.ocrReviewed,onCheckedChange={vm.ocrReviewed=it})
                Text("Tôi đã đối chiếu với chứng từ và chọn đúng khách hàng.")
            }
            Button(onClick={vm.applyOcrResult()},enabled=vm.ocrReviewed && vm.ocrCustomerId.isNotBlank() && !vm.ocrBusy,modifier=Modifier.fillMaxWidth()) { Text("Điền vào đơn để kiểm tra") }
            Text("Đơn chỉ được lưu sau khi kiểm tra và xác nhận ở màn tiếp theo.",color=TextMuted,fontSize=12.sp)
        }
    }
}

@Composable
private fun AiSettingsPanel(vm: DebtViewModel) {
    var settings by remember(vm.bank) { mutableStateOf(vm.bank) }
    val context=LocalContext.current
    val banks=remember { runCatching {
        val list=JSONArray(context.assets.open("banks.json").bufferedReader().use { it.readText() })
        (0 until list.length()).map { list.getJSONObject(it).let { b -> b.getString("bin") to b.getString("shortName") } }
    }.getOrDefault(emptyList()) }
    var query by remember { mutableStateOf("") }
    Page {
        SectionTitle("Tài khoản nhận tiền VietQR")
        Text("Dùng chung tài khoản cửa hàng cho tất cả khách. Nội dung chuyển khoản được tạo riêng theo mã khách.",color=TextMuted,fontSize=13.sp)
        if(vm.isAdmin) {
            OutlinedButton(onClick={vm.submit { vm.saveBank(ShopPaymentDefaults.bank.copy(shopName=settings.shopName.ifBlank { "Cửa hàng" })) }},modifier=Modifier.fillMaxWidth()) { Text("Dùng MB · 0946574655 · NGUYEN KIM TRUNG") }
            AppField("Tên cửa hàng",settings.shopName) { settings=settings.copy(shopName=it) }
            AppField("Tìm ngân hàng",query) { query=it }
            if(query.isNotBlank()) banks.filter { normalizeText(it.second).contains(normalizeText(query)) || it.first.contains(query) }.take(8).forEach { (bin,name) ->
                TextButton(onClick={settings=settings.copy(bankBin=bin);query=""}) { Text("$name · $bin") }
            }
            AppField("BIN ngân hàng (6 số)",settings.bankBin,keyboard=KeyboardType.Number) { settings=settings.copy(bankBin=it) }
            Text(banks.firstOrNull { it.first==settings.bankBin }?.second ?: "Chọn ngân hàng hoặc nhập BIN do ngân hàng cung cấp.",color=TextMuted,fontSize=12.sp)
            AppField("Số tài khoản nhận tiền",settings.accountNumber) { settings=settings.copy(accountNumber=it.trim()) }
            AppField("Tên chủ tài khoản",settings.accountName) { settings=settings.copy(accountName=it) }
            AppField("Mã mẫu Quick Link",settings.template) { settings=settings.copy(template=it.trim()) }
            Text("QR hiển thị được tạo trên thiết bị. Đường dẫn ảnh trong SMS dùng dịch vụ VietQR; khi dùng chính thức cần mẫu riêng theo quy định của dịch vụ.",color=TextMuted,fontSize=12.sp)
            Button(onClick={vm.submit { vm.saveBank(settings) }},modifier=Modifier.fillMaxWidth()) { Text("Lưu cấu hình VietQR") }
        } else Text("Quản lý cấu hình tài khoản nhận tiền. Nhân viên chỉ được dùng tài khoản đã lưu.",color=TextMuted)
        NotificationSettingsPanel(vm)
        OutlinedButton(onClick={vm.open(Screen.CATALOG)}) { Text("Mở danh mục mặt hàng") }
        if(vm.isAdmin) OutlinedButton(onClick={vm.open(Screen.AUDIT)}) { Text("Xem nhật ký thao tác") }
        BackupPanel(vm)
        SectionTitle("OCR máy chủ tùy chọn")
        Text("VietOCR tiếng Việt và PP-OCRv6 đã có sẵn, không cần cấu hình. Chỉ nhập phần dưới nếu nhóm muốn thử thêm Google Cloud Vision; khóa Google chỉ đặt trên máy chủ.",color=TextMuted,fontSize=13.sp)
        AppField("Địa chỉ máy chủ HTTPS",vm.cloudEndpoint) { vm.cloudEndpoint=it.trim() }
        OutlinedTextField(value=vm.cloudToken,onValueChange={vm.cloudToken=it.trim()},label={Text("Token truy cập máy chủ")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
        Text("Token chỉ giữ trong phiên làm việc. Ảnh chỉ được gửi sau khi bạn xác nhận từng lần quét.",color=TextMuted,fontSize=12.sp)
        SectionTitle("Về mô hình AI")
        Text("Chấm điểm: hồi quy logistic chạy trên thiết bị, huấn luyện bằng dữ liệu tổng hợp. Hạn mức: chính sách tham khảo dựa trên tiền thu 90 ngày và mức rủi ro. Soạn tin: mẫu ngôn ngữ theo ngữ cảnh, không dùng dịch vụ sinh văn bản bên ngoài.",color=TextMuted,fontSize=13.sp)
    }
}
