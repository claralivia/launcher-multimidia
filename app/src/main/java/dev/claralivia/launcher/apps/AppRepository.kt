package dev.claralivia.launcher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.LruCache
import java.util.Locale

data class AppEntry(val label: String, val packageName: String, val launchIntent: Intent)

/** The launchable apps of the unit. */
class AppRepository(private val context: Context) {
    private val packages = context.packageManager
    private val icons = LruCache<String, Drawable>(ICON_CACHE_SIZE)

    fun installed(): List<AppEntry> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packages.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                val launch = Intent(query)
                    .setClassName(it.activityInfo.packageName, it.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                AppEntry(it.loadLabel(packages).toString(), it.activityInfo.packageName, launch)
            }
            .sortedBy { it.label.lowercase(LOCALE) }
    }

    fun filter(apps: List<AppEntry>, query: String): List<AppEntry> {
        val text = query.trim().lowercase(LOCALE)
        return if (text.isEmpty()) apps else apps.filter { text in it.label.lowercase(LOCALE) }
    }

    fun icon(packageName: String): Drawable? = icons.get(packageName) ?: try {
        packages.getApplicationIcon(packageName).also { icons.put(packageName, it) }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun forget(packageName: String) {
        icons.remove(packageName)
    }

    fun isSystemApp(packageName: String): Boolean = try {
        val flags = packages.getApplicationInfo(packageName, 0).flags
        flags and ApplicationInfo.FLAG_SYSTEM != 0 && flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
    } catch (_: PackageManager.NameNotFoundException) {
        true
    }

    private companion object {
        const val ICON_CACHE_SIZE = 120
        val LOCALE = Locale("pt", "BR")
    }
}
