package dev.claralivia.launcher.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import dev.claralivia.launcher.core.Logger
import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.voice.SpeechEngine.onUtteranceFinished
import dev.claralivia.launcher.weather.Weather
import java.io.File
import java.io.IOException
import java.util.Calendar

/**
 * The spoken welcome: once when the launcher process starts and again each time the screen comes back on. It is
 * only sound, so it plays whatever app is in front.
 */
class WelcomeController(
    private val context: Context,
    private val profile: OwnerProfile,
    private val weather: () -> Weather?,
) {
    private val preferences = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val main = Handler(Looper.getMainLooper())
    private val cache = SpeechCache(context, profile)
    private val focus = AudioManager.OnAudioFocusChangeListener { }

    private var player: MediaPlayer? = null
    private var liveEngine: TextToSpeech? = null

    var isEnabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_ENABLED, value).apply()
            if (value) play()
        }

    /** Greets shortly, giving the system time to finish waking up and to route the audio. */
    fun schedule() {
        main.removeCallbacks(greet)
        main.postDelayed(greet, WAKE_UP_DELAY_MS)
    }

    /** Makes the audio files for next time; call while the home screen is idle. */
    fun prepare() {
        main.removeCallbacks(prepareFiles)
        if (isEnabled) main.postDelayed(prepareFiles, PREPARE_DELAY_MS)
    }

    fun cancelPreparation() {
        main.removeCallbacks(prepareFiles)
        cache.release()
    }

    fun release() {
        main.removeCallbacksAndMessages(null)
        cache.release()
        finish()
    }

    private val prepareFiles = Runnable { cache.ensure(weather()) }

    private val greet = Runnable {
        val last = preferences.getLong(KEY_LAST, 0L)
        val minutes = (System.currentTimeMillis() - last) / 60_000
        // A short gap only, so a screen that blinks while the engine starts does not repeat it.
        val tooSoon = last != 0L && minutes in 0 until MIN_GAP_MINUTES
        if (isEnabled && !tooSoon) {
            preferences.edit().putLong(KEY_LAST, System.currentTimeMillis()).apply()
            play()
        }
    }

    private fun play() {
        finish()
        @Suppress("DEPRECATION")
        audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        val files = cache.available()
        if (files.isEmpty()) speakLive() else playFiles(files, 0)
        main.postDelayed(watchdog, PLAYBACK_LIMIT_MS)
    }

    private fun playFiles(files: List<File>, index: Int) {
        if (index >= files.size) return finish()
        val next = MediaPlayer()
        player = next
        next.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        next.setOnPreparedListener { it.start() }
        next.setOnCompletionListener {
            it.release()
            player = null
            playFiles(files, index + 1)
        }
        next.setOnErrorListener { _, what, extra ->
            Logger.warn("welcome playback failed: $what/$extra")
            finish()
            true
        }
        try {
            next.setDataSource(files[index].path)
            next.prepareAsync()
        } catch (e: IOException) {
            Logger.warn("cannot open the welcome file", e)
            finish()
        }
    }

    /** Last resort, when no file was made yet. */
    private fun speakLive() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val text = listOfNotNull(
            GreetingText.welcome(GreetingText.period(hour), profile),
            weather()?.let(GreetingText::outside),
        ).joinToString(" ")
        liveEngine = SpeechEngine.create(
            context,
            onReady = { engine ->
                engine.onUtteranceFinished { _, _ -> main.post(::finish) }
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "welcome")
            },
            onFailure = ::finish,
        )
    }

    private val watchdog = Runnable { finish() }

    private fun finish() {
        main.removeCallbacks(watchdog)
        player?.release()
        player = null
        liveEngine?.shutdown()
        liveEngine = null
        audio.abandonAudioFocus(focus)
    }

    private companion object {
        const val KEY_ENABLED = "voice"
        const val KEY_LAST = "last_greet"
        const val MIN_GAP_MINUTES = 2L
        const val WAKE_UP_DELAY_MS = 3_000L
        const val PREPARE_DELAY_MS = 8_000L
        // A cold engine takes about 44 s on this hardware.
        const val PLAYBACK_LIMIT_MS = 90_000L
    }
}
