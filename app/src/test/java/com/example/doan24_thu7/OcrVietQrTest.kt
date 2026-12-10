package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class OcrVietQrTest {
    private fun vm()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private fun fields(payload:String):Map<String,String> {
        val result=linkedMapOf<String,String>();var i=0
        while(i<payload.length) { val length=payload.substring(i+2,i+4).toInt();result[payload.substring(i,i+2)]=payload.substring(i+4,i+4+length);i+=4+length }
        return result
    }
    @Test fun suppliedMbQrAndGeneratedQrHaveSameReceiverAndValidCrc() {
        val original="00020101021138540010A00000072701240006970422011009465746550208QRIBFTTA53037045802VN6304a623"
        assertEquals(original.takeLast(4).uppercase(),VietQr.crc16(original.dropLast(4)))
        val qr=VietQr.payload(ShopPaymentDefaults.bank,125000,"THU NO KH 123")
        assertEquals(fields(original)["38"],fields(qr)["38"])
        assertEquals("125000",fields(qr)["54"])
        assertEquals("12",fields(qr)["01"])
        assertEquals(VietQr.crc16(qr.dropLast(4)),qr.takeLast(4))
    }
    @Test fun newCustomersGetOpenAmountQrWithDistinctReferences() {
        val a=Customer("KH-A","A","0900000001","",1000,false)
        val b=a.copy(id="KH-B")
        val one=VietQr.payload(ShopPaymentDefaults.bank,0,ReminderComposer.reference(a))
        val two=VietQr.payload(ShopPaymentDefaults.bank,0,ReminderComposer.reference(b))
        assertEquals("11",fields(one)["01"]);assertFalse(fields(one).containsKey("54"))
        assertNotEquals(fields(one)["62"],fields(two)["62"])
        assertEquals(fields(one)["38"],fields(two)["38"])
    }
    @Test fun setupPreservesExistingOrPartiallyEnteredBank() {
        assertEquals(ShopPaymentDefaults.bank,ShopPaymentDefaults.configureIfEmpty(BankSettings()))
        val bank=BankSettings("970436","123456789","EXISTING")
        assertEquals(bank,ShopPaymentDefaults.configureIfEmpty(bank))
        val partial=BankSettings(accountNumber="123")
        assertEquals(partial,ShopPaymentDefaults.configureIfEmpty(partial))
    }
    @Test fun parsesNumberedAndUnitColumnsAndPlainRowsWithoutInventingQuantity() {
        val draft=InvoiceParser.parse("1 | Xi măng PC40 | bao | 2 | 85.000 | 170.000\nGạch ống 10 1.200 12.000\nTổng tiền: 182.000")
        assertEquals(2,draft.items.size)
        assertEquals(DraftLine("Xi măng PC40","2","85000"),draft.items[0])
        assertEquals(DraftLine("Gạch ống","10","1200"),draft.items[1])
        assertFalse(draft.warnings.any { it.contains("không bằng") })
        assertTrue(InvoiceParser.parse("Xi măng 2 bao không rõ giá").items.isEmpty())
    }
    @Test fun reconstructsColumnsInReadingOrderForRealOcr() {
        val text=OcrLayout.text(listOf(OcrCell("85000",800f,101f,30f),OcrCell("Xi măng",10f,100f,32f),OcrCell("2",600f,103f,30f),OcrCell("Tổng tiền:",10f,200f,30f),OcrCell("170000",800f,201f,30f)))
        val draft=InvoiceParser.parse(text)
        assertEquals(DraftLine("Xi măng","2","85000"),draft.items.single())
        assertEquals(170000L,draft.total)
    }
    @Test fun addingCustomerFromOcrReturnsToReviewAndRequiresBothConfirmations()=runBlocking {
        val vm=vm();vm.reminderTab=1;vm.open(Screen.AI_REMINDER)
        vm.parseOcr("Khách hàng: Khách OCR mới\nSĐT: 0912345678\nXi măng | 2 | 85000\nTổng tiền: 170000\nĐã trả: 0\nHạn trả: 20/12/2026")
        val before=vm.orders.size
        vm.openCustomerFromOcr();assertEquals("Khách OCR mới",vm.custName)
        vm.saveCustomer();assertEquals(Screen.AI_REMINDER,vm.screen)
        assertEquals("0912345678",vm.customers.first { it.id==vm.ocrCustomerId }.phone)
        vm.applyReviewedOcr();assertEquals(Screen.AI_REMINDER,vm.screen)
        vm.ocrReviewed=true;vm.applyReviewedOcr();assertEquals(Screen.ORDER_FORM,vm.screen)
        vm.saveOrder();assertEquals(before,vm.orders.size)
        vm.orderReviewed=true;vm.saveOrder();assertEquals(before+1,vm.orders.size)
        assertEquals(170000L,vm.orders.first().total)
    }
    @Test fun normalNewCustomerOpensProfileReadyForQr()=runBlocking {
        val vm=vm();vm.openNewCustomer();vm.custName="Khách mới";vm.custPhone="0931104400"
        vm.saveCustomer();assertEquals(Screen.CUSTOMER_DEBT,vm.screen)
        vm.openCustomerQr(vm.selectedCustomerId);assertEquals(Screen.CUSTOMER_QR,vm.screen)
        assertEquals(0L,vm.debtOf(vm.selectedCustomerId))
    }
}
