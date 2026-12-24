package com.example.doan24_thu7

import com.example.doan24_thu7.ai.DebtDates
import com.example.doan24_thu7.iot.Esp32Protocol
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AlertLevelTest {
    private val day=LocalDate.of(2026,12,23)
    private val c=Customer("C","Khách thử","","",1000000,true)
    private fun order(days:Long)=Order("O$days",c.id,c.name,"",DebtDates.display(day.plusDays(days)),
        listOf(OrderItem("A",1,500)),500,200,0)
    private fun status(vararg days:Long, enabled:Boolean=true, mute:Boolean=false) =
        DeviceEngine.project(listOf(c.copy(iotAlert=enabled)),days.map(::order),emptyList(),day,
            LocalTime.NOON,"21:00 - 07:00",mute)
    @Test fun upcomingBoundariesAndOptOut() {
        assertEquals(0,status(4).alertLevel)
        assertEquals(0,status(2,enabled=false).alertLevel)
        assertEquals(1,status(1,3).alertLevel)
        assertEquals(600L,status(1,3,4).upcomingAmount)
        assertFalse(status(1).buzzerOn)
    }
    @Test fun mostUrgentLevelWinsWithoutMixingAmounts() {
        assertEquals(2,status(0,2).alertLevel)
        val combined=status(-1,0,2)
        assertEquals(3,combined.alertLevel)
        assertEquals(600L,combined.debts.single().amount)
        assertEquals(300L,combined.upcomingAmount)
        assertFalse(status(-1,mute=true).buzzerOn)
    }
    @Test fun schemaOneKeepsOldPinsOffForEarlyWarnings() {
        val json=JSONObject(Esp32Protocol.payload(status(2),"demo","test"))
        assertEquals(1,json.getInt("schemaVersion"))
        assertEquals(1,json.getInt("alertLevel"))
        assertEquals(300L,json.getLong("upcomingAmount"))
        assertFalse(json.getBoolean("led"))
        assertFalse(json.getBoolean("buzzer"))
    }
    @Test fun paidAndUnsubscribedOrdersAreExcluded() {
        val clear=DeviceEngine.project(listOf(c),listOf(order(-3).copy(paid=500),order(2).copy(paid=500)),
            emptyList(),day,LocalTime.NOON,"21:00 - 07:00",false)
        assertEquals(0,clear.alertLevel)
        assertFalse(clear.ledOn)
        assertEquals(0,status(-1,0,1,enabled=false).alertLevel)
    }
}
