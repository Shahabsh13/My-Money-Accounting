package com.maymoney.app.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B232: [RouteMemory] نگه می‌دارد جای پیمایش هر صفحه را پس از رفتن به صفحهٔ دیگر و برگشت (هم `LazyColumn` مثل «تراکنش‌ها»/«سرفصل
 * حساب‌ها» و هم `verticalScroll` مثل «بیشتر»)، و [RouteMemory.forget] (جلو/زبانه) صفحه را از بالا باز می‌کند.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class RouteMemoryTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private var route by mutableStateOf("more")
    private lateinit var memory: RouteMemory
    private var list: LazyListState? = null
    private var column: ScrollState? = null

    private fun show() {
        compose.setContent {
            memory = rememberRouteMemory()
            memory.Remember(route) {
                when (route) {
                    "more" -> {
                        val s = rememberScrollState()
                        column = s
                        Column(Modifier.verticalScroll(s)) { repeat(60) { Text("ردیف $it", Modifier.height(48.dp)) } }
                    }
                    "transactions" -> {
                        val s = rememberLazyListState()
                        list = s
                        LazyColumn(state = s) { items(200) { Text("سند $it", Modifier.height(48.dp)) } }
                    }
                    else -> Text("صفحهٔ زیرین")
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun backRestoresAndForgetResets() {
        show()
        compose.runOnUiThread { runBlocking { column!!.scrollTo(column!!.maxValue) } }
        compose.waitForIdle()
        val bottom = column!!.value
        assertEquals(column!!.maxValue, bottom)
        route = "backup"
        compose.waitForIdle()
        route = "more"
        compose.waitForIdle()
        assertEquals(bottom, column!!.value)

        route = "transactions"
        compose.waitForIdle()
        compose.runOnUiThread { runBlocking { list!!.scrollToItem(120) } }
        compose.waitForIdle()
        route = "edit"
        compose.waitForIdle()
        route = "transactions"
        compose.waitForIdle()
        assertEquals(120, list!!.firstVisibleItemIndex)

        // زبانه/جلو: صفحه از بالا.
        route = "backup"
        compose.waitForIdle()
        memory.forget("more")
        route = "more"
        compose.waitForIdle()
        assertEquals(0, column!!.value)
    }
}
