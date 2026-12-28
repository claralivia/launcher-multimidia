package dev.claralivia.launcher.music

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import java.io.File
import java.io.IOException
import dev.claralivia.launcher.core.Logger
import dev.claralivia.launcher.core.isInstalled

enum class MusicCommand(val wire: String) {
    PREVIOUS("prev"),
    NEXT("next"),
    TOGGLE("toggle"),
    SYNC("sync"),
}

/**
 * Mirrors what the player is doing while a screen is visible, remembering the last state so there is
 * something to show on opening.
 */
class MusicClient(private val context: Context, private val onChange: () -> Unit) {
    private val preferences = context.getSharedPreferences("music_state", Context.MODE_PRIVATE)
    private val coverFile = File(context.cacheDir, "cover.jpg")

    var title = ""
        private set
    var artist = ""
        private set
    var folder = ""
        private set
    var isPlaying = false
        private set
    var cover: Bitmap? = null
        private set
    var durationMs = 0
        private set
    private var reportedPositionMs = 0
    private var reportedAt = 0L
    private var registered = false

    val isPlayerInstalled: Boolean get() = context.isInstalled(CompanionApp.PACKAGE)
    val hasTrack: Boolean get() = title.isNotEmpty()

    /** The playing position, moved forward from the last report. */
    val positionMs: Int
        get() {
            val position = if (isPlaying) reportedPositionMs + (SystemClock.elapsedRealtime() - reportedAt).toInt()
            else reportedPositionMs
            return if (durationMs > 0) position.coerceIn(0, durationMs) else maxOf(position, 0)
        }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            title = intent.getStringExtra("title").orEmpty()
            artist = intent.getStringExtra("artist").orEmpty()
            folder = intent.getStringExtra("folder").orEmpty()
            isPlaying = intent.getBooleanExtra("playing", false)
            reportedPositionMs = intent.getIntExtra("position", 0)
            durationMs = intent.getIntExtra("duration", 0)
            reportedAt = SystemClock.elapsedRealtime()
            updateCover(intent.getByteArrayExtra("cover"), intent.getBooleanExtra("newTrack", false))
            save()
            onChange()
        }
    }

    fun start() {
        if (registered) return
        registered = true
        context.registerReceiver(receiver, IntentFilter(CompanionApp.STATE_ACTION))
        if (!hasTrack) restore()
        if (cover == null && coverFile.exists()) cover = BitmapFactory.decodeFile(coverFile.path)
        send(MusicCommand.SYNC)
    }

    fun stop() {
        if (!registered) return
        registered = false
        context.unregisterReceiver(receiver)
        releaseCover()
    }

    fun send(command: MusicCommand) {
        if (!isPlayerInstalled) return
        context.sendBroadcast(
            Intent(CompanionApp.COMMAND_ACTION)
                .setComponent(ComponentName(CompanionApp.PACKAGE, CompanionApp.COMMAND_RECEIVER))
                .putExtra("cmd", command.wire),
        )
    }

    private fun updateCover(bytes: ByteArray?, newTrack: Boolean) {
        if (bytes != null) {
            try {
                coverFile.writeBytes(bytes)
            } catch (e: IOException) {
                Logger.warn("cannot cache the cover: ${e.message}")
            }
            releaseCover()
            cover = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } else if (newTrack) {
            // The previous picture is wrong until the new one arrives, if it ever does.
            releaseCover()
            coverFile.delete()
        }
    }

    private fun releaseCover() {
        cover?.recycle()
        cover = null
    }

    private fun save() = preferences.edit()
        .putString("title", title).putString("artist", artist).putString("folder", folder)
        .putInt("pos", reportedPositionMs).putInt("dur", durationMs)
        .apply()

    private fun restore() {
        title = preferences.getString("title", "").orEmpty()
        artist = preferences.getString("artist", "").orEmpty()
        folder = preferences.getString("folder", "").orEmpty()
        reportedPositionMs = preferences.getInt("pos", 0)
        durationMs = preferences.getInt("dur", 0)
        reportedAt = SystemClock.elapsedRealtime()
        isPlaying = false
    }
}
