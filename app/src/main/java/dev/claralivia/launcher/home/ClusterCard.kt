package dev.claralivia.launcher.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import dev.claralivia.launcher.R
import dev.claralivia.launcher.obd.ConnectionState
import dev.claralivia.launcher.obd.ObdRepository
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Gauges
import dev.claralivia.launcher.ui.Theme
import kotlin.math.abs

/** The instrument panel: speed, RPM, engine temperature and battery. */
class ClusterCard(
    private val context: Context,
    private val painter: CanvasPainter,
    private val obd: ObdRepository,
    private val carModel: String,
) {
    private val background = LinearGradient(0f, 344f, 0f, 520f, Color.rgb(23, 24, 27), Color.rgb(38, 39, 44), Shader.TileMode.CLAMP)
    private var needleSpeed = 0f
    private var needleRpm = 0f

    /** Moves the needles a step towards the readings; true while they are still travelling. */
    fun animate(): Boolean {
        val speed = (obd.reading.speedKmh ?: 0).toFloat()
        val rpm = (obd.reading.rpm ?: 0).toFloat()
        needleSpeed += (speed - needleSpeed) * NEEDLE_EASING
        needleRpm += (rpm - needleRpm) * NEEDLE_EASING
        if (abs(speed - needleSpeed) < 0.5f) needleSpeed = speed
        if (abs(rpm - needleRpm) < 10f) needleRpm = rpm
        return needleSpeed != speed || needleRpm != rpm
    }

    fun draw(canvas: Canvas, pressed: Boolean) {
        painter.fill.shader = background
        painter.card(canvas, HomeLayout.cluster, if (pressed) Theme.CARD_PRESSED else Theme.CARD)
        painter.fill.shader = null

        val reading = obd.reading
        Gauges.dial(canvas, 534f, 432f, 80f, 200f, 40, needleSpeed, reading.speedKmh?.toString() ?: "--", "km/h")
        Gauges.dial(canvas, 892f, 432f, 80f, 8f, 1, needleRpm / 1000f, reading.rpm?.toString() ?: "--", "rpm x1000", redFrom = 6f)
        Gauges.half(
            canvas, 672f, 430f, reading.coolantC?.let { (it - 40) / 80f },
            context.getString(R.string.gauge_engine), "C", "H", reading.coolantC?.let { "$it°" } ?: "--",
        )
        Gauges.half(
            canvas, 754f, 430f, reading.volts?.let { ((it - 10) / 6).toFloat() },
            context.getString(R.string.gauge_battery), "10", "16", reading.volts?.let { "%.1f V".format(it) } ?: "--",
        )

        val state = obd.state
        if (state == null && !obd.isEnabled) {
            painter.text(canvas, context.getString(R.string.tap_to_connect), 713f, 494f, 12f, Theme.ORANGE, Theme.semiBold, Paint.Align.CENTER)
        } else {
            painter.text(canvas, carModel, 713f, 494f, 12f, face = Theme.black, align = Paint.Align.CENTER, spacing = 0.25f)
        }
        painter.fill.color = when (state) {
            ConnectionState.CONNECTED -> Theme.OK
            ConnectionState.WAITING_FOR_CAR, ConnectionState.CONNECTING -> Theme.PENDING
            else -> Theme.OFF
        }
        canvas.drawCircle(713f, 508f, 3f, painter.fill)
    }

    private companion object {
        const val NEEDLE_EASING = 0.25f
    }
}
