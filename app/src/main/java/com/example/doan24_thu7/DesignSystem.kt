package com.example.doan24_thu7

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp

internal val CanvasBg = Color(0xFFF3F6F8)
internal val CardBg = Color.White
internal val Line = Color(0xFFE1E8ED)
internal val TextMain = Color(0xFF182D3D)
internal val TextMuted = Color(0xFF5C6F7C)
internal val Teal = Color(0xFF087F73)
internal val Rose = Color(0xFFBC4355)
internal val Amber = Color(0xFF956018)
internal val Mint = Color(0xFFE5F3EE)
internal val Navy = Color(0xFF153D4A)
internal val Indigo = Color(0xFF5266A8)

@Composable
fun LedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary=Teal, onPrimary=Color.White, primaryContainer=Mint, onPrimaryContainer=Navy,
            secondary=Indigo, onSecondary=Color.White, secondaryContainer=Color(0xFFECF0FA),
            onSecondaryContainer=Indigo, tertiary=Amber, background=CanvasBg, onBackground=TextMain,
            surface=CardBg, onSurface=TextMain, surfaceVariant=Color(0xFFEDF2F5),
            onSurfaceVariant=TextMuted, outline=Color(0xFF8A9AA4), outlineVariant=Line,
            error=Rose, onError=Color.White, errorContainer=Color(0xFFFFEBEF), onErrorContainer=Rose,
            surfaceContainer=CardBg, surfaceContainerLow=CardBg, surfaceContainerHigh=Color(0xFFEDF2F5)
        ),
        shapes=Shapes(extraSmall=RoundedCornerShape(8.dp),small=RoundedCornerShape(12.dp),
            medium=RoundedCornerShape(16.dp),large=RoundedCornerShape(22.dp),extraLarge=RoundedCornerShape(20.dp)),
        typography=Typography(
            headlineLarge=TextStyle(fontSize=32.sp,lineHeight=40.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.8).sp),
            headlineMedium=TextStyle(fontSize=26.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,letterSpacing=(-0.5).sp),
            titleLarge=TextStyle(fontSize=22.sp,lineHeight=29.sp,fontWeight=FontWeight.Bold),
            titleMedium=TextStyle(fontSize=16.sp,lineHeight=23.sp,fontWeight=FontWeight.SemiBold),
            titleSmall=TextStyle(fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold),
            bodyLarge=TextStyle(fontSize=16.sp,lineHeight=24.sp),
            bodyMedium=TextStyle(fontSize=14.sp,lineHeight=21.sp),
            bodySmall=TextStyle(fontSize=12.sp,lineHeight=18.sp),
            labelLarge=TextStyle(fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold),
            labelMedium=TextStyle(fontSize=12.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium),
            labelSmall=TextStyle(fontSize=11.sp,lineHeight=16.sp,fontWeight=FontWeight.Medium)
        ),content=content
    )
}

@Composable
fun Page(spacing:Dp=16.dp,content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=20.dp,bottom=28.dp),
        verticalArrangement=Arrangement.spacedBy(spacing),content=content)
}

@Composable
fun AppCard(modifier: Modifier=Modifier.fillMaxWidth(),onClick:(()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(CardBg)
        .border(1.dp,Line,RoundedCornerShape(20.dp))
        .let { if(onClick!=null) it.clickable(onClick=onClick) else it }.padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}

@Composable
fun BrandMark(modifier:Modifier=Modifier.size(44.dp)) {
    Canvas(modifier.clip(RoundedCornerShape(14.dp)).background(Teal)) {
        val w=size.width;val h=size.height
        listOf(.34f,.52f,.70f).forEachIndexed { i,x ->
            val height=h*(.24f+i*.12f)
            drawRoundRect(if(i==2) Color(0xFFAEE6D5) else Color.White,
                Offset(w*x-w*.055f,h*.74f-height),Size(w*.11f,height),CornerRadius(w*.045f))
        }
    }
}

@Composable
fun IconTile(icon:ImageVector,color:Color=Teal,modifier:Modifier=Modifier.size(44.dp)) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha=.09f)),contentAlignment=Alignment.Center) {
        Icon(icon,null,Modifier.size(22.dp),tint=color)
    }
}

