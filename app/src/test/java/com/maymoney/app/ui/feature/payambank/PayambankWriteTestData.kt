package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.usecase.payambank.EditBankSmsUseCase
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * دادهٔ نماهای نوشتنی «پیامبانک» (فاز C، C-4b): صندوق و سرفصل‌های `payambank-reference.json` به‌اضافهٔ حساب و الگوهای ساختگی
 * `payambank-actions.json` (همان seed مرجع `tools/reference-capture/seeds/payambank-actions.cjs`)، با مخزن‌های درون‌حافظه که
 * هر نوشتن را می‌شمارند.
 */
object PayambankWriteTestData {
    private fun json(path: String): JsonObject = LegacyJson.parseToJsonElement(
        PayambankWriteTestData::class.java.getResourceAsStream(path)!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    val reference: JsonObject by lazy { json("/payambank/payambank-reference.json") }
    val extra: JsonObject by lazy { json("/payambank/payambank-actions.json") }

    class Inbox(var items: List<BankSms>) : BankSmsRepository {
        var writes = 0
        override suspend fun getAll(): List<BankSms> = items
        override suspend fun replaceAll(items: List<BankSms>) {
            writes++
            this.items = items
        }
        override suspend fun count(): Int = items.size
    }

    class Patterns(var items: List<SmsPattern>) : SmsPatternRepository {
        var writes = 0
        override suspend fun getAll(): List<SmsPattern> = items
        override suspend fun saveAll(patterns: List<SmsPattern>) {
            writes++
            items = patterns
        }
    }

    class Page(private val inbox: Inbox, private val accounts: List<BankSmsBankAccount>) : BankSmsPageRepository {
        override suspend fun getMessages(): List<BankSmsRecord> = inbox.items.map(BankSmsPageMapper::record)
        override suspend fun getAccounts(): List<BankSmsBankAccount> = accounts
    }

    val logos = object : BankLogoRepository {
        private val map: Map<String, String> by lazy {
            listOf("src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}", "app/src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}")
                .map { File(it) }.firstOrNull { it.exists() }?.let { BankLogoRepositoryImpl.parse(it.readText()) } ?: emptyMap()
        }
        override suspend fun logo(shortName: String): ByteArray? = map[shortName]?.let(BankLogoRepositoryImpl::decode)
    }

    data class Fixture(val vm: PayambankViewModel, val inbox: Inbox, val patterns: Patterns, val stored: PayambankTestData.Stored)

    fun accounts(): List<BankSmsBankAccount> = (reference["accounts"]!!.jsonArray + extra["accounts"]!!.jsonArray)
        .mapIndexed { i, o -> BankSmsPageMapper.account(AccountJsonMapper.fromJson(o.jsonObject, i)) }

    /** [empty] صندوق خالی؛ [withPatterns] دو الگوی ساختگی. */
    fun viewModel(theme: String? = null, empty: Boolean = false, withPatterns: Boolean = false, now: Long = 1766400000000L): Fixture {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = PayambankTestData.Stored(values)
        val messages = if (empty) emptyList() else reference["sms"]!!.jsonObject["inbox"]!!.jsonArray.mapIndexed { i, o -> BankSmsJsonMapper.fromJson(o.jsonObject, i) }
        val inbox = Inbox(messages)
        val patterns = Patterns(if (withPatterns) extra["patterns"]!!.jsonArray.map { SmsPatternJsonMapper.fromJson(it.jsonObject) } else emptyList())
        var counter = 0
        val edit = EditBankSmsUseCase(inbox, patterns, now = { now }, randomSuffix = { "r" + (counter++).toString().padStart(5, '0') })
        val vm = PayambankViewModel(GetBankSmsPageUseCase(Page(inbox, accounts())), stored, edit, logos, today = { PayambankTestData.today })
        return Fixture(vm, inbox, patterns, stored)
    }
}
