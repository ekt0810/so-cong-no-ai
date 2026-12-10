package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.catalog.*
import com.example.doan24_thu7.data.*
import com.example.doan24_thu7.reports.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class FinalizationTest {
    private val day=LocalDate.of(2026,12,5)
    private class Store(var data:DebtSnapshot=DemoData.create(LocalDate.of(2026,12,5))):DebtRepository {
        var fail=false;override fun load()=data
        override fun save(data:DebtSnapshot) { if(fail) error("disk full");this.data=data }
    }
    private fun signed(store:DebtRepository=Store(),admin:Boolean=true)=DebtViewModel(store){day}.also {
        it.loginEmail=if(admin) "admin1@gmail.com" else "nv1@gmail.com";it.loginPassword="190305";it.login()
    }
    @Test fun cancellationKeepsOriginalReceiptAndReopensDebtExactlyOnce()=runBlocking {
        val store=Store();val vm=signed(store);val p=vm.payments.first();val old=vm.orders.first { it.id==p.orderId }
        assertTrue(vm.voidPayment(p.id,"Nhập nhầm khoản thu",vm.dataRevision))
        val voided=vm.payments.first { it.id==p.id }
        assertTrue(voided.isVoided);assertEquals(p.amount,voided.amount);assertEquals(p.paidOn,voided.paidOn);assertEquals(p.actor,voided.actor)
        assertEquals(old.paid-p.amount,vm.orders.first { it.id==p.orderId }.paid)
        assertFalse(vm.voidPayment(p.id,"Lặp lại yêu cầu",vm.dataRevision))
        assertEquals(1,vm.audit.count { it.action=="VOID_PAYMENT" })
        assertEquals(vm.payments.toList(),signed(store).payments.toList())
    }
    @Test fun staffCannotVoidOrImportCatalog()=runBlocking {
        val vm=signed(admin=false);val p=vm.payments.first()
        assertFalse(vm.voidPayment(p.id,"Nhập nhầm khoản thu",vm.dataRevision))
        assertFalse(vm.importProducts(CatalogCsv.parse(CatalogCsv.example),false,vm.dataRevision))
        assertFalse(vm.payments.any { it.isVoided });assertTrue(vm.products.isEmpty())
    }
    @Test fun cancellationRejectsStaleRevisionAndShortReason()=runBlocking {
        val vm=signed();val p=vm.payments.first();val before=vm.exportBackup()
        assertFalse(vm.voidPayment(p.id,"Lý do hợp lệ",vm.dataRevision-1))
        assertFalse(vm.voidPayment(p.id,"",vm.dataRevision));assertEquals(before,vm.exportBackup())
    }
    @Test fun failedWriteDoesNotCancelReceiptOrChangeDebt()=runBlocking {
        val store=Store();val vm=signed(store);val before=vm.exportBackup();store.fail=true
        assertFalse(vm.voidPayment(vm.payments.first().id,"Nhập nhầm khoản thu",vm.dataRevision));assertEquals(before,vm.exportBackup())
    }
    @Test fun schemaFourRetainsVoidMetadataAndVersionThreeLoadsWithoutIt()=runBlocking {
        val vm=signed();val id=vm.payments.first().id;vm.voidPayment(id,"Trùng chứng từ thu",vm.dataRevision)
        val json=vm.exportBackup();assertEquals(4,JSONObject(json).getInt("version"))
        assertTrue(SnapshotCodec.decode(json).payments.first { it.id==id }.isVoided)
        val old=JSONObject(SnapshotCodec.encode(DemoData.create(day))).put("version",3)
        val payments=old.getJSONArray("payments")
        for(i in 0 until payments.length()) listOf("voidedAt","voidedBy","voidReason").forEach { payments.getJSONObject(i).remove(it) }
        assertTrue(SnapshotCodec.decode(old.toString()).payments.none { it.isVoided })
    }
    @Test fun inconsistentVoidMetadataAndPaidTotalsAreRejected() {
        val data=DemoData.create(day);val first=data.payments.first()
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(payments=listOf(first.copy(voidReason="Không có ngày hủy"))+data.payments.drop(1))) }.isFailure)
        val voided=first.copy(voidedAt="2026-12-05T08:00:00Z",voidedBy="admin1@gmail.com",voidReason="Trùng chứng từ thu")
        assertTrue(runCatching { SnapshotCodec.encode(data.copy(payments=listOf(voided)+data.payments.drop(1))) }.isFailure)
    }
    @Test fun cancelledReceiptsDoNotInflateCreditHistoryOrCashReports()=runBlocking {
        val vm=signed();val p=vm.payments.first();vm.voidPayment(p.id,"Nhập sai phiếu thu",vm.dataRevision)
        val c=vm.customers.first { it.id==vm.orders.first { o->o.id==p.orderId }.customerId }
        assertEquals(CreditEngine.assess(c,vm.orders,vm.payments.filterNot { it.isVoided },day),CreditEngine.assess(c,vm.orders,vm.payments,day))
        val cash=LedgerAnalytics.cash(day.minusYears(5),day,vm.orders,vm.payments,vm.customers)
        assertFalse(cash.entries.any { it.id==p.id });assertEquals(1,cash.voidedCount)
        assertTrue(LedgerIndex(vm.orders,vm.payments).payments(c.id).none { it.isVoided })
    }
    @Test fun receiptAndCustomerStatementRespectScopeAndCancellation()=runBlocking {
        val vm=signed();val p=vm.payments.first();vm.voidPayment(p.id,"Trùng chứng từ thu",vm.dataRevision)
        val o=vm.orders.first { it.id==p.orderId };val c=vm.customers.first { it.id==o.customerId }
        val receipt=CustomerLedgerReports.receipt(vm.payments.first { it.id==p.id },o,c,"Cửa hàng")
        assertEquals("PHIẾU THU ĐÃ HỦY",receipt.title);assertTrue(receipt.rows.any { it.contains("Trùng chứng từ thu") })
        val statement=CustomerLedgerReports.statement(c,vm.orders,day)
        assertEquals(vm.orders.count { it.customerId==c.id },statement.rows.size)
        assertEquals(vm.debtOf(c.id),statement.rows.sumOf { it[5].toLong() })
    }
    @Test fun csvParsesBomQuotedCommaNewlineAndEscapedQuote() {
        val csv="\uFEFFsku,name,unit,unitPrice,aliases,active\r\nX1,\"Xi măng, loại \"\"A\"\"\",bao,90000,\"xi\nmang\",true\r\n"
        val p=CatalogCsv.parse(csv).single()
        assertEquals("Xi măng, loại \"A\"",p.name);assertEquals("xi\nmang",p.aliases);assertEquals(90000L,p.unitPrice)
    }
    @Test fun csvSupportsSemicolonAndInactiveFlags() {
        val p=CatalogCsv.parse("sku;name;unit;unitPrice;aliases;active\nX1;Xi măng;bao;90k;;0").single()
        assertFalse(p.active);assertEquals(90000L,p.unitPrice)
    }
    @Test fun csvRejectsAmbiguousBrokenDuplicateAndOversizeInputs() {
        val bad=listOf("name,sku\nA,B","sku,name,unit,unitPrice,aliases,active\nX1,\"chưa đóng",
            CatalogCsv.example+"\nXM01,Khác,bao,1000,,true",CatalogCsv.example.replace("90000","-1"),
            CatalogCsv.example.replace("true","maybe"),"x".repeat(CatalogCsv.MAX_BYTES+1))
        bad.forEach { assertTrue(runCatching { CatalogCsv.parse(it) }.isFailure) }
    }
    @Test fun importIsAtomicOnConflictsAndPreservesExistingIdsAndOrderPrices()=runBlocking {
        val vm=signed();val rows=CatalogCsv.parse(CatalogCsv.example);val orders=vm.orders.toList()
        assertTrue(vm.importProducts(rows,false,vm.dataRevision));val before=vm.exportBackup()
        assertFalse(vm.importProducts(rows,false,vm.dataRevision));assertEquals(before,vm.exportBackup())
        val revised=rows.map { it.copy(id="new-"+it.id,unitPrice=it.unitPrice+100) }
        assertTrue(vm.importProducts(revised,true,vm.dataRevision))
        assertEquals(rows.map { it.id },vm.products.map { it.id });assertEquals(orders,vm.orders.toList())
    }
    @Test fun importRejectsStalePreviewWithoutPartialChanges()=runBlocking {
        val vm=signed();val rows=CatalogCsv.parse(CatalogCsv.example);val revision=vm.dataRevision
        vm.saveProduct(rows.first())
        assertFalse(vm.importProducts(rows,true,revision));assertEquals(1,vm.products.size)
    }
    @Test fun recoveryRequiresAdminAndExplicitRecoveryRepository()=runBlocking {
        var saved=false
        val damaged=object:DebtRepository { override fun load():DebtSnapshot?=error("damaged");override fun save(data:DebtSnapshot) { saved=true } }
        val vm=signed(damaged);assertNotNull(vm.storageError)
        assertTrue(runCatching { vm.exportBackup() }.isFailure)
        assertFalse(vm.restoreBackup(SnapshotCodec.encode(DemoData.create(day))));assertFalse(saved)
    }
    @Test fun explicitRecoveryCanRestoreLockedLedgerAndClearError()=runBlocking {
        var restored:DebtSnapshot?=null
        val damaged=object:DebtRepository {
            override fun load():DebtSnapshot?=error("damaged")
            override fun save(data:DebtSnapshot) { error("normal save blocked") }
            override fun recover(data:DebtSnapshot) { restored=data }
        }
        val vm=signed(damaged);assertNotNull(vm.storageError)
        assertTrue(vm.restoreBackup(SnapshotCodec.encode(DemoData.create(day))));assertNotNull(restored)
        assertNull(vm.storageError);assertTrue(vm.orders.isNotEmpty());assertEquals("RESTORE_BACKUP",vm.audit.last().action)
    }
    @Test fun restoringPreviousSnapshotRejectsStaleRevision()=runBlocking {
        val vm=signed();val before=vm.exportBackup();val revision=vm.dataRevision
        vm.importProducts(CatalogCsv.parse(CatalogCsv.example),false,revision)
        assertFalse(vm.restoreBackup(before,revision));assertEquals(2,vm.products.size)
    }
    @Test fun voidingSettlementReactivatesDebtAlertAndChangesQrAmount()=runBlocking {
        val c=Customer("C","Khách thử","0900000000","",100000,true)
        val o=Order("O",c.id,c.name,c.phone,DebtDates.display(day.minusDays(1)),listOf(OrderItem("Hàng",1,1000)),1000,1000,1)
        val p=PaymentRecord("P","O",1000,DebtDates.display(day))
        val vm=signed(Store(DebtSnapshot(listOf(c),listOf(o),listOf(p))))
        assertFalse(vm.latestDeviceOutput().ledOn)
        vm.voidPayment("P","Nhập nhầm tất toán",vm.dataRevision)
        assertTrue(vm.latestDeviceOutput().ledOn);assertEquals(1000L,vm.debtOf("C"))
        assertEquals(1000L,vm.assess(c).outstanding)
    }
}
