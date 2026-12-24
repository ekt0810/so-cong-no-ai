package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import java.time.LocalDate
import java.time.LocalTime

data class DeviceConfig(val ssid:String="CuaHang_VLXD_2G", val ip:String="192.168.1.145", val quietHours:String="21:00 – 07:00") {
    fun validationError():String? = when {
        ssid.isBlank() || ssid.toByteArray().size>32 -> "Tên Wi-Fi phải có 1–32 byte."
        ip.split('.').size!=4 || ip.split('.').any { it.toIntOrNull() !in 0..255 } -> "Địa chỉ IP không hợp lệ."
        DeviceEngine.quietRange(quietHours)==null -> "Giờ yên lặng cần dạng HH:mm - HH:mm (hai giờ giống nhau để tắt)."
        else -> null
    }
}
data class OledDebt(val customerId:String,val name:String,val amount:Long,val dueToday:Boolean)
data class DeviceOutput(val debts:List<OledDebt> = emptyList(), val tasks:List<AiAction> = emptyList(),
    val ledOn:Boolean=false,val buzzerOn:Boolean=false,val quiet:Boolean=false,val upcomingAmount:Long=0L) {
    // The legacy flags still describe due/overdue orders. v8 adds a separate early signal.
    val alertLevel:Int get() = when {
        debts.any { !it.dueToday } -> 3
        debts.isNotEmpty() || ledOn -> 2
        upcomingAmount > 0 -> 1
        else -> 0
    }
}

object DeviceEngine {
    fun quietRange(text:String):Pair<LocalTime,LocalTime>? {
        val match=Regex("^(\\d{2}:\\d{2})\\s*[-–]\\s*(\\d{2}:\\d{2})$").matchEntire(text.trim()) ?: return null
        return runCatching { LocalTime.parse(match.groupValues[1]) to LocalTime.parse(match.groupValues[2]) }.getOrNull()
    }
    fun isQuiet(text:String,now:LocalTime):Boolean {
        val (start,end)=quietRange(text) ?: return false
        return when { start==end -> false; start<end -> now>=start && now<end; else -> now>=start || now<end }
    }
    fun project(customers:List<Customer>,orders:List<Order>,actions:List<AiAction>,today:LocalDate,
                time:LocalTime,quietHours:String,snoozed:Boolean):DeviceOutput {
        val enabled=customers.filter { it.iotAlert }.associateBy { it.id }
        val debts=orders.filter { it.remaining>0 && it.customerId in enabled && DebtDates.overdue(it.dueDate,today)>=0 }
            .groupBy { it.customerId }.map { (id,rows) ->
                OledDebt(id,enabled.getValue(id).name,rows.sumOf { it.remaining },rows.all { DebtDates.overdue(it.dueDate,today)==0 })
            }.sortedWith(compareBy<OledDebt> { it.dueToday }.thenByDescending { it.amount }.thenBy { it.customerId })
        val quiet=isQuiet(quietHours,time)
        val upcoming = orders.asSequence().filter {
            it.remaining > 0 && it.customerId in enabled &&
                DebtDates.overdue(it.dueDate,today) in -3..-1
        }.sumOf { it.remaining }
        return DeviceOutput(debts,actions.take(10),debts.isNotEmpty(),
            debts.isNotEmpty() && !snoozed && !quiet,quiet,upcoming)
    }
}
