package com.example.doan24_thu7

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    var showLines by remember(vm.sessionId,vm.ocrDraft?.rawText) { mutableStateOf(false) }
    var showCustomers by remember(vm.sessionId,vm.ocrDraft?.rawText) { mutableStateOf(false) }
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
    if(vm.ocrConfirmNew) AlertDialog(onDismissRequest={vm.ocrConfirmNew=false},title={Text("Xác nhận tạo khách hàng mới")},
        text={Text("Chưa có hồ sơ khớp SĐT. Tạo ${vm.ocrDraft?.customerName} · ${vm.ocrDraft?.phone}? Chỉ lưu hồ sơ khách và điền bản nháp, chưa ghi đơn/công nợ.")},
        confirmButton={TextButton(onClick={vm.applyOcrResult()}){Text("Xác nhận tạo mới")}},
        dismissButton={TextButton(onClick={vm.ocrConfirmNew=false}){Text("Chọn / sửa lại")}})
    vm.ocrDraft?.let { current ->
        if(showLines) OcrLinesDialog(current,onDismiss={showLines=false},
            onConvert={vm.convertOcrLine(it);showLines=false},
            onAcknowledge={raw->vm.editOcr(current.copy(acknowledgedLines=current.acknowledgedLines+raw))},
            onConfirm={if(vm.confirmOcrReview(current)) showLines=false})
        if(showCustomers) OcrCustomerDialog(vm,onDismiss={showCustomers=false}) { id ->
            vm.ocrCustomerId=id;vm.ocrReviewed=false;vm.ocrConfirmNew=false;showCustomers=false
        }
    }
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
            val pending=d.unresolvedLines.count { it !in d.acknowledgedLines }
            val selected=vm.customers.find { it.id==vm.ocrCustomerId }
            val phoneMatch=vm.customers.filter { normalizePhone(d.phone).isNotBlank() && normalizePhone(it.phone)==normalizePhone(d.phone) }.singleOrNull()
            val contact=selected ?: phoneMatch
            SectionTitle("Bước 2 · Rà soát kết quả OCR")
            Text("Kiểm tra khách, mặt hàng và số tiền trước khi điền bản nháp.",color=TextMuted,fontSize=12.sp)
            AppCard {
                Text("Thông tin khách hàng",fontWeight=FontWeight.Bold)
                if(contact!=null) {
                    Text(if(selected!=null) "Hồ sơ đã chọn: ${contact.name}" else "Trùng SĐT với: ${contact.name}",color=Teal,fontWeight=FontWeight.SemiBold)
                    Text(contact.phone,color=TextMuted)
                    if(selected==null) OutlinedButton(onClick={vm.ocrCustomerId=contact.id;vm.ocrReviewed=false;vm.ocrConfirmNew=false}) { Text("Chọn hồ sơ này") }
                    if(d.customerName!=contact.name) TextButton(onClick={vm.useOcrCustomerName(contact.id)}) { Text("Dùng tên trong hồ sơ") }
                }
                AppField("Tên khách hàng OCR",d.customerName) { vm.editOcr(d.copy(customerName=it)) }
                AppField("Số điện thoại OCR",d.phone,keyboard=KeyboardType.Phone) { vm.editOcr(d.copy(phone=it)) }
                AppField("Địa chỉ OCR",d.address) { vm.editOcr(d.copy(address=it)) }
                DisclosureCard("Thông tin bổ sung","Công ty, mã số thuế, email · tùy chọn") {
                    AppField("Công ty OCR",d.company) { vm.editOcr(d.copy(company=it)) }
                    AppField("Mã số thuế OCR",d.taxCode) { vm.editOcr(d.copy(taxCode=it)) }
                    AppField("Email OCR",d.email,keyboard=KeyboardType.Email) { vm.editOcr(d.copy(email=it)) }
                }
                OutlinedButton(onClick={showCustomers=true},modifier=Modifier.fillMaxWidth()) { Text("Chọn / đổi khách hàng") }
                if(selected==null) Text(if(vm.isAdmin) "Chọn hồ sơ đã có hoặc xác nhận tạo mới khi điền đơn." else "Chọn khách được phân công; nhờ Admin tạo/phân công nếu còn thiếu.",color=TextMuted,fontSize=12.sp)
            }
            AppCard {
                Text("Thông tin chứng từ",fontWeight=FontWeight.Bold)
                AppField("Hạn trả OCR",d.dueDate) { vm.editOcr(d.copy(dueDate=it)) }
                AppField("Tổng tiền OCR",d.total?.toString().orEmpty(),keyboard=KeyboardType.Number) { vm.editOcr(d.copy(total=MoneyInput.parse(it))) }
                AppField("Đã trả OCR",d.prepaid?.toString().orEmpty(),keyboard=KeyboardType.Number) { vm.editOcr(d.copy(prepaid=MoneyInput.parse(it))) }
            }
            SectionTitle("Mặt hàng · ${d.items.size} dòng")
            d.items.forEachIndexed { index,line ->
                AppCard {
                    Text("Dòng ${index+1}",fontWeight=FontWeight.Bold)
                    fun update(value:DraftLine) { vm.editOcr(d.copy(items=d.items.toMutableList().also { it[index]=value })) }
                    AppField("Tên hàng OCR ${index+1}",line.name) { update(line.copy(name=it)) }
                    AppField("Số lượng OCR ${index+1}",line.quantity,keyboard=KeyboardType.Number) { update(line.copy(quantity=it)) }
                    AppField("Đơn giá OCR ${index+1}",line.unitPrice,keyboard=KeyboardType.Number) { update(line.copy(unitPrice=it)) }
                    d.itemEvidence.getOrNull(index)?.takeIf { it.isNotBlank() }?.let { evidence ->
                        DisclosureCard("Xem dòng gốc ${index+1}","Đối chiếu với ảnh") { Text(evidence,color=TextMuted,fontSize=12.sp) }
                    }
                    TextButton(onClick={vm.editOcr(d.copy(items=d.items.filterIndexed { i,_->i!=index },itemEvidence=d.itemEvidence.filterIndexed { i,_->i!=index }))}) { Text("Xóa dòng ${index+1}") }
                }
            }
            OutlinedButton(onClick={vm.editOcr(d.copy(items=d.items+DraftLine(quantity=""),itemEvidence=d.itemEvidence+""))},modifier=Modifier.fillMaxWidth()) { Text("+ Bổ sung dòng hàng bị thiếu") }
            val amounts=d.items.map { row ->
                val q=row.quantity.toLongOrNull();val p=MoneyInput.parse(row.unitPrice)
                if(q!=null && q in 1..100000 && p!=null && p>0 && p<=MoneyInput.MAX/q) q*p else null
            }
            val sum=if(amounts.all { it!=null }) amounts.filterNotNull().sum() else null
            Text(if(sum==null) "Cần nhập đủ số lượng và đơn giá từng dòng" else "Tổng các dòng: ${vnd(sum)}",fontWeight=FontWeight.Bold)
            if(sum!=null && d.total!=null && d.total!=sum) InfoBanner("Tổng mặt hàng chưa khớp tổng chứng từ. Kiểm tra lại các dòng và số tiền.",Amber)
            val check=remember(d) { InvoiceChecks.review(d) }
            check.forEach { Text(it,color=Amber,fontSize=13.sp) }
            if(d.unresolvedLines.isNotEmpty()) {
                OutlinedButton(onClick={showLines=true},modifier=Modifier.fillMaxWidth()) { Text("Đối chiếu dòng chưa rõ · $pending còn lại") }
                Text(if(pending>0) "Các dòng chưa rõ được gom tại đây. Bạn có thể bổ sung hàng hoặc xác nhận đã đối chiếu trong một lần." else "Đã đối chiếu tất cả dòng chưa rõ.",color=if(pending>0) Amber else Teal,fontSize=12.sp)
            }
            if(d.comparisonText.isNotBlank()) DisclosureCard("Kết quả OCR đối chiếu","Có thêm bản đọc để so với ảnh; không tự thêm thành hàng") {
                Text(d.comparisonText,color=TextMuted,fontSize=12.sp)
            }
            if(d.warnings.isNotEmpty()) DisclosureCard("Ghi chú khi nhận diện","Thông tin lúc quét; đối chiếu với các trường đã sửa") {
                d.warnings.forEach { Text("• $it",color=Amber,fontSize=12.sp) }
            }
            Text(d.source,color=TextMuted,fontSize=11.sp)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Checkbox(checked=vm.ocrReviewed,onCheckedChange={checked->
                    if(!checked) vm.ocrReviewed=false
                    else if(pending>0) showLines=true
                    else vm.confirmOcrReview(d)
                })
                Text("Tôi đã đối chiếu ảnh, thông tin khách và đầy đủ các mặt hàng.")
            }
            Button(onClick={vm.applyOcrResult()},enabled=vm.ocrReviewed && !vm.ocrBusy && !vm.saving,modifier=Modifier.fillMaxWidth()) { Text("Điền vào đơn để kiểm tra") }
            Text("Đơn chỉ được lưu sau khi kiểm tra và xác nhận ở màn tiếp theo.",color=TextMuted,fontSize=12.sp)
        }
    }
}

