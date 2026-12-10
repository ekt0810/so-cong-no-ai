package com.example.doan24_thu7

enum class Role { ADMIN, STAFF }

enum class Screen {
    LOGIN, HOME, CASHBOOK, RECEIPT, SEARCH, CUSTOMERS, CUSTOMER_FORM, CUSTOMER_DEBT, CUSTOMER_QR,
    ORDERS, ORDER_FORM, PAYMENT, PAYMENT_DONE,
    ALERTS, ALERT_DETAIL,
    DEVICE, DEVICE_OFFLINE,
    STATS, AI_SCORING, AI_REMINDER, AI_TODAY
}

data class Account(val email: String, val password: String, val name: String, val role: Role)
data class Customer(val id: String, val name: String, val phone: String, val address: String, val creditLimit: Long, val iotAlert: Boolean)
data class OrderItem(val name: String, val qty: Int, val unitPrice: Long)
data class Order(
    val id: String, val customerId: String, val customerName: String, val customerPhone: String,
    val dueDate: String, val items: List<OrderItem>, val total: Long, val paid: Long, val daysOverdue: Int
) {
    val remaining: Long get() = (total - paid).coerceAtLeast(0L)
}
data class DeviceState(
    val name: String = "ESP32-QUAY-01",
    val ssid: String = "CuaHang_VLXD_5G",
    val ip: String = "192.168.1.145",
    val online: Boolean = true,
    val lastSync: String = "14:22",
    val quietHours: String = "21:00 – 07:00",
    val buzzerSnoozed: Boolean = false,
    val pending: List<String> = listOf("Tất toán #ĐH-2026-076", "Bật LED vàng #ĐH-2026-106")
)

