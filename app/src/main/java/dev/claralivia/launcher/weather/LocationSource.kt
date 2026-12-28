package dev.claralivia.launcher.weather

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import dev.claralivia.launcher.core.Logger
import org.json.JSONException
import java.io.IOException

data class Position(val latitude: Double, val longitude: Double, val city: String)

/**
 * Approximate position, in order of preference: the system's last known fix (the GPS is never started just for this),
 * the last one stored, and a lookup by IP address kept for a week.
 */
class LocationSource(private val context: Context, private val preferences: SharedPreferences) {

    fun current(): Position? = lastKnown() ?: stored("lat", "lon") ?: byIpAddress()

    private val city: String get() = preferences.getString("ip_city", "").orEmpty()

    private fun lastKnown(): Position? {
        val granted = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            .any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        if (!granted) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val latest: Location = try {
            manager.getProviders(true).mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time }
        } catch (e: SecurityException) {
            Logger.warn("cannot read the last location", e)
            null
        } ?: return null
        preferences.edit().putFloat("lat", latest.latitude.toFloat()).putFloat("lon", latest.longitude.toFloat()).apply()
        return Position(latest.latitude, latest.longitude, city)
    }

    private fun stored(latitudeKey: String, longitudeKey: String): Position? {
        if (!preferences.contains(latitudeKey)) return null
        return Position(
            preferences.getFloat(latitudeKey, 0f).toDouble(),
            preferences.getFloat(longitudeKey, 0f).toDouble(),
            city,
        )
    }

    private fun byIpAddress(): Position? {
        val fresh = System.currentTimeMillis() - preferences.getLong("ip_at", 0L) < IP_LOOKUP_TTL_MS
        val cached = stored("ip_lat", "ip_lon")
        if (fresh && cached != null) return cached
        return try {
            val answer = Http.getJson(IP_SERVICE)
            val position = Position(answer.getDouble("latitude"), answer.getDouble("longitude"), answer.optString("city"))
            preferences.edit()
                .putFloat("ip_lat", position.latitude.toFloat())
                .putFloat("ip_lon", position.longitude.toFloat())
                .putString("ip_city", position.city)
                .putLong("ip_at", System.currentTimeMillis())
                .apply()
            position
        } catch (e: IOException) {
            Logger.warn("IP lookup failed: ${e.message}")
            cached
        } catch (e: JSONException) {
            Logger.warn("unexpected IP lookup answer", e)
            cached
        }
    }

    private companion object {
        const val IP_SERVICE = "https://ipwho.is/"
        const val IP_LOOKUP_TTL_MS = 7 * 24 * 3600 * 1000L
    }
}
