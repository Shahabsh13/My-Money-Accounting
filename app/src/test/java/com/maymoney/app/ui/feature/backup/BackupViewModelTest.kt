package com.maymoney.app.ui.feature.backup

import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.model.DataHealthProbe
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

/** بند ۷-۲: پنجرهٔ «پشتیبان‌گیری و بازیابی» فقط می‌خواند؛ متن‌ها مثل `vq` و کارت سلامت مثل 078. */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun backupTabTextsFollowVq() {
        val f = BackupTestData.backup()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals(BackupTab.BACKUP, s.tab)
        assertEquals("۲۰ آذر ۱۴۰۵، ۱۴:۳۲", s.lastBackupText)
        assertEquals("۳۹ سند فعال", s.documentBadge)
        assertFalse(s.driveConnected)
        assertEquals(BackupViewModel.DRIVE_DESCRIPTION, s.driveFileText)
        assertEquals("", s.driveSyncDate)
        assertNull(s.health)
        // هیچ نوشتن؛ نه ارز خوانده شد و نه local_snapshots (برخلاف WebView که با باز شدن پنجره بازنویسی‌اش می‌کند).
        assertEquals(0, f.stored.writes)
        assertEquals(listOf("hesabno:theme"), f.stored.reads.distinct())
        assertEquals("تاکنون پشتیبان گرفته نشده است", BackupTestData.backup(lastBackup = null).vm.state.value.lastBackupText)
    }

    @Test
    fun connectedDriveShowsFileAndRelativeSyncDate() {
        val f = BackupTestData.backup(drive = CloudDriveStatus(true, "MyMoney-GoogleDrive-Backup.json", "1405/09/21 22:10"))
        val s = f.vm.state.value
        assertTrue(s.driveConnected)
        assertEquals("فایل متصل: MyMoney-GoogleDrive-Backup.json • آخرین همگام‌سازی:", s.driveFileText)
        assertEquals("دیروز، ۲۱ آذر ۱۴۰۵", s.driveSyncDate)
        assertEquals("۲۲:۱۰", s.driveSyncTime)
        val never = BackupTestData.backup(drive = CloudDriveStatus(true, "x.json", "")).vm.state.value
        assertEquals("فایل متصل: x.json", never.driveFileText)
        assertEquals("", never.driveSyncDate)
    }

    @Test
    fun healthCheckRunsOnlyOnTapAndResetsOnReopen() {
        val f = BackupTestData.backup()
        assertEquals(0, f.healthChecks())
        f.vm.runHealthCheck()
        assertEquals(1, f.healthChecks())
        assertEquals("11 بخش سالم است ✓", f.vm.state.value.health?.resultText)
        assertTrue(f.vm.state.value.health!!.ok)
        f.vm.selectTab(BackupTab.RESTORE)
        f.vm.openReset()
        assertTrue(f.vm.state.value.resetOpen)
        f.vm.closeReset()
        assertFalse(f.vm.state.value.resetOpen)
        f.vm.openReset()
        f.vm.open()
        assertEquals(BackupTab.BACKUP, f.vm.state.value.tab)
        assertNull(f.vm.state.value.health)
        assertFalse(f.vm.state.value.resetOpen)
        assertEquals(0, f.stored.writes)
        val broken = BackupTestData.backup(probes = listOf(DataHealthProbe("hesabno:budgets", true, false)))
        broken.vm.runHealthCheck()
        assertEquals("خطا در 1 بخش", broken.vm.state.value.health?.resultText)
        assertEquals("بودجه‌ها", broken.vm.state.value.health?.issues?.single()?.name)
    }
}
