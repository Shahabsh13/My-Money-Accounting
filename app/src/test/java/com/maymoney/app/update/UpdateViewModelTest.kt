package com.maymoney.app.update

import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.model.UpdateDownload
import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.repository.NotificationCenterRepository
import com.maymoney.app.domain.repository.UpdateGateway
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.update.UpdateRules
import com.maymoney.app.ui.feature.update.UpdatePhase
import com.maymoney.app.ui.feature.update.UpdateViewModel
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

/** N30: کارت به‌روزرسانی — نمایش هنگام باز شدن، «بعداً» ⇒ زنگوله، دانلود ⇒ نصب، اجازهٔ نصب، خطای نرم، لغو. */
@OptIn(ExperimentalCoroutinesApi::class)
class UpdateViewModelTest {
    private val release = UpdateRelease("v2.0.0", "2.0.0", 15, "تغییرات", "https://x/a.apk", "MyMoney-2.0.0-15.apk", 100)

    private class Gateway(var release: UpdateRelease?) : UpdateGateway {
        var allowed = true
        var postponedKey: String? = null
        var installs = mutableListOf<String>()
        var permissionAsked = 0
        var fail: String? = null
        override suspend fun newer(force: Boolean) = release
        override suspend fun download(release: UpdateRelease, onProgress: (Long, Long) -> Unit): UpdateDownload {
            onProgress(50, 100)
            fail?.let { return UpdateDownload.Failed(it) }
            onProgress(100, 100)
            return UpdateDownload.Done("/cache/updates/a.apk")
        }
        override fun canInstall() = allowed
        override fun requestInstallPermission() { permissionAsked++ }
        override suspend fun install(path: String): String? { installs += path; return null }
        override fun postpone(release: UpdateRelease) { postponedKey = release.key }
        override fun postponed(release: UpdateRelease) = postponedKey == release.key
    }

    private class Center : NotificationCenterRepository {
        var entries = listOf<NotificationEntry>()
        override suspend fun list() = entries
        override suspend fun save(entries: List<NotificationEntry>) { this.entries = entries }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newerVersionShowsTheCardAndLaterGoesToTheBellOnce() {
        val g = Gateway(release)
        val center = Center()
        val vm = UpdateViewModel(g, NotificationCenterUseCase(center), null) { 1_000L }
        vm.onAppOpen()
        assertTrue(vm.state.value.visible)
        assertEquals("نسخهٔ ۲.۰.۰ آماده است", vm.state.value.title)
        assertEquals("تغییرات", vm.state.value.notes)
        vm.later()
        assertFalse(vm.state.value.visible)
        assertEquals("15", g.postponedKey)
        assertEquals(listOf("update:15"), center.entries.map { it.target })
        // باز شدن دوباره: کارت خودکار نه؛ از زنگوله بله؛ «بعداً»ی دوباره ردیف تکراری نمی‌سازد.
        val again = UpdateViewModel(g, NotificationCenterUseCase(center), null) { 2_000L }
        again.onAppOpen()
        assertFalse(again.state.value.visible)
        again.openFromTarget(UpdateRules.target(release))
        assertTrue(again.state.value.visible)
        again.later()
        assertEquals(1, center.entries.size)
    }

    @Test
    fun downloadThenInstallAndPermissionFirst() {
        val g = Gateway(release).apply { allowed = false }
        val vm = UpdateViewModel(g, null, null)
        vm.onAppOpen()
        vm.primary()
        assertEquals(1, g.permissionAsked)
        assertEquals(UpdateRules.NEEDS_PERMISSION, vm.state.value.message)
        assertEquals(UpdateViewModel.INSTALL, vm.state.value.primaryLabel)
        assertTrue(g.installs.isEmpty())
        g.allowed = true
        vm.primary()
        assertEquals(listOf("/cache/updates/a.apk"), g.installs)
        assertNull(vm.state.value.message)
        assertEquals(UpdatePhase.IDLE, vm.state.value.phase)
    }

    @Test
    fun softErrorsKeepTheCardAndOfferResume() {
        val g = Gateway(release).apply { fail = UpdateRules.ERROR_NETWORK }
        val vm = UpdateViewModel(g, null, null)
        vm.onAppOpen()
        vm.primary()
        assertTrue(vm.state.value.visible)
        assertEquals(UpdateRules.ERROR_NETWORK, vm.state.value.message)
        assertEquals(UpdateViewModel.RESUME, vm.state.value.primaryLabel)
        assertEquals(0.5f, vm.state.value.progress, 0.001f)
        vm.cancel()
        assertEquals(UpdateViewModel.CANCELLED, vm.state.value.message)
    }

    @Test
    fun noGatewayOrNoNewerVersionShowsNothing() {
        val none = UpdateViewModel(null, null, null)
        none.onAppOpen()
        none.openFromTarget("update:15")
        assertFalse(none.state.value.visible)
        val same = UpdateViewModel(Gateway(null), null, null)
        same.onAppOpen()
        assertFalse(same.state.value.visible)
    }
}
