package com.maymoney.app.ui.feature.exported

import com.maymoney.app.domain.model.ExportedHtmlCell

/** جای خانه‌های سرستون (`rowspan`/`colspan`) روی شبکه: (سطر، ستون آغاز) هر خانه و شمار ستون‌ها. */
internal class ExportedHtmlHeaderGrid(rows: List<List<ExportedHtmlCell>>) {
    val placed = ArrayList<Triple<ExportedHtmlCell, Int, Int>>()
    var columns = 0
        private set

    init {
        val taken = HashSet<Pair<Int, Int>>()
        rows.forEachIndexed { r, cells ->
            var c = 0
            for (cell in cells) {
                while ((r to c) in taken) c++
                placed += Triple(cell, r, c)
                for (dr in 0 until cell.rowspan) for (dc in 0 until cell.colspan) taken += (r + dr) to (c + dc)
                c += cell.colspan
                columns = maxOf(columns, c)
            }
        }
    }
}
