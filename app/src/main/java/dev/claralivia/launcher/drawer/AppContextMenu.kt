package dev.claralivia.launcher.drawer

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import dev.claralivia.launcher.R
import dev.claralivia.launcher.apps.AppEntry
import dev.claralivia.launcher.apps.AppRepository
import dev.claralivia.launcher.core.openExternal
import dev.claralivia.launcher.music.CompanionApp
import dev.claralivia.launcher.ui.Theme

/** The long-press menu of an app: open, details and uninstall. */
class AppContextMenu(
    private val activity: Activity,
    private val container: FrameLayout,
    private val apps: AppRepository,
    private val unit: Float,
) {
    private var card: LinearLayout? = null
    val isOpen: Boolean get() = card != null

    fun close() {
        card?.let(container::removeView)
        card = null
    }

    fun open(app: AppEntry, anchor: View) {
        close()
        val menu = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(px(6), px(6), px(6), px(6))
            background = GradientDrawable().apply {
                cornerRadius = 22 * unit
                setColor(Theme.CARD)
                setStroke(2, Theme.ORANGE)
            }
        }
        val uri = Uri.parse("package:${app.packageName}")
        menu.item(R.string.app_open) { activity.openExternal(app.launchIntent) }
        menu.item(R.string.app_info) { activity.openExternal(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)) }
        when {
            // The player is part of this launcher and is never offered for removal.
            app.packageName == CompanionApp.PACKAGE -> Unit
            apps.isSystemApp(app.packageName) -> menu.item(R.string.app_system, enabled = false) {}
            else -> menu.item(R.string.app_uninstall) { activity.startActivity(Intent(Intent.ACTION_DELETE, uri)) }
        }
        place(menu, anchor)
        card = menu
    }

    /** Next to the icon, kept inside the screen. */
    private fun place(menu: LinearLayout, anchor: View) {
        val anchorAt = IntArray(2).also(anchor::getLocationInWindow)
        val origin = IntArray(2).also(container::getLocationInWindow)
        val width = px(242)
        val height = px(12 + 52 * menu.childCount)
        val x = (anchorAt[0] - origin[0] + anchor.width / 2 - width / 2).coerceIn(px(16), container.width - width - px(16))
        val y = (anchorAt[1] - origin[1] + anchor.height - px(20)).coerceAtMost(container.height - height - px(16))
        container.addView(menu, FrameLayout.LayoutParams(width, height).apply {
            leftMargin = x
            topMargin = y
        })
    }

    private fun LinearLayout.item(label: Int, enabled: Boolean = true, action: () -> Unit) {
        val view = TextView(activity).apply {
            setText(label)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 16 * unit)
            typeface = Theme.semiBold
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(20), 0, px(20), 0)
            setTextColor(if (enabled) Theme.TEXT_BRIGHT else Theme.MUTED)
            isFocusable = enabled
            if (enabled) setOnClickListener {
                close()
                action()
            }
        }
        addView(view, LinearLayout.LayoutParams(px(230), px(52)))
    }

    private fun px(value: Int) = (value * unit).toInt()
}
