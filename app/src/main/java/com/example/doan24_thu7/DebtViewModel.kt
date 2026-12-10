package com.example.doan24_thu7

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.content.Context
import android.net.Uri
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import java.time.LocalDate
import java.time.Instant
import java.util.UUID
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

class DebtViewModel(private val repository: DebtRepository? = null,
                    private val clock: () -> LocalDate = DebtDates::today) : ViewModel() {
    private val accounts = listOf(
        Account("admin1@gmail.com","190305","Quản lý 1",Role.ADMIN),
        Account("admin2@gmail.com","190305","Quản lý 2",Role.ADMIN),
        Account("nv1@gmail.com","190305","Nhân viên 1",Role.STAFF),
        Account("nv2@gmail.com","190305","Nhân viên 2",Role.STAFF))
    var screen by mutableStateOf(Screen.LOGIN); private set
    private val history = mutableStateListOf<Screen>()
    val canGoBack get() = history.isNotEmpty()
    var message by mutableStateOf<String?>(null)
    fun toast(text: String) { message = text }
    var currentUser by mutableStateOf<Account?>(null); private set
    val isLoggedIn get() = currentUser != null
    val isAdmin get() = currentUser?.role == Role.ADMIN
    var orderFilter by mutableIntStateOf(0)
    fun openOrders(filter: Int) {
        orderFilter = filter
        open(Screen.ORDERS)
    }
    var loginEmail by mutableStateOf("")
    var loginPassword by mutableStateOf("")
    var loginError by mutableStateOf<String?>(null)
    var today by mutableStateOf(clock()); private set
    val customers = mutableStateListOf<Customer>()
    val orders = mutableStateListOf<Order>()
    val payments = mutableStateListOf<PaymentRecord>()
    val audit = mutableStateListOf<AuditEntry>()
    var bank by mutableStateOf(BankSettings()); private set
    var demoData by mutableStateOf(false); private set
    var storageError by mutableStateOf<String?>(null); private set
    var device by mutableStateOf(DeviceState(pending = emptyList())); private set
    var selectedCustomerId by mutableStateOf("")
    var selectedOrderId by mutableStateOf("")
    var receiptId by mutableStateOf(""); private set
    fun openReceipt(id: String) {
        if (isLoggedIn && !saving && payments.any { it.id == id }) { receiptId = id; open(Screen.RECEIPT) }
    }
    var paymentText by mutableStateOf("")
    var editingCustomerId: String? = null
    private var customerFromOcr = false
    var custName by mutableStateOf("")
    var custPhone by mutableStateOf("")
    var custAddress by mutableStateOf("")
    var custLimit by mutableStateOf("1000000")
    var custIot by mutableStateOf(true)
    var editingOrderId: String? = null
    // An order draft owns its customer; browsing AI/customer screens must not reassign it.
    var orderCustomerId by mutableStateOf(""); private set
    private var ocrOrderText: String? = null
    var ordCustName by mutableStateOf("")
    var ordCustPhone by mutableStateOf("")
    val formItems = mutableStateListOf(DraftLine())
    var ordPrepaid by mutableStateOf("0")
    var ordDue by mutableStateOf("")
    var orderReviewed by mutableStateOf(false)
    var ocrOrderFingerprint: String? = null
    var ocrExpectedTotal: Long? = null
    var devSsid by mutableStateOf(device.ssid)
    var devIp by mutableStateOf(device.ip)
    var devQuiet by mutableStateOf(device.quietHours)
    var ocrDraft by mutableStateOf<OcrDraft?>(null)
    var ocrRaw by mutableStateOf("")
    var ocrError by mutableStateOf<String?>(null)
    var ocrBusy by mutableStateOf(false)
    var useOfflineDocumentOcr by mutableStateOf(true)
    var useVietnameseHandwriting by mutableStateOf(false)
    var ocrDiagnostics by mutableStateOf("")
    var ocrUri by mutableStateOf<String?>(null)
    var ocrCustomerId by mutableStateOf("")
    var ocrReviewed by mutableStateOf(false)
    var reminderTab by mutableIntStateOf(0)
    // Session-only credentials: never persisted in the data file or APK.
    var cloudEndpoint by mutableStateOf("")
    var cloudToken by mutableStateOf("")

    var dataRevision by mutableIntStateOf(0); private set
    private var ledger=LedgerIndex(emptyList(),emptyList())
    private val assessmentCache=mutableMapOf<String,CreditAssessment>()
    var intelligence by mutableStateOf(IntelligenceReport()); private set
    var intelligenceRevision by mutableIntStateOf(-1); private set
    val intelligenceReady get() = intelligenceRevision==dataRevision
    var intelligenceError by mutableStateOf<String?>(null); private set
    var autoOcr by mutableStateOf(true)
    var ocrStatus by mutableStateOf(""); private set
    private var ocrJob:Job?=null
    private var ocrGeneration=0
    private var sessionGeneration=0L

    suspend fun refreshIntelligence() {
        if(!isLoggedIn) return
        val session=sessionGeneration
        val revision=dataRevision;val day=today;val people=customers.toList();val index=ledger
        val settings=bank;val acknowledged=audit.filter { it.action=="AI_REVIEW" }.map { it.detail }.toSet()
        val previous=assessmentCache.toMap()
        try {
            val (report,assessments)=withContext(Dispatchers.Default) {
                val scores=people.associate { c ->
                    currentCoroutineContext().ensureActive()
                    c.id to (previous[c.id] ?: CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day))
                }
                IntelligenceEngine.analyze(people,index,settings,day,scores,acknowledged) to scores
            }
            if(revision==dataRevision && day==today && session==sessionGeneration && isLoggedIn) {
                assessmentCache.putAll(assessments);intelligence=report;intelligenceRevision=revision;intelligenceError=null
            }
        } catch(e:CancellationException) { throw e }
          catch(e:Exception) { if(revision==dataRevision && session==sessionGeneration && isLoggedIn) intelligenceError="Chưa phân tích được. Hãy mở lại Trợ lý AI." }
    }
    suspend fun acknowledge(action:AiAction) {
        if(!intelligenceReady || intelligence.actions.none { it.key==action.key }) { toast("Dữ liệu đã đổi; chờ gợi ý mới.");return }
        if(commit(snapshot(),"AI_REVIEW",action.key)) toast("Đã đánh dấu đã xem hôm nay; khi số dư thay đổi app sẽ đánh giá lại.")
    }
    fun openAction(action:AiAction) {
        if(action.customerId.isNotBlank()) selectedCustomerId=action.customerId
        if(action.kind==AiActionKind.BANK_SETUP) { reminderTab=2;open(Screen.AI_REMINDER) }
        else if(action.kind in listOf(AiActionKind.CHECK_HISTORY,AiActionKind.OVER_LIMIT)) open(Screen.AI_SCORING)
        else { reminderTab=0;open(Screen.AI_REMINDER) }
    }
    fun scanOcr(context:Context,uri:Uri,cloud:Boolean=false) {
        if(!isLoggedIn) return
        if(ocrJob?.isActive==true) { toast("Bộ nhận diện đang chạy hoặc đang dừng; chờ giải phóng mô hình rồi thử lại.");return }
        val generation=++ocrGeneration
        val mode=when { cloud->OcrMode.CLOUD;useVietnameseHandwriting->OcrMode.HANDWRITING
            autoOcr && useOfflineDocumentOcr->OcrMode.AUTO;useOfflineDocumentOcr->OcrMode.DOCUMENT;else->OcrMode.FAST }
        val endpoint=cloudEndpoint;val token=cloudToken
        ocrUri=uri.toString();ocrBusy=true;ocrError=null;ocrDraft=null;ocrReviewed=false;ocrRaw="";ocrDiagnostics=""
        ocrStatus="Đang chuẩn bị ảnh…"
        ocrJob=viewModelScope.launch {
            try {
                val result=SmartOcr.recognize(context.applicationContext,uri,mode,endpoint,token) { status ->
                    if(generation==ocrGeneration) ocrStatus=status
                }
                if(generation==ocrGeneration && isLoggedIn) {
                    parseOcr(result.text,result.source)
                    ocrDraft=ocrDraft?.let { it.copy(warnings=it.warnings+result.warnings) }
                    ocrDiagnostics=result.diagnostic+if(result.cached) " · dùng lại kết quả ảnh trùng trong phiên" else ""
                    if(result.text.isBlank()) ocrError="Không thấy chữ rõ. Chụp lại đủ sáng hoặc chọn chế độ Viết tay tiếng Việt."
                }
            } catch(e:TimeoutCancellationException) { if(generation==ocrGeneration) ocrError="Tác vụ quá thời gian. Hãy cắt ảnh nhỏ hơn hoặc dùng Chữ in nhanh." }
              catch(e:CancellationException) { throw e }
              catch(e:OutOfMemoryError) { if(generation==ocrGeneration) ocrError="Máy thiếu bộ nhớ để đọc ảnh. Hãy cắt ảnh nhỏ hơn hoặc chọn Chữ in nhanh." }
              catch(e:Exception) { if(generation==ocrGeneration) ocrError=e.message ?: "Không đọc được ảnh." }
            finally { if(generation==ocrGeneration) { ocrBusy=false;ocrStatus="" } }
        }
    }
    fun cancelOcr() { ocrStatus="Đang dừng và giải phóng mô hình…";ocrJob?.cancel() }
    override fun onCleared() { ocrJob?.cancel();super.onCleared() }

    var storageLoading by mutableStateOf(repository is LocalDebtRepository); private set
    var saving by mutableStateOf(false); private set
    fun submit(action:suspend ()->Unit) {
        if(saving || storageLoading) { toast("Đang lưu dữ liệu, vui lòng chờ.");return }
        saving=true
        viewModelScope.launch {
            try { action() }
            catch(e:CancellationException) { throw e }
            catch(e:Exception) { toast("Không hoàn tất thao tác. Kiểm tra dữ liệu rồi thử lại.") }
            finally { saving=false }
        }
    }
    init {
        if(repository is LocalDebtRepository) viewModelScope.launch {
            try {
                val initial=withContext(Dispatchers.IO) {
                    val existing = repository.load()
                    val initial = existing ?: DemoData.create(today)
                    val configured = initial.copy(bank=ShopPaymentDefaults.configureIfEmpty(initial.bank))
                    if(existing == null || configured != initial) repository.save(configured)
                    configured
                }
                install(initial)
            } catch(e:Exception) { storageError="Không đọc/lưu được dữ liệu. Không ghi đè dữ liệu cũ." }
            finally { storageLoading=false }
        }
        else try {
            val existing = repository?.load()
            val initial = existing ?: DemoData.create(today)
            if (existing == null) repository?.save(initial)
            install(initial)
        } catch (e: Exception) {
            storageError = "Không đọc/lưu được dữ liệu. Không ghi đè dữ liệu cũ. ${e.message.orEmpty()}"
        }
    }
    private fun install(s: DebtSnapshot) {
        val nextIndex=LedgerIndex(s.orders,s.payments)
        val previousCustomers=customers.associateBy { it.id }
        val retain=s.customers.filter { c -> previousCustomers[c.id]==c && ledger.orders(c.id)==nextIndex.orders(c.id) && ledger.payments(c.id)==nextIndex.payments(c.id) }.map { it.id }.toSet()
        assessmentCache.keys.retainAll(retain)
        customers.clear(); customers.addAll(s.customers)
        orders.clear(); orders.addAll(s.orders.map { it.copy(daysOverdue = DebtDates.overdue(it.dueDate,today)) })
        payments.clear(); payments.addAll(s.payments)
        audit.clear(); audit.addAll(s.audit)
        bank = s.bank; demoData = s.demo
        ledger=nextIndex;dataRevision++
        if (customers.none { it.id == selectedCustomerId }) selectedCustomerId = customers.firstOrNull()?.id.orEmpty()
        if (orders.none { it.id == selectedOrderId }) selectedOrderId = orders.firstOrNull()?.id.orEmpty()
    }
    private fun snapshot() = DebtSnapshot(customers.toList(),orders.toList(),payments.toList(),bank,audit.toList(),demoData)
    fun exportBackup(): String {
        check(isAdmin) { "Chỉ quản lý được xuất dữ liệu" }
        return SnapshotCodec.encode(snapshot())
    }
    suspend fun restoreBackup(text: String, expectedRevision: Int = dataRevision): Boolean {
        if (!isAdmin) { toast("Chỉ quản lý được khôi phục dữ liệu"); return false }
        val session=sessionGeneration
        return try {
            require(text.toByteArray(Charsets.UTF_8).size <= SnapshotCodec.MAX_BYTES) { "Tệp dữ liệu quá lớn" }
            val incoming = withContext(Dispatchers.Default) { SnapshotCodec.decode(text) }
            val ok = commit(incoming, "RESTORE_BACKUP", "Khôi phục "+incoming.customers.size+" khách; "+incoming.orders.size+" đơn", expectedRevision, session)
            if (ok) { finishDataReplacement(); toast("Đã khôi phục dữ liệu") }
            ok
        } catch (e: CancellationException) { throw e }
          catch (e: Exception) { toast("Tệp không hợp lệ; dữ liệu hiện tại được giữ nguyên."); false }
    }
    suspend fun resetDemo(): Boolean {
        if (!isAdmin || !demoData) { toast("Chỉ đặt lại được bộ dữ liệu demo"); return false }
        val ok = commit(DemoData.create(today).copy(bank=bank), "RESET_DEMO", "Tạo lại dữ liệu minh họa theo ngày hiện tại")
        if (ok) { finishDataReplacement(); toast("Đã đặt lại bộ demo") }
        return ok
    }
    private fun clearOcr() {
        ocrGeneration++;ocrJob?.cancel();ocrBusy=false;SmartOcr.clearCache()
        ocrRaw="";ocrDraft=null;ocrUri=null;ocrReviewed=false;ocrDiagnostics=""
        ocrOrderFingerprint=null;ocrExpectedTotal=null;ocrOrderText=null
        ocrCustomerId="";ocrError=null;ocrStatus=""
    }
    private fun clearTransientForms() {
        clearOcr();resetCustomerForm(null);receiptId=""
        editingOrderId=null;orderCustomerId="";ordCustName="";ordCustPhone=""
        formItems.clear();formItems.add(DraftLine())
        ordPrepaid="0";ordDue="";orderReviewed=false;paymentText=""
    }
    private fun finishDataReplacement() {
        clearTransientForms();history.clear();screen=Screen.HOME
    }
    private val commitMutex=Mutex()
    private suspend fun commit(s: DebtSnapshot, action: String, detail: String,
                               revision:Int=dataRevision, session:Long=sessionGeneration): Boolean {
        return commitMutex.withLock {
        if(session!=sessionGeneration) { toast("Phiên đăng nhập đã thay đổi; thao tác cũ không được lưu.");return@withLock false }
        if(revision!=dataRevision) { toast("Dữ liệu vừa thay đổi; kiểm tra lại trước khi lưu.");return@withLock false }
        if (!isLoggedIn || storageError != null) { toast(storageError ?: "Vui lòng đăng nhập"); return false }
        val next = s.copy(audit = (s.audit + AuditEntry(Instant.now().toString(),currentUser!!.email,action,detail)).takeLast(5000))
        try {
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) { repository?.save(next) }
                install(next)
            }; true
        }
        catch (e: Exception) { toast("Lưu thất bại; dữ liệu chưa thay đổi. Kiểm tra dung lượng lưu trữ."); false }
    }
    }
    fun refreshDate() {
        if (today != clock()) {
            today = clock()
            assessmentCache.clear();dataRevision++
            for (i in orders.indices) orders[i] = orders[i].copy(daysOverdue = DebtDates.overdue(orders[i].dueDate,today))
        }
    }
    fun open(target: Screen) {
        if(saving) return
        if (!isLoggedIn && target != Screen.LOGIN) { toast("Vui lòng đăng nhập trước"); return }
        refreshDate()
        if (target != screen) { history.add(screen); screen = target }
    }
    fun openTab(target: Screen) { if(saving) return; if (isLoggedIn) { refreshDate(); history.clear(); if (target == Screen.ORDERS) orderFilter = 0; screen = target } }
    fun back() { if (history.isNotEmpty()) screen = history.removeAt(history.lastIndex) }
    fun login() {
        if(storageLoading || saving) return
        val account = accounts.find { it.email == loginEmail.trim().lowercase() && it.password == loginPassword }
        if (account == null) { loginError = "Email hoặc mật khẩu không đúng."; return }
        sessionGeneration++
        currentUser = account; loginError = null; loginPassword = ""; history.clear(); refreshDate(); screen = Screen.HOME
    }
    fun logout() {
        if(saving) { toast("Chờ lưu dữ liệu hoàn tất trước khi đăng xuất.");return }
        sessionGeneration++;clearTransientForms();orderFilter=0
        intelligence=IntelligenceReport();intelligenceRevision=-1;intelligenceError=null
        currentUser = null; loginEmail = ""; loginPassword = ""; loginError = null
        cloudToken = ""; ocrRaw = ""; ocrDraft = null; ocrUri = null
        history.clear(); screen = Screen.LOGIN
    }
    fun selectedCustomer() = customers.find { it.id == selectedCustomerId }
    fun orderCustomer() = customers.find { it.id == orderCustomerId }
    fun selectedOrder() = orders.find { it.id == selectedOrderId }
    fun debtOf(id: String):Long { dataRevision;return ledger.debtByCustomer[id] ?: 0L }
    fun overdueOrders() = orders.filter { it.daysOverdue >= 0 && it.remaining > 0 }
    fun upcomingOrders() = orders.filter { it.daysOverdue < 0 && it.remaining > 0 }
    fun totalOverdue() = overdueOrders().sumOf { it.remaining }
    fun totalUpcoming() = upcomingOrders().sumOf { it.remaining }
    fun buzzerOn() = device.online && overdueOrders().any { o -> customers.any { it.id == o.customerId && it.iotAlert } } && !device.buzzerSnoozed
    fun assess(c: Customer):CreditAssessment {
        dataRevision
        return assessmentCache.getOrPut(c.id) { CreditEngine.assess(c,ledger.orders(c.id),ledger.payments(c.id),today) }
    }
    suspend fun applyLimit(customerId: String, expected: Long): Boolean {
        if (!isAdmin) { toast("Chỉ quản lý được áp dụng hạn mức"); return false }
        val c = customers.find { it.id == customerId } ?: return false
        val result = assess(c)
        if (expected != result.suggestedLimit) { toast("Dữ liệu đã thay đổi; xem lại gợi ý mới."); return false }
        val ok = commit(snapshot().copy(customers = customers.map { if (it.id == c.id) it.copy(creditLimit=expected) else it }),
            "APPLY_LIMIT","${c.id}: ${c.creditLimit} → $expected; ${CreditModel.VERSION}")
        if (ok) toast("Đã áp dụng hạn mức ${vnd(expected)}")
        return ok
    }
    private fun resetCustomerForm(c: Customer?) {
        customerFromOcr=false
        editingCustomerId=c?.id; custName=c?.name.orEmpty(); custPhone=c?.phone.orEmpty()
        custAddress=c?.address.orEmpty(); custLimit=(c?.creditLimit ?: 1_000_000L).toString(); custIot=c?.iotAlert ?: true
    }
    fun openNewCustomer() { if (isAdmin) { resetCustomerForm(null); open(Screen.CUSTOMER_FORM) } else toast("Chỉ quản lý được thêm khách hàng") }
    fun openCustomerFromOcr() {
        if(!isAdmin) { toast("Nhờ quản lý thêm khách hàng mới rồi chọn lại hồ sơ."); return }
        val draft=ocrDraft ?: return
        openNewCustomer();customerFromOcr=true
        custName=draft.customerName;custPhone=draft.phone
    }
    fun openCustomerQr(id:String) {
        if(customers.none { it.id==id }) return
        selectedCustomerId=id;open(Screen.CUSTOMER_QR)
    }
    fun openEditCustomer(c: Customer) { if (isAdmin) { resetCustomerForm(c); open(Screen.CUSTOMER_FORM) } else toast("Chỉ quản lý được sửa khách hàng") }
    suspend fun saveCustomer() {
        if (!isAdmin) { toast("Chỉ quản lý được lưu khách hàng"); return }
        val phone = normalizePhone(custPhone)
        val limit = MoneyInput.parse(custLimit)
        if (custName.trim().isEmpty() || phone.length !in 9..12 || limit == null) { toast("Kiểm tra tên, số điện thoại và hạn mức hợp lệ"); return }
        if (customers.any { it.id != editingCustomerId && normalizePhone(it.phone) == phone }) { toast("Số điện thoại đã thuộc một khách hàng khác"); return }
        val id = editingCustomerId ?: "KH-"+UUID.randomUUID().toString().take(8).uppercase()
        val c = Customer(id,custName.trim(),phone,custAddress.trim(),limit,custIot)
        val list = if (editingCustomerId == null) listOf(c)+customers else customers.map { if (it.id==id) c else it }
        if (commit(snapshot().copy(customers=list,orders=orders.map { if (it.customerId==id) it.copy(customerName=c.name,customerPhone=c.phone) else it }),"SAVE_CUSTOMER",id)) {
            selectedCustomerId=id
            if(customerFromOcr) {
                ocrCustomerId=id;ocrReviewed=false;customerFromOcr=false
                back();toast("Đã thêm và ghép khách hàng. Tiếp tục rà soát chứng từ.")
            } else {
                back()
                if(screen!=Screen.CUSTOMER_DEBT) { history.add(screen);screen=Screen.CUSTOMER_DEBT }
                toast("Đã lưu khách hàng. VietQR đã sẵn sàng trong hồ sơ.")
            }
        }
    }
    suspend fun deleteCustomer(id: String) {
        if (!isAdmin) { toast("Chỉ quản lý được xóa khách hàng"); return }
        if (orders.any { it.customerId == id }) { toast("Khách đã có giao dịch; giữ hồ sơ để bảo toàn lịch sử AI."); return }
        if (commit(snapshot().copy(customers=customers.filterNot { it.id==id }),"DELETE_CUSTOMER",id)) back()
    }
    fun selectOrderCustomer(id: String) {
        val c=customers.find { it.id==id } ?: return
        orderCustomerId=id;selectedCustomerId=id;ordCustName=c.name;ordCustPhone=c.phone;orderReviewed=false
        ocrOrderText?.let { ocrOrderFingerprint=ocrFingerprint(it,id) }
    }
    fun openNewOrder(customerId: String? = null) {
        if (!isLoggedIn) return
        val c=customers.find { it.id==(customerId ?: selectedCustomerId) } ?: customers.firstOrNull()
        if (c==null) { toast("Thêm khách hàng trước khi tạo đơn"); return }
        ocrOrderText=null;selectOrderCustomer(c.id); editingOrderId=null
        formItems.clear(); formItems.add(DraftLine()); ordPrepaid="0"; ordDue=DebtDates.display(today.plusDays(10))
        ocrOrderFingerprint=null; ocrExpectedTotal=null; orderReviewed=false; open(Screen.ORDER_FORM)
    }
    fun openEditOrder(o: Order) {
        if (!isAdmin) { toast("Chỉ quản lý được sửa đơn"); return }
        ocrOrderText=null;selectOrderCustomer(o.customerId); editingOrderId=o.id
        formItems.clear(); formItems.addAll(o.items.map { DraftLine(it.name,it.qty.toString(),it.unitPrice.toString()) })
        ordPrepaid=o.paid.toString(); ordDue=o.dueDate; ocrOrderFingerprint=null; ocrExpectedTotal=null; orderReviewed=false
        open(Screen.ORDER_FORM)
    }
    fun draftItems() = formItems.mapNotNull { line ->
        val qty=line.quantity.toIntOrNull(); val price=MoneyInput.parse(line.unitPrice)
        if (line.name.isBlank() || qty==null || qty !in 1..100000 || price==null || price<=0 || price>MoneyInput.MAX/qty) null
        else OrderItem(line.name.trim(),qty,price)
    }
    fun draftTotal() = draftItems().sumOf { it.qty*it.unitPrice }
    suspend fun saveOrder() {
        if (!isLoggedIn || (editingOrderId!=null && !isAdmin)) { toast("Không có quyền lưu đơn"); return }
        val c=orderCustomer() ?: run { toast("Chọn lại khách hàng trước khi lưu đơn.");return }
        val items=draftItems(); val total=draftTotal(); val prepaid=MoneyInput.parse(ordPrepaid)
        if (items.isEmpty() || items.size!=formItems.size || total !in 1..MoneyInput.MAX) { toast("Kiểm tra tên hàng, số lượng và đơn giá của từng dòng"); return }
        if (DebtDates.parse(ordDue)==null) { toast("Hạn trả phải là ngày hợp lệ dd/MM/yyyy"); return }
        if (prepaid==null || prepaid !in 0..total) { toast("Tiền trả trước phải từ 0 đến tổng tiền"); return }
        if (!orderReviewed) { toast("Đánh dấu đã kiểm tra đơn trước khi lưu"); return }
        val old=orders.find { it.id==editingOrderId }
        if(editingOrderId!=null && old==null) { toast("Đơn đang sửa không còn tồn tại; mở lại danh sách để kiểm tra.");return }
        if(old!=null && old.customerId!=c.id) { toast("Không chuyển khách của đơn đã lưu; cần giữ nguyên lịch sử giao dịch.");return }
        if (old!=null && old.paid!=prepaid) { toast("Số đã trả được quản lý qua lịch sử thu tiền, không sửa tại đây"); return }
        val fingerprint=ocrOrderFingerprint
        if (fingerprint!=null && audit.any { it.action=="OCR_ORDER" && it.detail.startsWith(fingerprint+";") }) { toast("Chứng từ này đã tạo đơn; kiểm tra danh sách để tránh trùng."); return }
        val id=old?.id ?: "DH-"+UUID.randomUUID().toString().take(8).uppercase()
        val order=Order(id,c.id,c.name,c.phone,ordDue.trim(),items,total,prepaid,DebtDates.overdue(ordDue,today))
        val ledger=payments.toMutableList()
        if (old==null && prepaid>0) ledger += PaymentRecord(UUID.randomUUID().toString(),id,prepaid,DebtDates.display(today),"Trả trước",currentUser!!.email,
            balanceAfter=order.remaining, payer=c.name, shop=bank.shopName)
        val next=if (old==null) listOf(order)+orders else orders.map { if (it.id==id) order else it }
        if (commit(snapshot().copy(orders=next,payments=ledger),if(fingerprint!=null) "OCR_ORDER" else "SAVE_ORDER",if(fingerprint!=null) "$fingerprint;$id" else id)) {
            selectedOrderId=id;orderReviewed=false
            if(fingerprint!=null && ocrDraft?.rawText==ocrOrderText) { ocrDraft=null;ocrReviewed=false }
            ocrOrderFingerprint=null;ocrOrderText=null;ocrExpectedTotal=null
            toast("Đã lưu đơn $id");back()
        }
    }
    suspend fun deleteOrder(id: String) {
        if (!isAdmin) { toast("Chỉ quản lý được xóa đơn"); return }
        if (payments.any { it.orderId==id }) { toast("Đơn đã có thanh toán; không xóa lịch sử thu tiền."); return }
        if (commit(snapshot().copy(orders=orders.filterNot { it.id==id }),"DELETE_ORDER",id)) back()
    }
    fun openPayment(o: Order) { selectedOrderId=o.id; selectedCustomerId=o.customerId; paymentText=o.remaining.toString(); open(Screen.PAYMENT) }
    suspend fun pay(all: Boolean, method: PaymentMethod = PaymentMethod.UNRECORDED, note: String = "",
                    reviewedOrder: Order? = null, reviewedAmount: Long? = null) {
        if (!isLoggedIn) return
        val o=selectedOrder() ?: return
        val amount=if(all) o.remaining else MoneyInput.parse(paymentText)
        if (reviewedOrder != null && (reviewedOrder != o || amount != reviewedAmount)) {
            toast("Khoản thu đã thay đổi. Mở lại phần xác nhận để đối chiếu."); return
        }
        if(amount==null || amount<=0 || amount>o.remaining) { toast("Số tiền phải lớn hơn 0 và không vượt dư nợ"); return }
        val updated=o.copy(paid=o.paid+amount)
        val p=PaymentRecord(UUID.randomUUID().toString(),o.id,amount,DebtDates.display(today),note.trim().take(160).ifBlank { "Thu nợ" },currentUser!!.email,
            method,updated.remaining,o.customerName,bank.shopName)
        if(commit(snapshot().copy(orders=orders.map { if(it.id==o.id) updated else it },payments=payments+p),"PAYMENT","${o.id};$amount")) {
            paymentText=""; receiptId=p.id
            if (reviewedOrder != null) { history.removeAll { it == Screen.RECEIPT }; history.add(Screen.PAYMENT); screen=Screen.RECEIPT }
            else if(updated.remaining==0L) { history.clear(); screen=Screen.PAYMENT_DONE }
            else toast("Đã thu ${vnd(amount)}; còn ${vnd(updated.remaining)}")
        }
    }
    suspend fun saveBank(value: BankSettings): Boolean {
        if(!isAdmin) { toast("Chỉ quản lý được đổi tài khoản nhận tiền"); return false }
        value.validationError()?.let { toast(it); return false }
        val ok=commit(snapshot().copy(bank=value),"BANK_SETTINGS","Cập nhật tài khoản nhận tiền")
        if(ok) toast("Đã lưu thông tin VietQR")
        return ok
    }
    fun parseOcr(text: String, source: String = "OCR trên thiết bị") {
        val limited=text.take(200_000)
        ocrRaw=limited; ocrDraft=InvoiceParser.parse(limited,source); ocrReviewed=false; ocrError=null
        val d=ocrDraft!!
        val phone=normalizePhone(d.phone)
        val matches=customers.filter { (phone.isNotBlank() && normalizePhone(it.phone)==phone) ||
            (phone.isBlank() && d.customerName.isNotBlank() && normalizeText(it.name)==normalizeText(d.customerName)) }
        ocrCustomerId=matches.singleOrNull()?.id.orEmpty()
    }
    fun applyOcrResult() {
        val d=ocrDraft ?: return
        if(!ocrReviewed) { toast("Cần đối chiếu kết quả OCR với ảnh gốc"); return }
        val c=customers.find { it.id==ocrCustomerId }
        if(c==null) { toast("Chọn hồ sơ khách hàng chính xác trước"); return }
        openNewOrder(c.id)
        formItems.clear(); formItems.addAll(d.items.ifEmpty { listOf(DraftLine()) })
        ordDue=d.dueDate; ordPrepaid=d.prepaid?.toString().orEmpty(); orderReviewed=false
        ocrExpectedTotal=d.total
        ocrOrderText=d.rawText;ocrOrderFingerprint=ocrFingerprint(d.rawText,c.id)
    }
    private fun ocrFingerprint(text:String,customerId:String)=MessageDigest.getInstance("SHA-256")
        .digest((normalizeText(text).replace(Regex("\\s+")," ")+";"+customerId).toByteArray())
        .joinToString("") { "%02x".format(it) }
    fun openAlert(o: Order) { selectedOrderId=o.id; selectedCustomerId=o.customerId; open(Screen.ALERT_DETAIL) }
    fun toggleSnooze() { if(isLoggedIn) device=device.copy(buzzerSnoozed=!device.buzzerSnoozed) }
    fun toggleWifi() { if(isLoggedIn) device=device.copy(online=!device.online,lastSync=nowTime(),pending=if(!device.online) emptyList() else device.pending) }
    fun saveDevice() {
        if(!isAdmin) { toast("Chỉ quản lý được đổi cấu hình"); return }
        device=device.copy(ssid=devSsid,ip=devIp,quietHours=devQuiet); toast("Đã lưu cấu hình mô phỏng")
    }
    fun earlyWarningPayload(): String = JSONObject().apply {
        put("schemaVersion",1); put("type","AI_EARLY_WARNING"); put("assessedOn",DebtDates.display(today))
        put("modelVersion",CreditModel.VERSION); put("simulation",true)
        put("customers",JSONArray().apply { customers.filter { it.iotAlert && debtOf(it.id)>0 }.forEach { c ->
            val a=assess(c)
            if(a.level==RiskLevel.HIGH || a.maxOverdueDays>0) put(JSONObject().apply {
                put("customerId",c.id); put("name",c.name); put("remainingVnd",a.outstanding)
                put("score",a.score); put("lateProbability",a.lateProbability); put("maxOverdueDays",a.maxOverdueDays)
                put("led",if(a.maxOverdueDays>0) "RED" else "YELLOW")
            })
        }})
    }.toString(2)
    fun sendEarlyWarning() {
        if(!isLoggedIn) return
        val count=JSONObject(earlyWarningPayload()).getJSONArray("customers").length()
        device=device.copy(pending=(device.pending+"AI: $count khách cần theo dõi (${DebtDates.display(today)})").distinct())
        toast("Đã thêm $count khách vào hàng đợi mô phỏng; chưa gửi tới ESP32 thật.")
    }
}
