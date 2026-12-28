package dev.claralivia.launcher.voice

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import dev.claralivia.launcher.core.Logger
import dev.claralivia.launcher.music.CompanionApp

/**
 * The recognition engine lives in the companion app. Commands go through a bound service (which, unlike
 * startService, is allowed to start it on Android 8) and events come back as broadcasts.
 */
class AssistantEngine(
    private val context: Context,
    private val onEvent: (type: String, extras: Intent) -> Unit,
    private val onSpectrum: (FloatArray) -> Unit,
) {
    private var service: Messenger? = null
    private var bound = false
    private val queued = ArrayList<Bundle>()

    private val replies = Messenger(object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            if (message.what == MESSAGE_SPECTRUM) message.data?.getFloatArray("b")?.let(onSpectrum)
        }
    })

    private val events = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            onEvent(intent.getStringExtra("type").orEmpty(), intent)
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service = Messenger(binder)
            queued.forEach(::deliver)
            queued.clear()
        }

        override fun onServiceDisconnected(name: ComponentName) {
            // The system kills the engine when the car sleeps; the next command binds again.
            disconnect()
        }
    }

    fun register() = context.registerReceiver(events, IntentFilter(CompanionApp.ASSISTANT_EVENT_ACTION))

    fun release() {
        context.unregisterReceiver(events)
        disconnect()
    }

    /** Returns false when the companion app cannot be reached. */
    fun send(command: String, arguments: Bundle = Bundle()): Boolean {
        val data = Bundle(arguments).apply { putString("cmd", command) }
        if (service != null) {
            deliver(data)
            return true
        }
        queued.add(data)
        if (bound) return true
        val intent = Intent().setComponent(ComponentName(CompanionApp.PACKAGE, CompanionApp.ASSISTANT_SERVICE))
        bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        if (!bound) queued.clear()
        return bound
    }

    private fun deliver(data: Bundle) {
        val message = Message.obtain().apply {
            what = MESSAGE_COMMAND
            this.data = data
            replyTo = replies
        }
        try {
            service?.send(message)
        } catch (e: RemoteException) {
            Logger.warn("assistant engine is gone", e)
            disconnect()
        }
    }

    private fun disconnect() {
        if (bound) context.unbindService(connection)
        bound = false
        service = null
    }

    private companion object {
        const val MESSAGE_COMMAND = 1
        const val MESSAGE_SPECTRUM = 2
    }
}
