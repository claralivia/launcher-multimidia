package dev.claralivia.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import dev.claralivia.launcher.R

/** The sections of the numbered menu on the left, the same on every screen. */
enum class Section(val label: Int) {
    HOME(R.string.section_home),
    MUSIC(R.string.section_music),
    CAR(R.string.section_car),
    APPS(R.string.section_apps),
}

/** Geometry and drawing of the menu, in the 1024x600 design grid. */
object NavigationRail {
    const val WIDTH = 76f
    private const val FIRST = 189f
    private const val STEP = 76f

    fun bounds(section: Section): RectF {
        val center = FIRST + section.ordinal * STEP
        return RectF(0f, center - 33f, WIDTH, center + 43f)
    }

    fun sectionAt(x: Float, y: Float): Section? = Section.values().firstOrNull { bounds(it).contains(x, y) }

    fun draw(canvas: Canvas, painter: CanvasPainter, selected: Section, labels: List<String>, height: Float) {
        painter.fill.color = Color.argb(38, 238, 236, 231)
        canvas.drawRect(WIDTH - 1f, 0f, WIDTH, height, painter.fill)
        val brand = painter.text(canvas, "C", 25f, 47f, 30f, face = Theme.black)
        painter.text(canvas, ".", 25f + brand, 47f, 30f, Theme.ORANGE, Theme.black)
        Section.values().forEach { section ->
            val index = section.ordinal
            val center = FIRST + index * STEP
            val active = section == selected
            if (active) {
                painter.fill.color = Theme.ORANGE
                canvas.drawCircle(38f, center, 19f, painter.fill)
            }
            val numberColor = if (active) Theme.INK else Theme.MUTED
            painter.text(canvas, "0${index + 1}", 38f, center + 4.5f, 13f, numberColor, Theme.black, Paint.Align.CENTER)
            painter.text(canvas, labels[index], 38f, center + 32f, 11f, Theme.MUTED, align = Paint.Align.CENTER)
            if (index < Section.values().lastIndex) {
                painter.fill.color = Color.argb(50, 238, 236, 231)
                canvas.drawRect(37.5f, center + 39f, 38.5f, center + 54f, painter.fill)
            }
        }
    }
}
