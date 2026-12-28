package dev.claralivia.launcher.home

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import dev.claralivia.launcher.R
import dev.claralivia.launcher.ui.CanvasPainter
import dev.claralivia.launcher.ui.Theme
import dev.claralivia.launcher.voice.AssistantState
import dev.claralivia.launcher.voice.AssistantState.Phase

/** The voice assistant overlay: one status line, then either the conversation or the choices. */
class AssistantPanel(private val context: Context, private val painter: CanvasPainter) {

    fun targetAt(state: AssistantState, x: Float, y: Float): Target {
        if (HomeLayout.assistantClose.contains(x, y)) return Target.CloseAssistant
        state.choices.indices.firstOrNull { HomeLayout.assistantChoices[it].contains(x, y) }?.let { return Target.Choice(it) }
        return if (HomeLayout.assistantPanel.contains(x, y)) Target.Nothing else Target.CloseAssistant
    }

    /** [shown] goes from 0 to 1 while the panel enters. [screen] is the whole visible area. */
    fun draw(canvas: Canvas, state: AssistantState, pressed: Target?, shown: Float, screen: RectF) {
        painter.fill.color = Color.argb((225 * shown).toInt(), 4, 5, 8)
        canvas.drawRect(screen, painter.fill)
        canvas.save()
        canvas.translate(0f, (1f - shown) * 22f)
        val panel = HomeLayout.assistantPanel
        painter.card(canvas, panel, Theme.BACKGROUND, 32f)

        val center = panel.centerX()
        val top = panel.top
        status(state.phase)?.let { centered(canvas, it, center, top + 48f, 22f, Theme.TEXT) }
        if (state.phase == Phase.LISTENING) drawLevel(canvas, state, center, top + if (state.choices.isEmpty()) 76f else 64f)

        if (state.choices.isNotEmpty()) drawChoices(canvas, state.choices, pressed) else drawConversation(canvas, state, center, top)

        if (state.textOnly) centered(canvas, context.getString(R.string.assistant_text_only), center, panel.bottom - 78f, 14f, Theme.MUTED)
        val close = HomeLayout.assistantClose
        painter.card(canvas, close, if (pressed == Target.CloseAssistant) Theme.CARD_PRESSED else Theme.CARD, 24f)
        val done = state.phase == Phase.RESULT && state.choices.isEmpty()
        centered(canvas, context.getString(if (done) R.string.close else R.string.cancel), center, close.centerY() + 5f, 14f, Theme.TEXT)
        canvas.restore()
    }

    private fun status(phase: Phase): String? = when (phase) {
        Phase.LOADING -> R.string.assistant_loading
        Phase.LISTENING -> R.string.assistant_listening
        Phase.THINKING -> R.string.assistant_thinking
        Phase.CHOOSING -> R.string.assistant_choosing
        Phase.RESULT, Phase.HIDDEN -> null
    }?.let(context::getString)

    private fun drawLevel(canvas: Canvas, state: AssistantState, center: Float, top: Float) {
        val lit = (state.level * METER_BARS / 100).coerceIn(0, METER_BARS)
        val start = center - METER_BARS * 20f / 2
        for (i in 0 until METER_BARS) {
            painter.fill.color = if (i < lit) Theme.TEXT else Color.argb(50, 255, 255, 255)
            val x = start + i * 20f
            canvas.drawRoundRect(x, top, x + 14f, top + 18f, 4f, 4f, painter.fill)
        }
    }

    private fun drawChoices(canvas: Canvas, choices: List<String>, pressed: Target?) {
        choices.take(HomeLayout.assistantChoices.size).forEachIndexed { index, choice ->
            val bounds = HomeLayout.assistantChoices[index]
            painter.fill.color = if (pressed == Target.Choice(index)) Theme.MUTED else Theme.TEXT
            canvas.drawRoundRect(bounds, 18f, 18f, painter.fill)
            val label = painter.ellipsize("${index + 1}   $choice", 20f, Theme.semiBold, bounds.width() - 24f)
            centered(canvas, label, bounds.centerX(), bounds.centerY() + 7f, 20f, Theme.INK)
        }
    }

    private fun drawConversation(canvas: Canvas, state: AssistantState, center: Float, top: Float) {
        val width = HomeLayout.assistantPanel.width() - 60f
        fun line(value: String, y: Float, size: Float, color: Int) =
            centered(canvas, painter.ellipsize(value, size, Theme.semiBold, width), center, y, size, color)

        val heard = if (state.heard.isEmpty()) null else "“${state.heard}”"
        if (state.phase == Phase.RESULT) {
            heard?.let { line(it, top + 110f, 14f, Theme.MUTED) }
            line(state.reply, top + 180f, 22f, Theme.TEXT)
        } else {
            heard?.let { line(it, top + 140f, 20f, Theme.TEXT) }
        }
    }

    private fun centered(canvas: Canvas, value: String, x: Float, y: Float, size: Float, color: Int) {
        painter.text(canvas, value, x, y, size, color, Theme.semiBold, Paint.Align.CENTER)
    }

    private companion object {
        const val METER_BARS = 12
    }
}
