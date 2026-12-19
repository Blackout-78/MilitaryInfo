package com.militaryinfo.app

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

class DetailView(
    context: Context,
    private val entry: Entry,
    private val allEntries: List<Entry>,
    private val onOpen: (Entry) -> Unit,
    onBack: () -> Unit
) : LinearLayout(context) {

    init {
        orientation = VERTICAL

        val back = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(12), context.dp(10), context.dp(16), context.dp(10))
            setOnClickListener { onBack() }
        }
        val arrow = ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron_left)
            setColorFilter(Night.accent)
        }
        back.addView(arrow, lp(context.dp(24), context.dp(24)))
        back.addView(context.label("Back", 14f, Night.accent, medium = true))
        addView(back, lp(WRAP, WRAP))

        val body = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(context.dp(16), 0, context.dp(16), context.dp(40))
        }
        build(body)
        val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false }
        scroll.addView(body, lp())
        addView(scroll, lp(MATCH, 0, 1f))
    }

    private fun build(body: LinearLayout) {
        val c = context
        if (entry.image != "none") body.addView(c.imageBox(entry.image, 180), lp())
        body.addView(c.label(entry.name, 22f, medium = true), lp().margins(t = c.dp(14)))

        val sourceFact = entry.facts.firstOrNull { it.startsWith("Source status:") }
        val tags = LinearLayout(c).apply { orientation = HORIZONTAL }
        tags.addView(c.proofChip(entry.proof), lp(WRAP, WRAP).margins(r = c.dp(6)))
        sourceFact?.let {
            val ok = it.contains("Sourced and confirmed")
            tags.addView(c.pill(if (ok) "Sourced and confirmed" else "Unsourced"), lp(WRAP, WRAP))
        }
        body.addView(tags, lp().margins(t = c.dp(8)))

        val earnedTab = entry.tab == "badges" || entry.tab == "medals"
        card(body, if (earnedTab) "How it is earned" else "About") {
            it.addView(c.label(entry.summary, 15f), lp())
        }

        if (earnedTab) {
            val est = entry.facts.firstOrNull { it.startsWith("Established") }
            est?.let { f ->
                val text = f.removePrefix("Established:").trim().replace(Regex("\\s*\\(para[^)]*\\)"), "")
                card(body, "Established") { it.addView(c.label(text, 15f), lp()) }
            }
        } else if (entry.facts.isNotEmpty()) {
            card(body, "Details") { col ->
                entry.facts.forEach { f -> col.addView(c.label("\u2022  $f", 14f), lp().margins(t = c.dp(3))) }
            }
        }

        if (entry.swatches.isNotEmpty()) {
            heading(body, "Colors")
            entry.swatches.forEach { body.addView(c.swatchLine(it), lp().margins(t = c.dp(4))) }
        }

        if (entry.variants.isNotEmpty()) {
            heading(body, "Variations")
            entry.variants.forEach { body.addView(variantCard(it), lp().margins(t = c.dp(8))) }
        }

        if (entry.attachments.isNotEmpty()) {
            card(body, "Related") { col ->
                entry.attachments.forEach { a ->
                    val target = a.link?.let { id -> allEntries.firstOrNull { it.id == id } }
                    val row = LinearLayout(c).apply {
                        orientation = HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, c.dp(8), 0, c.dp(8))
                    }
                    row.addView(c.label(target?.name ?: a.name, 14f, if (target != null) Night.accent else Night.text), lp(0, WRAP, 1f))
                    if (target != null) {
                        row.addView(c.label("\u203A", 18f, Night.accent), lp(WRAP, WRAP))
                        row.setOnClickListener { onOpen(target) }
                    }
                    col.addView(row, lp())
                    a.note?.let { col.addView(c.label(it, 12f, Night.muted), lp()) }
                    a.variants.forEach { col.addView(variantCard(it), lp().margins(t = c.dp(6))) }
                }
            }
        }

        card(body, "Sources") { col ->
            if (entry.sources.isEmpty()) {
                col.addView(c.label("No source yet. This entry stays unverified until one is added.", 13f, Night.muted), lp())
            } else {
                entry.sources.forEach { col.addView(c.label("\u2022  $it", 13f, Night.muted), lp().margins(t = c.dp(3))) }
            }
            sourceFact?.let { col.addView(c.label(it.removePrefix("Source status:").trim(), 13f, Night.muted), lp().margins(t = c.dp(6))) }
        }
    }

    private fun card(body: LinearLayout, head: String, fill: (LinearLayout) -> Unit) {
        val c = context
        val box = LinearLayout(c).apply {
            orientation = VERTICAL
            background = c.box(Night.charcoal, Night.border, 12)
            setPadding(c.dp(14), c.dp(10), c.dp(14), c.dp(12))
        }
        box.addView(c.label(head, 12f, Night.accent, medium = true), lp().margins(b = c.dp(4)))
        fill(box)
        body.addView(box, lp().margins(t = c.dp(12)))
    }

    private fun heading(body: LinearLayout, text: String) {
        body.addView(context.label(text, 13f, Night.accent, medium = true), lp().margins(t = context.dp(20)))
    }

    private fun variantEntry(v: Variant): Entry {
        val meta = listOfNotNull(finishLabel(v.finish), genderLabel(v.gender), v.uniform, v.era?.let { Eras.label(it) })
        return entry.copy(
            id = entry.id + ":" + v.label,
            name = v.label,
            group = entry.name,
            eras = v.era?.let { listOf(it) } ?: entry.eras,
            summary = v.note ?: entry.summary,
            facts = meta,
            remember = null,
            swatches = v.swatches,
            variants = emptyList(),
            attachments = emptyList(),
            image = v.image ?: (if (entry.variants.any { it.image != null }) null else entry.image)
        )
    }

    private fun variantCard(v: Variant): View {
        val c = context
        val card = LinearLayout(c).apply {
            orientation = HORIZONTAL
            background = c.box(Night.charcoal, Night.border, 12)
            setPadding(c.dp(12), c.dp(10), c.dp(12), c.dp(10))
        }
        if (v.image != null) {
            card.addView(c.imageBox(v.image, 56, 56), lp(c.dp(56), c.dp(56)).margins(r = c.dp(12)))
        }
        val col = LinearLayout(c).apply { orientation = VERTICAL }
        col.addView(c.label(v.label, 14f, medium = true))
        val meta = listOfNotNull(
            finishLabel(v.finish),
            genderLabel(v.gender),
            v.uniform,
            v.era?.let { Eras.label(it) }
        ).joinToString(" · ")
        if (meta.isNotEmpty()) col.addView(c.label(meta, 12f, Night.muted), lp().margins(t = c.dp(2)))
        v.note?.let { col.addView(c.label(it, 13f), lp().margins(t = c.dp(4))) }
        v.swatches.forEach { col.addView(c.swatchLine(it), lp().margins(t = c.dp(4))) }
        card.addView(col, lp(0, WRAP, 1f))
        card.addView(c.label("\u203A", 22f, Night.accent), lp(WRAP, WRAP).apply { gravity = Gravity.CENTER_VERTICAL })
        card.setOnClickListener { onOpen(variantEntry(v)) }
        return card
    }

    private fun finishLabel(finish: String?): String? = when (finish) {
        null -> null
        "polished" -> "Polished (shiny)"
        "subdued" -> "Subdued (non-shiny)"
        else -> finish.replaceFirstChar { it.uppercase() }
    }

    private fun genderLabel(gender: String?): String? = when (gender) {
        null -> null
        "any" -> "Male and female"
        else -> gender.replaceFirstChar { it.uppercase() }
    }
}
