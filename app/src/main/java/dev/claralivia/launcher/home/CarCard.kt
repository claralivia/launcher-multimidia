package dev.claralivia.launcher.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Theme
import dev.claralivia.launcher.weather.Weather

/** The car, with the clock and the weather. */
class CarCard(private val painter: CanvasPainter, private val photo: Bitmap?) {
    private val glow = RadialGradient(714f, 214f, 300f, Color.rgb(60, 61, 68), Theme.CARD, Shader.TileMode.CLAMP)
    private val shadow = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(Color.argb(200, 0, 0, 0), Color.argb(90, 0, 0, 0), Color.TRANSPARENT),
        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
    )

    fun draw(canvas: Canvas, time: String, date: String, weather: Weather?, pressed: Boolean) {
        painter.fill.shader = glow
        painter.card(canvas, HomeLayout.car, if (pressed) Theme.CARD_PRESSED else Theme.CARD)
        painter.fill.shader = null

        painter.text(canvas, time, 440f, 76f, 62f, face = Theme.black, spacing = -0.04f)
        if (weather != null) {
            val degree = painter.text(canvas, "°", 986f, 58f, 28f, Theme.ORANGE, Theme.black, Paint.Align.RIGHT)
            painter.text(canvas, weather.temperature.toString(), 986f - degree, 58f, 28f, face = Theme.black, align = Paint.Align.RIGHT)
            val place = if (weather.city.isEmpty()) date else "${weather.city} · $date"
            painter.text(canvas, place, 986f, 82f, 13f, Theme.MUTED, align = Paint.Align.RIGHT)
        } else {
            painter.text(canvas, date, 986f, 58f, 15f, Theme.MUTED, align = Paint.Align.RIGHT)
        }

        canvas.save()
        canvas.translate(714f, 300f)
        canvas.scale(255f, 15f)
        painter.fill.color = Color.BLACK
        painter.fill.shader = shadow
        canvas.drawCircle(0f, 0f, 1f, painter.fill)
        painter.fill.shader = null
        canvas.restore()

        photo?.let { canvas.drawBitmap(it, null, RectF(454f, 92f, 974f, 92f + 520f * it.height / it.width), painter.bitmap) }
    }
}
