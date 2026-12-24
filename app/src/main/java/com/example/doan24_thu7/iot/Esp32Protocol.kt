package com.example.doan24_thu7.iot

import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.normalizeText
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class LanConfig(val enabled:Boolean=false,val host:String="192.168.1.145",val port:Int=80)
data class DeviceAck(val requestId:String,val led:Boolean,val buzzer:Boolean,val uptime:Long,val alertLevel:Int?=null)
object Esp32Protocol {
    fun validHost(host:String):Boolean {
        if(!host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))) return false
        val p=host.split('.').map { it.toInt() }
        return p.all { it in 0..255 } && (p[0]==10 || (p[0]==192 && p[1]==168) || (p[0]==172 && p[1] in 16..31))
    }
    fun payload(output:DeviceOutput,actor:String,requestId:String=UUID.randomUUID().toString()):String = JSONObject().apply {
        put("schemaVersion",1);put("requestId",requestId);put("led",output.ledOn);put("buzzer",output.buzzerOn);put("ttlSeconds",120)
        put("actor",actor.take(100))
        put("alertLevel",output.alertLevel)
        put("upcomingAmount",output.upcomingAmount)
        put("debts",JSONArray().apply { output.debts.take(10).forEach { d -> put(JSONObject().apply {
            put("dueToday",d.dueToday)
            put("name",normalizeText(d.name).take(40));put("amount",d.amount);put("customerId",d.customerId)
        }) } })
        put("tasks",JSONArray().apply { output.tasks.take(10).forEach { task -> put(JSONObject().apply {
            put("title",normalizeText(task.title).take(40));put("reason",normalizeText(task.reason).take(120))
        }) } })
    }.toString()
    fun send(config:LanConfig,key:String,payload:String):DeviceAck {
        require(validHost(config.host) && config.port in 1..65535) { "Chỉ cho phép địa chỉ IPv4 mạng riêng và cổng hợp lệ." }
        require(key.length in 16..128 && key.all { it.code in 33..126 }) { "Khóa thiết bị cần 16–128 ký tự ASCII không có khoảng trắng." }
        require(payload.toByteArray().size<=16000)
        val requestId=JSONObject(payload).getString("requestId")
        val connection=URL("http://${config.host}:${config.port}/state").openConnection() as HttpURLConnection
        try {
            connection.requestMethod="PUT";connection.connectTimeout=3000;connection.readTimeout=3000
            connection.instanceFollowRedirects=false;connection.doOutput=true
            connection.setRequestProperty("Content-Type","application/json; charset=utf-8")
            connection.setRequestProperty("X-Device-Key",key)
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code=connection.responseCode
            require(code==200) { when(code) { 401,403->"Khóa thiết bị không đúng";else->"Thiết bị trả HTTP $code" } }
            val bytes=connection.inputStream.use { it.readBytesLimited(4096) }
            val result=JSONObject(String(bytes,Charsets.UTF_8))
            require(result.getString("requestId")==requestId && result.getInt("schemaVersion")==1) { "ACK không khớp lần gửi; chưa xác nhận đồng bộ." }
            val sent=JSONObject(payload)
            require(result.getBoolean("led")==sent.getBoolean("led") && result.getBoolean("buzzer")==sent.getBoolean("buzzer")) { "Trạng thái thiết bị chưa khớp yêu cầu." }
            val level=if(result.has("alertLevel")) result.getInt("alertLevel") else null
            require(level==null || level==sent.getInt("alertLevel")) { "ACK sai mức cảnh báo." }
            return DeviceAck(requestId,result.getBoolean("led"),result.getBoolean("buzzer"),
                result.optLong("uptimeMs",0),level)
        } finally { connection.disconnect() }
    }
    private fun java.io.InputStream.readBytesLimited(max:Int):ByteArray {
        val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(1024)
        while(true) { val n=read(buffer);if(n<0) break;require(out.size()+n<=max) { "Phản hồi thiết bị quá lớn" };out.write(buffer,0,n) }
        return out.toByteArray()
    }
}
