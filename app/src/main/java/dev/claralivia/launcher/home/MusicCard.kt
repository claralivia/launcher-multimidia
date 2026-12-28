package dev.claralivia.launcher.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.Shader
import dev.claralivia.launcher.R
import dev.claralivia.launcher.music.MusicClient
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Icons
import dev.claralivia.launcher.ui.Theme
import kotlin.math.min

/** What is playing, with its controls. The cover can be swapped for an animation that follows the music. */
class MusicCard(private val context: Context, private val painter: CanvasPainter, private val music: MusicClient) {
    var visualizer = MusicVisualizer(painter)
    var showVisualizer = false

    private val placeholder = LinearGradient(
        108f, 360f, 192f, 444f,
        intArrayOf(Color.rgb(255, 180, 137), Theme.ORANGE, Color.rgb(122, 52, 22)),
        floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
    )
    private var coverShader: Shader? = null
    private var shaderSource: Bitmap? = null

    fun releaseCover() {
        coverShader = null
        shaderSource = null
    }

    fun draw(canvas: Canvas, pressed: Target?) {
        painter.card(canvas, HomeLayout.music, if (pressed == Target.Music) Theme.CARD_PRESSED else Theme.CARD)
        if (showVisualizer && music.isPlaying) visualizer.draw(canvas, HomeLayout.cover) else drawCover(canvas)

        val installed = music.isPlayerInstalled
        val hasTrack = installed && music.hasTrack
        val title = when {
            !installed -> context.getString(R.string.music_not_installed)
            hasTrack -> music.title
            else -> context.getString(R.string.music_idle)
        }
        val subtitle = when {
            !hasTrack -> context.getString(R.string.music_pick)
            music.artist.isNotBlank() -> music.artist
            else -> music.folder
        }
        painter.text(canvas, painter.ellipsize(title, 20f, Theme.black, 184f), 208f, 390f, 20f, face = Theme.black)
        painter.text(canvas, painter.ellipsize(subtitle, 13f, Theme.regular, 184f), 208f, 411f, 13f, Theme.MUTED)
        drawProgress(canvas, hasTrack)
        drawControls(canvas, pressed)
    }

    private fun drawCover(canvas: Canvas) {
        val cover = music.cover?.takeUnless { it.isRecycled }
        if (cover != null && shaderSource !== cover) {
            coverShader = fit(cover, HomeLayout.cover)
            shaderSource = cover
        }
        painter.fill.color = Color.BLACK
        painter.fill.shader = if (cover != null) coverShader else placeholder
        canvas.drawRoundRect(HomeLayout.cover, 14f, 14f, painter.fill)
        painter.fill.shader = null
    }

    private fun drawProgress(canvas: Canvas, hasTrack: Boolean) {
        val bar = HomeLayout.progress
        painter.fill.color = Color.argb(46, 238, 236, 231)
        canvas.drawRoundRect(bar, 2f, 2f, painter.fill)
        if (!hasTrack || music.durationMs <= 0) return
        val fraction = (music.positionMs.toFloat() / music.durationMs).coerceIn(0f, 1f)
        painter.fill.color = Theme.ORANGE
        canvas.drawRoundRect(RectF(bar.left, bar.top, bar.left + bar.width() * fraction, bar.bottom), 2f, 2f, painter.fill)
    }

    private fun drawControls(canvas: Canvas, pressed: Target?) {
        fun tint(target: Target) = if (pressed == target) Theme.ORANGE else Theme.TEXT
        val previous = HomeLayout.previous
        val next = HomeLayout.next
        val toggle = HomeLayout.playPause
        Icons.draw(canvas, "prev", previous.centerX(), previous.centerY(), 22f, tint(Target.PreviousTrack))
        Icons.draw(canvas, "next", next.centerX(), next.centerY(), 22f, tint(Target.NextTrack))
        painter.fill.color = tint(Target.PlayPause)
        canvas.drawCircle(toggle.centerX(), toggle.centerY(), 25f, painter.fill)
        val playing = music.isPlaying
        val nudge = if (playing) 0f else 2f
        Icons.draw(canvas, if (playing) "pause" else "play", toggle.centerX() + nudge, toggle.centerY(), 24f, Theme.INK)
    }

    private fun fit(image: Bitmap, bounds: RectF) = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        val scale = bounds.width() / min(image.width, image.height)
        setLocalMatrix(
            Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    bounds.left - (image.width * scale - bounds.width()) / 2,
                    bounds.top - (image.height * scale - bounds.height()) / 2,
                )
            },
        )
    }
}
