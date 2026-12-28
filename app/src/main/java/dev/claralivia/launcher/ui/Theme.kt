package dev.claralivia.launcher.ui

import android.content.res.AssetManager
import android.graphics.Color
import android.graphics.Typeface

/** Visual identity: Schibsted Grotesk, graphite, off-white and a single orange. */
object Theme {
    val BACKGROUND = Color.rgb(33, 34, 38)
    val CARD = Color.rgb(42, 43, 48)
    val CARD_PRESSED = Color.rgb(54, 55, 62)
    val BORDER = Color.argb(30, 238, 236, 231)
    val TEXT = Color.rgb(238, 236, 231)
    val TEXT_BRIGHT = Color.rgb(250, 249, 246)
    val MUTED = Color.rgb(163, 163, 168)
    val INK = BACKGROUND
    val ORANGE = Color.rgb(255, 143, 82)
    val OK = Color.rgb(96, 214, 140)
    val PENDING = Color.rgb(240, 186, 80)
    val OFF = Color.rgb(110, 112, 120)
    val ALERT = Color.rgb(255, 110, 90)

    var regular: Typeface = Typeface.DEFAULT
        private set
    var semiBold: Typeface = Typeface.DEFAULT_BOLD
        private set
    var black: Typeface = Typeface.DEFAULT_BOLD
        private set

    fun load(assets: AssetManager) {
        regular = Typeface.createFromAsset(assets, "fonts/sg400.ttf")
        semiBold = Typeface.createFromAsset(assets, "fonts/sg600.ttf")
        black = Typeface.createFromAsset(assets, "fonts/sg800.ttf")
    }
}
