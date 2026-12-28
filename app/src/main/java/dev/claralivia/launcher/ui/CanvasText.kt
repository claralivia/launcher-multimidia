package dev.claralivia.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils

/** Text and card drawing shared by the canvas views. Not thread safe: use it from the UI thread. */
class CanvasPainter {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val bitmap = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG)

    /** Draws [value] and returns its width. */
    fun text(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int = Theme.TEXT,
        face: Typeface = Theme.regular,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
    ): Float {
        configure(size, face, spacing)
        text.color = color
        text.textAlign = align
        canvas.drawText(value, x, y, text)
        return text.measureText(value)
    }

    fun width(value: String, size: Float, face: Typeface): Float {
        configure(size, face, 0f)
        return text.measureText(value)
    }

    fun ellipsize(value: String, size: Float, face: Typeface, maxWidth: Float): String {
        configure(size, face, 0f)
        return TextUtils.ellipsize(value, text, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    fun card(canvas: Canvas, bounds: RectF, color: Int = Theme.CARD, radius: Float = 22f) {
        fill.color = color
        canvas.drawRoundRect(bounds, radius, radius, fill)
        stroke.color = Theme.BORDER
        stroke.strokeWidth = 1f
        canvas.drawRoundRect(bounds, radius, radius, stroke)
    }

    private fun configure(size: Float, face: Typeface, spacing: Float) {
        text.textSize = size
        text.typeface = face
        text.letterSpacing = spacing
    }
}
