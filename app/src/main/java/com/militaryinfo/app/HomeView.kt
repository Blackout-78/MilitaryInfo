package com.militaryinfo.app

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

class HomeView(
    context: Context,
    private val entries: List<Entry>,
    private val onSearch: (String) -> Unit,
    private val onSettings: () -> Unit,
    private val onBranch: (String) -> Unit
) : ScrollView(context) {
    init {
        val side = context.dp(16)
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val bar = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar.addView(context.label("MilitaryInfo", 22f, medium = true), lp(0, WRAP, 1f))
        val settings = ImageView(context).apply {
            setImageResource(R.drawable.ic_settings)
            setColorFilter(Night.text)
            contentDescription = "Settings"
            setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            setOnClickListener { onSettings() }
        }
        bar.addView(settings, lp(context.dp(44), context.dp(44)))
        col.addView(bar, lp().margins(side, context.dp(10), side, context.dp(10)))

        val search = EditText(context).apply {
            hint = "Search everything"
            setHintTextColor(Night.muted)
            setTextColor(Night.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            minHeight = context.dp(48)
            setPadding(context.dp(18), context.dp(8), context.dp(18), context.dp(8))
            background = context.box(Night.charcoal, Night.border, 24)
            setOnEditorActionListener { v, _, _ ->
                val q = v.text.toString().trim()
                if (q.isNotEmpty()) onSearch(q)
                true
            }
        }
        col.addView(search, lp().margins(side, 0, side, context.dp(14)))

        BranchOrder.all.forEach { b ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = context.box(Night.charcoal, Night.border, 14)
                setPadding(context.dp(12), context.dp(14), context.dp(14), context.dp(14))
                isClickable = true
                setOnClickListener { onBranch(b) }
            }
            val icon = View(context).apply { background = context.box(Night.raised, null, 10) }
            row.addView(icon, lp(context.dp(30), context.dp(30)).margins(r = context.dp(16)))
            row.addView(context.label(b, 17f, medium = true), lp(0, WRAP, 1f))
            col.addView(row, lp().margins(side, 0, side, context.dp(10)))
        }
        addView(col, LayoutParams(MATCH, WRAP))
        setBackgroundColor(Night.navy)
        overScrollMode = OVER_SCROLL_NEVER
    }
}
