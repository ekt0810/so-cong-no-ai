package com.example.doan24_thu7

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.example.doan24_thu7.ai.DebtDates

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(vm:DebtViewModel) {
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        title={Column {
            Text(if(vm.screen==Screen.HOME) "Sổ Công Nợ" else titleOf(vm.screen),fontSize=19.sp,fontWeight=FontWeight.Bold)

        }},
        navigationIcon={
            if(vm.canGoBack) IconButton(onClick={vm.back()}) { Icon(Icons.Default.ArrowBack,"Quay lại") }
            else Box(Modifier.padding(start=20.dp,end=10.dp)) { BrandMark(Modifier.size(36.dp)) }
        },
        actions={
            if(vm.screen!=Screen.SEARCH) IconButton(onClick={vm.open(Screen.SEARCH)}) { Icon(Icons.Default.Search,"Tìm trong sổ",tint=Teal) }
            IconButton(onClick={vm.reminderTab=2;vm.open(Screen.AI_REMINDER)}) { Icon(Icons.Default.Settings,"Cài đặt ứng dụng",tint=TextMuted) }
            Box {
                IconButton(onClick={menu=true}) { Icon(Icons.Default.AccountCircle,"Tài khoản",tint=Teal) }
                DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                    DropdownMenuItem(text={Column { Text(vm.currentUser?.name.orEmpty(),fontWeight=FontWeight.Bold);Text(if(vm.isAdmin) "Quản lý" else "Nhân viên",fontSize=12.sp,color=TextMuted) }},onClick={menu=false})
                    HorizontalDivider(color=Line)
                    DropdownMenuItem(text={Text("Đăng xuất",color=Rose)},onClick={menu=false;vm.logout()})
                }
            }
        },colors=TopAppBarDefaults.topAppBarColors(containerColor=CanvasBg)
    )
}

private fun navigationGroup(screen:Screen)=when(screen) {
    Screen.CUSTOMER_FORM,Screen.CUSTOMER_DEBT,Screen.CUSTOMER_QR->Screen.CUSTOMERS
    Screen.ORDER_FORM,Screen.PAYMENT,Screen.PAYMENT_DONE->Screen.ORDERS
    Screen.ALERT_DETAIL->Screen.ALERTS
    Screen.AI_SCORING,Screen.AI_REMINDER->Screen.AI_TODAY
    Screen.CASHBOOK,Screen.RECEIPT,Screen.SEARCH,Screen.STATS,Screen.DEVICE,Screen.DEVICE_OFFLINE->Screen.HOME
    else->screen
}

@Composable
fun BottomBar(vm:DebtViewModel) {
    val tabs=listOf(Triple(Screen.HOME,"Tổng quan",Icons.Default.Home),
        Triple(Screen.CUSTOMERS,"Khách hàng",Icons.Default.Person),Triple(Screen.ORDERS,"Đơn hàng",Icons.Default.List),
        Triple(Screen.AI_TODAY,"Trợ lý AI",Icons.Default.Star),Triple(Screen.ALERTS,"Cảnh báo",Icons.Default.Notifications))
    Column {
        HorizontalDivider(color=Line)
        NavigationBar(containerColor=CardBg,tonalElevation=0.dp) {
            tabs.forEach { (screen,label,icon) ->
                val active=navigationGroup(vm.screen)==screen
                NavigationBarItem(selected=active,onClick={vm.openTab(screen)},modifier=Modifier.semantics { contentDescription="Đi đến $label" },
                    icon={Icon(icon,null,Modifier.size(22.dp))},
                    label={Text(label,fontSize=10.sp,fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,maxLines=1)},
                    colors=NavigationBarItemDefaults.colors(selectedIconColor=Teal,selectedTextColor=Teal,
                        indicatorColor=Mint,unselectedIconColor=TextMuted,unselectedTextColor=TextMuted))
            }
        }
    }
}

