package dev.claralivia.launcher.core

import android.util.Log

/** Only failures are logged: the unit has a small log buffer and a slow CPU. */
object Logger {
    private const val TAG = "Launcher"

    fun warn(message: String, cause: Throwable? = null) {
        Log.w(TAG, message, cause)
    }
}
