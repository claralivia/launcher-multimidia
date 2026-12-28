package dev.claralivia.launcher.voice

import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.weather.Weather

/** What the welcome voice says. */
object GreetingText {
    /** Written forms the speech engine reads badly. */
    private val PRONUNCIATION = listOf("HB20S" to "agá bê vinte ésse", "HB20s" to "agá bê vinte ésse")

    fun period(hourOfDay: Int): String = when (hourOfDay) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

    val periods = listOf("Bom dia", "Boa tarde", "Boa noite")

    fun welcome(period: String, profile: OwnerProfile): String =
        forSpeech("$period. Seja bem-vinda ao seu ${profile.carModel}, ${profile.firstName}.")

    fun outside(weather: Weather): String {
        val description = if (weather.description.isEmpty()) "" else ", ${weather.description}"
        return forSpeech("Lá fora está fazendo ${weather.temperature} graus$description.")
    }

    fun forSpeech(text: String): String = PRONUNCIATION.fold(text) { result, (from, to) -> result.replace(from, to) }
}
