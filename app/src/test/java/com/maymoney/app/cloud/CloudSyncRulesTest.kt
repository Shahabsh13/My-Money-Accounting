package com.maymoney.app.cloud

import com.maymoney.app.domain.model.CloudBackupFile
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.usecase.cloud.CloudSyncRules
import com.maymoney.app.domain.usecase.cloud.Debouncer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N20: نگه‌داری ۱۰ نسخهٔ ابری، صف تغییرها، تأخیر فزاینده و debounce بارگذاری خودکار. */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncRulesTest {
    private fun file(i: Int) = CloudBackupFile("id$i", "MyMoney_1405-10-${(i % 28 + 1).toString().padStart(2, '0')}_10-${(i % 60).toString().padStart(2, '0')}.json", 1_000L * i, 10)

    @Test
    fun cloudKeepsOnlyTheTenNewest() {
        val files = (1..14).map(::file).shuffled() + CloudBackupFile("foreign", "notes.txt", 99_999L, 1)
        val victims = CloudSyncRules.retentionVictims(files)
        assertEquals(listOf("id4", "id3", "id2", "id1"), victims.map { it.id })
        assertEquals(10, CloudSyncRules.KEEP)
        assertTrue(CloudSyncRules.retentionVictims((1..10).map(::file)).isEmpty())
        assertEquals("id14", CloudSyncRules.latest(files)?.id) // فایل ناشناس هرگز «آخرین پشتیبان» نیست و حذف نمی‌شود
        assertNull(CloudSyncRules.latest(listOf(CloudBackupFile("x", "x.json", 5, 1))))
    }

    @Test
    fun queueMarksAreMonotonicAndPendingUntilSynced() {
        assertEquals(1_000L, CloudSyncRules.nextChangeMark(null, 1_000L))
        assertEquals(1_001L, CloudSyncRules.nextChangeMark(1_000L, 1_000L))
        assertEquals(5_001L, CloudSyncRules.nextChangeMark(5_000L, 1_000L)) // ساعت عقب رفته
        assertFalse(CloudSyncRules.isPending(null, null))
        assertTrue(CloudSyncRules.isPending(5L, null))
        assertTrue(CloudSyncRules.isPending(6L, 5L))
        assertFalse(CloudSyncRules.isPending(5L, 5L))
    }

    @Test
    fun backoffDoublesUpToAnHourAndOnlyNetworkErrorsRetry() {
        assertEquals(30_000L, CloudSyncRules.backoffMs(0))
        assertEquals(60_000L, CloudSyncRules.backoffMs(1))
        assertEquals(240_000L, CloudSyncRules.backoffMs(3))
        assertEquals(3_600_000L, CloudSyncRules.backoffMs(8))
        assertEquals(3_600_000L, CloudSyncRules.backoffMs(500))
        assertTrue(CloudSyncRules.shouldRetry(CloudSyncOutcome.NETWORK_ERROR))
        for (o in CloudSyncOutcome.values().filter { it != CloudSyncOutcome.NETWORK_ERROR }) assertFalse(o.name, CloudSyncRules.shouldRetry(o))
        assertEquals(CloudSyncRules.PASSPHRASE_SHORT, CloudSyncRules.passphraseError("short"))
        assertNull(CloudSyncRules.passphraseError("twelve-chars"))
        assertEquals(CloudSyncOutcome.NEEDS_SIGN_IN, CloudSyncRules.outcomeFrom("NEEDS_SIGN_IN"))
        assertNull(CloudSyncRules.outcomeFrom("bogus"))
    }

    @Test
    fun debouncerRunsOnceAfterTheLastChange() = runTest {
        var runs = 0
        val d = Debouncer(this, CloudSyncRules.DEBOUNCE_MS) { runs++ }
        d.trigger()
        advanceTimeBy(3_000)
        d.trigger()
        advanceTimeBy(3_000)
        d.trigger()
        advanceTimeBy(3_999)
        runCurrent()
        assertEquals(0, runs)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, runs)
        d.trigger()
        d.cancel()
        advanceTimeBy(10_000)
        runCurrent()
        assertEquals(1, runs)
    }
}
