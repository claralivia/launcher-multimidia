package dev.claralivia.launcher.drawer

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import dev.claralivia.launcher.R
import dev.claralivia.launcher.apps.AppEntry
import dev.claralivia.launcher.apps.AppRepository
import dev.claralivia.launcher.core.enterImmersiveMode
import dev.claralivia.launcher.core.openExternal
import dev.claralivia.launcher.ui.DESIGN_WIDTH
import dev.claralivia.launcher.ui.Section
import dev.claralivia.launcher.ui.Theme
import dev.claralivia.launcher.ui.withNavigationRail

/** Every installed app, with search. */
class AppDrawerActivity : Activity() {
    private lateinit var apps: AppRepository
    private lateinit var search: EditText
    private lateinit var menu: AppContextMenu
    private var all: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
    private val unit by lazy { resources.displayMetrics.widthPixels / DESIGN_WIDTH }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val tile = recycled as? AppTileView ?: AppTileView(this@AppDrawerActivity, unit)
            val app = shown[position]
            tile.bind(app.label, apps.icon(app.packageName))
            return tile
        }
    }

    private val uninstalled = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val removed = intent.data?.schemeSpecificPart ?: return
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            apps.forget(removed)
            all = all.filter { it.packageName != removed }
            applyFilter()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The keyboard only opens when the search box is touched.
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        apps = AppRepository(this)
        all = apps.installed()
        shown = all

        val root = FrameLayout(this).apply { setBackgroundColor(Theme.BACKGROUND) }
        root.addView(header(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(64)).apply {
            setMargins(px(16), px(16), px(16), 0)
        })
        root.addView(grid(), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            topMargin = px(96)
        })
        menu = AppContextMenu(this, root, apps, unit)
        setContentView(withNavigationRail(Section.APPS, root))
        root.isFocusableInTouchMode = true
        root.requestFocus()
        enterImmersiveMode()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(uninstalled, IntentFilter(Intent.ACTION_PACKAGE_REMOVED).apply { addDataScheme("package") })
    }

    override fun onStop() {
        unregisterReceiver(uninstalled)
        menu.close()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (menu.isOpen) menu.close() else super.onBackPressed()
    }

    private fun header() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val title = TextView(context).apply {
            val text = getString(R.string.drawer_title)
            this.text = SpannableString(text).apply { setSpan(ForegroundColorSpan(Theme.ORANGE), text.length - 1, text.length, 0) }
            setTextColor(Theme.TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 34 * unit)
            typeface = Theme.black
            letterSpacing = -0.03f
        }
        addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        search = searchBox()
        addView(search, LinearLayout.LayoutParams(px(280), px(52)))
    }

    private fun searchBox() = EditText(this).apply {
        setHint(R.string.search)
        setHintTextColor(Theme.MUTED)
        setTextColor(Theme.TEXT)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, 16 * unit)
        typeface = Theme.semiBold
        setSingleLine()
        imeOptions = EditorInfo.IME_ACTION_DONE
        background = rounded(Theme.CARD, 26, Theme.BORDER, 1)
        setPadding(px(22), 0, px(22), 0)
        gravity = Gravity.CENTER_VERTICAL
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
    }

    private fun grid() = GridView(this).apply {
        numColumns = COLUMNS
        stretchMode = GridView.STRETCH_COLUMN_WIDTH
        verticalSpacing = px(12)
        horizontalSpacing = px(12)
        selector = rounded(Color.argb(40, 238, 236, 231), 22, Theme.ORANGE, 2)
        setDrawSelectorOnTop(true)
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        clipToPadding = false
        setPadding(px(16), 0, px(16), px(16))
        adapter = this@AppDrawerActivity.adapter
        setOnItemClickListener { _, _, position, _ ->
            menu.close()
            openExternal(shown[position].launchIntent)
        }
        setOnItemLongClickListener { _, view, position, _ ->
            menu.open(shown[position], view)
            true
        }
    }

    private fun applyFilter() {
        shown = apps.filter(all, search.text.toString())
        adapter.notifyDataSetChanged()
    }

    private fun rounded(fill: Int, radius: Int, stroke: Int, strokeWidth: Int) = GradientDrawable().apply {
        cornerRadius = radius * unit
        setColor(fill)
        setStroke(strokeWidth, stroke)
    }

    private fun px(value: Int) = (value * unit).toInt()

    private companion object {
        const val COLUMNS = 5
    }
}
