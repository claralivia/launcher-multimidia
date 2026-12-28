package dev.claralivia.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/** Instrument-panel dials, drawn in code. Shaders are built once around (0,0) and the canvas is moved to each dial. */
object Gauges {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val rim = LinearGradient(0f, -84f, 0f, 84f, intArrayOf(Color.rgb(241, 241, 243), Color.rgb(109, 111, 118), Color.rgb(44, 45, 49)),
        floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    private val face = RadialGradient(0f, 0f, 80f, intArrayOf(Color.rgb(43, 44, 49), Color.rgb(20, 21, 24), Color.rgb(8, 9, 10)),
        floatArrayOf(0f, 0.8f, 1f), Shader.TileMode.CLAMP)
    private val box = RectF()
    private val needle = Path()

    private fun x(r: Float, a: Float) = (r * Math.cos(Math.toRadians(a.toDouble()))).toFloat()
    private fun y(r: Float, a: Float) = (r * Math.sin(Math.toRadians(a.toDouble()))).toFloat()

    private fun arc(c: Canvas, r: Float, from: Float, sweep: Float, color: Int, width: Float, round: Boolean = false) {
        line.color = color; line.strokeWidth = width; line.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        box.set(-r, -r, r, r)
        c.drawArc(box, from, sweep, false, line)
    }

    private fun write(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, face: Typeface) {
        text.textSize = size; text.color = color; text.typeface = face
        c.drawText(s, x, y, text)
    }

    /** A dial of radius [radius]: scale 0..[max] with a number every [step], orange needle at [value]. */
    fun dial(c: Canvas, cx: Float, cy: Float, radius: Float, max: Float, step: Int, value: Float, shown: String, unit: String, redFrom: Float = 0f) {
        c.save(); c.translate(cx, cy); c.scale(radius / 80f, radius / 80f)      // everything below is for radius 80
        val r = 80f
        fill.color = Color.BLACK; fill.shader = rim; c.drawCircle(0f, 0f, r + 4, fill)
        fill.shader = face; c.drawCircle(0f, 0f, r, fill); fill.shader = null
        if (redFrom > 0) arc(c, r - 6, 135 + 270 * redFrom / max, 270 * (1 - redFrom / max), Color.rgb(229, 72, 59), 5f)
        val frac = (value / max).coerceIn(0f, 1f)
        if (frac > 0.003f) arc(c, r - 6, 135f, 270 * frac, Theme.ORANGE, 5f)
        val n = (max / step).toInt()
        for (i in 0..n * 4) {
            val a = 135f + 270f * i / (n * 4)
            val big = i % 4 == 0
            val inner = r - if (big) 20 else 15
            line.color = Color.argb(if (big) 255 else 115, 238, 236, 231); line.strokeWidth = if (big) 2f else 1f; line.strokeCap = Paint.Cap.BUTT
            c.drawLine(x(r - 11, a), y(r - 11, a), x(inner, a), y(inner, a), line)
            if (big) write(c, (i / 4 * step).toString(), x(r - 30, a), y(r - 30, a) + 3.5f, 10f, Color.rgb(201, 200, 196), Theme.semiBold)
        }
        val a = 135 + 270 * frac
        needle.reset()
        needle.moveTo(x(r - 13, a), y(r - 13, a)); needle.lineTo(x(5f, a + 90), y(5f, a + 90))
        needle.lineTo(x(14f, a + 180), y(14f, a + 180)); needle.lineTo(x(5f, a - 90), y(5f, a - 90)); needle.close()
        fill.color = Color.argb(110, 0, 0, 0); c.save(); c.translate(0f, 3f); c.drawPath(needle, fill); c.restore()
        fill.color = Theme.ORANGE; c.drawPath(needle, fill)
        fill.color = Color.BLACK; fill.shader = rim; c.save(); c.scale(0.14f, 0.14f); c.drawCircle(0f, 0f, 72f, fill); c.restore(); fill.shader = null
        fill.color = Color.rgb(26, 27, 30); c.drawCircle(0f, 0f, 5f, fill)
        write(c, shown, 0f, 40f, 24f, Theme.TEXT, Theme.black)
        write(c, unit, 0f, 54f, 10f, Theme.MUTED, Theme.regular)
        c.restore()
    }

    /** The small half-moon gauge (engine temperature, battery). */
    fun half(c: Canvas, cx: Float, cy: Float, frac: Float?, label: String, low: String, high: String, shown: String, scale: Float = 1f) {
        c.save(); c.translate(cx, cy); c.scale(scale, scale)
        arc(c, 34f, 180f, 180f, Color.argb(40, 238, 236, 231), 6f, true)
        val f = frac?.coerceIn(0f, 1f) ?: 0f
        if (f > 0.01f) arc(c, 34f, 180f, 180 * f, Theme.ORANGE, 6f, true)
        val a = 180 + 180 * f
        line.color = Theme.TEXT; line.strokeWidth = 2.5f; line.strokeCap = Paint.Cap.ROUND
        c.drawLine(0f, 0f, x(28f, a), y(28f, a), line)
        fill.color = Theme.TEXT; c.drawCircle(0f, 0f, 4f, fill)
        write(c, low, -34f, 13f, 9f, Theme.MUTED, Theme.regular)
        write(c, high, 34f, 13f, 9f, Theme.MUTED, Theme.regular)
        write(c, shown, 0f, 22f, 16f, Theme.TEXT, Theme.black)
        write(c, label, 0f, -42f, 10f, Theme.MUTED, Theme.regular)
        c.restore()
    }
}