@Composable
fun LoginScreen(vm:DebtViewModel) {
    var showPw by rememberSaveable { mutableStateOf(false) }
    val focus=LocalFocusManager.current
    Page(spacing=12.dp) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            BrandMark(Modifier.size(48.dp))
            Column {
                Text("Sổ Công Nợ",style=MaterialTheme.typography.titleLarge)
                Text("TRỢ LÝ KINH DOANH CỦA BẠN",fontSize=10.sp,letterSpacing=1.sp,color=TextMuted)
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Navy,Color(0xFF086B61)))).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Mỗi khoản thu,\nmột bước an tâm.",fontSize=29.sp,lineHeight=37.sp,fontWeight=FontWeight.Bold,color=Color.White)
            Text("Khách hàng, công nợ và trợ lý AI\ntrong một không gian làm việc.",color=Color(0xFFCAE3DF),fontSize=14.sp,lineHeight=22.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Tín nhiệm AI","Quét OCR","VietQR").forEach {
                    Text(it,color=Color.White,fontSize=11.sp,modifier=Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha=.12f)).padding(horizontal=10.dp,vertical=7.dp))
                }
            }
        }
        Text("Chào mừng trở lại",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(top=4.dp))
        Text("Đăng nhập để tiếp tục quản lý cửa hàng.",color=TextMuted)
        vm.storageError?.let { InfoBanner(it,Rose) }
        AppField("Email",vm.loginEmail,keyboard=KeyboardType.Email) { vm.loginEmail=it;vm.loginError=null }
        OutlinedTextField(value=vm.loginPassword,onValueChange={vm.loginPassword=it;vm.loginError=null},
            label={Text("Mật khẩu")},singleLine=true,shape=RoundedCornerShape(14.dp),
            visualTransformation=if(showPw) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,imeAction=ImeAction.Done),
            keyboardActions=KeyboardActions(onDone={focus.clearFocus();vm.login()}),
            trailingIcon={TextButton(onClick={showPw=!showPw}) { Text(if(showPw) "Ẩn" else "Hiện") }},
            colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=CardBg,focusedContainerColor=CardBg,unfocusedBorderColor=Line),
            modifier=Modifier.fillMaxWidth())
        vm.loginError?.let { InfoBanner(it,Rose) }
        Button(onClick={focus.clearFocus();vm.login()},modifier=Modifier.fillMaxWidth().height(54.dp)) {
            Text("Đăng nhập",fontSize=16.sp);Spacer(Modifier.width(12.dp));Icon(Icons.Default.ArrowForward,null,Modifier.size(18.dp))
        }
        Text("Quản lý Công nợ · Phiên bản 4.4 OCR & VietQR",color=TextMuted,fontSize=11.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(top=8.dp))
    }
}

@Composable
private fun QuickAction(title:String,icon:ImageVector,color:Color,modifier:Modifier=Modifier,onClick:()->Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick=onClick).padding(vertical=8.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)) {
        IconTile(icon,color,Modifier.size(48.dp))
        Text(title,fontSize=12.sp,fontWeight=FontWeight.Medium,textAlign=TextAlign.Center,lineHeight=17.sp)
    }
}

