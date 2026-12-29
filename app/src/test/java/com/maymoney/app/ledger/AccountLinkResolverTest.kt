package com.maymoney.app.ledger

import com.maymoney.app.domain.model.AccountLinkField
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef
import com.maymoney.app.domain.usecase.ledger.AccountLinkResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B155 — قاعدهٔ خالص «نام سرفصل ⇒ شناسه». WebView سند را فقط با نام به سرفصل وصل می‌کند (تغییر نام پیوند را می‌شکند، نام تکراری
 * قاطی می‌کند)؛ Native شناسه را کنار نام نگه می‌دارد و نام تکراری میان گروه‌ها را با فیلد و نوع سند جدا می‌کند.
 */
class AccountLinkResolverTest {
    /** «مسکن» و «خودرو» مثل ۱۹۸ سرفصل پیش‌فرض در هزینه/درآمد/دارایی تکراری‌اند؛ «اسناد دریافتنی» مثل پشتیبان پارمیس در یک گروه دوبار. */
    private val targets = listOf(
        AccountLinkTarget("8", "مسکن", "expense"),
        AccountLinkTarget("101", "مسکن", "income"),
        AccountLinkTarget("131", "مسکن", "asset"),
        AccountLinkTarget("160", "ملت", "bank"),
        AccountLinkTarget("170", "صندوق", "cash"),
        AccountLinkTarget("180", "علی", "person"),
        AccountLinkTarget("147", "اسناد دریافتنی", "asset"),
        AccountLinkTarget("202", "اسناد دریافتنی", "asset"),
        AccountLinkTarget(null, "بی‌شناسه", "bank"),
        AccountLinkTarget("300", "شناسه تکراری الف", "bank"),
        AccountLinkTarget("300", "شناسه تکراری ب", "bank"),
        AccountLinkTarget("40", "Fee Bank", "expense"),
    )
    private val resolver = AccountLinkResolver(targets)

    @Test
    fun uniqueNamesLinkByNameKeyLikeTheLedger() {
        assertEquals("160", resolver.resolve("ملت", null, AccountLinkField.ACCOUNT, "expense"))
        assertEquals("160", resolver.resolve("  ملت ", null, AccountLinkField.CATEGORY, "income"))
        assertEquals("40", resolver.resolve("fee bank", null, AccountLinkField.FEE_ACCOUNT, "expense"))
    }

    @Test
    fun duplicateNamesAcrossGroupsAreResolvedByTheDocumentContext() {
        assertEquals("8", resolver.resolve("مسکن", null, AccountLinkField.CATEGORY, "expense"))
        assertEquals("101", resolver.resolve("مسکن", null, AccountLinkField.CATEGORY, "income"))
        assertEquals("131", resolver.resolve("مسکن", null, AccountLinkField.ACCOUNT, "expense"))
        assertEquals("131", resolver.resolve("مسکن", null, AccountLinkField.DESTINATION, "transfer"))
        assertEquals("8", resolver.resolve("مسکن", null, AccountLinkField.DESTINATION_LEG, "expense"))
        assertEquals("101", resolver.resolve("مسکن", null, AccountLinkField.SOURCE_LEG, "income"))
        assertEquals("131", resolver.resolve("مسکن", null, AccountLinkField.SOURCE_LEG, "expense"))
    }

    @Test
    fun stillAmbiguousNamesKeepNoIdAndFallBackToTheName() {
        val (id, status) = resolver.match("اسناد دریافتنی", null, AccountLinkField.ACCOUNT, "income")
        assertNull(id)
        assertEquals(AccountLinkResolver.Status.AMBIGUOUS, status)
        assertEquals(AccountLinkResolver.Status.AMBIGUOUS, resolver.match("بی‌شناسه", null, AccountLinkField.ACCOUNT, "income").second)
        assertEquals(AccountLinkResolver.Status.AMBIGUOUS, resolver.match("شناسه تکراری الف", null, AccountLinkField.ACCOUNT, "income").second)
        assertEquals(AccountLinkResolver.Status.UNMATCHED, resolver.match("پرداخت مرکب", null, AccountLinkField.CATEGORY, "expense").second)
        assertEquals(AccountLinkResolver.Status.EMPTY, resolver.match("  ", null, AccountLinkField.CATEGORY, "expense").second)
        assertFalse(resolver.isLinkable("300"))
        assertFalse(resolver.isLinkable(null))
        assertTrue(resolver.isLinkable("147"))
    }

    @Test
    fun anExistingLinkIsKeptWhileItsAccountStillHasTheName() {
        // سند پیش‌تر به 147 پیوند خورده؛ افزودن 202 هم‌نام پیوند را گم نمی‌کند.
        assertEquals("147", resolver.resolve("اسناد دریافتنی", "147", AccountLinkField.ACCOUNT, "income"))
        // شناسهٔ کهنه (سرفصلش نام دیگری دارد) دوباره از نام سنجیده می‌شود.
        assertEquals("160", resolver.resolve("ملت", "170", AccountLinkField.ACCOUNT, "income"))
        // شناسهٔ ناموجود ⇒ از نام.
        assertEquals("160", resolver.resolve("ملت", "999", AccountLinkField.ACCOUNT, "income"))
    }

    @Test
    fun relinkReturnsOnlyChangedRowsAndCountsEveryName() {
        val docs = listOf(
            DocumentAccountRefs(1, "expense", false, "ملت", null, "مسکن", null, null, null, null, null, null, null),
            DocumentAccountRefs(2, "income", true, "صندوق", null, "مسکن", null, "ملت", "170", null, "101", null, "160"),
            DocumentAccountRefs(3, "income", false, "اسناد دریافتنی", null, "علی", null, "ملت", null, null, null, null, null),
            DocumentAccountRefs(4, "expense", false, "ملت", "ملت + صندوق", "پرداخت مرکب", null, null, null, null, null, null, null),
        )
        val legs = listOf(
            LegAccountRef(10, "source", "expense", "ملت", null),
            LegAccountRef(11, "destination", "expense", "مسکن", null),
            LegAccountRef(12, "destination", "expense", "مسکن", "8"),
        )
        val plan = resolver.relink(docs, legs)
        assertEquals(listOf(1L, 3L, 4L), plan.documents.map { it.rowId })
        assertEquals("160", plan.documents[0].accountId)
        assertEquals("8", plan.documents[0].categoryId)
        // سند ۳: «اسناد دریافتنی» مبهم ⇒ null؛ linkedBank بی شیء چک پیوند نمی‌خورد.
        assertNull(plan.documents[1].accountId)
        assertEquals("180", plan.documents[1].categoryId)
        assertNull(plan.documents[1].checkLinkedBankId)
        assertEquals(listOf(10L, 11L), plan.legs.map { it.rowId })
        assertEquals("8", plan.legs[1].accountId)
        // نام‌ها: سند۱ ۲ پیوند؛ سند۲ ۳ پیوند؛ سند۳ ۱ مبهم + ۱ پیوند (linkedBank بی چک شمرده نمی‌شود)؛ سند۴ ۱ پیوند + ۲ بی سرفصل؛ اقلام ۳ پیوند.
        assertEquals(10, plan.counts.linked)
        assertEquals(1, plan.counts.ambiguous)
        assertEquals(2, plan.counts.unmatched)
        assertEquals(listOf("اسناد دریافتنی"), plan.counts.ambiguousNames)
    }
}
