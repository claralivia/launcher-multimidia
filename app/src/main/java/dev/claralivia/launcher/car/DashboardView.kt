package dev.claralivia.launcher.car

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import dev.claralivia.launcher.R
import dev.claralivia.launcher.obd.ConnectionState
import dev.claralivia.launcher.obd.ObdRepository
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.DESIGN_HEIGHT
import dev.claralivia.launcher.ui.Gauges
import dev.claralivia.launcher.ui.Theme

/** Large dials and tiles with everything the car reports, drawn in the space to the right of the menu. */
@SuppressLint("ViewConstructor")
class DashboardView(
    context: Context,
    private val obd: ObdRepository,
    private val listener: Listener,
) : View(context) {

    interface Listener {
        fun onChooseScanner()
        fun onReadFaults()
        fun onDisconnect()
    }

    var isReadingFaults = false
        set(value) {
            field = value
            invalidate()
        }

    private val painter = CanvasPainter()
    private var unit = 1f
    private val scannerButton = RectF()
    private val faultsButton = RectF()
    private val disconnectButton = RectF()

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        unit = minOf(width / CONTENT_WIDTH, height / DESIGN_HEIGHT)
        val top = height - 88 * unit
        val bottom = top + 60 * unit
        val buttonWidth = (width - 96 * unit) / 3
        scannerButton.set(32 * unit, top, 32 * unit + buttonWidth, bottom)
        faultsButton.set(scannerButton.right + 16 * unit, top, scannerButton.right + 16 * unit + buttonWidth, bottom)
        disconnectButton.set(faultsButton.right + 16 * unit, top, width - 32 * unit, bottom)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Theme.BACKGROUND)
        drawHeader(canvas)
        drawDials(canvas)
        drawTiles(canvas)
        val connected = obd.isEnabled || obd.state != null
        button(canvas, scannerButton, if (connected) R.string.change_scanner else R.string.connect_scanner, !connected)
        button(canvas, faultsButton, if (isReadingFaults) R.string.reading_faults else R.string.read_faults, false)
        button(canvas, disconnectButton, R.string.disconnect, false)
    }

    private fun drawHeader(canvas: Canvas) {
        painter.text(canvas, context.getString(R.string.car_title), 32 * unit, 58 * unit, 28 * unit, Theme.TEXT_BRIGHT, Theme.black)
        val status = status()
        val width = painter.text(canvas, status, width - 32 * unit, 54 * unit, 16 * unit, align = Paint.Align.RIGHT)
        painter.fill.color = when (obd.state) {
            ConnectionState.CONNECTED -> Theme.OK
            ConnectionState.WAITING_FOR_CAR, ConnectionState.CONNECTING -> Theme.PENDING
            else -> Theme.OFF
        }
        canvas.drawCircle(this.width - 46 * unit - width, 48 * unit, 6 * unit, painter.fill)
    }

    private fun status(): String = when (obd.state) {
        ConnectionState.CONNECTING -> context.getString(R.string.status_connecting, obd.adapterName.orEmpty())
        ConnectionState.WAITING_FOR_CAR -> context.getString(R.string.status_waiting)
        ConnectionState.CONNECTED -> context.getString(R.string.status_connected)
        ConnectionState.ADAPTER_UNREACHABLE -> context.getString(R.string.status_unreachable)
        null -> context.getString(
            if (obd.isEnabled && obd.bluetooth?.isEnabled != true) R.string.status_bluetooth_off else R.string.status_off,
        )
    }

    private fun drawDials(canvas: Canvas) {
        val reading = obd.reading
        val speed = reading.speedKmh
        val rpm = reading.rpm
        Gauges.dial(canvas, width * 0.255f, 232 * unit, 138 * unit, 200f, 40, (speed ?: 0).toFloat(), speed?.toString() ?: "--", "km/h")
        Gauges.dial(canvas, width * 0.745f, 232 * unit, 138 * unit, 8f, 1, (rpm ?: 0) / 1000f, rpm?.toString() ?: "--", "rpm x1000", redFrom = 6f)
        val alert = reading.checkEngine ?: return
        painter.text(
            canvas, context.getString(if (alert) R.string.check_engine_on else R.string.check_engine_off), width / 2f, 236 * unit,
            16 * unit, if (alert) Theme.ALERT else Theme.MUTED, align = Paint.Align.CENTER,
        )
    }

    private fun drawTiles(canvas: Canvas) {
        val reading = obd.reading
        val temperature = reading.coolantC
        val overheating = temperature != null && temperature >= OVERHEAT_C
        tile(canvas, 0, R.string.tile_temperature, temperature?.let { "$it°" }, if (overheating) Theme.ALERT else Theme.TEXT_BRIGHT)
        tile(canvas, 1, R.string.tile_battery, reading.volts?.let { "%.1f V".format(it) })
        tile(canvas, 2, R.string.tile_consumption, consumption())
        tile(canvas, 3, R.string.tile_throttle, reading.throttlePercent?.let { "$it%" })
    }

    /** Kilometres per litre only make sense while moving; standing still shows litres per hour. */
    private fun consumption(): String? {
        val flow = obd.reading.fuelLitersPerHour ?: return null
        val speed = obd.reading.speedKmh
        return if (flow > 0.05 && speed != null && speed > 5) "%.1f km/L".format(speed / flow) else "%.1f L/h".format(flow)
    }

    private fun tile(canvas: Canvas, index: Int, label: Int, value: String?, color: Int = Theme.TEXT_BRIGHT) {
        val tileWidth = (width - 64 * unit - 3 * 14 * unit) / 4
        val x = 32 * unit + index * (tileWidth + 14 * unit)
        val bounds = RectF(x, 388 * unit, x + tileWidth, 488 * unit)
        painter.fill.color = Color.BLACK
        painter.fill.shader = LinearGradient(
            0f, bounds.top, 0f, bounds.bottom,
            Color.argb(130, 62, 67, 76), Color.argb(110, 24, 27, 33), Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(bounds, 24 * unit, 24 * unit, painter.fill)
        painter.fill.shader = null
        painter.text(canvas, context.getString(label), bounds.centerX(), bounds.top + 30 * unit, 14 * unit, Theme.MUTED, align = Paint.Align.CENTER)
        painter.text(canvas, value ?: "--", bounds.centerX(), bounds.top + 74 * unit, 34 * unit, color, Theme.black, Paint.Align.CENTER)
    }

    private fun button(canvas: Canvas, bounds: RectF, label: Int, highlighted: Boolean) {
        painter.fill.color = if (highlighted) Theme.TEXT else Color.argb(36, 255, 255, 255)
        canvas.drawRoundRect(bounds, bounds.height() / 2, bounds.height() / 2, painter.fill)
        painter.text(
            canvas, context.getString(label), bounds.centerX(), bounds.centerY() + 6 * unit, 17 * unit,
            if (highlighted) Theme.INK else Theme.TEXT, Theme.semiBold, Paint.Align.CENTER,
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        when {
            scannerButton.contains(event.x, event.y) -> listener.onChooseScanner()
            faultsButton.contains(event.x, event.y) -> listener.onReadFaults()
            disconnectButton.contains(event.x, event.y) -> listener.onDisconnect()
        }
        return true
    }

    private companion object {
        /** Design width left of the 1024 grid once the menu is taken out. */
        const val CONTENT_WIDTH = 948f
        const val OVERHEAT_C = 105
    }
}
