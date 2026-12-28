package dev.claralivia.launcher.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal object Http {
    private const val TIMEOUT_MS = 8_000

    /** Blocking GET; call it from a background thread. */
    fun getJson(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        return try {
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}
