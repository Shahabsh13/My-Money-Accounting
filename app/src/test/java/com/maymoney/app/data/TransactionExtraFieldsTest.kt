package com.maymoney.app.data

import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.TransactionExtras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionExtraFieldsTest {
    private fun extras(json: String?) = TransactionExtraFields.extras(transaction("expense", null, null).copy(extraJson = json))

    /** `isLoanTransaction || loanId != null || installmentId != null` (069/189). */
    @Test
    fun readsLoanAndPictureFields() {
        assertEquals(TransactionExtras.NONE, extras(null))
        assertEquals(TransactionExtras.NONE, extras("{bad"))
        assertTrue(extras("""{"loanId":0}""").loanLinked)
        assertEquals("0", extras("""{"loanId":0}""").loanId)
        assertTrue(extras("""{"installmentId":"a"}""").loanLinked)
        assertFalse(extras("""{"loanId":null,"isLoanTransaction":false}""").loanLinked)
        assertTrue(extras("""{"isLoanTransaction":1}""").loanLinked)
        val full = extras("""{"loanType":"purchase","loanName":"گوشی","picture":"🧾","icon":5}""")
        assertEquals("purchase", full.loanType)
        assertEquals("گوشی", full.loanName)
        assertEquals("🧾", full.picture)
        assertEquals(null, full.icon)
    }
}
