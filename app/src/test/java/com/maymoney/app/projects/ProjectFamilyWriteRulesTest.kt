package com.maymoney.app.projects

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.usecase.projects.ProjectFamilyWriteRules
import com.maymoney.app.ui.feature.projects.ProjectFamilyAction
import com.maymoney.app.ui.feature.projects.ProjectFamilyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی نوشتن‌های «مدیریت پروژه و خانواده» (فاز C، C-7b) در برابر **کد واقعی 077**: `tools/js/native-project-family-write-fixtures.cjs`
 * اسکریپت را بی‌تغییر روی DOM ساختگی اجرا می‌کند و پس از هر گام پیام صفحه، پنجره، ردیف‌ها و همهٔ کلیدهای فهرست/فراداده را ثبت می‌کند
 * (`app/src/test/resources/projects/js-project-family-write-fixtures.json`). این آزمون همان گام‌ها را روی ViewModel واقعی، مخزن‌های واقعی
 * و `catalog_items`/`catalog_meta` درون‌حافظه اجرا می‌کند و همه را برابر می‌خواهد. اصلاح‌های Native (B109…B113) هر کدام جدا با رفتار
 * WebView همان fixture سنجیده می‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProjectFamilyWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/projects/js-project-family-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private fun group(name: String) = fixture[name]!!.jsonArray.map { it.jsonObject }

    private fun scenario(group: String, name: String) = group(group).first { it["name"]!!.jsonPrimitive.content == name }

    private fun seed(s: JsonObject): Map<String, String> = s["seed"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private class Run(val store: ProjectFamilyWriteTestStore, val vm: ProjectFamilyViewModel) {
        /** متن آغازین پنجره یا آخرین متن تایپ‌شده. */
        var name: String? = null
        var description: String? = null
    }

    private fun start(s: JsonObject): Run {
        val store = ProjectFamilyWriteTestStore(seed(s))
        return Run(store, store.viewModel())
    }

    /** یک گام fixture روی ViewModel؛ برمی‌گرداند آیا پنجره تازه باز شد (نام/توضیح آن باید با WebView برابر باشد). */
    private fun apply(run: Run, step: JsonObject): Boolean {
        val vm = run.vm
        when {
            step["tab"] != null -> vm.selectTab(if (step["tab"]!!.jsonPrimitive.content == "members") ProjectFamilyTab.MEMBERS else ProjectFamilyTab.PROJECTS)
            step["add"] != null -> { vm.onAction(ProjectFamilyAction.Add); return true }
            step["edit"] != null -> { vm.onAction(ProjectFamilyAction.Edit(step["edit"]!!.jsonPrimitive.content.toInt())); return true }
            step["icon"] != null -> vm.formIcon(step["icon"]!!.jsonPrimitive.content)
            step["type"] != null -> {
                val t = step["type"]!!.jsonObject
                str(t, "name")?.let { vm.formName(it); run.name = it }
                str(t, "description")?.let { vm.formDescription(it); run.description = it }
                return true
            }
            step["save"] != null -> {
                val t = step["save"]!!.jsonObject
                str(t, "name")?.let { vm.formName(it); run.name = it }
                str(t, "description")?.let { vm.formDescription(it); run.description = it }
                vm.saveForm()
            }
            step["delete"] != null -> vm.onAction(ProjectFamilyAction.Delete(step["delete"]!!.jsonPrimitive.content.toInt()))
            step["close"] != null -> vm.closeForm()
            else -> error("unknown step $step")
        }
        return false
    }

    private fun assertStorage(label: String, js: JsonObject, store: ProjectFamilyWriteTestStore) {
        val native = store.storage()
        for (k in ProjectFamilyWriteTestStore.ITEM_KEYS + ProjectFamilyWriteTestStore.META_KEYS) {
            assertEquals("$label $k", ProjectFamilyWriteTestStore.normalize(k, js[k]), ProjectFamilyWriteTestStore.normalize(k, native[k]))
        }
    }

    private fun rows(vm: ProjectFamilyViewModel) = vm.state.value.view!!.rows.map { it.name }

    @Test
    fun everyScenarioMatchesTheRealWebViewCode() {
        val scenarios = group("scenarios")
        assertTrue(scenarios.size >= 16)
        var steps = 0
        for (s in scenarios) {
            val name = s["name"]!!.jsonPrimitive.content
            val run = start(s)
            val initial = s["initial"]!!.jsonObject
            assertEquals("$name rows", initial["rows"]!!.jsonArray.map { it.jsonPrimitive.content }, rows(run.vm))
            for ((i, st) in s["steps"]!!.jsonArray.withIndex()) {
                val step = st.jsonObject["step"]!!.jsonObject
                val js = st.jsonObject["after"]!!.jsonObject
                val label = "$name#$i $step"
                val fresh = apply(run, step)
                val state = run.vm.state.value
                assertEquals("$label status", js["status"]!!.jsonPrimitive.content, state.status)
                val modal = js["modal"]
                if (modal == null || modal is JsonNull) {
                    assertNull("$label form", state.form)
                    run.name = null
                    run.description = null
                } else {
                    val m = modal.jsonObject
                    val form = assertNotNullForm(label, state.form)
                    assertEquals("$label title", m["title"]!!.jsonPrimitive.content, form.title)
                    assertEquals("$label nameLabel", m["nameLabel"]!!.jsonPrimitive.content, form.nameLabel)
                    assertEquals("$label icon", m["icon"]!!.jsonPrimitive.content, form.icon)
                    assertEquals("$label icons", m["icons"]!!.jsonArray.map { it.jsonPrimitive.content }, form.icons)
                    assertEquals("$label error", m["error"]!!.jsonPrimitive.content, form.error)
                    assertEquals("$label submit", m["submit"]!!.jsonPrimitive.content, form.submit)
                    if (fresh && step["type"] == null) {
                        run.name = m["name"]!!.jsonPrimitive.content
                        run.description = m["description"]!!.jsonPrimitive.content
                    }
                    if (fresh) {
                        assertEquals("$label name", m["name"]!!.jsonPrimitive.content, form.name)
                        assertEquals("$label description", m["description"]!!.jsonPrimitive.content, form.description)
                    } else {
                        // B113: WebView پنجره را با مقدار آغازین از نو می‌کشد؛ Native متن فعلی را نگه می‌دارد.
                        assertEquals("$label name (B113)", run.name, form.name)
                        assertEquals("$label description (B113)", run.description, form.description)
                    }
                }
                assertEquals("$label rows", js["rows"]!!.jsonArray.map { it.jsonPrimitive.content }, rows(run.vm))
                assertStorage(label, js["storage"]!!.jsonObject, run.store)
                steps++
            }
            assertEquals("$name never writes stored_values/kv", 0, run.store.stored.saves)
        }
        assertTrue(steps >= 45)
    }

    private fun assertNotNullForm(label: String, form: com.maymoney.app.ui.feature.projects.ProjectFamilyFormUi?) =
        form ?: throw AssertionError("$label: Native form is closed but WebView shows the modal")

    @Test
    fun everyWriteIsOneTransaction() {
        val run = start(scenario("scenarios", "members"))
        run.vm.selectTab(ProjectFamilyTab.MEMBERS)
        run.vm.onAction(ProjectFamilyAction.Add)
        run.vm.formName("مریم")
        run.vm.saveForm()
        assertEquals(1, run.store.transactions)
        run.vm.onAction(ProjectFamilyAction.Delete(1)) // «علی» استفاده‌شده ⇒ هیچ نوشتنی
        assertEquals(1, run.store.transactions)
        assertEquals(ProjectFamilyWriteRules.USED_DELETE, run.vm.state.value.status)
    }

    private fun lastStorage(s: JsonObject): JsonObject = s["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject["storage"]!!.jsonObject

    private fun runAll(s: JsonObject): Run {
        val run = start(s)
        for (st in s["steps"]!!.jsonArray) apply(run, st.jsonObject["step"]!!.jsonObject)
        return run
    }

    private fun arr(vararg v: String) = JsonArray(v.map { JsonPrimitive(it) })

    @Test
    fun b109AddingAMemberKeepsTheLegacyMembersTheScreenShows() {
        val s = scenario("bugs", "B109-legacy-members-wiped")
        // WebView: زبانهٔ «اعضای خانواده» با کلید اصلی `[]` خالی است، هرچند کلید قدیمی دو عضو دارد.
        assertEquals(JsonArray(emptyList()), s["steps"]!!.jsonArray.first().jsonObject["after"]!!.jsonObject["rows"])
        val js = lastStorage(s)
        assertEquals(arr("خواهر"), js["hesabno:familyMembers"]) // WebView: «پدر» و «مادر» پاک شدند
        assertEquals(arr("خواهر"), js["hesabno:family_members"])
        val run = start(s)
        run.vm.selectTab(ProjectFamilyTab.MEMBERS)
        assertEquals(listOf("پدر", "مادر"), rows(run.vm)) // اصلاح ۱ بند ۴
        for (st in s["steps"]!!.jsonArray.drop(1)) apply(run, st.jsonObject["step"]!!.jsonObject)
        val native = run.store.storage()
        assertEquals(arr("پدر", "مادر", "خواهر"), native["hesabno:familyMembers"])
        assertEquals(arr("پدر", "مادر", "خواهر"), native["hesabno:family_members"])
        assertEquals(js["hesabno:familyMemberMeta"], native["hesabno:familyMemberMeta"])
        assertEquals(ProjectFamilyWriteRules.ADDED, run.vm.state.value.status)
    }

    @Test
    fun b110CaseOnlyDifferentDocumentNameBlocksDeleteAndRename() {
        val del = scenario("bugs", "B110-delete-case")
        val jsDel = del["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject
        assertEquals(ProjectFamilyWriteRules.DELETED, jsDel["status"]!!.jsonPrimitive.content) // WebView حذف کرد
        assertFalse(jsDel["storage"]!!.jsonObject["hesabno:projects"]!!.jsonArray.any { it.jsonPrimitive.content == "Home Office" })
        val run = start(del)
        val before = run.store.storage()
        assertTrue(run.vm.state.value.view!!.rows[4].used)
        apply(run, del["steps"]!!.jsonArray.last().jsonObject["step"]!!.jsonObject)
        assertEquals(ProjectFamilyWriteRules.USED_DELETE, run.vm.state.value.status)
        assertEquals(before, run.store.storage())
        assertEquals(0, run.store.transactions)

        val ren = scenario("bugs", "B110-rename-case")
        val jsRen = ren["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject
        assertEquals(ProjectFamilyWriteRules.SAVED, jsRen["status"]!!.jsonPrimitive.content) // WebView نام را عوض کرد
        val run2 = runAll(ren)
        assertEquals(ProjectFamilyWriteRules.USED_RENAME, run2.vm.state.value.form!!.error)
        assertEquals(0, run2.store.transactions)
    }

    @Test
    fun b111SavingKeepsUnknownMetaKeys() {
        val s = scenario("bugs", "B111-meta-extra")
        val js = lastStorage(s)["hesabno:projectMeta"]!!.jsonObject
        assertEquals(setOf("icon", "description"), js["ب"]!!.jsonObject.keys) // WebView: color/budget دور ریخته شد
        val native = runAll(s).store.storage()["hesabno:projectMeta"]!!.jsonObject
        assertEquals(setOf("ب"), native.keys)
        val b = native["ب"]!!.jsonObject
        assertEquals("🏠", b["icon"]!!.jsonPrimitive.content)
        assertEquals("d", b["description"]!!.jsonPrimitive.content)
        assertEquals("#f00", b["color"]!!.jsonPrimitive.content)
        assertEquals("5", b["budget"]!!.jsonPrimitive.content)
    }

    @Test
    fun b112DeletingOneOfTwoSameNamedItemsKeepsTheirMeta() {
        val s = scenario("bugs", "B112-duplicate-delete")
        val js = lastStorage(s)
        assertEquals(arr("الف", "ب"), js["hesabno:projects"])
        assertEquals(JsonObject(emptyMap()), js["hesabno:projectMeta"]) // WebView: فرادادهٔ «الف» باقی‌مانده هم پاک شد
        val native = runAll(s).store.storage()
        assertEquals(arr("الف", "ب"), native["hesabno:projects"])
        assertEquals("💻", native["hesabno:projectMeta"]!!.jsonObject["الف"]!!.jsonObject["icon"]!!.jsonPrimitive.content)
    }

    @Test
    fun b113TypedTextSurvivesIconTapAndFailedSave() {
        val s = scenario("bugs", "B113-typed-lost-on-icon")
        val jsSteps = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject }
        assertEquals("", jsSteps[2]["modal"]!!.jsonObject["name"]!!.jsonPrimitive.content) // آیکون ⇒ نام پاک شد
        assertEquals(ProjectFamilyWriteRules.NAME_REQUIRED, jsSteps[3]["modal"]!!.jsonObject["error"]!!.jsonPrimitive.content)
        val run = start(s)
        val steps = s["steps"]!!.jsonArray.map { it.jsonObject["step"]!!.jsonObject }
        steps.take(3).forEach { apply(run, it) }
        assertEquals("باغ", run.vm.state.value.form!!.name)
        assertEquals("درخت", run.vm.state.value.form!!.description)
        assertEquals("🌱", run.vm.state.value.form!!.icon)
        apply(run, steps[3])
        assertNull(run.vm.state.value.form)
        assertEquals(ProjectFamilyWriteRules.ADDED, run.vm.state.value.status)
        val meta = run.store.storage()["hesabno:projectMeta"]!!.jsonObject["باغ"]!!.jsonObject
        assertEquals("🌱", meta["icon"]!!.jsonPrimitive.content)
        assertEquals("درخت", meta["description"]!!.jsonPrimitive.content)

        val e = scenario("bugs", "B113-typed-lost-on-error")
        val jsModal = e["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject["modal"]!!.jsonObject
        assertEquals("پروژه بازسازی آشپزخانه", jsModal["name"]!!.jsonPrimitive.content)
        val run2 = runAll(e)
        val form = run2.vm.state.value.form!!
        assertEquals(ProjectFamilyWriteRules.DUPLICATE, form.error)
        assertEquals("سفر شمال", form.name)
        assertEquals("تازه", form.description)
    }

    @Test
    fun withoutAnEditUseCaseNothingOpensOrWrites() {
        val store = ProjectFamilyWriteTestStore(seed(scenario("scenarios", "delete")))
        val vm = ProjectFamilyViewModel(com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase(store.pageRepository), store.stored)
        vm.onAction(ProjectFamilyAction.Add)
        vm.onAction(ProjectFamilyAction.Delete(0))
        assertNull(vm.state.value.form)
        assertEquals(0, store.writes)
    }

    @Test
    fun repositoryWritesBothMemberKeysAndDropsStaleNonStringIconKeys() {
        val store = ProjectFamilyWriteTestStore(
            mapOf(
                "hesabno:familyMembers" to "[\"الف\"]",
                "hesabno:family_members" to "[\"الف\", \"قدیمی\"]",
                "hesabno:familyMemberMeta" to "{\"الف\":{\"icon\":7,\"tag\":\"x\"}}",
            ),
        )
        val vm = store.viewModel()
        vm.selectTab(ProjectFamilyTab.MEMBERS)
        vm.onAction(ProjectFamilyAction.Edit(0))
        assertEquals("7", vm.state.value.form!!.icon) // `meta.icon ||` با String(…) مثل نمایش بند ۴
        vm.formIcon("👶")
        vm.saveForm()
        val out = store.storage()
        assertEquals(arr("الف"), out["hesabno:familyMembers"])
        assertEquals(arr("الف"), out["hesabno:family_members"]) // مثل `write` در 077
        val meta = out["hesabno:familyMemberMeta"]!!.jsonObject["الف"]!!.jsonObject
        assertEquals("👶", meta["icon"]!!.jsonPrimitive.content)
        assertEquals("x", meta["tag"]!!.jsonPrimitive.content)
        assertEquals(1, store.metaRows.size)
        assertFalse(store.metaRows.single().extraJson!!.contains("icon"))
        assertEquals(1, store.transactions)
    }
}
