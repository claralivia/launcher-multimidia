package dev.claralivia.launcher.voice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import dev.claralivia.launcher.R
import dev.claralivia.launcher.voice.SpeechEngine.onUtteranceFinished
import dev.claralivia.launcher.voice.AssistantState.Phase

/** Drives a voice conversation: listen, ask back when in doubt, answer, and hand actions to the host screen. */
class AssistantController(
    private val context: Context,
    private val host: Host,
) {
    interface Host {
        fun onAssistantState(state: AssistantState)

        /** Performs what only the launcher can do and returns the sentence to answer with. */
        fun perform(action: String, argument: String): String

        fun onSpectrum(bands: FloatArray)
    }

    private val main = Handler(Looper.getMainLooper())
    private val preferences = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val engine = AssistantEngine(context, ::onEvent, host::onSpectrum)

    private var speech: TextToSpeech? = null
    private var speechReady = false
    private val afterSpeech = HashMap<String, () -> Unit>()

    private var question = ""
    private var repeats = 0

    private var state = AssistantState()
        set(value) {
            field = value
            host.onAssistantState(value)
        }

    var isWakeWordEnabled: Boolean
        get() = preferences.getBoolean(KEY_WAKE_WORD, false)
        set(value) {
            preferences.edit().putBoolean(KEY_WAKE_WORD, value).apply()
            engine.send(if (value) "wake_on" else "wake_off")
        }

    fun register() {
        engine.register()
    }

    fun release() {
        main.removeCallbacksAndMessages(null)
        speech?.shutdown()
        engine.release()
    }

    /** Re-arms the wake word after the engine was killed. */
    fun resumeWakeWord() {
        if (!isWakeWordEnabled) return
        warmUpSpeech()
        engine.send("wake_on")
    }

    fun setSpectrumEnabled(enabled: Boolean) {
        engine.send(if (enabled) "vis_on" else "vis_off")
    }

    fun listen() {
        warmUpSpeech()
        state = AssistantState(Phase.LOADING)
        if (!engine.send("listen")) show(context.getString(R.string.assistant_needs_player))
    }

    fun cancel() {
        main.removeCallbacks(close)
        state = AssistantState()
        engine.send("cancel")
    }

    fun choose(index: Int) {
        state = state.copy(phase = Phase.THINKING, choices = emptyList())
        engine.send("pick", Bundle().apply { putInt("i", index) })
    }

    private fun onEvent(type: String, extras: Intent) {
        val text = extras.getStringExtra("text").orEmpty()
        when (type) {
            "loading" -> state = state.copy(phase = Phase.LOADING)
            "ready" -> state = state.copy(phase = Phase.LISTENING, heard = "", reply = "")
            "level" -> state = state.copy(level = extras.getIntExtra("level", 0))
            "partial" -> state = state.copy(heard = text)
            "heard" -> state = state.copy(phase = Phase.THINKING, heard = text)
            "choose" -> ask(extras)
            "choice_timeout" -> if (repeats++ < 1) askAloud() else cancel()
            "error" -> show(text)
            "result" -> {
                val action = extras.getStringExtra("do")
                show(if (action == null) text else host.perform(action, extras.getStringExtra("arg").orEmpty()))
            }
        }
    }

    private fun ask(extras: Intent) {
        main.removeCallbacks(close)
        question = extras.getStringExtra("spoken").orEmpty()
        repeats = 0
        val choices = extras.getStringArrayExtra("cands").orEmpty().toList()
        state = state.copy(phase = Phase.CHOOSING, choices = choices)
        askAloud()
    }

    /** Reads the options and only then opens the microphone, so it does not hear itself. */
    private fun askAloud() {
        say(question) { engine.send("listen_choice") }
    }

    private fun show(reply: String) {
        state = state.copy(phase = Phase.RESULT, reply = reply, choices = emptyList())
        say(reply) {}
        // Done commands close by themselves; problems stay longer.
        val problem = reply.startsWith("Não") || reply.startsWith("Instale")
        main.removeCallbacks(close)
        main.postDelayed(close, if (problem) ERROR_VISIBLE_MS else RESULT_VISIBLE_MS)
    }

    private val close = Runnable { if (state.phase == Phase.RESULT) state = AssistantState() }

    private fun say(text: String, done: () -> Unit) {
        val active = speech.takeIf { speechReady }
        state = state.copy(textOnly = active == null)
        if (active == null) {
            ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME).apply {
                startTone(ToneGenerator.TONE_PROP_ACK, TONE_MS)
                main.postDelayed({ release() }, TONE_MS * 2L)
            }
            main.postDelayed(done, BEEP_ONLY_MS)
            return
        }
        val id = System.nanoTime().toString()
        afterSpeech[id] = done
        active.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /** A cold speech engine takes tens of seconds, so it is started early and kept. */
    private fun warmUpSpeech() {
        if (speech != null) return
        speech = SpeechEngine.create(
            context,
            onReady = { engine ->
                speechReady = true
                engine.onUtteranceFinished { id, _ -> main.post { afterSpeech.remove(id)?.invoke() } }
            },
            onFailure = { speech = null },
        )
    }

    private companion object {
        const val KEY_WAKE_WORD = "wake"
        const val ERROR_VISIBLE_MS = 5_000L
        const val RESULT_VISIBLE_MS = 1_800L
        const val TONE_VOLUME = 35
        const val TONE_MS = 120
        const val BEEP_ONLY_MS = 700L
    }
}
