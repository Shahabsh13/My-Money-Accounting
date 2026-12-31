package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** صفحهٔ «سرفصل حساب‌ها» (۵f): نمای اولیه، زبانه/جست‌وجو/باز کردن مثل `I9`، منوی ⋮ فقط ظاهر و هیچ نوشتن. */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {
    private val accounts: List<Account> by lazy {
        val text = javaClass.getResourceAsStream("/accounts/accounts-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    }

    private object NoLogos : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private class Accounts(private val items: List<Account>) : AccountRepository {
        var writes = 0
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) { writes++ }
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class Stored(private val theme: String?) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = if (storageKey == "hesabno:theme" && theme != null) StoredValue(storageKey, theme) else null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private fun viewModel(repo: Accounts, stored: Stored) = AccountsViewModel(
        GetPickerAccountsUseCase(
            LedgerAccountsSource(repo), NoLogos,
            AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName,
        ),
        stored,
    )

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun opensOnExpensesAndBrowsesLikeTheWebView() {
        val repo = Accounts(accounts)
        val stored = Stored("light")
        val vm = viewModel(repo, stored)
        var s = vm.state.value
        assertTrue(s.loaded)
        assertEquals("light", s.themeRaw)
        assertEquals(listOf("هزینه‌ها", "درآمدها", "بانک‌ها", "صندوق‌ها", "اشخاص", "دارایی‌ها", "بدهی‌ها", "سرمایه"), s.tabs.map { it.label })
        assertTrue(s.tabs.first().active)
        assertEquals("۹۳ سرفصل/حساب", s.countText)
        assertEquals("۲ / ۱۵", s.pinnedCountText)
        assertEquals("اغذیه", s.parents.first().item.name)
        assertEquals("تفصیلی ۵", s.parents.first().item.detail)
        assertNull("B197: «کد 520» نشان داده نمی‌شود", s.parents.first { it.item.name == "تست بی‌فرزند" }.item.detail)
        assertTrue(s.parents.first { it.item.name == "مسکن" }.item.dimmed)
        assertTrue(s.parents.none { it.expanded })

        val food = s.parents.first().item.key
        vm.toggle(food)
        s = vm.state.value
        assertEquals(listOf("خرید روزانه و سوپرمارکت", "میوه و سبزیجات", "گوشت و پروتئین", "نان و شیرینی", "کافه و نوشیدنی"), s.parents.first().children.map { it.name })
        assertTrue(s.parents.first().children[0].pinned)
        assertTrue(s.parents.first().children[1].dimmed)
        assertTrue(s.parents.first().children.all { it.detail == null })

        // منوی ⋮ فقط باز/بسته می‌شود؛ لمس دوباره یا بیرون می‌بندد.
        val fruit = s.parents.first().children[1].key
        vm.toggleMenu(fruit)
        assertEquals(fruit, vm.state.value.menuKey)
        vm.toggleMenu(fruit)
        assertNull(vm.state.value.menuKey)
        vm.toggleMenu(fruit)
        vm.closeMenu()
        assertNull(vm.state.value.menuKey)

        vm.search("نان")
        assertEquals(listOf("نان و شیرینی"), vm.state.value.parents.first { it.expanded }.children.map { it.name })

        // تعویض زبانه جست‌وجو و سرگروه باز را پاک می‌کند.
        vm.selectTab("asset")
        s = vm.state.value
        assertEquals("", s.query)
        assertFalse(s.hierarchical)
        assertNull("B197", s.flat.first().detail)
        assertNull(s.flat[1].detail)
        assertTrue(s.flat[1].dimmed)
        assertEquals(listOf("مسکن", "خودرو شخصی"), s.pinned.map { it.name })

        vm.open()
        s = vm.state.value
        assertTrue(s.tabs.first().active)
        assertTrue(s.parents.none { it.expanded })

        assertEquals(0, repo.writes)
        assertEquals(0, stored.writes)
    }

    @Test
    fun personsShowCodeAndDescription() {
        val vm = viewModel(Accounts(accounts), Stored(null))
        vm.selectTab("person")
        val s = vm.state.value
        assertNull(s.themeRaw)
        assertEquals(listOf("علی رضایی", "Sara"), s.flat.map { it.name })
        assertNull("B197", s.flat[0].detail)
        assertEquals("دوست", s.flat[0].description)
        assertTrue(s.flat[1].dimmed)
        assertEquals("افزودن حساب جدید به «اشخاص» +", "افزودن حساب جدید به «${s.groupLabel}» +")
    }
}
