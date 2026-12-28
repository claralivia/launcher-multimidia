package dev.claralivia.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** Thin icons drawn in code, so the app needs no image files. */
object Icons {
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val box = RectF()

    /** Draws [name] centred in the square (cx - s/2 .. cx + s/2). */
    fun draw(c: Canvas, name: String, cx: Float, cy: Float, s: Float, color: Int) {
        line.color = color; fill.color = color
        line.strokeWidth = s * 0.07f
        c.save(); c.translate(cx - s / 2, cy - s / 2)
        when (name) {
            "globe" -> {
                c.drawCircle(.5f * s, .5f * s, .40f * s, line)
                c.drawLine(.10f * s, .5f * s, .90f * s, .5f * s, line)
                box.set(.32f * s, .10f * s, .68f * s, .90f * s); c.drawOval(box, line)
            }
            "instagram" -> {
                box.set(.12f * s, .12f * s, .88f * s, .88f * s); c.drawRoundRect(box, s * .22f, s * .22f, line)
                c.drawCircle(.5f * s, .5f * s, s * .17f, line)
                c.drawCircle(.72f * s, .28f * s, s * .045f, fill)
            }
            "mail" -> {
                box.set(.10f * s, .20f * s, .90f * s, .80f * s); c.drawRoundRect(box, s * .12f, s * .12f, line)
                path.reset(); path.moveTo(.16f * s, .30f * s); path.lineTo(.5f * s, .55f * s); path.lineTo(.84f * s, .30f * s); c.drawPath(path, line)
            }
            "music" -> {
                c.drawCircle(.32f * s, .74f * s, s * .13f, line)
                c.drawCircle(.70f * s, .66f * s, s * .13f, line)
                c.drawLine(.45f * s, .74f * s, .45f * s, .22f * s, line)
                c.drawLine(.83f * s, .66f * s, .83f * s, .14f * s, line)
                c.drawLine(.45f * s, .22f * s, .83f * s, .14f * s, line)
            }
            "play" -> { path.reset(); path.moveTo(.26f * s, .14f * s); path.lineTo(.84f * s, .5f * s); path.lineTo(.26f * s, .86f * s); path.close(); c.drawPath(path, fill) }
            "pause" -> { box.set(.22f * s, .14f * s, .42f * s, .86f * s); c.drawRoundRect(box, s * .05f, s * .05f, fill)
                box.set(.58f * s, .14f * s, .78f * s, .86f * s); c.drawRoundRect(box, s * .05f, s * .05f, fill) }
            "next" -> { path.reset(); path.moveTo(.16f * s, .16f * s); path.lineTo(.66f * s, .5f * s); path.lineTo(.16f * s, .84f * s); path.close(); c.drawPath(path, fill)
                box.set(.72f * s, .16f * s, .86f * s, .84f * s); c.drawRoundRect(box, s * .04f, s * .04f, fill) }
            "prev" -> { path.reset(); path.moveTo(.84f * s, .16f * s); path.lineTo(.34f * s, .5f * s); path.lineTo(.84f * s, .84f * s); path.close(); c.drawPath(path, fill)
                box.set(.14f * s, .16f * s, .28f * s, .84f * s); c.drawRoundRect(box, s * .04f, s * .04f, fill) }
            "mic" -> {
                box.set(.36f * s, .06f * s, .64f * s, .56f * s); c.drawRoundRect(box, s * .14f, s * .14f, line)
                box.set(.22f * s, .28f * s, .78f * s, .76f * s); c.drawArc(box, 0f, 180f, false, line)
                c.drawLine(.5f * s, .76f * s, .5f * s, .92f * s, line); c.drawLine(.36f * s, .92f * s, .64f * s, .92f * s, line)
            }
            "radio" -> {
                box.set(.10f * s, .34f * s, .90f * s, .84f * s); c.drawRoundRect(box, s * .09f, s * .09f, line)
                c.drawLine(.28f * s, .34f * s, .72f * s, .12f * s, line)
                c.drawCircle(.34f * s, .59f * s, s * .11f, line)
                c.drawLine(.58f * s, .52f * s, .78f * s, .52f * s, line)
                c.drawLine(.58f * s, .66f * s, .78f * s, .66f * s, line)
            }
            "maps" -> {
                path.reset()
                path.moveTo(.5f * s, .90f * s)
                path.cubicTo(.20f * s, .58f * s, .22f * s, .44f * s, .22f * s, .36f * s)
                path.cubicTo(.22f * s, .20f * s, .35f * s, .10f * s, .5f * s, .10f * s)
                path.cubicTo(.65f * s, .10f * s, .78f * s, .20f * s, .78f * s, .36f * s)
                path.cubicTo(.78f * s, .44f * s, .80f * s, .58f * s, .5f * s, .90f * s)
                c.drawPath(path, line)
                c.drawCircle(.5f * s, .37f * s, s * .10f, line)
            }
            "waze" -> {
                box.set(.12f * s, .14f * s, .88f * s, .74f * s); c.drawRoundRect(box, s * .28f, s * .28f, line)
                path.reset(); path.moveTo(.30f * s, .70f * s); path.lineTo(.24f * s, .88f * s); path.lineTo(.44f * s, .74f * s); c.drawPath(path, line)
                c.drawCircle(.38f * s, .38f * s, s * .02f, line); c.drawCircle(.62f * s, .38f * s, s * .02f, line)
                box.set(.36f * s, .34f * s, .64f * s, .60f * s); c.drawArc(box, 25f, 130f, false, line)
            }
            "youtube" -> {
                box.set(.08f * s, .22f * s, .92f * s, .78f * s); c.drawRoundRect(box, s * .17f, s * .17f, line)
                path.reset(); path.moveTo(.42f * s, .37f * s); path.lineTo(.64f * s, .5f * s); path.lineTo(.42f * s, .63f * s); path.close(); c.drawPath(path, fill)
            }
            "zlink" -> {
                box.set(.30f * s, .08f * s, .70f * s, .92f * s); c.drawRoundRect(box, s * .09f, s * .09f, line)
                c.drawLine(.44f * s, .80f * s, .56f * s, .80f * s, line)
                box.set(.38f * s, .30f * s, .62f * s, .54f * s); c.drawArc(box, 200f, 140f, false, line)
                box.set(.44f * s, .38f * s, .56f * s, .50f * s); c.drawArc(box, 200f, 140f, false, line)
            }
            "bluetooth" -> {
                path.reset()
                path.moveTo(.28f * s, .32f * s); path.lineTo(.72f * s, .68f * s); path.lineTo(.5f * s, .88f * s); path.lineTo(.5f * s, .12f * s)
                path.lineTo(.72f * s, .32f * s); path.lineTo(.28f * s, .68f * s)
                c.drawPath(path, line)
            }
            "settings" -> {
                c.drawCircle(.5f * s, .5f * s, s * .30f, line)
                c.drawCircle(.5f * s, .5f * s, s * .11f, line)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
                    c.drawLine(.5f * s + ca * s * .30f, .5f * s + sa * s * .30f, .5f * s + ca * s * .40f, .5f * s + sa * s * .40f, line)
                }
            }
            "car" -> {
                path.reset()
                path.moveTo(.10f * s, .66f * s); path.lineTo(.10f * s, .52f * s); path.lineTo(.24f * s, .50f * s); path.lineTo(.34f * s, .30f * s)
                path.lineTo(.66f * s, .30f * s); path.lineTo(.78f * s, .50f * s); path.lineTo(.90f * s, .54f * s); path.lineTo(.90f * s, .66f * s); path.close()
                c.drawPath(path, line)
                c.drawCircle(.30f * s, .68f * s, s * .08f, line); c.drawCircle(.70f * s, .68f * s, s * .08f, line)
            }
            "grid" -> {
                for (i in 0 until 3) for (j in 0 until 3) c.drawCircle((.24f + .26f * i) * s, (.24f + .26f * j) * s, s * .065f, fill)
            }
            "sun" -> {
                c.drawCircle(.5f * s, .5f * s, s * .17f, line)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0); val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
                    c.drawLine(.5f * s + ca * s * .28f, .5f * s + sa * s * .28f, .5f * s + ca * s * .40f, .5f * s + sa * s * .40f, line)
                }
            }
            "cloud", "rain" -> {
                path.reset()
                path.moveTo(.26f * s, .64f * s)
                path.cubicTo(.06f * s, .64f * s, .06f * s, .38f * s, .28f * s, .38f * s)
                path.cubicTo(.32f * s, .18f * s, .66f * s, .16f * s, .70f * s, .40f * s)
                path.cubicTo(.92f * s, .38f * s, .94f * s, .64f * s, .74f * s, .64f * s)
                path.close()
                c.drawPath(path, line)
                if (name == "rain") for (i in 0 until 3) c.drawLine((.32f + .18f * i) * s, .74f * s, (.28f + .18f * i) * s, .90f * s, line)
            }
        }
        c.restore()
    }
}
