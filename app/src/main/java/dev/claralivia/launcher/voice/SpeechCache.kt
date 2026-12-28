package dev.claralivia.launcher.voice

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import dev.claralivia.launcher.core.Logger
import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.voice.SpeechEngine.onUtteranceFinished
import dev.claralivia.launcher.weather.Weather
import java.io.File
import java.util.Calendar

/**
 * The welcome as audio files synthesised ahead of time. Speaking live takes about 44 s on this hardware, because the
 * engine is killed whenever the car sleeps, so files are made one at a time while the home screen is idle.
 */
class SpeechCache(private val context: Context, private val profile: OwnerProfile) {
    private val main = Handler(Looper.getMainLooper())
    private val preferences = context.getSharedPreferences("speech_cache", Context.MODE_PRIVATE)

    // Not in the cache folder: the system may empty it, and live speech is too slow to stand in.
    private val folder = File(context.filesDir, "greet").apply { mkdirs() }

    private var engine: TextToSpeech? = null
    private val pending = ArrayDeque<Pair<String, String>>()
    private val timeout = Runnable { release() }

    /** The files to play now: the welcome for this time of day, then a recent weather report. */
    fun available(): List<File> {
        val period = currentPeriod()
        val welcome = upToDate(periodKey(period), GreetingText.welcome(period, profile))
        val weather = file(WEATHER).takeIf {
            it.length() > MIN_BYTES && System.currentTimeMillis() - preferences.getLong("wx_at", 0L) < WEATHER_TTL_MS
        }
        return listOfNotNull(welcome, weather)
    }

    /** Synthesises whatever is missing or outdated. Safe to call often. */
    fun ensure(weather: Weather?) {
        if (engine != null) return
        pending.clear()
        pending.addAll(missing(weather))
        if (pending.isEmpty()) return
        val texts = pending.toMap()
        main.postDelayed(timeout, SYNTHESIS_TIMEOUT_MS)
        engine = SpeechEngine.create(
            context,
            onReady = { ready ->
                ready.onUtteranceFinished { key, succeeded ->
                    main.post {
                        if (succeeded) store(key, texts.getValue(key))
                        synthesizeNext()
                    }
                }
                synthesizeNext()
            },
            onFailure = ::release,
        )
    }

    fun release() {
        main.removeCallbacks(timeout)
        engine?.shutdown()
        engine = null
    }

    private fun missing(weather: Weather?): List<Pair<String, String>> {
        val current = currentPeriod()
        val jobs = GreetingText.periods.sortedBy { it != current }
            .map { periodKey(it) to GreetingText.welcome(it, profile) }
            .filter { (key, text) -> upToDate(key, text) == null }
            .toMutableList()
        if (weather != null) {
            val text = GreetingText.outside(weather)
            val age = System.currentTimeMillis() - preferences.getLong("wx_at", 0L)
            val changed = preferences.getInt("h_$WEATHER", 0) != text.hashCode()
            // Remade only when the sentence changed, and not more often than every three hours.
            if (!file(WEATHER).exists() || (changed && age > WEATHER_REMAKE_MS)) jobs.add(0, WEATHER to text)
        }
        return jobs
    }

    private fun synthesizeNext() {
        val active = engine ?: return
        val (key, text) = pending.removeFirstOrNull() ?: return release()
        active.synthesizeToFile(text, Bundle(), temporary(key), key)
    }

    private fun store(key: String, text: String) {
        val produced = temporary(key)
        if (produced.length() <= MIN_BYTES || !produced.renameTo(file(key))) {
            Logger.warn("speech synthesis of $key produced no audio")
            return
        }
        preferences.edit().putInt("h_$key", text.hashCode()).apply {
            if (key == WEATHER) putLong("wx_at", System.currentTimeMillis())
        }.apply()
    }

    private fun upToDate(key: String, text: String): File? =
        file(key).takeIf { it.length() > MIN_BYTES && preferences.getInt("h_$key", 0) == text.hashCode() }

    private fun currentPeriod() = GreetingText.period(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    private fun periodKey(period: String) = "p_$period"
    private fun file(key: String) = File(folder, "$key.wav")
    private fun temporary(key: String) = File(folder, "$key.tmp")

    private companion object {
        const val WEATHER = "wx"
        const val MIN_BYTES = 2_000L
        const val WEATHER_TTL_MS = 6 * 3600 * 1000L
        const val WEATHER_REMAKE_MS = 3 * 3600 * 1000L
        const val SYNTHESIS_TIMEOUT_MS = 240_000L
    }
}
