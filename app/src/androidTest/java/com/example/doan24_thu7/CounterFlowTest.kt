package com.example.doan24_thu7

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.net.NetworkInterface
import java.net.ServerSocket
import java.security.SecureRandom
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.concurrent.thread

class CounterFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun counterAcknowledgesPartialPaymentMuteAndSettlement() {
        val activity = rule.activity
        if (Build.VERSION.SDK_INT >= 37) InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(activity.packageName, Manifest.permission.ACCESS_LOCAL_NETWORK)
        val address = Collections.list(NetworkInterface.getNetworkInterfaces())
            .flatMap { Collections.list(it.inetAddresses) }.mapNotNull { it.hostAddress }
            .first { CounterLink.validHost(it) }
        val session = CounterSession(activity, "counter_instrumentation")
        val vm = DebtViewModel().apply {
            loginEmail = "admin1@gmail.com"; loginPassword = "190305"; login()
        }
        val frames = CopyOnWriteArrayList<String>()
        val secret = ByteArray(16).also(SecureRandom()::nextBytes)
        fun hex(data: ByteArray) = data.joinToString("") { "%02x".format(it) }
        fun cipher(mode: Int, iv: ByteArray) = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(secret, "AES"), GCMParameterSpec(128, iv))
        }
        ServerSocket(8424).use { server ->
            val peer = thread(isDaemon=true) {
                while (!server.isClosed) {
                    val client = try { server.accept() } catch (_: java.net.SocketException) { break }
                    client.use {
                        client.soTimeout = 2500
                        val challenge = hex(ByteArray(16).also(SecureRandom()::nextBytes))
                        val writer = client.getOutputStream().bufferedWriter()
                        writer.write(challenge + "\n"); writer.flush()
                        val packet = client.getInputStream().bufferedReader().readLine().chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                        val iv = packet.copyOfRange(0,12)
                        val plain = cipher(Cipher.DECRYPT_MODE,iv).doFinal(packet.copyOfRange(12,packet.size)).decodeToString()
                        check(plain.startsWith("SET|$challenge|"))
                        frames.add(plain.removePrefix("SET|$challenge|"))
                        val ackIv = ByteArray(12).also(SecureRandom()::nextBytes)
                        val ack = cipher(Cipher.ENCRYPT_MODE,ackIv).doFinal("ACK|$challenge|${hex(iv)}".toByteArray())
                        writer.write(hex(ackIv + ack) + "\n");writer.flush()
                    }
                }
            }
            try {
                session.configure(address,hex(secret))
                rule.setContent {
                    LedgerTheme {
                        CompositionLocalProvider(LocalCounter provides session) {
                            CounterSync(vm,session,activity.lifecycle)
                            CounterPanel(vm)
                        }
                    }
                }
                fun awaitFrame(prefix: String) {
                    rule.waitUntil(12_000) { frames.any { it.startsWith(prefix) } && session.linked }
                }
                awaitFrame("2|1|3|8500000|Nguyen Van Hung")
                rule.onNodeWithText("Tắt tiếng tại quầy").performScrollTo().performClick()
                awaitFrame("2|0|3|8500000|")
                rule.runOnIdle {
                    vm.openPayment(vm.orders.first { it.id=="DH-DEMO-1" })
                    vm.paymentText="500000";runBlocking { vm.pay(false) }
                }
                awaitFrame("2|0|3|8000000|")
                rule.runOnIdle { runBlocking { vm.pay(true) } }
                awaitFrame("2|0|2|3750000|Dang Quoc Bao")
                rule.runOnIdle {
                    vm.openPayment(vm.orders.first { it.id=="DH-DEMO-3" });runBlocking { vm.pay(true) }
                }
                awaitFrame("1|0|1|4200000|Tran Thi Mai")
                rule.runOnIdle {
                    vm.openPayment(vm.orders.first { it.id=="DH-DEMO-2" });runBlocking { vm.pay(true) }
                }
                awaitFrame("0|0|0|0|-")
                rule.onNodeWithText("Đã xử lý hết").assertExists()
                server.close()
                rule.waitUntil(12_000) { !session.linked && session.status == "Chưa nhận xác nhận" }
            } finally {
                rule.runOnIdle { session.configure("","") }
                server.close()
                peer.join(3000)
            }
        }
    }
}
