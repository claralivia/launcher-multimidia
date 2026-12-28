package dev.claralivia.launcher.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import dev.claralivia.launcher.car.CarActivity
import dev.claralivia.launcher.core.openExternal
import dev.claralivia.launcher.drawer.AppDrawerActivity
import dev.claralivia.launcher.home.HomeActivity
import dev.claralivia.launcher.music.CompanionApp

/** Opens the screen behind a menu entry, without transition so the menu seems to stay in place. */
fun Activity.navigateTo(section: Section) {
    when (section) {
        // The launcher's own screens stay in its task: the flags used for other apps would only bring home forward.
        Section.HOME -> startActivity(Intent(this, HomeActivity::class.java))
        Section.CAR -> startActivity(Intent(this, CarActivity::class.java))
        Section.APPS -> startActivity(Intent(this, AppDrawerActivity::class.java))
        Section.MUSIC -> packageManager.getLaunchIntentForPackage(CompanionApp.PACKAGE)?.let(::openExternal) ?: return
    }
    @Suppress("DEPRECATION")
    overridePendingTransition(0, 0)
}

/** Puts the menu to the left of [content], for the screens that are not the home screen. */
fun Activity.withNavigationRail(section: Section, content: View): View {
    val width = (NavigationRail.WIDTH * resources.displayMetrics.widthPixels / DESIGN_WIDTH).toInt()
    return LinearLayout(this).apply {
        addView(NavigationRailView(this@withNavigationRail, section), LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT))
        addView(content, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
    }
}

const val DESIGN_WIDTH = 1024f
const val DESIGN_HEIGHT = 600f

@SuppressLint("ViewConstructor")
private class NavigationRailView(private val activity: Activity, private val selected: Section) : View(activity as Context) {
    private val painter = CanvasPainter()
    private val labels = Section.values().map { activity.getString(it.label) }
    private val scale get() = width / NavigationRail.WIDTH

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Theme.BACKGROUND)
        canvas.save()
        canvas.scale(scale, scale)
        NavigationRail.draw(canvas, painter, selected, labels, height / scale)
        canvas.restore()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val section = NavigationRail.sectionAt(event.x / scale, event.y / scale)
        if (section != null && section != selected) {
            activity.navigateTo(section)
            activity.finish()
        }
        return true
    }
}
