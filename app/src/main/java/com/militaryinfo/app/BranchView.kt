package com.militaryinfo.app

import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView

class BranchView(
    context: Context,
    private val branch: String,
    private val entries: List<Entry>,
    private val onBack: () -> Unit,
    private val onSection: (Section) -> Unit
) : ScrollView(context) {
    init {
        val side = context.dp(16)
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val head = context.label("\u2039  $branch", 22f, medium = true)
        head.setPadding(0, context.dp(8), 0, context.dp(8))
        head.setOnClickListener { onBack() }
        col.addView(head, lp().margins(side, context.dp(10), side, context.dp(10)))

        Section.entries.forEach { s ->
            val n = s.pool(entries, branch).size
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = context.box(Night.charcoal, Night.border, 14)
                setPadding(context.dp(18), context.dp(20), context.dp(18), context.dp(20))
                isClickable = true
                setOnClickListener { onSection(s) }
            }
            row.addView(context.label(s.title, 17f, medium = true), lp(0, WRAP, 1f))
            row.addView(context.label(if (n > 0) "$n" else "Soon", 12f, Night.muted), lp(WRAP, WRAP))
            col.addView(row, lp().margins(side, 0, side, context.dp(10)))
        }
        addView(col, LayoutParams(MATCH, WRAP))
        setBackgroundColor(Night.navy)
        overScrollMode = OVER_SCROLL_NEVER
    }
}
