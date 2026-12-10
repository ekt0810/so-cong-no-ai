package com.example.doan24_thu7.ai

/** VietQR/NAPAS account transfer payload (EMVCo), generated locally; no customer upload. */
object VietQr {
    private fun tlv(id: String, value: String): String {
        require(value.toByteArray(Charsets.UTF_8).size <= 99)
        return id + value.toByteArray(Charsets.UTF_8).size.toString().padStart(2, '0') + value
    }
    fun payload(settings: BankSettings, amount: Long, reference: String): String {
        require(settings.validationError() == null) { settings.validationError() ?: "Invalid bank" }
        // Zero means an open amount QR for a customer who has no outstanding order yet.
        require(amount in 0..MoneyInput.MAX)
        val memo = normalizeText(reference).uppercase(java.util.Locale.ROOT)
            .replace(Regex("[^A-Z0-9 ]"), " ").replace(Regex(" +"), " ").trim().take(50)
        val account = tlv("00", settings.bankBin) + tlv("01", settings.accountNumber)
        val merchant = tlv("00", "A000000727") + tlv("01", account) + tlv("02", "QRIBFTTA")
        val body = tlv("00", "01") + tlv("01", if(amount == 0L) "11" else "12") + tlv("38", merchant) +
            tlv("53", "704") + (if(amount > 0) tlv("54", amount.toString()) else "") + tlv("58", "VN") +
            tlv("62", tlv("08", memo)) + "6304"
        return body + crc16(body)
    }
    fun crc16(value: String): String {
        var crc = 0xFFFF
        value.toByteArray(Charsets.UTF_8).forEach { byte ->
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return crc.toString(16).uppercase(java.util.Locale.ROOT).padStart(4, '0')
    }
}