@Composable
fun PersonAvatar(name:String,modifier:Modifier=Modifier.size(44.dp)) {
    val initials=name.trim().split(Regex("\\s+")).takeLast(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
    Box(modifier.clip(CircleShape).background(Mint),contentAlignment=Alignment.Center) {
        Text(initials,color=Teal,fontSize=14.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
fun StatusPill(text:String,color:Color=Teal) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha=.08f)).padding(horizontal=9.dp,vertical=5.dp),
        horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(5.dp).background(color,CircleShape))
        Text(text,color=color,fontSize=11.sp,lineHeight=16.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(text:String) {
    Text(text,color=TextMain,fontSize=17.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=4.dp))
}

@Composable
fun ScreenIntro(title:String,subtitle:String,icon:ImageVector=Icons.Default.Info) {
    Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
        IconTile(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,style=MaterialTheme.typography.titleLarge)
            Text(subtitle,color=TextMuted,style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun EmptyText(text:String) {
    AppCard { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        IconTile(Icons.Default.CheckCircle)
        Text(text,color=TextMuted,modifier=Modifier.weight(1f))
    } }
}

@Composable
fun InfoBanner(text:String,color:Color=Teal) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(color.copy(alpha=.07f)).padding(12.dp),
        horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Icon(Icons.Default.Info,null,Modifier.size(16.dp).padding(top=1.dp),tint=color)
        Text(text,color=color,fontSize=12.sp,lineHeight=18.sp,modifier=Modifier.weight(1f))
    }
}

@Composable
fun KpiCard(title:String,value:String,sub:String,color:Color,modifier:Modifier=Modifier.fillMaxWidth()) {
    AppCard(modifier) {
        Text(title,color=TextMuted,fontSize=12.sp,fontWeight=FontWeight.Medium)
        Text(value,color=color,fontSize=20.sp,lineHeight=27.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.5).sp)
        if(sub.isNotEmpty()) Text(sub,color=TextMuted,fontSize=12.sp)
    }
}

@Composable
fun OrderRow(order:Order,onClick:()->Unit) {
    AppCard(onClick=onClick) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            PersonAvatar(order.customerName)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(order.customerName,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("${order.id} · ${order.dueDate}",color=TextMuted,fontSize=12.sp)
            }
            Icon(Icons.Default.KeyboardArrowRight,null,tint=TextMuted,modifier=Modifier.size(20.dp))
        }
        HorizontalDivider(color=Line)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Còn phải thu",color=TextMuted,fontSize=11.sp)
                Text(vnd(order.remaining),fontWeight=FontWeight.Bold,fontSize=18.sp,color=TextMain)
            }
            StatusPill(dueText(order),statusColor(order))
        }
    }
}

@Composable
fun AppField(label:String,value:String,modifier:Modifier=Modifier.fillMaxWidth(),keyboard:KeyboardType=KeyboardType.Text,onChange:(String)->Unit) {
    OutlinedTextField(value=value,onValueChange=onChange,label={Text(label)},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=keyboard),shape=RoundedCornerShape(14.dp),
        colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=CardBg,focusedContainerColor=CardBg,unfocusedBorderColor=Line),modifier=modifier)
}

@Composable
fun SearchField(label:String,value:String,onChange:(String)->Unit) {
    OutlinedTextField(value=value,onValueChange=onChange,placeholder={Text(label,fontSize=14.sp)},
        leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true,shape=RoundedCornerShape(14.dp),
        colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=CardBg,focusedContainerColor=CardBg,unfocusedBorderColor=Line),
        modifier=Modifier.fillMaxWidth().semantics { contentDescription=label })
}

@Composable
fun ScoreRing(score:Int,color:Color,modifier:Modifier=Modifier.size(104.dp)) {
    Box(modifier,contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            drawArc(Line,135f,270f,false,style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
            drawArc(color,135f,270f*score.coerceIn(0,100)/100,false,style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Text("$score",fontSize=30.sp,fontWeight=FontWeight.Bold,color=color)
            Text("/ 100",fontSize=11.sp,color=TextMuted)
        }
    }
}

@Composable
fun DisclosureCard(title:String,subtitle:String,content:@Composable ColumnScope.()->Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    AppCard {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { expanded=!expanded }.padding(vertical=6.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title,fontWeight=FontWeight.SemiBold)
                Text(subtitle,color=TextMuted,fontSize=12.sp)
            }
            Icon(if(expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                if(expanded) "Thu gọn $title" else "Mở rộng $title",tint=TextMuted)
        }
        if(expanded) { HorizontalDivider(color=Line);content() }
    }
}
