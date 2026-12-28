package dev.claralivia.launcher.home

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Mascot
import dev.claralivia.launcher.ui.Theme

/** A mascot and spectrum bars driven by the frequencies the player reports. */
class MusicVisualizer(private val painter: CanvasPainter) {
    private val bars = FloatArray(BARS)
    private var bass = 0f
    private var level = 0f
    private var blinkUntil = 0L
    private var nextBlink = 0L

    /** Rises fast and falls slowly. */
    fun feed(bands: FloatArray) {
        var low = 0f
        var total = 0f
        for (i in bars.indices) {
            val value = bands.getOrElse(i) { 0f }
            bars[i] = if (value > bars[i]) bars[i] + (value - bars[i]) * 0.65f else bars[i] * 0.86f
            total += bars[i]
            if (i < BASS_BARS) low += bars[i]
        }
        bass = (low / BASS_BARS).coerceIn(0f, 1f)
        level = (total / BARS * 1.8f).coerceIn(0f, 1f)
    }

    fun draw(canvas: Canvas, bounds: RectF) {
        painter.fill.color = Color.rgb(28, 29, 33)
        canvas.drawRoundRect(bounds, 14f, 14f, painter.fill)
        val now = System.currentTimeMillis()
        if (now > nextBlink) {
            blinkUntil = now + 140
            nextBlink = now + 2500 + now % 2000
        }
        Mascot.draw(canvas, bounds.centerX(), bounds.top + bounds.height() * 0.36f, bounds.width() * 0.60f, bass, level, now < blinkUntil, false, now)
        val left = bounds.left + 8f
        val barWidth = (bounds.width() - 16f - 2f * (BARS - 1)) / BARS
        painter.fill.color = Theme.ORANGE
        for (i in bars.indices) {
            val x = left + i * (barWidth + 2f)
            val top = bounds.bottom - 7f - maxOf(2f, bars[i] * bounds.height() * 0.28f)
            canvas.drawRoundRect(x, top, x + barWidth, bounds.bottom - 7f, barWidth / 2, barWidth / 2, painter.fill)
        }
    }

    private companion object {
        const val BARS = 24
        const val BASS_BARS = 3
    }
}
