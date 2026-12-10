package com.example.doan24_thu7.data

import com.example.doan24_thu7.catalog.Product
import android.content.Context
import android.util.AtomicFile
import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DebtSnapshot(val customers: List<Customer>, val orders: List<Order>,
    val payments: List<PaymentRecord>, val bank: BankSettings = BankSettings(),
    val audit: List<AuditEntry> = emptyList(), val demo: Boolean = false,
    val deviceConfig: DeviceConfig = DeviceConfig(), val products:List<Product> = emptyList())

interface DebtRepository {
    fun load(): DebtSnapshot?
    fun save(data: DebtSnapshot)
    fun previous(): DebtSnapshot? = null
    fun recover(data: DebtSnapshot) { error("Kho dữ liệu không hỗ trợ phục hồi an toàn") }
}

/** One atomic private file: order balance and ledger are committed together. */
object SnapshotCodec {
    const val MAX_BYTES=20_000_000
    private fun JSONObject.whole(key:String):Long = get(key).toString().toLongOrNull() ?: error("Số nguyên không hợp lệ: $key")
    private fun <T> JSONArray.mapRows(block: (JSONObject) -> T) = (0 until length()).map { block(getJSONObject(it)) }
    private fun objects(list: List<JSONObject>) = JSONArray().apply { list.forEach { put(it) } }
    fun encode(s: DebtSnapshot): String = JSONObject().apply {
        LedgerValidator.validate(s)
        require(s.customers.size<=5000 && s.orders.size<=20000 && s.payments.size<=50000 && s.orders.all { it.items.size in 1..50 }) {
            "Vượt giới hạn lưu trữ cục bộ; xuất dữ liệu và chuyển sang cơ sở dữ liệu máy chủ."
        }
        put("version", 4); put("demo", s.demo)
        put("products",objects(s.products.map { x -> JSONObject().apply {
            put("id",x.id);put("sku",x.sku);put("name",x.name);put("unit",x.unit);put("unitPrice",x.unitPrice);put("active",x.active);put("aliases",x.aliases)
        }}))
        put("deviceConfig", JSONObject().apply {
            put("ssid",s.deviceConfig.ssid); put("ip",s.deviceConfig.ip); put("quietHours",s.deviceConfig.quietHours)
        })
        put("customers", objects(s.customers.map { c -> JSONObject().apply {
            put("id",c.id); put("name",c.name); put("phone",c.phone); put("address",c.address)
            put("creditLimit",c.creditLimit); put("iotAlert",c.iotAlert)
            put("company",c.company); put("taxCode",c.taxCode); put("email",c.email)
            put("companyAddress",c.companyAddress); put("note",c.note); put("assignedTo",c.assignedTo)
        }}))
        put("orders", objects(s.orders.map { o -> JSONObject().apply {
            put("id",o.id); put("customerId",o.customerId); put("customerName",o.customerName)
            put("createdOn",o.createdOn ?: JSONObject.NULL)
            put("customerPhone",o.customerPhone); put("dueDate",o.dueDate); put("total",o.total); put("paid",o.paid)
            put("items", objects(o.items.map { i -> JSONObject().apply { put("name",i.name); put("qty",i.qty); put("unitPrice",i.unitPrice) } }))
        }}))
        put("payments", objects(s.payments.map { p -> JSONObject().apply {
            put("id",p.id); put("orderId",p.orderId); put("amount",p.amount); put("paidOn",p.paidOn ?: JSONObject.NULL)
            put("note",p.note); put("actor",p.actor)
            put("voidedAt",p.voidedAt);put("voidedBy",p.voidedBy);put("voidReason",p.voidReason)
        }}))
        put("bank", JSONObject().apply {
            put("bankBin",s.bank.bankBin); put("accountNumber",s.bank.accountNumber)
            put("accountName",s.bank.accountName); put("shopName",s.bank.shopName); put("template",s.bank.template)
        })
        put("audit", objects(s.audit.map { a -> JSONObject().apply {
            put("at",a.at); put("actor",a.actor); put("action",a.action); put("detail",a.detail)
        }}))
    }.toString(2)