@Composable
private fun OcrLinesDialog(d:OcrDraft,onDismiss:()->Unit,onConvert:(String)->Unit,onAcknowledge:(String)->Unit,onConfirm:()->Unit) {
    val pending=d.unresolvedLines.filter { it !in d.acknowledgedLines }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Đối chiếu các dòng còn lại")},
        text={ Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Nếu còn mặt hàng, thêm vào danh sách rồi sửa số lượng/đơn giá. Chỉ xác nhận khi các dòng đã có trong mặt hàng hoặc không phải mặt hàng.")
            Column(Modifier.heightIn(max=340.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(pending.isEmpty()) Text("Tất cả dòng đã được xử lý.",color=Teal)
                pending.forEach { raw ->
                    Text(raw,fontSize=13.sp)
                    TextButton(onClick={onConvert(raw)}) { Text("Chuyển dòng này thành mặt hàng") }
                    TextButton(onClick={onAcknowledge(raw)}) { Text("Đã có trong hàng / không phải hàng") }
                    HorizontalDivider(color=Line)
                }
            }
        } },
        confirmButton={TextButton(onClick=onConfirm) { Text("Xác nhận đã đối chiếu ${pending.size} dòng") }},
        dismissButton={TextButton(onClick=onDismiss) { Text("Quay lại sửa") }})
}

@Composable
private fun OcrCustomerDialog(vm:DebtViewModel,onDismiss:()->Unit,onChoose:(String)->Unit) {
    var query by remember { mutableStateOf("") }
    val rows=vm.customers.filter { normalizeText(it.name).contains(normalizeText(query.trim())) || normalizePhone(it.phone).contains(query.trim()) }
    AlertDialog(onDismissRequest=onDismiss,title={Text("Chọn khách hàng")},
        text={ Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            AppField("Tìm tên hoặc SĐT",query) { query=it.take(120) }
            LazyColumn(Modifier.heightIn(max=340.dp)) {
                items(rows,key={it.id}) { c -> TextButton(onClick={onChoose(c.id)},modifier=Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) { Text(c.name,fontWeight=FontWeight.SemiBold);Text(c.phone,fontSize=12.sp) }
                } }
                if(rows.isEmpty()) item { Text("Không tìm thấy khách trong phạm vi.") }
            }
        } },confirmButton={TextButton(onClick=onDismiss) { Text("Đóng") }})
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
