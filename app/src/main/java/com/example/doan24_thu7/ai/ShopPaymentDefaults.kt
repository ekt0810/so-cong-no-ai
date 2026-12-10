package com.example.doan24_thu7.ai

/** Receiver supplied by the shop owner; decoded from their MB QR on 10/12/2026. */
object ShopPaymentDefaults {
    val bank = BankSettings("970422", "0946574655", "NGUYEN KIM TRUNG", "Cửa hàng")
    fun configureIfEmpty(current: BankSettings): BankSettings =
        if(current.bankBin.isBlank() && current.accountNumber.isBlank() && current.accountName.isBlank())
            bank.copy(shopName=current.shopName, template=current.template) else current
}
