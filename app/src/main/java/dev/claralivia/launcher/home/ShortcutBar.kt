package dev.claralivia.launcher.home

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Icons
import dev.claralivia.launcher.ui.Theme

/** The bottom row: app shortcuts and, always last, the voice button. */
class ShortcutBar(private val painter: CanvasPainter, private val voiceLabel: String) {
    var shortcuts: List<Shortcut> = emptyList()
        set(value) {
            field = value
            layout()
        }

    private var buttons: List<RectF> = emptyList()
    private var voiceButton = RectF()

    fun targetAt(x: Float, y: Float): Target? {
        if (voiceButton.contains(x, y)) return Target.Microphone
        val index = buttons.indexOfFirst { it.contains(x, y) }
        return if (index >= 0) Target.ShortcutButton(index) else null
    }

    fun draw(canvas: Canvas, pressed: Target?) {
        shortcuts.forEachIndexed { index, shortcut ->
            val bounds = buttons[index]
            if (pressed == Target.ShortcutButton(index)) {
                painter.fill.color = Color.argb(34, 238, 236, 231)
                canvas.drawRoundRect(bounds, RADIUS, RADIUS, painter.fill)
            }
            painter.stroke.strokeWidth = 1f
            painter.stroke.color = Color.argb(44, 238, 236, 231)
            canvas.drawRoundRect(bounds, RADIUS, RADIUS, painter.stroke)
            drawContent(canvas, bounds, shortcut.icon, shortcut.label, Theme.ORANGE, Theme.TEXT)
        }
        painter.fill.color = if (pressed == Target.Microphone) Theme.ORANGE else Theme.TEXT
        canvas.drawRoundRect(voiceButton, RADIUS, RADIUS, painter.fill)
        drawContent(canvas, voiceButton, "mic", voiceLabel, Theme.INK, Theme.INK)
    }

    private fun drawContent(canvas: Canvas, bounds: RectF, icon: String, label: String, iconColor: Int, textColor: Int) {
        val start = bounds.centerX() - (painter.width(label, 15f, Theme.semiBold) + ICON_SPACE) / 2
        Icons.draw(canvas, icon, start + 10f, bounds.centerY(), 20f, iconColor)
        painter.text(canvas, label, start + ICON_SPACE, bounds.centerY() + 5.5f, 15f, textColor, Theme.semiBold)
    }

    /** Buttons share the width in proportion to their labels. */
    private fun layout() {
        val natural = shortcuts.map { painter.width(it.label, 15f, Theme.semiBold) + ICON_SPACE }
        val extra = if (shortcuts.isEmpty()) 0f else (WIDTH - GAP * shortcuts.size - natural.sum() - VOICE_WIDTH) / shortcuts.size
        var x = LEFT
        buttons = natural.map { width ->
            RectF(x, TOP, x + width + extra, BOTTOM).also { x = it.right + GAP }
        }
        voiceButton = RectF(x, TOP, LEFT + WIDTH, BOTTOM)
    }

    private companion object {
        const val LEFT = 92f
        const val WIDTH = 916f
        const val TOP = 534f
        const val BOTTOM = 580f
        const val GAP = 10f
        const val ICON_SPACE = 28f
        const val VOICE_WIDTH = 104f
        const val RADIUS = 23f
    }
}
