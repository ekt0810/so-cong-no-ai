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
import com.example.doan24_thu7.catalog.*
import java.time.LocalDate
import java.time.Instant
import java.util.UUID
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

class DebtViewModel(private val repository: DebtRepository? = null,
                    private val clock: () -> LocalDate = DebtDates::today) : ViewModel() {
    val accounts = listOf(
        Account("admin1@gmail.com","190305","Quản lý 1",Role.ADMIN),
        Account("admin2@gmail.com","190305","Quản lý 2",Role.ADMIN),
        Account("nv1@gmail.com","190305","Nhân viên 1",Role.STAFF),
        Account("nv2@gmail.com","190305","Nhân viên 2",Role.STAFF),
        Account("user1","1","Người dùng 1",Role.STAFF),
        Account("user2","1","Người dùng 2",Role.STAFF),
        Account("user3","1","Người dùng 3",Role.STAFF))
    var screen by mutableStateOf(Screen.LOGIN); private set
    private val history = mutableStateListOf<Screen>()
    val canGoBack get() = history.isNotEmpty()
    var message by mutableStateOf<String?>(null)
    fun toast(text: String) { message = text }
    var currentUser by mutableStateOf<Account?>(null); private set
    val isLoggedIn get() = currentUser != null
    val isAdmin get() = currentUser?.role == Role.ADMIN
    var loginEmail by mutableStateOf("")
    var loginPassword by mutableStateOf("")
    var loginError by mutableStateOf<String?>(null)
    var today by mutableStateOf(clock()); private set
    private val allCustomers = mutableStateListOf<Customer>()
    private val allOrders = mutableStateListOf<Order>()
    private val allPayments = mutableStateListOf<PaymentRecord>()
    val customers:List<Customer> get()=allCustomers.filter { isLoggedIn && (isAdmin || it.assignedTo==currentUser?.email) }
    val orders:List<Order> get() { val ids=customers.map { it.id }.toSet();return allOrders.filter { it.customerId in ids } }
    val payments:List<PaymentRecord> get() { val ids=orders.map { it.id }.toSet();return allPayments.filter { it.orderId in ids } }
    fun canAccessCustomer(id:String)=isLoggedIn && allCustomers.any { it.id==id && (isAdmin || it.assignedTo==currentUser?.email) }

    val products = mutableStateListOf<Product>()
    var sessionId by mutableLongStateOf(0L); private set
    var pendingDeleteCustomer by mutableStateOf<String?>(null)
    var pendingDeleteOrder by mutableStateOf<String?>(null)
    suspend fun saveProduct(product:Product):Boolean {
        if(!isAdmin) { toast("Chỉ quản lý được sửa danh mục");return false }
        product.validationError()?.let { toast(it);return false }
        if(products.any { it.id!=product.id && it.sku.equals(product.sku,true) }) { toast("SKU đã tồn tại");return false }
        val list=if(products.any { it.id==product.id }) products.map { if(it.id==product.id) product else it } else products+product
        if(list.size>5000) { toast("Danh mục tối đa 5.000 mặt hàng");return false }
        val ok=commit(snapshot().copy(products=list),"SAVE_PRODUCT","${product.sku}: ${product.name}; ${product.unitPrice}")
        if(ok) toast("Đã lưu mặt hàng ${product.sku}")
        return ok
    }
    fun addProductToOrder(product:Product) {
        if(!isLoggedIn || !product.active || products.none { it==product }) { toast("Danh mục đã thay đổi, chọn lại mặt hàng");return }
        val rows=formItems.filterNot { it.name.isBlank() && it.unitPrice.isBlank() }
        if(rows.size>=50) { toast("Mỗi đơn tối đa 50 mặt hàng");return }
        formItems.clear();formItems.addAll(rows);formItems.add(DraftLine(product.name,"1",product.unitPrice.toString()));orderReviewed=false
        toast("Đã thêm ${product.name}; kiểm tra số lượng trước khi lưu")
    }
    private val allAudit = mutableStateListOf<AuditEntry>()
    val audit:List<AuditEntry> get()=if(isAdmin) allAudit.toList() else emptyList()
    var bank by mutableStateOf(BankSettings()); private set
    var demoData by mutableStateOf(false); private set
    var storageError by mutableStateOf<String?>(null); private set
    var device by mutableStateOf(DeviceState(pending = emptyList())); private set
    var selectedCustomerId by mutableStateOf("")
    var selectedOrderId by mutableStateOf("")
    var paymentText by mutableStateOf("")
    var editingCustomerId: String? = null
    private var customerFromOcr = false
    var custName by mutableStateOf("")
    var custPhone by mutableStateOf("")
    var custAddress by mutableStateOf("")
    var custCompany by mutableStateOf("")
    var custTaxCode by mutableStateOf("")
    var custEmail by mutableStateOf("")
    var custCompanyAddress by mutableStateOf("")
    var custNote by mutableStateOf("")
    var custAssignedTo by mutableStateOf("")
    var aiAllCustomers by mutableStateOf(false); private set
    private var analyzedScope = false
    private var analyzedUser = ""
    var deviceTime by mutableStateOf(java.time.LocalTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))); private set
    private var disconnectedOutput = DeviceOutput()
    fun setAiScope(all: Boolean) {
        aiAllCustomers=all && isAdmin; intelligenceRevision=-1
    }
    fun personalCustomers() = customers.filter { it.assignedTo==currentUser?.email || (isAdmin && it.assignedTo.isBlank()) }
    fun aiCustomers() = if(isAdmin && aiAllCustomers) customers.toList() else personalCustomers()
    var lanBridge by mutableStateOf<com.example.doan24_thu7.iot.Esp32Bridge?>(null); private set
    fun attachLan(context:Context) { if(lanBridge==null) lanBridge=com.example.doan24_thu7.iot.Esp32Bridge(context.applicationContext) }
    fun latestDeviceOutput() = DeviceEngine.project(customers,orders,
        if(intelligenceReady) intelligence.actions else emptyList(),today,deviceTime,device.quietHours,device.buzzerSnoozed)
    fun deviceOutput(): DeviceOutput = if(device.online) DeviceEngine.project(customers,orders,
        if(intelligenceReady) intelligence.actions else emptyList(),today,deviceTime,device.quietHours,device.buzzerSnoozed)
        else disconnectedOutput
    fun deviceConfig() = DeviceConfig(device.ssid,device.ip,device.quietHours)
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
    val intelligenceReady get() = isLoggedIn && intelligenceRevision==dataRevision && analyzedScope==aiAllCustomers && analyzedUser==currentUser?.email
    var intelligenceError by mutableStateOf<String?>(null); private set
    var autoOcr by mutableStateOf(true)
    var ocrStatus by mutableStateOf(""); private set
    private var ocrJob:Job?=null
    private var ocrGeneration=0
    private var sessionGeneration=0L

    suspend fun refreshIntelligence() {
        if(!isLoggedIn) return
        val session=sessionGeneration
        val revision=dataRevision;val day=today;val people=aiCustomers();val index=ledger
        val actor=currentUser!!.email; val scope=aiAllCustomers
        val settings=bank;val acknowledged=allAudit.filter { it.action=="AI_REVIEW" && it.actor==actor }.map { it.detail }.toSet()
        val previous=assessmentCache.toMap()
        try {
            val (report,assessments)=withContext(Dispatchers.Default) {
                val scores=people.associate { c ->
                    currentCoroutineContext().ensureActive()
                    c.id to (previous[c.id] ?: CreditEngine.assess(c,index.orders(c.id),index.payments(c.id),day))
                }
                IntelligenceEngine.analyze(people,index,settings,day,scores,acknowledged,isAdmin) to scores
            }
            if(revision==dataRevision && day==today && session==sessionGeneration && isLoggedIn && scope==aiAllCustomers) {
                analyzedScope=scope;analyzedUser=actor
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
        if(action.customerId.isNotBlank() && !canAccessCustomer(action.customerId)) return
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
                    parseOcr(result.text,result.source,result.alternativeText)
                    ocrDraft=ocrDraft?.let { d ->
                        // Keep the complete second reading without turning each spelling difference into a blocking item.
                        d.copy(warnings=d.warnings+result.warnings)
                    }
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
                    val existing=repository.load()
                    val initial=existing ?: DemoData.create(today)
                    val configured=initial.copy(bank=ShopPaymentDefaults.configureIfEmpty(initial.bank))
                    if(existing==null || configured!=initial) repository.save(configured)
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
        val previousCustomers=allCustomers.associateBy { it.id }
        val retain=s.customers.filter { c -> previousCustomers[c.id]==c && ledger.orders(c.id)==nextIndex.orders(c.id) && ledger.payments(c.id)==nextIndex.payments(c.id) }.map { it.id }.toSet()
        assessmentCache.keys.retainAll(retain)
        allCustomers.clear(); allCustomers.addAll(s.customers)
        allOrders.clear(); allOrders.addAll(s.orders.map { it.copy(daysOverdue = DebtDates.overdue(it.dueDate,today)) })
        allPayments.clear(); allPayments.addAll(s.payments)
        products.clear();products.addAll(s.products)
        allAudit.clear(); allAudit.addAll(s.audit)
        bank = s.bank; demoData = s.demo
        device=device.copy(ssid=s.deviceConfig.ssid,ip=s.deviceConfig.ip,quietHours=s.deviceConfig.quietHours,
            lastSync=if(device.online) nowTime() else device.lastSync,
            pending=if(device.online) emptyList() else listOf("Cập nhật công nợ và gợi ý AI mới nhất khi kết nối lại"))
        devSsid=device.ssid;devIp=device.ip;devQuiet=device.quietHours
        ledger=nextIndex;dataRevision++
        if (customers.none { it.id == selectedCustomerId }) selectedCustomerId = customers.firstOrNull()?.id.orEmpty()
        if (orders.none { it.id == selectedOrderId }) selectedOrderId = orders.firstOrNull()?.id.orEmpty()
    }
    private fun snapshot() = DebtSnapshot(allCustomers.toList(),allOrders.toList(),allPayments.toList(),bank,allAudit.toList(),demoData,deviceConfig(),products.toList())
    fun exportBackup(): String {
        check(isAdmin) { "Chỉ quản lý được xuất dữ liệu" }
        check(storageError==null) { "Sổ hiện tại chưa đọc được; không xuất bản rỗng." }
        return SnapshotCodec.encode(snapshot())
    }
    suspend fun previousBackup():String? {
        if(!isAdmin) return null
        return withContext(Dispatchers.IO) { repository?.previous()?.let(SnapshotCodec::encode) }
    }
    suspend fun restoreBackup(text: String, expectedRevision: Int = dataRevision): Boolean {
        if (!isAdmin) { toast("Chỉ quản lý được khôi phục dữ liệu"); return false }
        val session=sessionGeneration
        return try {
            require(text.toByteArray(Charsets.UTF_8).size <= SnapshotCodec.MAX_BYTES) { "Tệp dữ liệu quá lớn" }
            val incoming = withContext(Dispatchers.Default) { SnapshotCodec.decode(text) }
            val ok = commit(incoming, "RESTORE_BACKUP", "Khôi phục "+incoming.customers.size+" khách; "+incoming.orders.size+" đơn", expectedRevision, session, recover=storageError!=null)
            if (ok) { finishDataReplacement(); toast("Đã khôi phục dữ liệu") }
            ok
        } catch (e: CancellationException) { throw e }
          catch (e: Exception) { toast("Tệp không hợp lệ; dữ liệu hiện tại được giữ nguyên."); false }
    }
    suspend fun resetDemo(): Boolean {
        if (!isAdmin || !demoData) { toast("Chỉ đặt lại được bộ dữ liệu demo"); return false }
        val ok = commit(DemoData.create(today).copy(bank=bank,deviceConfig=deviceConfig(),products=products.toList()), "RESET_DEMO", "Tạo lại dữ liệu minh họa theo ngày hiện tại")
        if (ok) { finishDataReplacement(); toast("Đã đặt lại bộ demo") }
        return ok
    }
    private fun clearOcr() {
        ocrGeneration++;ocrJob?.cancel();ocrBusy=false;SmartOcr.clearCache()
        ocrRaw="";ocrDraft=null;ocrUri=null;ocrReviewed=false;ocrConfirmNew=false;ocrDiagnostics=""
        ocrOrderFingerprint=null;ocrExpectedTotal=null;ocrOrderText=null
        ocrCustomerId="";ocrError=null;ocrStatus=""
    }
    private fun clearTransientForms() {
        clearOcr();resetCustomerForm(null)
        pendingDeleteCustomer=null;pendingDeleteOrder=null
        editingOrderId=null;orderCustomerId="";ordCustName="";ordCustPhone=""
        formItems.clear();formItems.add(DraftLine())
        ordPrepaid="0";ordDue="";orderReviewed=false;paymentText=""
    }
    private fun finishDataReplacement() {
        clearTransientForms();history.clear();screen=Screen.HOME
    }
    private val commitMutex=Mutex()
    private suspend fun commit(s: DebtSnapshot, action: String, detail: String,
                               revision:Int=dataRevision, session:Long=sessionGeneration, recover:Boolean=false): Boolean {
        return commitMutex.withLock {
        if(session!=sessionGeneration) { toast("Phiên đăng nhập đã thay đổi; thao tác cũ không được lưu.");return@withLock false }
        if(revision!=dataRevision) { toast("Dữ liệu vừa thay đổi; kiểm tra lại trước khi lưu.");return@withLock false }
        if (!isLoggedIn || (storageError != null && !(recover && isAdmin && action=="RESTORE_BACKUP"))) { toast(storageError ?: "Vui lòng đăng nhập"); return false }
        val next = s.copy(audit = (s.audit + AuditEntry(Instant.now().toString(),currentUser!!.email,action,detail)).takeLast(5000))
        try {
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) {
                    LedgerValidator.validate(next)
                    if(recover) repository?.recover(next) else repository?.save(next)
                }
                storageError=null
                install(next)
            }; true
        }
        catch (e: Exception) { toast("Lưu thất bại; dữ liệu chưa thay đổi. Kiểm tra dung lượng lưu trữ."); false }
    }
    }
    fun refreshDate() {
        deviceTime=java.time.LocalTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
        if (today != clock()) {
            today = clock()
            assessmentCache.clear();dataRevision++
            for (i in allOrders.indices) allOrders[i] = allOrders[i].copy(daysOverdue = DebtDates.overdue(allOrders[i].dueDate,today))
        }
    }
    fun open(target: Screen) {
        if(saving) return
        if (!AccessPolicy.canOpen(currentUser?.role,target)) { toast("Tài khoản không có quyền mở chức năng này.");return }
        if (!isLoggedIn && target != Screen.LOGIN) { toast("Vui lòng đăng nhập trước"); return }
        refreshDate()
        if (target != screen) { history.add(screen); screen = target }
    }
    fun openTab(target: Screen) { if(saving || !AccessPolicy.canOpen(currentUser?.role,target)) return; if (isLoggedIn) { refreshDate(); history.clear(); screen = target } }
    fun back() { if (history.isNotEmpty()) screen = history.removeAt(history.lastIndex) }
    fun login() {
        if(storageLoading || saving) return
        val account = accounts.find { it.email == loginEmail.trim().lowercase() && it.password == loginPassword }
        if (account == null) { loginError = "Tài khoản hoặc mật khẩu không đúng."; return }
        sessionGeneration++;sessionId=sessionGeneration
        aiAllCustomers=false;intelligenceRevision=-1;intelligence=IntelligenceReport()
        currentUser = account;dataRevision++;clearTransientForms();selectedCustomerId=customers.firstOrNull()?.id.orEmpty();selectedOrderId=orders.firstOrNull()?.id.orEmpty();assessmentCache.clear(); loginError = null; loginPassword = ""; history.clear(); refreshDate(); screen = Screen.HOME
    }
    fun logout() {
        if(saving) { toast("Chờ lưu dữ liệu hoàn tất trước khi đăng xuất.");return }
        sessionGeneration++;sessionId=sessionGeneration;clearTransientForms()
        lanBridge?.resetSession()
        disconnectedOutput=disconnectedOutput.copy(tasks=emptyList())
        intelligence=IntelligenceReport();intelligenceRevision=-1;intelligenceError=null
        currentUser = null;dataRevision++; loginEmail = ""; loginPassword = ""; loginError = null
        cloudToken = ""; ocrRaw = ""; ocrDraft = null; ocrUri = null
        history.clear(); screen = Screen.LOGIN
    }
    fun selectedCustomer() = customers.find { it.id == selectedCustomerId }
    fun orderCustomer() = customers.find { it.id == orderCustomerId }
    fun selectedOrder() = orders.find { it.id == selectedOrderId }
    fun debtOf(id: String):Long { dataRevision;return if(canAccessCustomer(id)) ledger.debtByCustomer[id] ?: 0L else 0L }
    fun overdueOrders() = orders.filter { it.daysOverdue >= 0 && it.remaining > 0 }
    fun upcomingOrders() = orders.filter { it.daysOverdue < 0 && it.remaining > 0 }
    fun totalOverdue() = overdueOrders().sumOf { it.remaining }
    fun totalUpcoming() = upcomingOrders().sumOf { it.remaining }
    fun buzzerOn() = deviceOutput().buzzerOn
    fun assess(c: Customer):CreditAssessment {
        if(!canAccessCustomer(c.id)) return CreditEngine.assess(c,emptyList(),emptyList(),today)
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
        custCompany=c?.company.orEmpty();custTaxCode=c?.taxCode.orEmpty();custEmail=c?.email.orEmpty()
        custCompanyAddress=c?.companyAddress.orEmpty();custNote=c?.note.orEmpty();custAssignedTo=c?.assignedTo.orEmpty()
        custAddress=c?.address.orEmpty(); custLimit=(c?.creditLimit ?: 1_000_000L).toString(); custIot=c?.iotAlert ?: true
    }
    fun openNewCustomer() { if (isAdmin) { resetCustomerForm(null); open(Screen.CUSTOMER_FORM) } else toast("Chỉ quản lý được thêm khách hàng") }
    fun openCustomerFromOcr() {
        if(!isAdmin) { toast("Nhờ quản lý thêm khách hàng mới rồi chọn lại hồ sơ.");return }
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
        if(editingCustomerId!=null && customers.none { it.id==editingCustomerId }) { toast("Hồ sơ đang sửa không còn tồn tại");return }
        val id = editingCustomerId ?: "KH-"+UUID.randomUUID().toString().take(8).uppercase()
        if(listOf(custName,custAddress,custCompany,custTaxCode,custEmail,custCompanyAddress,custNote).any { it.length>2000 }) { toast("Thông tin quá dài (tối đa 2000 ký tự/trường)");return }
        if(custEmail.isNotBlank() && !custEmail.trim().matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) { toast("Email liên hệ không hợp lệ");return }
        if(custTaxCode.isNotBlank() && !custTaxCode.trim().matches(Regex("[0-9]{10}(-?[0-9]{3})?"))) { toast("Mã số thuế gồm 10 hoặc 13 chữ số (có thể có dấu -)");return }
        if(custAssignedTo.isNotBlank() && accounts.none { it.email==custAssignedTo }) { toast("Chọn tài khoản phụ trách hợp lệ");return }
        val c = Customer(id,custName.trim(),phone,custAddress.trim(),limit,custIot,
            custCompany.trim(),custTaxCode.trim(),custEmail.trim(),custCompanyAddress.trim(),custNote.trim(),custAssignedTo)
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
        if(customerId!=null && !canAccessCustomer(customerId)) { toast("Khách hàng không thuộc phạm vi được phân công");return }
        val c=customers.find { it.id==(customerId ?: selectedCustomerId) } ?: customers.firstOrNull()
        if (c==null) { toast(if(isAdmin) "Thêm khách hàng trước khi tạo đơn" else "Chưa có khách được phân công. Nhờ Admin phân công trước khi tạo đơn."); return }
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
        if (items.size !in 1..50 || items.size!=formItems.size || total !in 1..MoneyInput.MAX) { toast("Kiểm tra tên hàng, số lượng và đơn giá của từng dòng"); return }
        if (DebtDates.parse(ordDue)==null) { toast("Hạn trả phải là ngày hợp lệ dd/MM/yyyy"); return }
        if (prepaid==null || prepaid !in 0..total) { toast("Tiền trả trước phải từ 0 đến tổng tiền"); return }
        if (!orderReviewed) { toast("Đánh dấu đã kiểm tra đơn trước khi lưu"); return }
        val old=orders.find { it.id==editingOrderId }
        if(editingOrderId!=null && old==null) { toast("Đơn đang sửa không còn tồn tại; mở lại danh sách để kiểm tra.");return }
        if(old!=null && old.customerId!=c.id) { toast("Không chuyển khách của đơn đã lưu; cần giữ nguyên lịch sử giao dịch.");return }
        if (old!=null && old.paid!=prepaid) { toast("Số đã trả được quản lý qua lịch sử thu tiền, không sửa tại đây"); return }
        val fingerprint=ocrOrderFingerprint
        if (fingerprint!=null && allAudit.any { it.action=="OCR_ORDER" && it.detail.startsWith(fingerprint+";") }) { toast("Chứng từ này đã tạo đơn; kiểm tra danh sách để tránh trùng."); return }
        val id=old?.id ?: "DH-"+UUID.randomUUID().toString().take(8).uppercase()
        val order=Order(id,c.id,c.name,c.phone,ordDue.trim(),items,total,prepaid,DebtDates.overdue(ordDue,today),
            if(old==null) DebtDates.display(today) else old.createdOn)
        val ledger=allPayments.toMutableList()
        if (old==null && prepaid>0) ledger += PaymentRecord(UUID.randomUUID().toString(),id,prepaid,DebtDates.display(today),"Trả trước",currentUser!!.email)
        val next=if (old==null) listOf(order)+allOrders else allOrders.map { if (it.id==id) order else it }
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
    fun openPayment(o: Order) { if(!canAccessCustomer(o.customerId) || orders.none { it.id==o.id }) { toast("Không có quyền truy cập đơn này");return }; selectedOrderId=o.id; selectedCustomerId=o.customerId; paymentText=o.remaining.toString(); open(Screen.PAYMENT) }
    suspend fun pay(all: Boolean) {
        if (!isLoggedIn) return
        val o=selectedOrder() ?: return
        val amount=if(all) o.remaining else MoneyInput.parse(paymentText)
        if(amount==null || amount<=0 || amount>o.remaining) { toast("Số tiền phải lớn hơn 0 và không vượt dư nợ"); return }
        payAmount(o.id,amount,dataRevision)
    }
    suspend fun payAmount(orderId:String,amount:Long,expectedRevision:Int) {
        if(!isLoggedIn || dataRevision!=expectedRevision) { toast("Dữ liệu đã thay đổi, kiểm tra khoản thu lại");return }
        val o=orders.find { it.id==orderId } ?: return
        if(amount<=0 || amount>o.remaining) { toast("Số tiền không hợp lệ");return }
        val updated=o.copy(paid=o.paid+amount)
        val p=PaymentRecord(UUID.randomUUID().toString(),o.id,amount,DebtDates.display(today),"Thu nợ",currentUser!!.email)
        if(commit(snapshot().copy(orders=allOrders.map { if(it.id==o.id) updated else it },payments=allPayments+p),"PAYMENT","${o.id};$amount",expectedRevision)) {
            paymentText=""
            if(updated.remaining==0L) { history.clear(); screen=Screen.PAYMENT_DONE }
            else toast("Đã thu ${vnd(amount)}; còn ${vnd(updated.remaining)}")
        }
    }
    suspend fun voidPayment(paymentId:String,reason:String,expectedRevision:Int):Boolean {
        if(!isAdmin) { toast("Chỉ quản lý được hủy ghi nhận khoản thu");return false }
        if(dataRevision!=expectedRevision) { toast("Sổ đã thay đổi; xem lại khoản thu trước khi hủy");return false }
        if(reason.trim().length !in 5..500) { toast("Nhập lý do hủy từ 5–500 ký tự");return false }
        val p=payments.find { it.id==paymentId } ?: return false
        if(p.isVoided) { toast("Khoản thu này đã được hủy");return false }
        val order=orders.find { it.id==p.orderId } ?: return false
        if(order.paid<p.amount) return false
        val cancelled=p.copy(voidedAt=Instant.now().toString(),voidedBy=currentUser!!.email,voidReason=reason.trim())
        val ok=commit(snapshot().copy(
            orders=orders.map { if(it.id==order.id) it.copy(paid=it.paid-p.amount) else it },
            payments=payments.map { if(it.id==p.id) cancelled else it }),
            "VOID_PAYMENT","${p.id};${order.id};${p.amount};${reason.trim()}",expectedRevision)
        if(ok) toast("Đã hủy ghi nhận; giữ lịch sử và cập nhật dư nợ")
        return ok
    }
    suspend fun importProducts(incoming:List<Product>,overwrite:Boolean,expectedRevision:Int):Boolean {
        if(!isAdmin) { toast("Chỉ quản lý được nhập danh mục");return false }
        if(dataRevision!=expectedRevision) { toast("Danh mục đã đổi; phân tích lại tệp trước khi nhập");return false }
        val merged=runCatching { CatalogCsv.merge(products.toList(),incoming,overwrite) }.getOrElse {
            toast(it.message ?: "Danh mục không hợp lệ");return false
        }
        val ok=commit(snapshot().copy(products=merged),"IMPORT_CATALOG","Nhập ${incoming.size} SKU; cập nhật giá hiện có: $overwrite",expectedRevision)
        if(ok) toast("Đã nhập ${incoming.size} mặt hàng")
        return ok
    }
    suspend fun saveBank(value: BankSettings): Boolean {
        if(!isAdmin) { toast("Chỉ quản lý được đổi tài khoản nhận tiền"); return false }
        value.validationError()?.let { toast(it); return false }
        val ok=commit(snapshot().copy(bank=value),"BANK_SETTINGS","Cập nhật tài khoản nhận tiền")
        if(ok) toast("Đã lưu thông tin VietQR")
        return ok
    }
    fun parseOcr(text: String, source: String = "OCR trên thiết bị", comparisonText:String = "") {
        val limited=text.take(200_000)
        ocrRaw=limited; ocrDraft=InvoiceParser.parse(limited,source).copy(comparisonText=comparisonText.take(200_000)); ocrReviewed=false; ocrError=null;ocrConfirmNew=false
        val d=ocrDraft!!
        val phone=normalizePhone(d.phone)
        val matches=customers.filter { phone.isNotBlank() && normalizePhone(it.phone)==phone }
        ocrCustomerId=matches.singleOrNull()?.takeIf { d.customerName.isBlank() || normalizeText(it.name)==normalizeText(d.customerName) }?.id.orEmpty()
    }
    var ocrConfirmNew by mutableStateOf(false)
    fun editOcr(value:OcrDraft) { if(value.customerName!=ocrDraft?.customerName || value.phone!=ocrDraft?.phone) ocrCustomerId="";ocrDraft=value;ocrReviewed=false;ocrConfirmNew=false }
    fun confirmOcrReview(expected:OcrDraft):Boolean {
        if(!isLoggedIn || ocrDraft!=expected) { toast("Kết quả đã đổi; mở lại phần đối chiếu.");return false }
        ocrDraft=expected.copy(acknowledgedLines=expected.unresolvedLines.toSet())
        ocrReviewed=true;ocrConfirmNew=false
        return true
    }
    fun useOcrCustomerName(id:String) {
        val c=customers.find { it.id==id } ?: return
        val d=ocrDraft ?: return
        editOcr(d.copy(customerName=c.name));ocrCustomerId=c.id
    }
    fun convertOcrLine(raw:String) {
        val d=ocrDraft ?: return
        if(raw !in d.unresolvedLines || raw in d.acknowledgedLines) return
        editOcr(d.copy(items=d.items+DraftLine(raw.substringAfter("] ",raw),"",""),
            itemEvidence=d.itemEvidence+raw,acknowledgedLines=d.acknowledgedLines+raw))
    }
    fun applyOcrResult() { submit { applyReviewedOcr() } }
    suspend fun applyReviewedOcr() {
        val d=ocrDraft ?: return
        if(!ocrReviewed) { toast("Cần đối chiếu kết quả OCR với ảnh gốc");return }
        if(d.unresolvedLines.any { it !in d.acknowledgedLines }) { toast("Mở phần đối chiếu và xác nhận các dòng còn lại trước khi điền đơn.");return }
        if(d.items.isEmpty() || d.items.any { it.name.isBlank() || it.quantity.toIntOrNull()?.let { q -> q>0 }!=true || MoneyInput.parse(it.unitPrice)?.let { p -> p>0 }!=true }) {
            toast("Kiểm tra đủ tên hàng, số lượng và đơn giá; không tự dùng tổng tiền thay mặt hàng.");return
        }
        val totals=d.items.map { row ->
            val q=row.quantity.toIntOrNull() ?: 0;val price=MoneyInput.parse(row.unitPrice) ?: 0
            if(q !in 1..100000 || price>MoneyInput.MAX/q.coerceAtLeast(1)) { toast("Số lượng/đơn giá vượt giới hạn hợp lệ");return }
            q*price
        }
        val total=totals.sum()
        if(total !in 1..MoneyInput.MAX || (d.total!=null && total!=d.total)) {
            toast("Tổng các dòng khác tổng chứng từ. Sửa/đối chiếu lại mặt hàng và tổng tiền trước khi điền đơn.");return
        }
        val phone=normalizePhone(d.phone)
        val matches=customers.filter { phone.isNotBlank() && normalizePhone(it.phone)==phone }
        val exact=matches.singleOrNull()
        if(exact!=null && d.customerName.isNotBlank() && normalizeText(exact.name)!=normalizeText(d.customerName) && ocrCustomerId!=exact.id) {
            toast("SĐT trùng hồ sơ nhưng tên khác. Chọn và xác nhận đúng khách trước khi tiếp tục.");return
        }
        var c=customers.find { it.id==ocrCustomerId } ?: exact
        if(c==null) {
            if(!isAdmin) { toast("Nhờ quản lý tạo hồ sơ hoặc chọn khách hàng đã có.");return }
            if(d.customerName.isBlank() || phone.length !in 9..12) { toast("Chưa đủ tên/SĐT chắc chắn: chọn khách hoặc sửa thông tin trước khi tạo mới.");return }
            if(!ocrConfirmNew) { ocrConfirmNew=true;return }
            if(d.email.isNotBlank() && !d.email.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) { toast("Kiểm tra email khách hàng");return }
            if(d.taxCode.isNotBlank() && !d.taxCode.matches(Regex("[0-9]{10}(-?[0-9]{3})?"))) { toast("Kiểm tra mã số thuế");return }
            val created=Customer("KH-"+UUID.randomUUID().toString().take(8).uppercase(),d.customerName.trim(),phone,d.address.trim(),1_000_000,false,
                d.company.trim(),d.taxCode.trim(),d.email.trim())
            if(!commit(snapshot().copy(customers=listOf(created)+customers),"SAVE_CUSTOMER",created.id)) return
            c=created
        }
        // This action creates only a customer and an editable order draft, never an order/debt.
        val wasSaving=saving;saving=false
        try { openNewOrder(c.id) } finally { saving=wasSaving }
        formItems.clear();formItems.addAll(d.items)
        ordDue=d.dueDate;ordPrepaid=d.prepaid?.toString().orEmpty();orderReviewed=false
        ocrExpectedTotal=d.total;ocrOrderText=d.rawText;ocrOrderFingerprint=ocrFingerprint(d.rawText,c.id)
        ocrConfirmNew=false
    }
    private fun ocrFingerprint(text:String,customerId:String)=MessageDigest.getInstance("SHA-256")
        .digest((normalizeText(text).replace(Regex("\\s+")," ")+";"+customerId).toByteArray())
        .joinToString("") { "%02x".format(it) }
    fun openAlert(o: Order) { if(!canAccessCustomer(o.customerId)) return; selectedOrderId=o.id; selectedCustomerId=o.customerId; open(Screen.ALERT_DETAIL) }
    fun toggleSnooze() { if(isAdmin) device=device.copy(buzzerSnoozed=!device.buzzerSnoozed) }
    fun toggleWifi() {
        if(!isAdmin) return
        if(device.online) disconnectedOutput=deviceOutput()
        device=device.copy(online=!device.online,lastSync=if(!device.online) nowTime() else device.lastSync,
            pending=if(!device.online) emptyList() else device.pending)
    }
    suspend fun saveDevice() {
        if(!isAdmin) { toast("Chỉ quản lý được đổi cấu hình"); return }
        val config=DeviceConfig(devSsid.trim(),devIp.trim(),devQuiet.trim())
        config.validationError()?.let { toast(it); return }
        if(commit(snapshot().copy(deviceConfig=config),"DEVICE_CONFIG","Cập nhật cấu hình thiết bị mô phỏng")) toast("Đã lưu cấu hình mô phỏng")
    }
    fun earlyWarningPayload(): String = JSONObject().apply {
        put("schemaVersion",2); put("type","AI_EARLY_WARNING");
        val output=deviceOutput()
        put("online",device.online);put("ledOn",output.ledOn);put("buzzerOn",output.buzzerOn)
        put("taskUser",currentUser?.email.orEmpty())
        put("tasks",JSONArray().apply { output.tasks.forEach { task -> put(JSONObject().apply {
            put("customerId",task.customerId);put("title",task.title);put("reason",task.reason);put("priority",task.priority)
        }) } }); put("assessedOn",DebtDates.display(today))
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
        if(!isAdmin) return
        val count=JSONObject(earlyWarningPayload()).getJSONArray("customers").length()
        device=if(device.online) device.copy(lastSync=nowTime(),pending=emptyList())
            else device.copy(pending=listOf("Cập nhật công nợ và AI: $count khách cần theo dõi"))
        toast(if(device.online) "Đã cập nhật màn hình mô phỏng; chưa gửi tới ESP32 thật."
            else "Đã chờ đồng bộ trạng thái mới nhất khi có Wi-Fi mô phỏng.")
    }
}
