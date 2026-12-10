package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InvoiceReviewTest {
    private fun vm()=DebtViewModel().also { it.loginEmail="admin1@gmail.com";it.loginPassword="190305";it.login() }
    private val identity="Khách hàng: Khách mới OCR\nSĐT: 0931104499\nĐịa chỉ: 12 Đường A\nCông ty: Cty khách\nMST: 0123456789\nEmail: khach@example.com\n"
    private val tail="\nTổng tiền: 170000\nĐã trả: 0\nHạn trả: 20/12/2026"
    @Test fun tableLayoutsKeepEveryValidItem() {
        val formats=listOf("Xi măng | 2 | 85000","1 | Xi măng | bao | 2 | 85.000 | 170.000","Xi măng 2 85000 170000","Xi măng;2;85000;170000",
            "STT | Tên hàng | ĐVT | Đơn giá | Số lượng | Thành tiền\n1 | Xi măng | bao | 85000 | 2 | 170000")
        formats.forEach { row -> val d=InvoiceParser.parse(identity+row+tail);assertEquals(row,1,d.items.size);assertEquals(row,"2",d.items.single().quantity);assertEquals(row,"85000",d.items.single().unitPrice) }
    }
    @Test fun malformedRowsAndWrappedNamesAreNeverDiscarded() {
        val d=InvoiceParser.parse(identity+"Xi măng | 2 | 85000\nGạch | ?? | 1000\nTên hàng xuống dòng\nkhông đọc được giá"+tail)
        assertEquals(1,d.items.size)
        for(text in listOf("Gạch","Tên hàng xuống dòng","không đọc được giá")) assertTrue(d.unresolvedLines.any { it.contains(text) })
    }
    @Test fun blankCellsCannotShiftPriceIntoQuantity() {
        for(row in listOf("Xi măng | | 85000 | 170000","Xi măng | 2 | | 170000")) {
            val d=InvoiceParser.parse(row);assertTrue(row,d.items.isEmpty());assertTrue(d.unresolvedLines.any { it.contains(row) })
        }
    }
    @Test fun blankSpacingDoesNotBecomeAnUnresolvedItem() {
        val d=InvoiceParser.parse("\n\nKhách hàng: A\n\nSĐT: 0931104499\n\nHàng | 2 | 85000\n\nTổng tiền: 170000\n")
        assertEquals(1,d.items.size);assertTrue(d.unresolvedLines.isEmpty())
    }
    @Test fun failedTableRowsAreRetainedEvenWhenTheirNameLooksLikeALabel() {
        val row="Khách sạn - vật tư | ?? | 85000"
        assertTrue(InvoiceParser.parse(row).unresolvedLines.any { it.contains(row) })
    }
    @Test fun identicalUnparsedRowsRemainSeparateReviewTasks() {
        val d=InvoiceParser.parse("Gạch chưa rõ giá\nGạch chưa rõ giá")
        assertEquals(2,d.unresolvedLines.size);assertEquals(2,d.unresolvedLines.toSet().size)
    }
    @Test fun totalOnlyNeverCreatesAnInventedItem() { assertTrue(InvoiceParser.parse("Tổng tiền: 100000").items.isEmpty()) }
    @Test fun buyerContactDoesNotUseShopPhone() {
        val d=InvoiceParser.parse("CỬA HÀNG A\nSĐT: 0900000000\n"+identity+"Xi măng | 2 | 85000"+tail)
        assertEquals("0931104499",d.phone);assertEquals("12 Đường A",d.address);assertEquals("0123456789",d.taxCode);assertEquals("khach@example.com",d.email)
    }
    @Test fun unresolvedRowsBlockCustomerAndOrderCreation()=runBlocking {
        val vm=vm();vm.parseOcr(identity+"Xi măng | 2 | 85000\nGạch chưa rõ giá"+tail);vm.ocrReviewed=true
        val people=vm.customers.size;val orders=vm.orders.size
        vm.applyReviewedOcr();assertEquals(people,vm.customers.size);assertEquals(orders,vm.orders.size);assertFalse(vm.ocrConfirmNew)
    }
    @Test fun newCustomerRequiresConfirmationThenOnlyCustomerIsSaved()=runBlocking {
        val vm=vm();vm.open(Screen.AI_REMINDER);vm.parseOcr(identity+"Xi măng | 2 | 85000"+tail);vm.ocrReviewed=true
        val people=vm.customers.size;val orders=vm.orders.size
        vm.applyReviewedOcr();assertTrue(vm.ocrConfirmNew);assertEquals(people,vm.customers.size)
        vm.applyReviewedOcr();assertEquals(people+1,vm.customers.size);assertEquals(orders,vm.orders.size);assertEquals(Screen.ORDER_FORM,vm.screen)
        assertEquals("12 Đường A",vm.orderCustomer()!!.address);assertEquals("Cty khách",vm.orderCustomer()!!.company)
        vm.saveOrder();assertEquals(orders,vm.orders.size)
        vm.orderReviewed=true;vm.saveOrder();assertEquals(orders+1,vm.orders.size)
    }
    @Test fun nameConflictWithMatchingPhoneRequiresExplicitSelection()=runBlocking {
        val vm=vm();val c=vm.customers.first();vm.parseOcr("Khách hàng: TÊN KHÁC\nSĐT: ${c.phone}\nHàng | 2 | 85000"+tail)
        assertEquals("",vm.ocrCustomerId);vm.ocrReviewed=true;vm.applyReviewedOcr();assertNotEquals(Screen.ORDER_FORM,vm.screen)
        vm.ocrCustomerId=c.id;vm.applyReviewedOcr();assertEquals(Screen.ORDER_FORM,vm.screen);assertEquals(c.id,vm.orderCustomerId)
    }
    @Test fun missingOrConflictingPhoneCannotCreateAProfile()=runBlocking {
        for(contact in listOf("", "SĐT: 0931104499\nĐiện thoại: 0931104488")) {
            val vm=vm();val people=vm.customers.size
            vm.parseOcr("Khách hàng: Khách chưa rõ\n$contact\nHàng | 2 | 85000"+tail)
            assertTrue(vm.ocrDraft!!.phone.isBlank());vm.ocrReviewed=true;vm.applyReviewedOcr()
            assertEquals(people,vm.customers.size);assertNotEquals(Screen.ORDER_FORM,vm.screen)
        }
    }
    @Test fun editingReviewInvalidatesBothConfirmations() {
        val vm=vm();vm.parseOcr(identity+"Xi măng | 2 | 85000"+tail);vm.ocrReviewed=true;vm.ocrConfirmNew=true
        vm.editOcr(vm.ocrDraft!!.copy(phone=""));assertFalse(vm.ocrReviewed);assertFalse(vm.ocrConfirmNew)
    }
}
