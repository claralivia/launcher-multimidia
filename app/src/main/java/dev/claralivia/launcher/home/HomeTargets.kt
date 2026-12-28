package dev.claralivia.launcher.home

import android.graphics.RectF

/** A shortcut of the bottom row. */
data class Shortcut(val label: String, val icon: String, val open: () -> Unit)

/** Everything on the home screen that reacts to a finger. */
sealed interface Target {
    data class ShortcutButton(val index: Int) : Target
    data class Choice(val index: Int) : Target
    object Microphone : Target
    object PreviousTrack : Target
    object PlayPause : Target
    object NextTrack : Target
    object Cover : Target
    object Music : Target
    object Car : Target
    object Apps : Target
    object Owner : Target
    object Secret : Target
    object CloseAssistant : Target

    /** Inside the assistant panel but on nothing: the touch is swallowed. */
    object Nothing : Target
}

/** Positions in the 1024x600 design grid. */
object HomeLayout {
    val profile = RectF(92f, 16f, 408f, 332f)
    val car = RectF(420f, 16f, 1008f, 332f)
    val music = RectF(92f, 344f, 408f, 520f)
    val cluster = RectF(420f, 344f, 1008f, 520f)

    val owner = RectF(92f, 16f, 408f, 130f)
    val photo = RectF(114f, 38f, 190f, 114f)
    val qrCode = RectF(108f, 238f, 186f, 316f)

    val cover = RectF(108f, 360f, 192f, 444f)
    val progress = RectF(210f, 428f, 390f, 432f)
    val previous = RectF(170f, 456f, 222f, 508f)
    val playPause = RectF(225f, 457f, 275f, 507f)
    val next = RectF(278f, 456f, 330f, 508f)

    val secret = RectF(12f, 527f, 64f, 579f)

    val assistantPanel = RectF(176f, 96f, 848f, 504f)
    val assistantClose = RectF(422f, 440f, 602f, 488f)
    val assistantChoices = List(5) { RectF(216f, 194f + it * 42f, 808f, 230f + it * 42f) }
}