    fun decode(text: String): DebtSnapshot {
        require(text.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        val j = JSONObject(text)
        require(j.getJSONArray("customers").length()<=5000 && j.getJSONArray("orders").length()<=20000 && j.getJSONArray("payments").length()<=50000)
        require(j.whole("version") in 1L..4L) { "Phiên bản dữ liệu chưa được hỗ trợ" }
        val customers = j.getJSONArray("customers").mapRows {
            Customer(it.getString("id"),it.getString("name"),it.getString("phone"),it.getString("address"),
                it.whole("creditLimit"),it.getBoolean("iotAlert"),
                it.optString("company"),it.optString("taxCode"),it.optString("email"),
                it.optString("companyAddress"),it.optString("note"),it.optString("assignedTo"))
        }
        val orders = j.getJSONArray("orders").mapRows { o ->
            val due = o.getString("dueDate")
            require(DebtDates.parse(due) != null)
            Order(o.getString("id"),o.getString("customerId"),o.getString("customerName"),o.getString("customerPhone"),due,
                o.getJSONArray("items").mapRows { OrderItem(it.getString("name"),Math.toIntExact(it.whole("qty")),it.whole("unitPrice")) },
                o.whole("total"),o.whole("paid"),DebtDates.overdue(due),
                if(o.isNull("createdOn")) null else o.getString("createdOn"))
        }
        val payments = j.getJSONArray("payments").mapRows {
            PaymentRecord(it.getString("id"),it.getString("orderId"),it.whole("amount"),
                if (it.isNull("paidOn")) null else it.getString("paidOn"),it.optString("note"),it.optString("actor"),
                it.optString("voidedAt"),it.optString("voidedBy"),it.optString("voidReason"))
        }
        val bank = j.getJSONObject("bank").let { BankSettings(it.optString("bankBin"),it.optString("accountNumber"),
            it.optString("accountName"),it.optString("shopName", "Cửa hàng"),it.optString("template","compact2")) }
        val audit = (j.optJSONArray("audit") ?: JSONArray()).mapRows {
            AuditEntry(it.getString("at"),it.getString("actor"),it.getString("action"),it.getString("detail"))
        }
        require(customers.map { it.id }.distinct().size == customers.size)
        require(orders.map { it.id }.distinct().size == orders.size)
        require(payments.map { it.id }.distinct().size == payments.size)
        require(customers.all { it.creditLimit in 0..MoneyInput.MAX &&
            listOf(it.name,it.phone,it.address,it.company,it.taxCode,it.email,it.companyAddress,it.note,it.assignedTo).all { field -> field.length<=2000 } })
        require(orders.all { it.createdOn==null || DebtDates.parse(it.createdOn)!=null })
        val customerIds=customers.map { it.id }.toSet()
        val orderIds=orders.map { it.id }.toSet()
        val paidByOrder=payments.filterNot { it.isVoided }.groupBy { it.orderId }.mapValues { (_,rows)->rows.sumOf { it.amount } }
        require(orders.all { o -> o.total in 1..MoneyInput.MAX && o.paid in 0..o.total &&
            o.customerId in customerIds && o.items.size in 1..50 && o.items.all { it.qty in 1..100000 && it.unitPrice in 1..MoneyInput.MAX } &&
            o.items.sumOf { it.qty * it.unitPrice } == o.total && (paidByOrder[o.id] ?: 0L) == o.paid })
        require(payments.all { p -> p.amount in 1..MoneyInput.MAX && p.orderId in orderIds && (p.paidOn == null || DebtDates.parse(p.paidOn) != null) })
        val config = j.optJSONObject("deviceConfig")?.let {
            DeviceConfig(it.getString("ssid"),it.getString("ip"),it.getString("quietHours"))
        } ?: DeviceConfig()
        require(config.validationError()==null)
        val products=(j.optJSONArray("products") ?: JSONArray()).mapRows {
            Product(it.getString("id"),it.getString("sku"),it.getString("name"),it.getString("unit"),it.whole("unitPrice"),it.optBoolean("active",true),it.optString("aliases"))
        }
        return DebtSnapshot(customers,orders,payments,bank,audit,j.optBoolean("demo"),config,products).also(LedgerValidator::validate)
    }
}
