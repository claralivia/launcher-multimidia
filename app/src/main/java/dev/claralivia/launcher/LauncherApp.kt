package dev.claralivia.launcher

import android.app.Application
import android.content.Context
import dev.claralivia.launcher.obd.ObdRepository
import dev.claralivia.launcher.profile.OwnerProfile
import dev.claralivia.launcher.ui.Theme
import dev.claralivia.launcher.weather.WeatherRepository

/** Composition root: the objects shared by every screen are created here and only here. */
class LauncherApp : Application() {
    val profile: OwnerProfile by lazy { OwnerProfile.load(assets) }
    val obd: ObdRepository by lazy { ObdRepository(this) }
    val weather: WeatherRepository by lazy { WeatherRepository(this) }

    override fun onCreate() {
        super.onCreate()
        Theme.load(assets)
    }
}

val Context.app: LauncherApp get() = applicationContext as LauncherApp
