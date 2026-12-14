package com.maymoney.app.ui.components

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.isRoot
import java.io.File
import java.util.Locale

/**
 * ابزار آزمون: جای همهٔ گره‌های معنایی (درخت باز نشده) را به dp کنار عکس صفحه در `app/build/home-screenshots` می‌نویسد
 * (`<name>.bounds.txt` در artifact `native-screenshots`) تا با جای عنصرهای DOM مرجع WebView (فایل‌های `.txt` پوشه‌های `work/ref-item`) سنجیده شود.
 * فقط می‌نویسد؛ هیچ assertion ندارد.
 */
object SemanticsBoundsDump {
    fun write(rule: ComposeTestRule, density: Float, name: String) {
        // صفحه‌ای با Popup/Dialog چند ریشهٔ معنایی دارد (مثلاً برگهٔ انتخابگر)؛ همه پشت‌سرهم نوشته می‌شوند.
        val roots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        val out = StringBuilder()
        fun visit(node: SemanticsNode, depth: Int) {
            // جای بریده‌نشده (positionInRoot + size): گره‌های بیرون از پنجرهٔ اسکرول هم با جای واقعی‌شان در صفحه نوشته می‌شوند.
            val p = node.positionInRoot
            val b = androidx.compose.ui.geometry.Rect(p.x, p.y, p.x + node.size.width, p.y + node.size.height)
            val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" | ") { it.text }
            val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" | ")
            out.append("  ".repeat(depth))
                .append(String.format(Locale.US, "[%.2f,%.2f %.2fx%.2f]", b.left / density, b.top / density, b.width / density, b.height / density))
            if (text != null) out.append(" text=\"").append(text).append('"')
            if (desc != null) out.append(" desc=\"").append(desc).append('"')
            out.append('\n')
            node.children.forEach { visit(it, depth + 1) }
        }
        roots.forEach { visit(it, 0) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.bounds.txt").writeText(out.toString())
    }
}
