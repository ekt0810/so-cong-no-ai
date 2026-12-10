package com.example.doan24_thu7.iot

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.*
import com.example.doan24_thu7.DeviceOutput
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class Esp32Bridge(private val context:Context) {
    private val prefs=context.getSharedPreferences("esp32-lan-v6",Context.MODE_PRIVATE)
    var config by mutableStateOf(LanConfig(prefs.getBoolean("enabled",false),prefs.getString("host","192.168.1.145")!!,prefs.getInt("port",80)));private set
    var status by mutableStateOf("Chưa kết nối ESP32 LAN");private set
    var ack by mutableStateOf<DeviceAck?>(null);private set
    var busy by mutableStateOf(false);private set
    var lastAckAt by mutableStateOf("");private set
    val hasKey get()=prefs.contains("sealedKey")
    fun permitted()=android.os.Build.VERSION.SDK_INT<37 || androidx.core.content.ContextCompat.checkSelfPermission(context,"android.permission.ACCESS_LOCAL_NETWORK")==android.content.pm.PackageManager.PERMISSION_GRANTED
    private var generation=0
    private val mutex=Mutex()
    private fun key():SecretKey {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias="doan24-esp32-key-v6"
        (store.getKey(alias,null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun seal(value:String) {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key()) }
        val sealed=cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        check(prefs.edit().putString("sealedKey",Base64.encodeToString(sealed,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(cipher.iv,Base64.NO_WRAP)).commit())
    }
    private fun secret():String {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(prefs.getString("iv","")!!,Base64.NO_WRAP))) }
        return String(cipher.doFinal(Base64.decode(prefs.getString("sealedKey","")!!,Base64.NO_WRAP)),Charsets.UTF_8)
    }
    suspend fun configure(value:LanConfig,newKey:String) {
        require(Esp32Protocol.validHost(value.host) && value.port in 1..65535) { "Nhập IP mạng riêng và cổng hợp lệ" }
        require(!value.enabled || hasKey || newKey.isNotBlank()) { "Nhập khóa thiết bị trước khi bật LAN" }
        if(newKey.isNotBlank()) require(newKey.length in 16..128 && newKey.all { it.code in 33..126 }) { "Khóa cần 16–128 ký tự không có khoảng trắng" }
        withContext(Dispatchers.IO) {
            if(newKey.isNotBlank()) seal(newKey)
            check(prefs.edit().putBoolean("enabled",value.enabled).putString("host",value.host).putInt("port",value.port).commit())
        }
        generation++;config=value;ack=null;status=if(value.enabled) "Đang chờ đồng bộ LAN…" else "Đã tắt kết nối LAN"
    }
    fun resetSession() { generation++;ack=null;status="Chưa kết nối ESP32 LAN" }
    suspend fun synchronize(output:DeviceOutput,actor:String) = mutex.withLock {
        if(!config.enabled) return@withLock
        if(!permitted()) { ack=null;status="Chưa được cấp quyền mạng nội bộ Android";return@withLock }
        val started=generation;val target=config;busy=true
        try {
            val payload=Esp32Protocol.payload(output,actor)
            val result=withContext(Dispatchers.IO) { Esp32Protocol.send(target,secret(),payload) }
            currentCoroutineContext().ensureActive()
            if(started==generation) { ack=result;status="Đã nhận ACK từ thiết bị";lastAckAt=java.time.LocalTime.now().toString().take(8) }
        } catch(e:CancellationException) { throw e }
          catch(e:Exception) { if(started==generation) { ack=null;status=e.message ?: "Không kết nối được ESP32" } }
        finally { busy=false }
    }
}
