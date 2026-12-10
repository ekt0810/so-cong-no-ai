package com.example.doan24_thu7

import java.net.InetSocketAddress
import java.net.Socket
import java.io.InputStream
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal data class CounterFrame(val first: Order?, val count: Int, val muted: Boolean) {
    val light get() = when {
        first == null -> 0
        first.daysOverdue > 0 -> 2
        else -> 1
    }
    val sound get() = first != null && !muted
    fun fields(): String {
        val plain = Normalizer.normalize(first?.customerName.orEmpty().replace('Đ','D').replace('đ','d'), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Za-z0-9 .-]"), " ").trim().take(42)
        return listOf(light, if (sound) 1 else 0, count, first?.remaining ?: 0, plain.ifBlank { "-" }).joinToString("|")
    }
}

internal fun counterQueue(customers: List<Customer>, orders: List<Order>): List<Order> {
    val enabled = customers.filter { it.iotAlert }.map { it.id }.toHashSet()
    return orders.filter { it.customerId in enabled && it.daysOverdue >= 0 && it.remaining > 0 }
        .sortedWith(compareByDescending<Order> { it.daysOverdue }.thenByDescending { it.remaining }.thenBy { it.id })
}

internal object CounterLink {
    private val random = SecureRandom()
    private val hex = "0123456789abcdef"
    fun validHost(host: String): Boolean {
        val octets = host.split(".").map { part ->
            if (!part.matches(Regex("0|[1-9][0-9]{0,2}"))) return false
            part.toInt()
        }
        return octets.size == 4 && octets.all { it in 0..255 } && (octets[0] == 10 ||
            (octets[0] == 192 && octets[1] == 168) || (octets[0] == 172 && octets[1] in 16..31))
    }
    private fun bytes(s: String): ByteArray {
        require(s.length % 2 == 0 && s.all { it.lowercaseChar() in hex })
        return s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
    private fun ByteArray.hex() = joinToString("") { b ->
        val v = b.toInt() and 255
        "${hex[v shr 4]}${hex[v and 15]}"
    }
    private fun crypt(mode: Int, key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        Cipher.getInstance("AES/GCM/NoPadding").run {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            doFinal(data)
        }

    private fun line(input: InputStream): String = buildString {
        while (length < 512) {
            val ch = input.read()
            if (ch == 10) return@buildString
            require(ch in 32..126)
            append(ch.toChar())
        }
        error("Phản hồi vượt giới hạn")
    }

    fun sync(host: String, keyHex: String, frame: CounterFrame, port: Int = 8424) {
        require(validHost(host) && keyHex.length == 32)
        val key = bytes(keyHex)
        Socket().use { socket ->
            socket.soTimeout = 2200
            socket.connect(InetSocketAddress(host, port), 1800)
            val input = socket.getInputStream().buffered()
            val challenge = line(input)
            require(challenge.matches(Regex("[0-9a-f]{32}")))
            val iv = ByteArray(12).also(random::nextBytes)
            val payload = "SET|$challenge|${frame.fields()}".toByteArray(Charsets.US_ASCII)
            val packet = (iv + crypt(Cipher.ENCRYPT_MODE, key, iv, payload)).hex()
            socket.getOutputStream().write((packet + "\n").toByteArray(Charsets.US_ASCII))
            val reply = bytes(line(input))
            require(reply.size > 28)
            val ack = crypt(Cipher.DECRYPT_MODE, key, reply.copyOfRange(0,12), reply.copyOfRange(12,reply.size))
            require(ack.toString(Charsets.US_ASCII) == "ACK|$challenge|${iv.hex()}")
        }
    }
}
