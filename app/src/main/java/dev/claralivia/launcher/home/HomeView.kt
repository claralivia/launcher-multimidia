package dev.claralivia.launcher.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import dev.claralivia.launcher.R
import dev.claralivia.launcher.music.MusicClient
import dev.claralivia.launcher.obd.ObdRepository
import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.DESIGN_HEIGHT
import dev.claralivia.launcher.ui.DESIGN_WIDTH
import dev.claralivia.launcher.ui.NavigationRail
import dev.claralivia.launcher.ui.Section
import dev.claralivia.launcher.ui.Theme
import dev.claralivia.launcher.voice.AssistantState
import dev.claralivia.launcher.weather.Weather
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * The home screen, drawn on a single canvas in a 1024x600 design grid. It redraws only when something changes, and
 * the parts that rarely do (menu, profile and car) are kept in a bitmap to spare the unit's weak GPU.
 */
@SuppressLint("ViewConstructor")
class HomeView(
    context: Context,
    private val profile: OwnerProfile,
    private val music: MusicClient,
    obd: ObdRepository,
    private val listener: Listener,
) : View(context) {

    interface Listener {
        fun onTap(target: Target)
        fun onLongPress(target: Target)
    }

    var shortcuts: List<Shortcut>
        get() = shortcutBar.shortcuts
        set(value) {
            shortcutBar.shortcuts = value
            invalidate()
        }

    var weather: Weather? = null
        set(value) {
            field = value
            invalidate()
        }

    var assistant = AssistantState()
        set(value) {
            val opening = !field.isVisible && value.isVisible
            field = value
            if (opening) {
                panelProgress = 0f
                removeCallbacks(panelAnimation)
                postOnAnimation(panelAnimation)
            }
            invalidate()
        }

    var showVisualizer = false
        set(value) {
            field = value
            musicCard.showVisualizer = value
            invalidate()
        }

    private val painter = CanvasPainter()
    private var photo: Bitmap? = OwnerProfile.photo(context.assets)
    private val profileCard = ProfileCard(
        painter, profile, photo, OwnerProfile.qrCode(context.assets),
        context.getString(R.string.profile_headline), context.getString(R.string.profile_qr_caption),
    )
    private val carCard = CarCard(painter, context.assets.open("car.webp").use(BitmapFactory::decodeStream))
    private val musicCard = MusicCard(context, painter, music)
    private val clusterCard = ClusterCard(context, painter, obd, profile.carModel)
    private val shortcutBar = ShortcutBar(painter, context.getString(R.string.voice_button))
    private val assistantPanel = AssistantPanel(context, painter)
    private val sectionLabels = Section.values().map { context.getString(it.label) }

    private val locale = Locale("pt", "BR")
    private val timeFormat = SimpleDateFormat("HH:mm", locale)
    private val dateFormat = SimpleDateFormat("EEEE, d MMM", locale)
    private var time = ""
    private var date = ""

    // Design units: `unit` pixels each, centred with the margins `offsetX` and `offsetY`.
    private var unit = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    private var still: Bitmap? = null
    private var stillKey: Any? = null
    private var running = false
    private var panelProgress = 1f

    init {
        isFocusable = true
        contentDescription = context.getString(R.string.home_description)
        refreshTime()
    }

    fun refreshTime() {
        val now = Date()
        timeFormat.timeZone = java.util.TimeZone.getDefault()
        dateFormat.timeZone = java.util.TimeZone.getDefault()
        time = timeFormat.format(now)
        date = dateFormat.format(now).replace(".", "").replace("-feira", "")
        invalidate()
    }

    fun resume() {
        running = true
        removeCallbacks(progressTick)
        postDelayed(progressTick, PROGRESS_TICK_MS)
    }

    fun pause() {
        running = false
        removeCallbacks(progressTick)
        musicCard.releaseCover()
    }

    fun feedVisualizer(bands: FloatArray) {
        musicCard.visualizer.feed(bands)
        invalidate()
    }

    private val progressTick = object : Runnable {
        override fun run() {
            if (!running) return
            if (music.isPlaying) invalidate()
            postDelayed(this, PROGRESS_TICK_MS)
        }
    }

    private val panelAnimation = object : Runnable {
        override fun run() {
            panelProgress = min(1f, panelProgress + 0.14f)
            invalidate()
            if (panelProgress < 1f) postOnAnimation(this)
        }
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        unit = min(width / DESIGN_WIDTH, height / DESIGN_HEIGHT)
        offsetX = (width / unit - DESIGN_WIDTH) / 2
        offsetY = (height / unit - DESIGN_HEIGHT) / 2
        still = null
    }

    override fun onDraw(canvas: Canvas) {
        val moving = clusterCard.animate()
        canvas.drawBitmap(stillLayer(), 0f, 0f, null)
        canvas.save()
        canvas.scale(unit, unit)
        canvas.translate(offsetX, offsetY)
        musicCard.draw(canvas, pressed)
        clusterCard.draw(canvas, pressed == Target.Car)
        shortcutBar.draw(canvas, pressed)
        if (assistant.isVisible) {
            val screen = RectF(-offsetX, -offsetY, DESIGN_WIDTH + offsetX, DESIGN_HEIGHT + offsetY)
            assistantPanel.draw(canvas, assistant, pressed, panelProgress, screen)
        }
        canvas.restore()
        if (running && moving) postInvalidateDelayed(NEEDLE_FRAME_MS)
    }

    private fun stillLayer(): Bitmap {
        val key = listOf(time, date, weather, pressed == Target.Car)
        val cached = still
        if (cached != null && key == stillKey) return cached
        val layer = cached ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(layer)
        canvas.drawColor(Theme.BACKGROUND)
        canvas.scale(unit, unit)
        canvas.translate(offsetX, offsetY)
        NavigationRail.draw(canvas, painter, Section.HOME, sectionLabels, DESIGN_HEIGHT + offsetY)
        drawSecretButton(canvas)
        profileCard.draw(canvas)
        carCard.draw(canvas, time, date, weather, pressed == Target.Car)
        still = layer
        stillKey = key
        return layer
    }

    private fun drawSecretButton(canvas: Canvas) {
        val bounds = HomeLayout.secret
        painter.stroke.color = Theme.MUTED
        painter.stroke.strokeWidth = 1f
        painter.stroke.pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        canvas.drawCircle(bounds.centerX(), bounds.centerY(), 17f, painter.stroke)
        painter.stroke.pathEffect = null
        painter.text(canvas, "?", bounds.centerX(), bounds.centerY() + 5.5f, 15f, Theme.MUTED, Theme.black, Paint.Align.CENTER)
    }

    // ---- touch ----
    private var pressed: Target? = null
    private var downX = 0f
    private var downY = 0f
    private var cancelled = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val longPress = Runnable {
        val target = pressed ?: return@Runnable
        cancelled = true
        pressed = null
        invalidate()
        listener.onLongPress(target)
    }

    private fun targetAt(x: Float, y: Float): Target? {
        if (assistant.isVisible) return assistantPanel.targetAt(assistant, x, y)
        shortcutBar.targetAt(x, y)?.let { return it }
        return when {
            HomeLayout.playPause.contains(x, y) -> Target.PlayPause
            HomeLayout.previous.contains(x, y) -> Target.PreviousTrack
            HomeLayout.next.contains(x, y) -> Target.NextTrack
            music.isPlaying && HomeLayout.cover.contains(x, y) -> Target.Cover
            HomeLayout.music.contains(x, y) -> Target.Music
            HomeLayout.car.contains(x, y) || HomeLayout.cluster.contains(x, y) -> Target.Car
            HomeLayout.owner.contains(x, y) -> Target.Owner
            HomeLayout.secret.contains(x, y) -> Target.Secret
            else -> when (NavigationRail.sectionAt(x, y)) {
                Section.MUSIC -> Target.Music
                Section.CAR -> Target.Car
                Section.APPS -> Target.Apps
                Section.HOME, null -> null
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                cancelled = false
                pressed = targetAt(event.x / unit - offsetX, event.y / unit - offsetY)
                if (pressed == Target.Microphone || pressed == Target.Owner) {
                    postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> if (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop) {
                cancelled = true
                release()
            }
            MotionEvent.ACTION_UP -> {
                val target = pressed
                release()
                if (target != null && !cancelled) listener.onTap(target)
            }
            MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun release() {
        removeCallbacks(longPress)
        if (pressed != null) {
            pressed = null
            invalidate()
        }
    }

    private companion object {
        const val PROGRESS_TICK_MS = 1_000L
        const val NEEDLE_FRAME_MS = 33L
    }
}