@Composable
fun HomeScreen(vm:DebtViewModel) {
    val overdue=vm.overdueOrders()
    val upcoming=vm.upcomingOrders()
    val total=vm.orders.sumOf { it.remaining }
    val dueToday = overdue.filter { it.daysOverdue == 0 }
    val late = overdue.filter { it.daysOverdue > 0 }
    Page {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Xin chào, ${vm.currentUser?.name.orEmpty()}",fontWeight=FontWeight.Bold,fontSize=20.sp)
                Text(DebtDates.display(vm.today),color=TextMuted,fontSize=12.sp)
            }
            if(vm.demoData) StatusPill("Minh họa",Amber)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Navy,Color(0xFF086B61)))).padding(22.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("TỔNG CÒN PHẢI THU",color=Color(0xFFCAE3DF),fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Medium)
                Icon(Icons.Default.AccountCircle,null,tint=Color(0xFF9BD5C8),modifier=Modifier.size(19.dp))
            }
            Text(vnd(total),color=Color.White,fontSize=32.sp,lineHeight=40.sp,fontWeight=FontWeight.Bold,letterSpacing=(-1).sp)
            Text("${vm.customers.size} khách hàng · ${vm.orders.count { it.remaining>0 }} đơn còn dư nợ",color=Color(0xFFC3DFD9),fontSize=12.sp)
            if (total > 0) {
                Row(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp))) {
                    listOf(late to Color(0xFFFF9C97), dueToday to Color(0xFFFFD683), upcoming to Color(0xFF8DD8C6)).forEach { (rows, tint) ->
                        val amount = rows.sumOf { it.remaining }
                        if (amount > 0) Spacer(Modifier.weight(amount.toFloat()/total.toFloat()).fillMaxHeight().background(tint))
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text("Trễ hạn · ${late.size}",color=Color(0xFFFFB8AD),fontSize=12.sp,modifier=Modifier.clickable { vm.openOrders(5) })
                    Text("Hôm nay · ${dueToday.size}",color=Color(0xFFFFD683),fontSize=12.sp,modifier=Modifier.clickable { vm.openOrders(4) })
                    Text("Chưa hạn · ${upcoming.size}",color=Color(0xFFB2ECDD),fontSize=12.sp,modifier=Modifier.clickable { vm.openOrders(2) })
                }
            }
            Row(Modifier.fillMaxWidth().clickable { vm.open(Screen.STATS) },horizontalArrangement=Arrangement.SpaceBetween) {
                Text("Xem báo cáo công nợ",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Medium)
                Icon(Icons.Default.ArrowForward,null,tint=Color.White,modifier=Modifier.size(18.dp))
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            KpiCard("Đến hạn / quá hạn",vnd(vm.totalOverdue()),"${overdue.size} đơn cần xử lý  ›",Rose,Modifier.weight(1f).clickable { vm.openOrders(1) })
            KpiCard("Chưa đến hạn",vnd(vm.totalUpcoming()),"${upcoming.size} đơn chờ thu  ›",Amber,Modifier.weight(1f).clickable { vm.openOrders(2) })
        }
        AppCard(onClick={vm.open(Screen.CASHBOOK)}) {
            val receiptsToday = remember(vm.dataRevision,vm.today) { val date = DebtDates.display(vm.today); vm.payments.filter { it.paidOn == date } }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                IconTile(Icons.Default.CheckCircle,Teal)
                Column(Modifier.weight(1f)) {
                    Text("Sổ thu tiền",fontWeight=FontWeight.Bold)
                    Text("Hôm nay · ${receiptsToday.size} phiếu",fontSize=12.sp,color=TextMuted)
                }
                Text(vnd(receiptsToday.sumOf { it.amount }),color=Teal,fontWeight=FontWeight.Bold)
                Icon(Icons.Default.KeyboardArrowRight,null,tint=TextMuted)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            QuickAction("Tạo đơn",Icons.Default.Add,Teal,Modifier.weight(1f)) { vm.openNewOrder() }
            QuickAction("Quét OCR",Icons.Default.Create,Indigo,Modifier.weight(1f)) { vm.reminderTab=1;vm.open(Screen.AI_REMINDER) }
            QuickAction("Nhắc nợ",Icons.Default.Email,Amber,Modifier.weight(1f)) { vm.reminderTab=0;vm.open(Screen.AI_REMINDER) }
            QuickAction("Báo cáo",Icons.Default.DateRange,Teal,Modifier.weight(1f)) { vm.open(Screen.STATS) }
        }
        AppCard {
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                IconTile(Icons.Default.Star,Indigo)
                Column(Modifier.weight(1f)) {
                    Text("Việc cần làm hôm nay",fontWeight=FontWeight.Bold,fontSize=15.sp)
                    Text(if(vm.intelligenceReady) "${vm.intelligence.actions.size} việc đề xuất từ dữ liệu của bạn" else "Đang cập nhật theo giao dịch…",fontSize=12.sp,color=TextMuted)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                Button(onClick={vm.open(Screen.AI_SCORING)},modifier=Modifier.weight(1f)) { Text("Mở Trợ lý AI") }
                TextButton(onClick={vm.open(Screen.AI_TODAY)}) { Text("Việc hôm nay") }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            SectionTitle("Ưu tiên thu hồi")
            TextButton(onClick={vm.openTab(Screen.ALERTS)}) { Text("Xem tất cả") }
        }
        if(overdue.isEmpty()) EmptyText("Không có khoản nợ đến hạn cần xử lý.")
        overdue.sortedByDescending { it.daysOverdue }.take(3).forEach { o -> OrderRow(o) { vm.openAlert(o) } }
        AppCard(onClick={vm.open(Screen.DEVICE)}) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                IconTile(Icons.Default.Settings,TextMuted)
                Column(Modifier.weight(1f)) {
                    Text("Thiết bị ESP32",fontWeight=FontWeight.SemiBold)
                    Text(if (LocalCounter.current?.paired == true) LocalCounter.current?.host.orEmpty() else "Chưa ghép mạch",fontSize=11.sp,color=TextMuted)
                }
                val counter = LocalCounter.current
                StatusPill(if (counter?.paired == true) counter.status else "Minh họa", if(counter?.linked == true) Teal else Amber)
            }
        }
        if(vm.demoData) Text("Dữ liệu minh họa · giao dịch giả định để trình diễn AI",color=TextMuted,fontSize=11.sp)
    }
}
