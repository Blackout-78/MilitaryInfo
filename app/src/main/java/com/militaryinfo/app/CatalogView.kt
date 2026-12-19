package com.militaryinfo.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class CatalogView(
    context: Context,
    private val title: String,
    private val hint: String,
    private val all: List<Entry>,
    emptyMessage: String,
    private val fixedBranch: Boolean,
    private val isRanks: Boolean,
    initialQuery: String,
    private val onBack: () -> Unit,
    private val onOpen: (Entry) -> Unit
) : LinearLayout(context) {

    private var shown: List<Entry> = all
    private var query: String = initialQuery
    private var branch: String? = null
    private var era: String? = null
    private var group: String? = null
    private var gender: String? = null

    private val list = ListView(context)
    private val empty = context.label(emptyMessage, 14f, Night.muted)
    private val filterButton = context.label("Filter", 14f, Night.accent, medium = true)

    private val adapter = object : BaseAdapter() {
        override fun getCount(): Int = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = (convertView as? EntryRow) ?: EntryRow(parent.context)
            row.bind(shown[position], !fixedBranch)
            return row
        }
    }

    init {
        orientation = VERTICAL
        val side = context.dp(16)

        val head = context.label("\u2039  $title", 22f, medium = true)
        head.setOnClickListener { onBack() }
        addView(head, lp().margins(side, context.dp(8), side, context.dp(10)))

        val bar = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar.addView(searchField(), lp(0, WRAP, 1f))
        filterButton.gravity = Gravity.CENTER
        filterButton.minHeight = context.dp(44)
        filterButton.setPadding(context.dp(16), context.dp(8), context.dp(16), context.dp(8))
        filterButton.setOnClickListener { openFilter() }
        bar.addView(filterButton, lp(WRAP, WRAP).margins(l = context.dp(8)))
        addView(bar, lp().margins(side, 0, side, context.dp(10)))
        styleFilterButton()

        list.apply {
            divider = null
            dividerHeight = 0
            selector = ColorDrawable(Color.TRANSPARENT)
            clipToPadding = false
            setPadding(0, context.dp(4), 0, context.dp(32))
            overScrollMode = View.OVER_SCROLL_NEVER
            adapter = this@CatalogView.adapter
            setOnItemClickListener { _, _, position, _ -> onOpen(shown[position]) }
        }
        addView(list, lp(MATCH, 0, 1f))
        addView(empty, lp().margins(side, context.dp(16), side, 0))
        list.emptyView = empty
        refresh()
    }

    private fun filtersActive(): Boolean =
        branch != null || era != null || group != null || gender != null

    private fun styleFilterButton() {
        filterButton.background = context.box(Night.charcoal, if (filtersActive()) Night.accent else Night.border, 10)
    }

    private fun openFilter() {
        val c = context
        val d = Dialog(c)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val col = LinearLayout(c).apply {
            orientation = VERTICAL
            background = c.box(Night.charcoal, Night.accent, 16)
            setPadding(c.dp(16), c.dp(16), c.dp(16), c.dp(16))
        }
        col.addView(c.label("Filter", 17f, medium = true))

        fun section(name: String, options: List<Pair<String?, String>>, current: String?, set: (String?) -> Unit) {
            col.addView(c.label(name, 12f, Night.muted), lp().margins(t = c.dp(12), b = c.dp(6)))
            col.addView(ChipRow(c, options, current) { set(it); refresh() }.view, lp())
        }

        if (!fixedBranch) {
            section("Branch", listOf<Pair<String?, String>>(null to "All") + Branches.all.map { it to Branches.short(it) }, branch) { branch = it }
        }
        section("Era", listOf<Pair<String?, String>>(null to "Any") + Eras.all.map { it.first to it.second }, era) { era = it }
        val groups = all.map { it.group }.distinct()
        if (groups.size > 1) {
            section("Type", listOf<Pair<String?, String>>(null to "All") + groups.map { it to it }, group) { group = it }
        }
        if (isRanks) {
            section("Gender", listOf<Pair<String?, String>>(null to "Both", "male" to "Male", "female" to "Female"), gender) { gender = it }
        }

        val buttons = LinearLayout(c).apply { orientation = HORIZONTAL }
        val clear = c.label("Clear", 15f, Night.text, medium = true).apply {
            gravity = Gravity.CENTER
            background = c.box(Night.charcoal, Night.border, 10)
            setPadding(0, c.dp(12), 0, c.dp(12))
            setOnClickListener {
                branch = null; era = null; group = null; gender = null
                refresh()
                d.dismiss()
            }
        }
        val show = c.label("Show results", 15f, Night.navy, medium = true).apply {
            gravity = Gravity.CENTER
            background = c.box(Night.accent, null, 10)
            setPadding(0, c.dp(12), 0, c.dp(12))
            setOnClickListener { d.dismiss() }
        }
        buttons.addView(clear, lp(0, WRAP, 1f).margins(r = c.dp(8)))
        buttons.addView(show, lp(0, WRAP, 1f))
        col.addView(buttons, lp().margins(t = c.dp(16)))

        d.setContentView(col)
        d.window?.apply {
            setLayout(MATCH, WRAP)
            setGravity(Gravity.BOTTOM)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        d.show()
    }

    private fun searchField(): EditText = EditText(context).apply {
        hint = this@CatalogView.hint
        setText(query)
        setHintTextColor(Night.muted)
        setTextColor(Night.text)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setSingleLine(true)
        imeOptions = EditorInfo.IME_ACTION_SEARCH
        minHeight = context.dp(44)
        setPadding(context.dp(14), context.dp(8), context.dp(14), context.dp(8))
        background = context.box(Night.charcoal, Night.border, 10)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty()
                refresh()
            }
        })
    }

    private fun refresh() {
        val tokens = query.lowercase().split(' ', '\t').filter { it.isNotBlank() }
        shown = all.filter { e ->
            (branch == null || e.branches.contains(branch)) &&
                (era == null || e.eras.isEmpty() || e.eras.contains(era)) &&
                (group == null || e.group == group) &&
                e.matchesGender(gender) &&
                e.matches(tokens)
        }
        adapter.notifyDataSetChanged()
        styleFilterButton()
    }

    private class EntryRow(context: Context) : LinearLayout(context) {
        private val pic = ImageView(context)
        private val title = context.label("", 15f, medium = true)
        private val summary = context.label("", 13f, Night.muted)
        private val tag = LinearLayout(context)

        init {
            orientation = VERTICAL
            setPadding(context.dp(16), context.dp(4), context.dp(16), context.dp(4))
            val card = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = context.box(Night.charcoal, Night.border, 12)
                setPadding(context.dp(10), context.dp(10), context.dp(12), context.dp(10))
            }
            pic.scaleType = ImageView.ScaleType.FIT_CENTER
            pic.background = context.box(Night.raised, null, 8)
            card.addView(pic, lp(context.dp(44), context.dp(44)).margins(r = context.dp(10)))
            val col = LinearLayout(context).apply { orientation = VERTICAL }
            title.maxLines = 2
            title.ellipsize = TextUtils.TruncateAt.END
            summary.maxLines = 1
            summary.ellipsize = TextUtils.TruncateAt.END
            col.addView(title, lp())
            col.addView(summary, lp().margins(t = context.dp(2)))
            card.addView(col, lp(0, WRAP, 1f))
            card.addView(tag, lp(WRAP, WRAP).margins(l = context.dp(8)))
            addView(card, lp())
        }

        fun bind(e: Entry, showBranch: Boolean) {
            title.text = e.name
            val bmp = context.loadAssetImage(e.image)
            if (bmp != null) pic.setImageBitmap(bmp) else pic.setImageDrawable(null)
            val first = e.summary.trim()
            summary.text = if (showBranch) e.branches.joinToString("/") { Branches.short(it) } + " \u00B7 " + first else first
            tag.removeAllViews()
            tag.addView(context.proofChip(e.proof))
        }
    }
}
