package com.maymoney.app.ui.feature.nativemigration

import com.maymoney.app.domain.migration.LegacyDataMigrator
import com.maymoney.app.domain.migration.LegacyMigrationReport
import com.maymoney.app.domain.migration.LegacyMigrationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NativeMigrationViewModelTest {
    private class FakeMigrator(var stored: LegacyMigrationReport? = null, var failWith: Exception? = null) : LegacyDataMigrator {
        val calls = mutableListOf<String>()

        override suspend fun migrate(force: Boolean): LegacyMigrationReport {
            calls += "migrate(force=$force)"
            failWith?.let { throw it }
            stored?.let { if (!force) return it.copy(status = LegacyMigrationStatus.ALREADY_MIGRATED) }
            return report(LegacyMigrationStatus.MIGRATED).also { stored = it }
        }

        override suspend fun lastReport(): LegacyMigrationReport? {
            calls += "lastReport"
            return stored
        }

        override suspend fun clearNativeData() {
            calls += "clear"
            stored = null
        }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun creationOnlyReadsTheLastReportAndNeverMigrates() {
        val fake = FakeMigrator()
        val viewModel = NativeMigrationViewModel(fake)
        assertEquals(listOf("lastReport"), fake.calls)
        assertFalse(viewModel.state.value.loading)
        assertFalse(viewModel.state.value.busy)
        assertNull(viewModel.state.value.report)
    }

    @Test
    fun migrateShowsTheReportAndSecondRunIsAlreadyMigrated() {
        val fake = FakeMigrator()
        val viewModel = NativeMigrationViewModel(fake)
        viewModel.migrate()
        assertEquals(LegacyMigrationStatus.MIGRATED, viewModel.state.value.report?.status)
        viewModel.migrate()
        assertEquals(LegacyMigrationStatus.ALREADY_MIGRATED, viewModel.state.value.report?.status)
        viewModel.migrate(force = true)
        assertEquals(LegacyMigrationStatus.MIGRATED, viewModel.state.value.report?.status)
        assertEquals(listOf("lastReport", "migrate(force=false)", "migrate(force=false)", "migrate(force=true)"), fake.calls)
    }

    @Test
    fun failureIsReportedAndKeepsThePreviousReport() {
        val previous = report(LegacyMigrationStatus.MIGRATED)
        val fake = FakeMigrator(stored = previous, failWith = IllegalStateException("row count mismatch"))
        val viewModel = NativeMigrationViewModel(fake)
        viewModel.migrate(force = true)
        assertEquals("row count mismatch", viewModel.state.value.errorMessage)
        assertEquals(previous, viewModel.state.value.report)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun clearRemovesTheReportAndMarksCleared() {
        val fake = FakeMigrator(stored = report(LegacyMigrationStatus.MIGRATED))
        val viewModel = NativeMigrationViewModel(fake)
        viewModel.clearNativeData()
        assertNull(viewModel.state.value.report)
        assertTrue(viewModel.state.value.cleared)
        assertEquals(listOf("lastReport", "clear"), fake.calls)
    }

    private companion object {
        fun report(status: LegacyMigrationStatus) = LegacyMigrationReport(
            status = status,
            migratedAtMillis = 1_000L,
            sourceKeyCount = 3,
            sourceSha256 = "ab".repeat(32),
            tableCounts = mapOf("accounts" to 197, "transactions" to 0),
            rawFallbackKeys = emptyList(),
        )
    }
}
