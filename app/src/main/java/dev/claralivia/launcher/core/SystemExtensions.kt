package dev.claralivia.launcher.core

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import dev.claralivia.launcher.R

/** Hides the unit's status and navigation bars; a swipe from the edge brings them back. */
@Suppress("DEPRECATION")
fun Activity.enterImmersiveMode() {
    window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
}

fun Context.isInstalled(packageName: String): Boolean =
    try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

/** Starts another app's screen, telling the user when it cannot be opened. */
fun Context.openExternal(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    } catch (e: Exception) {
        Logger.warn("cannot start $intent", e)
        Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show()
    }
}
