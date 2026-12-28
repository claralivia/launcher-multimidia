package dev.claralivia.launcher.home

import android.content.Context
import dev.claralivia.launcher.R
import dev.claralivia.launcher.core.openExternal
import dev.claralivia.launcher.weather.WeatherRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The voice requests only the launcher can answer: time, date, temperature and opening apps. */
class VoiceActions(private val context: Context, private val weather: WeatherRepository) {
    private val locale = Locale("pt", "BR")

    /** Performs [action] and returns the sentence to answer with. */
    fun perform(action: String, argument: String): String = when (action) {
        "time" -> {
            val now = Calendar.getInstance()
            context.getString(R.string.voice_time, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        }
        "date" -> context.getString(R.string.voice_date, SimpleDateFormat("EEEE, d 'de' MMMM", locale).format(Date()))
        "temp" -> temperature()
        "radio" -> open(KnownApp.RADIO)
        "open" -> open(KnownApp.values().firstOrNull { it.voiceName == argument })
        else -> ""
    }

    private fun temperature(): String {
        val current = weather.cached ?: return context.getString(R.string.voice_no_temperature)
        val description = if (current.description.isEmpty()) "" else ", ${current.description}"
        val answer = context.getString(R.string.voice_temperature, current.temperature, description)
        if (System.currentTimeMillis() - weather.updatedAt < STALE_MS) return answer
        val readAt = SimpleDateFormat("HH:mm", locale).format(Date(weather.updatedAt))
        return "$answer. " + context.getString(R.string.voice_reading_time, readAt)
    }

    private fun open(app: KnownApp?): String {
        val intent = app?.let { context.packageManager.getLaunchIntentForPackage(it.packageName) }
            ?: return context.getString(R.string.voice_app_not_found)
        context.openExternal(intent)
        return context.getString(R.string.voice_opening)
    }

    private companion object {
        const val STALE_MS = 60 * 60 * 1000L
    }
}
