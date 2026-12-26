package com.maymoney.app.ui.feature.projects

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.usecase.projects.ProjectFamilyWriteRules
import com.maymoney.app.projects.ProjectFamilyTestData
import com.maymoney.app.projects.ProjectFamilyWriteTestStore
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * پنجره و پیام‌های نوشتن «مدیریت پروژه و خانواده» (فاز C، C-7b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/projectfamily-*` (`tools/reference-capture/screens/projects-actions.cjs`، سناریوی «seed» مرجع بند ۴):
 * «افزودن پروژه»، «افزودن عضو خانواده»، «ویرایش پروژه» (ردیف اول)، «نام را وارد کنید.» با آیکون سوم، صفحه پس از افزودن «باغ»
 * (🌱، «درختکاری») و پس از حذف ردیف اول. ViewModel و مخزن‌های واقعی روی `catalog_items`/`catalog_meta` درون‌حافظه
 * ([ProjectFamilyWriteTestStore]). تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ProjectFamilyActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun store(theme: String?): ProjectFamilyWriteTestStore {
        val seed = ProjectFamilyTestData.scenario("seed")["seed"]!!.jsonObject
            .mapValues { (_, v) -> if (v is JsonPrimitive && v.isString) v.content else v.toString() }
        return ProjectFamilyWriteTestStore(seed, theme)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun show(vm: ProjectFamilyViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            ProjectFamilyScreen(
                state = state,
                onBack = {},
                onTab = vm::selectTab,
                onAction = vm::onAction,
                onFormName = vm::formName,
                onFormDescription = vm::formDescription,
                onFormIcon = vm::formIcon,
                onFormClose = vm::closeForm,
                onFormSave = vm::saveForm,
            )
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onAllNodesWithText(text)[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun add(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        tap("افزودن پروژه")
        assertNotNull(vm.state.value.form)
        val form = vm.state.value.form!!
        compose.onNodeWithText("مثلاً نام مورد نظر").assertExists()
        assertEquals(form.icons.first(), form.icon)
        capture("projectfamily-add-$suffix.png")
        tap(form.close)
        assertNull(vm.state.value.form)
        assertEquals(0, s.writes)
    }

    @Test fun addDark() = add(null, "dark")

    @Test fun addLight() = add("light", "light")

    private fun addMember(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        tap("اعضای خانواده")
        assertEquals(ProjectFamilyTab.MEMBERS, vm.state.value.tab)
        tap("افزودن عضو خانواده")
        compose.onNodeWithText("نام عضو خانواده").assertExists()
        capture("projectfamily-add-member-$suffix.png")
        assertEquals(0, s.writes)
    }

    @Test fun addMemberDark() = addMember(null, "dark")

    @Test fun addMemberLight() = addMember("light", "light")

    private fun edit(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        compose.onAllNodesWithText("ویرایش")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("ویرایش پروژه").assertExists()
        compose.onNodeWithText("ذخیره تغییرات").assertExists()
        assertEquals("پروژه بازسازی آشپزخانه", vm.state.value.form!!.name)
        // نام و توضیح هم در ردیف زیر پنجره و هم در کادرهای پنجره.
        assertTrue(compose.onAllNodesWithText("پروژه بازسازی آشپزخانه").fetchSemanticsNodes().size >= 2)
        capture("projectfamily-edit-$suffix.png")
        assertEquals(0, s.writes)
    }

    @Test fun editDark() = edit(null, "dark")

    @Test fun editLight() = edit("light", "light")

    private fun invalid(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        tap("افزودن پروژه")
        vm.formIcon(vm.state.value.form!!.icons[2])
        compose.waitForIdle()
        vm.saveForm()
        compose.waitForIdle()
        compose.onNodeWithText(ProjectFamilyWriteRules.NAME_REQUIRED).assertExists()
        assertEquals(vm.state.value.form!!.icons[2], vm.state.value.form!!.icon)
        capture("projectfamily-invalid-$suffix.png")
        assertEquals(0, s.writes)
    }

    @Test fun invalidDark() = invalid(null, "dark")

    @Test fun invalidLight() = invalid("light", "light")

    private fun afterAdd(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        val before = vm.state.value.view!!.rows.size
        tap("افزودن پروژه")
        vm.formIcon(vm.state.value.form!!.icons[11])
        vm.formName("باغ")
        vm.formDescription("درختکاری")
        compose.waitForIdle()
        vm.saveForm()
        compose.waitForIdle()
        assertNull(vm.state.value.form)
        compose.onNodeWithText(ProjectFamilyWriteRules.ADDED).assertExists()
        assertEquals(before + 1, vm.state.value.view!!.rows.size)
        assertEquals("باغ", vm.state.value.view!!.rows.last().name)
        capture("projectfamily-after-add-$suffix.png")
    }

    @Test fun afterAddDark() = afterAdd(null, "dark")

    @Test fun afterAddLight() = afterAdd("light", "light")

    private fun afterDelete(theme: String?, suffix: String) {
        val s = store(theme)
        val vm = s.viewModel()
        show(vm)
        val before = vm.state.value.view!!.rows.size
        compose.onAllNodesWithText("حذف")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(ProjectFamilyWriteRules.DELETED).assertExists()
        assertEquals(before - 1, vm.state.value.view!!.rows.size)
        assertEquals("سفر شمال", vm.state.value.view!!.rows.first().name)
        capture("projectfamily-after-delete-$suffix.png")
    }

    @Test fun afterDeleteDark() = afterDelete(null, "dark")

    @Test fun afterDeleteLight() = afterDelete("light", "light")
}
