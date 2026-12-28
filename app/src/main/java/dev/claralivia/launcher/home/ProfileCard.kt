package dev.claralivia.launcher.home

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import dev.claralivia.launcher.R
import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Icons
import dev.claralivia.launcher.ui.Theme
import kotlin.math.min

/** Owner's photo, name, contacts and the QR code of the website. */
class ProfileCard(
    private val painter: CanvasPainter,
    private val profile: OwnerProfile,
    private val photo: Bitmap?,
    private val qrCode: Bitmap?,
    private val headline: String,
    private val caption: String,
) {
    private val photoShader = photo?.let { centerCrop(it, HomeLayout.photo) }

    /** Without smoothing, so the code stays sharp. */
    private val pixels = Paint()

    fun draw(canvas: Canvas) {
        painter.card(canvas, HomeLayout.profile)
        drawPhoto(canvas)
        painter.text(canvas, profile.firstName, 210f, 72f, 42f, face = Theme.black, spacing = -0.04f)
        val surname = painter.text(canvas, profile.lastName, 210f, 112f, 42f, face = Theme.black, spacing = -0.04f)
        painter.text(canvas, ".", 210f + surname, 112f, 42f, Theme.ORANGE, Theme.black)

        painter.fill.color = Theme.BORDER
        canvas.drawRect(108f, 138f, 392f, 139f, painter.fill)
        listOf("globe" to profile.website, "instagram" to profile.instagram, "mail" to profile.email)
            .forEachIndexed { index, (icon, value) ->
                val center = 162f + index * 27f
                Icons.draw(canvas, icon, 117f, center, 17f, Theme.ORANGE)
                painter.text(canvas, value, 135f, center + 4.5f, 13f, face = Theme.semiBold)
            }

        val textStart = if (qrCode == null) HomeLayout.qrCode.left else 202f
        qrCode?.let { drawQrCode(canvas, it) }
        painter.text(canvas, headline, textStart, 272f, 20f, Theme.ORANGE, Theme.black)
        if (qrCode != null) painter.text(canvas, caption, textStart, 294f, 12.5f, Theme.MUTED)
    }

    private fun drawPhoto(canvas: Canvas) {
        val bounds = HomeLayout.photo
        painter.stroke.color = Theme.ORANGE
        painter.stroke.strokeWidth = 3f
        canvas.drawCircle(bounds.centerX(), bounds.centerY(), 42.5f, painter.stroke)
        if (photoShader != null) {
            painter.bitmap.shader = photoShader
            canvas.drawCircle(bounds.centerX(), bounds.centerY(), 38f, painter.bitmap)
            painter.bitmap.shader = null
        } else {
            val initials = "${profile.firstName.take(1)}${profile.lastName.take(1)}"
            painter.text(canvas, initials, bounds.centerX(), bounds.centerY() + 10f, 28f, face = Theme.black, align = Paint.Align.CENTER)
        }
    }

    private fun drawQrCode(canvas: Canvas, code: Bitmap) {
        val bounds = HomeLayout.qrCode
        painter.fill.color = Theme.TEXT
        canvas.drawRoundRect(bounds, 8f, 8f, painter.fill)
        canvas.drawBitmap(code, null, RectF(bounds).apply { inset(2f, 2f) }, pixels)
    }

    private fun centerCrop(image: Bitmap, bounds: RectF) = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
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
