package com.example.doan24_thu7.data

import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.*
import java.time.LocalDate

/** All records in this fixture are fictional and labelled as demonstration data in the UI. */
object DemoData {
    fun create(today: LocalDate = DebtDates.today()): DebtSnapshot {
        val customers = listOf(
            Customer("KH-014", "Nguyễn Văn Hùng", "0908412889", "142 Lê Văn Khương, Q.12",15_000_000,true),
            Customer("KH-008", "Trần Thị Mai", "0913225104", "56 Quang Trung, Gò Vấp",12_000_000,true),
            Customer("KH-019", "Đặng Quốc Bảo", "0918776554", "88 Nguyễn Ảnh Thủ, Q.12",15_000_000,true),
            Customer("KH-021", "Lê Hoàng Nam", "0987654321", "210 Cộng Hòa, Tân Bình",20_000_000,true),
            Customer("KH-005", "Phạm Minh Tuấn", "0932118900", "19 Võ Văn Ngân, Thủ Đức",30_000_000,true)
        )
        val assignedCustomers = customers.mapIndexed { i,c -> c.copy(
            assignedTo=listOf("admin1@gmail.com","admin2@gmail.com","nv1@gmail.com","nv2@gmail.com","")[i],
            company="Công ty demo ${i+1}", companyAddress=c.address, note="Hồ sơ minh họa, không phải thông tin công ty thật.") }
        val orders = mutableListOf<Order>()
        val payments = mutableListOf<PaymentRecord>()
        val delays = listOf(listOf(12,18,25,8,15,5), listOf(0,0,3,0,0,1), listOf(0,8,0,6), listOf(0,0,0,0,0,0), listOf(0,0,0,0,0,0,0,0))
        customers.forEachIndexed { index, c ->
            delays[index].forEachIndexed { i, delay ->
                val id = "DEMO-${c.id}-$i"
                val due = today.minusDays(88L - i * 8L)
                val total = 2_000_000L + index * 600_000L
                orders += Order(id,c.id,c.name,c.phone,DebtDates.display(due),
                    listOf(OrderItem("Đơn lịch sử minh họa",1,total)),total,total,DebtDates.overdue(DebtDates.display(due),today))
                payments += PaymentRecord("PAY-$id",id,total,DebtDates.display(due.plusDays(delay.toLong())),"Dữ liệu minh họa","demo")
            }
            if (index < 4) {
                val id = "DH-DEMO-${index+1}"
                val due = today.plusDays(listOf(-12L,0L,-3L,5L)[index])
                val total = listOf(10_000_000L,6_200_000L,5_000_000L,8_400_000L)[index]
                val paid = listOf(1_500_000L,2_000_000L,1_250_000L,3_000_000L)[index]
                orders.add(0,Order(id,c.id,c.name,c.phone,DebtDates.display(due),
                    listOf(OrderItem("Vật tư xây dựng minh họa",1,total)),total,paid,DebtDates.overdue(DebtDates.display(due),today)))
                payments += PaymentRecord("PAY-$id",id,paid,DebtDates.display(today.minusDays(15)),"Trả trước minh họa","demo")
            }
        }
        return DebtSnapshot(assignedCustomers,orders.map { it.copy(createdOn=DebtDates.display(DebtDates.parse(it.dueDate)!!.minusDays(20))) },payments,demo=true)
    }
}
