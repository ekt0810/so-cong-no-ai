package com.example.doan24_thu7.ai

import com.example.doan24_thu7.Customer
import com.example.doan24_thu7.Order
import com.example.doan24_thu7.vnd
import java.net.URLEncoder
import java.time.LocalDate

object ReminderComposer {
    fun reference(customer: Customer) = ("THU NO " + customer.id).replace(Regex("[^A-Za-z0-9 ]"), " ").take(50)
    fun quickLink(settings: BankSettings, amount: Long, reference: String): String {
        require(settings.validationError() == null) { settings.validationError() ?: "Cấu hình chưa đủ" }
        require(amount in 1..MoneyInput.MAX)
        fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        return "https://img.vietqr.io/image/${settings.bankBin}-${settings.accountNumber}-${settings.template}.svg" +
            "?amount=$amount&addInfo=${enc(reference)}&accountName=${enc(settings.accountName)}"
    }
    fun compose(customer: Customer, orders: List<Order>, settings: BankSettings,
                tone: ReminderTone, today: LocalDate = DebtDates.today()): String {
        val pending = orders.filter { it.customerId == customer.id && it.remaining > 0 }
        if (pending.isEmpty()) return "Anh/chị ${customer.name} hiện không còn dư nợ tại ${settings.shopName}. Cảm ơn anh/chị!"
        val debt = pending.sumOf { it.remaining }
        val overdue = pending.filter { DebtDates.overdue(it.dueDate, today) > 0 }
        val firstDue = pending.mapNotNull { DebtDates.parse(it.dueDate) }.minOrNull()
        val greeting = when (tone) {
            ReminderTone.FRIENDLY -> "Chào anh/chị ${customer.name},"
            ReminderTone.FORMAL -> "Kính gửi anh/chị ${customer.name},"
            ReminderTone.FIRM -> "Anh/chị ${customer.name} thân mến,"
        }
        val detail = if (overdue.isNotEmpty()) "trong đó ${vnd(overdue.sumOf { it.remaining })} đã quá hạn."
            else "hạn thanh toán gần nhất ${firstDue?.let(DebtDates::display) ?: "cần đối chiếu"}."
        val request = when (tone) {
            ReminderTone.FRIENDLY -> "Anh/chị vui lòng sắp xếp thanh toán và báo lại cửa hàng nhé."
            ReminderTone.FORMAL -> "Kính mong anh/chị thanh toán đúng hạn hoặc liên hệ cửa hàng để đối chiếu."
            ReminderTone.FIRM -> "Vui lòng phản hồi ngày dự kiến thanh toán để cửa hàng cập nhật sổ nợ."
        }
        val bank = if (settings.validationError() == null) {
            "\nChuyển khoản: ${settings.accountName} · ${settings.accountNumber} · BIN ${settings.bankBin}." +
            "\nNội dung: ${reference(customer)}\nVietQR: ${quickLink(settings, debt, reference(customer))}"
        } else ""
        return "$greeting\n${settings.shopName} xin nhắc khoản còn lại ${vnd(debt)} của ${pending.size} đơn; $detail\n$request$bank\nNếu đã thanh toán, vui lòng bỏ qua và gửi thông tin để đối chiếu. Cảm ơn anh/chị!"
    }
}
