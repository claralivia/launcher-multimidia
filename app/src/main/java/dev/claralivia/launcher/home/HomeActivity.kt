package dev.claralivia.launcher.home

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import dev.claralivia.launcher.BuildConfig
import dev.claralivia.launcher.R
import dev.claralivia.launcher.app
import dev.claralivia.launcher.core.enterImmersiveMode
import dev.claralivia.launcher.core.openExternal
import dev.claralivia.launcher.music.MusicClient
import dev.claralivia.launcher.music.MusicCommand
import dev.claralivia.launcher.ui.Section
import dev.claralivia.launcher.ui.navigateTo
import dev.claralivia.launcher.voice.AssistantController
import dev.claralivia.launcher.voice.AssistantState
import dev.claralivia.launcher.voice.WelcomeController

/** The home screen: wires the view to the car, the music player and the voice features. */
class HomeActivity : Activity(), HomeView.Listener, AssistantController.Host {
    private lateinit var home: HomeView
    private lateinit var music: MusicClient
    private lateinit var assistant: AssistantController
    private lateinit var welcome: WelcomeController
    private lateinit var voiceActions: VoiceActions

    private var resumed = false
    private var spectrumRequested = false
    private val onCarChanged: () -> Unit = { home.invalidate() }

    private val clock = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = home.refreshTime()
    }

    /** ACTION_SCREEN_ON is only delivered to receivers registered at runtime. */
    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = welcome.schedule()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        music = MusicClient(this) {
            home.invalidate()
            syncSpectrum()
        }
        welcome = WelcomeController(applicationContext, app.profile) { app.weather.cached }
        assistant = AssistantController(this, this).also { it.register() }
        voiceActions = VoiceActions(this, app.weather)
        home = HomeView(this, app.profile, music, app.obd, this)
        home.shortcuts = shortcuts()
        home.weather = app.weather.cached
        setContentView(home)
        enterImmersiveMode()

        registerReceiver(screenOn, IntentFilter(Intent.ACTION_SCREEN_ON))
        // A fresh process means a new use of the car.
        if (savedInstanceState == null) welcome.schedule()
        if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_SIMULATE, false)) app.obd.useSimulator()
        requestLocationOnce()
        if (intent.getBooleanExtra(EXTRA_LISTEN, false)) home.post { assistant.listen() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LISTEN, false)) assistant.listen()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        registerReceiver(
            clock,
            IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
        enterImmersiveMode()
        home.refreshTime()
        home.resume()
        music.start()
        app.obd.observe(onCarChanged)
        assistant.resumeWakeWord()
        syncSpectrum()
        welcome.prepare()
        app.weather.refresh { home.weather = it }
    }

    override fun onPause() {
        resumed = false
        syncSpectrum()
        welcome.cancelPreparation()
        home.pause()
        music.stop()
        app.obd.removeObserver(onCarChanged)
        unregisterReceiver(clock)
        super.onPause()
    }

    override fun onDestroy() {
        unregisterReceiver(screenOn)
        welcome.release()
        assistant.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOICE_ASSIST) return super.onKeyDown(keyCode, event)
        assistant.listen()
        return true
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        app.weather.refresh { home.weather = it }
    }

    override fun onTap(target: Target) {
        when (target) {
            is Target.ShortcutButton -> home.shortcuts.getOrNull(target.index)?.open?.invoke()
            is Target.Choice -> assistant.choose(target.index)
            Target.Microphone -> assistant.listen()
            Target.CloseAssistant -> assistant.cancel()
            Target.PreviousTrack -> music.send(MusicCommand.PREVIOUS)
            Target.PlayPause -> music.send(MusicCommand.TOGGLE)
            Target.NextTrack -> music.send(MusicCommand.NEXT)
            Target.Cover -> {
                home.showVisualizer = !home.showVisualizer
                syncSpectrum()
            }
            Target.Music -> navigateTo(Section.MUSIC)
            Target.Car -> navigateTo(Section.CAR)
            Target.Apps -> navigateTo(Section.APPS)
            Target.Secret -> toast(getString(R.string.secret_hint))
            Target.Owner, Target.Nothing -> Unit
        }
    }

    override fun onLongPress(target: Target) {
        when (target) {
            Target.Microphone -> {
                val enabled = !assistant.isWakeWordEnabled
                assistant.isWakeWordEnabled = enabled
                toast(getString(if (enabled) R.string.wake_word_on else R.string.wake_word_off))
            }
            Target.Owner -> {
                val enabled = !welcome.isEnabled
                welcome.isEnabled = enabled
                toast(getString(if (enabled) R.string.welcome_on else R.string.welcome_off))
            }
            else -> Unit
        }
    }

    override fun onAssistantState(state: AssistantState) {
        home.assistant = state
    }

    override fun perform(action: String, argument: String): String = voiceActions.perform(action, argument)

    override fun onSpectrum(bands: FloatArray) = home.feedVisualizer(bands)

    /** The player only analyses the audio while the animation is actually on screen. */
    private fun syncSpectrum() {
        val wanted = resumed && music.isPlaying && home.showVisualizer
        if (wanted == spectrumRequested) return
        spectrumRequested = wanted
        assistant.setSpectrumEnabled(wanted)
    }

    /** Shortcuts of the installed apps, followed by the full list. */
    private fun shortcuts(): List<Shortcut> {
        val installed = KnownApp.values().mapNotNull { known ->
            val label = known.label ?: return@mapNotNull null
            val intent = packageManager.getLaunchIntentForPackage(known.packageName) ?: return@mapNotNull null
            Shortcut(label, known.icon) { openExternal(intent) }
        }
        return installed + Shortcut(getString(R.string.all_apps), "grid") { navigateTo(Section.APPS) }
    }

    /** Asked a single time, only for the weather; refusing is fine. */
    private fun requestLocationOnce() {
        val preferences = getSharedPreferences("weather", MODE_PRIVATE)
        val granted = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted || preferences.getBoolean("asked", false)) return
        preferences.edit().putBoolean("asked", true).apply()
        requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 1)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_LISTEN = "listen"

        /** Debug builds only: feed the screens with a simulated car. */
        const val EXTRA_SIMULATE = "simulate_car"
    }
}
