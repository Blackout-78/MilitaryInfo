package com.militaryinfo.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout

class MainActivity : Activity() {

    private var entries: List<Entry> = emptyList()
    private var loadError: String? = null
    private lateinit var host: FrameLayout
    private val stack = ArrayList<() -> View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            entries = Repository.load(this)
        } catch (e: Exception) {
            loadError = e.message ?: e.javaClass.simpleName
        }
        setContentView(buildRoot())
        push { homeView() }
    }

    private fun buildRoot(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Night.navy)
        }
        host = FrameLayout(this)
        root.addView(host, lp(MATCH, 0, 1f))
        val stamp = label("v${BuildConfig.VERSION_NAME} build ${BuildConfig.VERSION_CODE}", 10f, Night.muted)
        stamp.setPadding(dp(10), dp(2), 0, dp(3))
        root.addView(stamp, lp())
        return root
    }

    private fun emptyText(): String =
        loadError?.let { "Could not load data: $it" } ?: "Nothing here yet. This section is being added."

    private fun push(make: () -> View) {
        stack.add(make)
        show()
    }

    private fun show() {
        host.removeAllViews()
        host.addView(stack.last()(), FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun back() {
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1)
            show()
        }
    }

    private fun homeView(): View = HomeView(this, entries,
        onSearch = { q -> push { searchView(q) } },
        onSettings = { push { SettingsView(this, entries, loadError) { back() } } },
        onBranch = { b -> push { BranchView(this, b, entries, { back() }) { s -> push { sectionView(b, s) } } } })

    private fun searchView(q: String): View = CatalogView(this, "Search", "Search everything", entries,
        emptyText(), false, false, q, { back() }) { openDetail(it) }

    private fun sectionView(branch: String, s: Section): View = CatalogView(this, s.title, s.hint,
        s.pool(entries, branch), if (s == Section.WARS) "Wars are being added." else emptyText(),
        true, s == Section.RANKS, "", { back() }) { openDetail(it) }

    private fun openDetail(entry: Entry) {
        push { DetailView(this, entry, entries, { openDetail(it) }) { back() } }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (stack.size > 1) back() else super.onBackPressed()
    }
}
