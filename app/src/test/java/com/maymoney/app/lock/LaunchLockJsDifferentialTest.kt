package com.maymoney.app.lock

import com.maymoney.app.domain.model.LaunchLockSource
import com.maymoney.app.domain.repository.LaunchLockRepository
import com.maymoney.app.domain.usecase.lock.LaunchLockRules
import com.maymoney.app.domain.usecase.lock.LaunchLockUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قفل شروع نسخهٔ نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸) در برابر کد واقعی 067 WebView (`hnLockOpen`، `hnHandlePinDigit`،
 * `__hesabnoOnBiometricAuthResult`) با stub حالت React: `tools/js/native-launch-lock-fixtures.cjs` ⇒
 * `lock/js-launch-lock-fixtures.json`. کدام ذخیره قفل را باز می‌کند و ترمیم PIN نامعتبر چه می‌نویسد، هر لمس صفحه‌کلید، و اثر انگشت
 * ناموفق.
 */
class LaunchLockJsDifferentialTest {
    private val fixtures: JsonObject = Json.parseToJsonElement(
        javaClass.getResourceAsStream("/lock/js-launch-lock-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private class Store(initial: Map<String, String>) : LaunchLockRepository {
        val values = LinkedHashMap(initial)
        val writes = mutableListOf<Pair<String, String>>()
        override suspend fun source() = LaunchLockSource(values["hesabno:lock"], values["hesabno:pin"], values["hesabno:biometric"])
        override suspend fun write(values: List<Pair<String, String>>) {
            values.forEach { (k, v) -> this.values[k] = v; writes += k to v }
        }
    }

    private fun JsonObject.map(key: String): Map<String, String> = this[key]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    @Test
    fun startAndRepairMatchTheRealScript() = runTest {
        val cases = fixtures["start"]!!.jsonArray
        assertTrue(cases.size >= 10)
        cases.forEach { c ->
            val o = c.jsonObject
            val name = o["name"]!!.jsonPrimitive.content
            val store = Store(o.map("storage"))
            val start = LaunchLockUseCase(store).start()
            assertEquals(name, o["locked"]!!.jsonPrimitive.boolean, start.locked)
            assertEquals(name, o["biometricButton"]!!.jsonPrimitive.boolean, start.biometric)
            val writes = o["writes"]!!.jsonArray.map { w -> w.jsonArray.let { it[0].jsonPrimitive.content to it[1].jsonPrimitive.content } }
            assertEquals(name, writes, store.writes)
        }
    }

    @Test
    fun keypadMatchesTheRealScript() = runTest {
        fixtures["keys"]!!.jsonArray.forEach { c ->
            val o = c.jsonObject
            val name = o["name"]!!.jsonPrimitive.content
            val store = Store(mapOf("hesabno:lock" to "true", "hesabno:pin" to o["pin"]!!.jsonPrimitive.content))
            val use = LaunchLockUseCase(store)
            var entered = ""
            var locked = true
            o["steps"]!!.jsonArray.forEach { s ->
                val step = s.jsonObject
                val key = step["key"]!!.jsonPrimitive.content
                val r = use.press(entered, key)
                entered = r.entered
                if (r.unlocked) locked = false
                assertEquals("$name/$key", step["entered"]!!.jsonPrimitive.content, r.entered)
                assertEquals("$name/$key", step["error"]!!.jsonPrimitive.boolean, r.error)
                assertEquals("$name/$key", step["locked"]!!.jsonPrimitive.boolean, locked)
            }
            assertTrue(name, store.writes.isEmpty())
        }
    }

    /** اثر انگشت ناموفق/لغو: خطا، ورودی دست نمی‌خورد، قفل می‌ماند (رفتار ViewModel؛ قاعده از همین fixture). */
    @Test
    fun failedBiometricKeepsTheLockWithAnError() {
        val o = fixtures["biometric"]!!.jsonArray.first().jsonObject
        assertEquals(o["before"]!!.jsonPrimitive.content, o["entered"]!!.jsonPrimitive.content)
        assertTrue(o["error"]!!.jsonPrimitive.boolean && o["locked"]!!.jsonPrimitive.boolean)
        assertEquals(12, LaunchLockRules.KEYS.size)
        assertEquals("", LaunchLockRules.KEYS[9].first)
    }
}
