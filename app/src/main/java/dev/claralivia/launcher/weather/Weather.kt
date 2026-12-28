package dev.claralivia.launcher.weather

/** Temperature in whole degrees, a short description and the city (may be empty). */
data class Weather(val temperature: Int, val description: String, val city: String) {
    companion object {
        /** WMO weather interpretation codes, as returned by Open-Meteo. */
        fun describe(code: Int): String = when (code) {
            0 -> "céu limpo"
            1, 2 -> "parcialmente nublado"
            3 -> "nublado"
            45, 48 -> "com neblina"
            in 51..57 -> "garoando"
            in 61..67 -> "chovendo"
            in 71..77 -> "nevando"
            in 80..82 -> "com pancadas de chuva"
            in 95..99 -> "com tempestade"
            else -> ""
        }
    }
}
