package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * سربرگ خانه (۲۰۲۶-۱۲-۳۰): لمس تاریخ «مشاهده تقویم و تاریخ امروز» ⇒ پنجرهٔ تقویم (067 + 116)، زنگ «مرکز اعلان‌ها و یادآوری‌ها» ⇒
 * پنجرهٔ صندوق (`i9` + 000b) و نقطهٔ «خوانده‌نشده» روی زنگ. عکس‌ها هم‌نام مرجع‌های WebView
 * `docs/references/phaseC/home-{calendar,notifications,notifications-empty,header-unread,header-read}-{dark,light}`
 * (`tools/reference-capture/screens/home-header.cjs`؛ ساعت مرجع دوشنبه ۱۶ آذر ۱۴۰۵ = Dec 7, 2026، صندوق ساختگی همان اسکریپت).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeHeaderScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * `waitForIdle`. نقطهٔ زنگ `animate-pulse` (`rememberInfiniteTransition`) آزمون را مشغول نگه نمی‌دارد (`InfiniteAnimationPolicy` آزمون
     * Compose). ساعت دستی (`autoAdvance = false`) عکس را یک حالت عقب می‌انداخت (run 52694519067).
     */
    private fun settle() {
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        settle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private val today = JalaliDate(1405, 9, 16)

    private fun items(allRead: Boolean) = listOf(
        NotificationItemUi("n-1", "یادآوری سررسید چک", "تا سررسید: ۳ روز • چک (علی) • سررسید: ۱۴۰۵/۰۹/۱۹", HomeFormatter.notificationTime(1405, 9, 16, 10, 30, 0), allRead),
        NotificationItemUi("n-2", "یادآوری ثبت روزانه", "وقتشه حسابامونو صاف کنیم", HomeFormatter.notificationTime(1405, 9, 15, 21, 0, 0), true),
        // B228: دستهٔ پیامک‌های بانکی یک بار خواندن و یک پیامک تکی با مبلغ.
        NotificationItemUi(
            "group:s-1", "۵ پیامک بانکی تازه — بانک ملی ایران", "برداشت ۱,۲۰۰,۰۰۰ ریال، واریز ۵۰۰,۰۰۰ ریال، برداشت ۸۰,۰۰۰ ریال، …",
            HomeFormatter.notificationTime(1405, 9, 15, 9, 5, 7), allRead, count = 5,
        ),
        NotificationItemUi("s-9", "بانک ملت — واریز ۲,۵۰۰,۰۰۰ ریال", "حساب: ملت جاری", HomeFormatter.notificationTime(1405, 9, 14, 18, 40, 0), true),
    )

    private fun base(theme: String?) = HomeUiState(
        dateLabel = HomeFormatter.dateLabel(today),
        themeRaw = theme,
        hero = HomeHeroUi("درآمد این ماه", "هزینه این ماه", "28,000,000", "9,942,000", "68,958,000", "بانک و صندوق", "ریال"),
    )

    @Test
    fun calendarAndNotificationCentreMatchTheWebViewReference() {
        var state by mutableStateOf(base(null))
        var calendars = 0
        var calendarCloses = 0
        var bells = 0
        var closes = 0
        var readAll = 0
        val opened = mutableListOf<String>()
        compose.setContent {
            val density = compose.activity.resources.displayMetrics.density
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density, fontScale = 1f),
                LocalWebTextMetrics provides true,
                LocalWebTabularDigits provides true,
            ) {
                HomeScreen(
                    state, onToggleHidden = {}, onAction = {},
                    taps = HomeTaps(
                        openCalendar = { calendars++ }, closeCalendar = { calendarCloses++ },
                        openNotifications = { bells++ }, closeNotifications = { closes++ },
                        readAllNotifications = { readAll++ }, openNotification = { opened += it },
                    ),
                )
            }
        }
        for (theme in listOf("dark", "light")) {
            val raw = if (theme == "light") "light" else null
            state = base(raw).copy(calendar = HomeFormatter.calendar(today, raw)); capture("home-calendar-$theme")
            state = base(raw).copy(notificationsUnread = true, notificationPanel = NotificationPanelUi(items(false), true, raw)); capture("home-notifications-$theme")
            state = base(raw).copy(notificationPanel = NotificationPanelUi(emptyList(), false, raw)); capture("home-notifications-empty-$theme")
            state = base(raw).copy(notificationsUnread = true); capture("home-header-unread-$theme")
            state = base(raw); capture("home-header-read-$theme")
        }

        // نقطهٔ «خوانده‌نشده» فقط با اعلان خوانده‌نشده (درون دکمهٔ زنگ ادغام می‌شود ⇒ درخت ادغام‌نشده).
        assertTrue(compose.onAllNodesWithTag("home-unread-dot", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        state = base(null).copy(notificationsUnread = true)
        settle()
        assertEquals(1, compose.onAllNodesWithTag("home-unread-dot", useUnmergedTree = true).fetchSemanticsNodes().size)

        // لمس تاریخ و زنگ سربرگ.
        compose.onNode(hasContentDescription("مشاهده تقویم و تاریخ امروز")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("مرکز اعلان‌ها و یادآوری‌ها")).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(1, calendars)
        assertEquals(1, bells)

        // تقویم: «دوشنبه»، «آذر ۱۴۰۵»، «Dec 7, 2026»؛ «×» می‌بندد.
        state = base(null).copy(calendar = HomeFormatter.calendar(today, null))
        settle()
        compose.onNodeWithText("Dec 7, 2026").fetchSemanticsNode()
        assertEquals(HomeCalendarUi("دوشنبه", "آذر", "۱۴۰۵", "Dec 7, 2026", null), HomeFormatter.calendar(today, null))
        val card = compose.onNodeWithTag("home-calendar").fetchSemanticsNode().boundsInRoot
        val density = compose.activity.resources.displayMetrics.density
        assertEquals(300f * density, card.width, 2f * density)
        compose.onNode(hasContentDescription("بستن تقویم")).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(1, calendarCloses)

        // صندوق: «خواندن همه»، لمس اعلان، «×» و «متوجه شدم».
        state = base(null).copy(notificationPanel = NotificationPanelUi(items(false), true, null))
        settle()
        compose.onNodeWithText("خواندن همه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("home-notification-n-1").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("بستن")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("متوجه شدم").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(1, readAll)
        assertEquals(listOf("n-1"), opened)
        // B228: ردیف فشرده (بی سطر «خوانده‌شده»)؛ ارتفاع هر ردیف کمتر از ۷۲dp (پیش‌تر ۴ سطر ≈ ۱۰۲dp).
        state = base(null).copy(notificationPanel = NotificationPanelUi(items(false), true, null))
        settle()
        for (tag in listOf("home-notification-n-1", "home-notification-group:s-1", "home-notification-s-9")) {
            val row = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag ${row.height / density}", row.height < 72f * density)
        }
        assertTrue(compose.onAllNodesWithText("خوانده‌شده").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("home-notification-group:s-1").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(listOf("n-1", "group:s-1"), opened)
        assertEquals(2, closes)

        // بی اعلان خوانده‌نشده «خواندن همه» غیرفعال است؛ صندوق خالی متن خالی را نشان می‌دهد.
        state = base(null).copy(notificationPanel = NotificationPanelUi(emptyList(), false, null))
        settle()
        compose.onNodeWithText("هنوز اعلانی دریافت نکرده‌اید.").fetchSemanticsNode()
        compose.onNodeWithText("خواندن همه").assertIsNotEnabled()
    }
}
