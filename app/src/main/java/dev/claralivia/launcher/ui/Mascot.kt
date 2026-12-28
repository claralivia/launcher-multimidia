package dev.claralivia.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/** A round little animal drawn in code (no pictures): jumps and squashes with the bass, opens the mouth with the volume, blinks, sleeps when paused. */
object Mascot {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val path = Path()

    fun draw(c: Canvas, cx: Float, cy: Float, size: Float, bass: Float, level: Float, eyesClosed: Boolean, asleep: Boolean, nowMs: Long) {
        val jump = bass * size * 0.14f
        val sy = 1f - 0.13f * bass; val sx = 1f + 0.09f * bass
        val rad = size * 0.38f
        val y = cy - jump + (if (asleep) rad * 0.06f else 0f)
        c.save()
        c.translate(cx, y + rad * (1 - sy)); c.scale(sx, sy)
        val body = Color.rgb(214, 217, 222); val dark = Color.rgb(26, 29, 34); val ear = Color.rgb(150, 156, 165)
        // ears
        p.style = Paint.Style.FILL; p.color = ear
        for (side in intArrayOf(-1, 1)) {
            path.reset()
            path.moveTo(side * rad * 0.35f, -rad * 0.80f)
            path.lineTo(side * rad * 0.95f, -rad * 1.28f - bass * rad * 0.12f)
            path.lineTo(side * rad * 0.98f, -rad * 0.38f)
            path.close(); c.drawPath(path, p)
        }
        // body
        p.color = body; c.drawCircle(0f, 0f, rad, p)
        // belly
        p.color = Color.rgb(236, 238, 241); r.set(-rad * 0.55f, rad * 0.05f, rad * 0.55f, rad * 0.9f); c.drawOval(r, p)
        // eyes
        p.color = dark
        val ey = -rad * 0.18f; val ex = rad * 0.36f
        if (eyesClosed) {
            p.style = Paint.Style.STROKE; p.strokeWidth = rad * 0.07f; p.strokeCap = Paint.Cap.ROUND
            c.drawArc(-ex - rad * 0.14f, ey - rad * 0.06f, -ex + rad * 0.14f, ey + rad * 0.12f, 0f, 180f, false, p)
            c.drawArc(ex - rad * 0.14f, ey - rad * 0.06f, ex + rad * 0.14f, ey + rad * 0.12f, 0f, 180f, false, p)
            p.style = Paint.Style.FILL
        } else {
            c.drawCircle(-ex, ey, rad * 0.11f, p); c.drawCircle(ex, ey, rad * 0.11f, p)
            p.color = Color.WHITE; c.drawCircle(-ex + rad * 0.035f, ey - rad * 0.035f, rad * 0.035f, p); c.drawCircle(ex + rad * 0.035f, ey - rad * 0.035f, rad * 0.035f, p)
        }
        // mouth: opens with the volume
        p.color = dark
        val mo = rad * (0.04f + 0.30f * level)
        r.set(-rad * 0.16f, rad * 0.22f, rad * 0.16f, rad * 0.22f + mo * 2)
        if (mo > rad * 0.07f) { c.drawOval(r, p); p.color = Color.rgb(200, 120, 125); r.set(-rad * 0.09f, rad * 0.22f + mo * 1.2f, rad * 0.09f, rad * 0.22f + mo * 1.9f); c.drawOval(r, p) }
        else { p.style = Paint.Style.STROKE; p.strokeWidth = rad * 0.06f; p.strokeCap = Paint.Cap.ROUND; c.drawArc(-rad * 0.16f, rad * 0.12f, rad * 0.16f, rad * 0.36f, 20f, 140f, false, p); p.style = Paint.Style.FILL }
        c.restore()
        if (asleep) {
            p.color = Color.argb(200, 214, 217, 222); p.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            val k = ((nowMs / 700) % 3).toInt()
            p.textSize = size * (0.16f + 0.05f * k)
            c.drawText("z", cx + rad * 0.9f + k * size * 0.06f, cy - rad * 0.7f - k * size * 0.1f, p)
        }
    }
}
