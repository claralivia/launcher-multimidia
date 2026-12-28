package dev.claralivia.launcher.weather

import android.content.Context
import android.os.Handler
import android.os.Looper
import dev.claralivia.launcher.core.Logger
import org.json.JSONException
import java.io.IOException
import kotlin.math.roundToInt

/** Current weather from Open-Meteo (free, no key). The last value is kept, so it survives restarts and being offline. */
class WeatherRepository(context: Context) {
    private val preferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE)
    private val location = LocationSource(context, preferences)
    private val main = Handler(Looper.getMainLooper())

    val cached: Weather?
        get() = if (!preferences.contains("t")) null else Weather(
            preferences.getInt("t", 0),
            preferences.getString("txt", "").orEmpty(),
            preferences.getString("city", "").orEmpty(),
        )

    /** When [cached] was fetched, in epoch milliseconds. */
    val updatedAt: Long get() = preferences.getLong("at", 0L)

    /** Fetches in the background when the value is older than 30 minutes; [onUpdate] runs on the main thread. */
    fun refresh(onUpdate: (Weather) -> Unit) {
        if (cached != null && System.currentTimeMillis() - updatedAt < TTL_MS) return
        Thread({ fetch()?.let { weather -> main.post { onUpdate(weather) } } }, "weather").start()
    }

    private fun fetch(): Weather? = try {
        location.current()?.let { position ->
            val current = Http.getJson(
                "$FORECAST_URL?latitude=${position.latitude}&longitude=${position.longitude}" +
                    "&current=temperature_2m,weather_code&timezone=auto&forecast_days=1",
            ).getJSONObject("current")
            val weather = Weather(
                current.getDouble("temperature_2m").roundToInt(),
                Weather.describe(current.getInt("weather_code")),
                position.city,
            )
            preferences.edit()
                .putInt("t", weather.temperature)
                .putString("txt", weather.description)
                .putString("city", weather.city)
                .putLong("at", System.currentTimeMillis())
                .apply()
            weather
        }
    } catch (e: IOException) {
        Logger.warn("weather unavailable: ${e.message}")
        null
    } catch (e: JSONException) {
        Logger.warn("unexpected forecast answer", e)
        null
    }

    private companion object {
        const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
        const val TTL_MS = 30 * 60 * 1000L
    }
}
