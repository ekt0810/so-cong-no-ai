package com.example.doan24_thu7

import com.example.doan24_thu7.ai.*
import org.junit.Assert.*
import org.junit.Test

class InvoiceChecksTest {
    private val line=DraftLine("Hạt điều","2","10000")
    private val draft=OcrDraft("gốc",items=listOf(line),total=20000L)
    @Test fun cleanInvoiceNeedsNoExtraWarning() = assertTrue(InvoiceChecks.review(draft).isEmpty())
    @Test fun duplicateRemainsEditableAndKeepsPositions() {
        val d=draft.copy(items=listOf(line,line.copy(name="HAT  DIEU")),total=40000L)
        assertTrue(InvoiceChecks.review(d).single().contains("2 giống dòng 1"))
        assertEquals(2,d.items.size)
    }
    @Test fun underAndOverAreDifferent() {
        assertTrue(InvoiceChecks.review(draft.copy(total=30000)).single().contains("thiếu 10.000"))
        assertTrue(InvoiceChecks.review(draft.copy(total=15000)).single().contains("thừa 5.000"))
    }
    @Test fun invalidRowsDoNotInventAValidSum() {
        val warnings=InvoiceChecks.review(draft.copy(items=listOf(line.copy(quantity=""))))
        assertTrue(warnings.single().contains("Dòng 1"))
    }
    @Test fun largeInputsAndExcessAdvanceAreFlagged() {
        assertTrue(InvoiceChecks.review(draft.copy(items=List(51){line})).isNotEmpty())
        assertTrue(InvoiceChecks.review(draft.copy(prepaid=20001)).single().contains("trả trước"))
    }
}
