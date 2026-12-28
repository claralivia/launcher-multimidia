package dev.claralivia.launcher.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dev.claralivia.launcher.core.Logger
import dev.claralivia.launcher.core.isInstalled
import java.util.Locale

/** Creates a Portuguese text-to-speech engine, preferring Google's when present. */
object SpeechEngine {
    private const val GOOGLE_ENGINE = "com.google.android.tts"

    fun create(context: Context, onReady: (TextToSpeech) -> Unit, onFailure: () -> Unit): TextToSpeech {
        var engine: TextToSpeech? = null
        val listener = TextToSpeech.OnInitListener { status ->
            val created = engine
            if (status == TextToSpeech.SUCCESS && created != null && created.setLanguage(Locale("pt", "BR")) >= 0) {
                onReady(created)
            } else {
                Logger.warn("no Portuguese speech engine")
                onFailure()
            }
        }
        val preferred = GOOGLE_ENGINE.takeIf { context.isInstalled(it) }
        return TextToSpeech(context, listener, preferred).also { engine = it }
    }

    /** [onFinished] is called once per utterance, on a binder thread, whether it succeeded or not. */
    fun TextToSpeech.onUtteranceFinished(onFinished: (id: String, succeeded: Boolean) -> Unit) {
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit
            override fun onDone(id: String) = onFinished(id, true)

            @Deprecated("Required by the framework")
            override fun onError(id: String) = onFinished(id, false)
        })
    }
}
