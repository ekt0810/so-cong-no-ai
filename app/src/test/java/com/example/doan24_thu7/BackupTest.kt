package com.example.doan24_thu7
import com.example.doan24_thu7.data.*
import com.example.doan24_thu7.ai.*
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class BackupTest {
    private fun vm(admin:Boolean=true)=DebtViewModel().also {
        it.loginEmail=if(admin)"admin1@gmail.com" else "nv1@gmail.com"
        it.loginPassword="190305";it.login()
    }
    @Test fun backupRestoresBalancesAndLedgerTogether() = runBlocking {
        val vm=vm();val original=vm.exportBackup();val before=vm.orders.toList()
        vm.openPayment(vm.orders.first { it.remaining>0 });vm.pay(true)
        assertNotEquals(before,vm.orders.toList())
        assertTrue(vm.restoreBackup(original));assertEquals(before,vm.orders.toList())
        assertEquals(SnapshotCodec.decode(original).payments,vm.payments.toList())
    }
    @Test fun invalidBackupCannotReplaceCurrentData() = runBlocking {
        val vm=vm();val before=vm.exportBackup()
        assertFalse(vm.restoreBackup("{\"version\":9000}"))
        assertEquals(before,vm.exportBackup())
    }
    @Test fun staffCannotRestoreOrResetDemo() = runBlocking {
        val admin=vm();val staff=vm(false)
        assertFalse(staff.restoreBackup(admin.exportBackup()));assertFalse(staff.resetDemo())
        assertThrows(IllegalStateException::class.java) { staff.exportBackup() }
        Unit
    }
    @Test fun resetDemoKeepsBankAndClearsOcr() = runBlocking {
        val vm=vm();val bank=BankSettings("970436","000000000","DEMO KHONG CHUYEN TIEN")
        vm.saveBank(bank);vm.parseOcr("Tong tien: 123")
        assertTrue(vm.resetDemo());assertEquals(bank,vm.bank);assertNull(vm.ocrDraft)
        assertTrue(vm.audit.any { it.action=="RESET_DEMO" })
    }
    @Test fun labelWithoutColonAndDecomposedVietnameseIsExtracted() = runBlocking {
        val text=java.text.Normalizer.normalize("Khách hàng Nguyễn Văn Hùng\nTổng tiền: 200000",java.text.Normalizer.Form.NFD)
        val parsed=InvoiceParser.parse(text)
        assertEquals("Nguyễn Văn Hùng",parsed.customerName)
    }
}
