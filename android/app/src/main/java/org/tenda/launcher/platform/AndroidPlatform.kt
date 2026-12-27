package org.tenda.launcher.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Process
import org.tenda.launcher.core.Workspace
import org.json.JSONArray
import java.util.Locale

data class AppEntry(val component: ComponentName, val label: String, val icon: () -> Drawable) { val id: String get() = component.flattenToString() }

/** Personal-profile only by design. Do not enumerate work/private profiles until isolated storage is implemented. */
class AndroidPlatform(private val context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    fun apps(): List<AppEntry> = launcher.getActivityList(null, Process.myUserHandle())
        .filterNot { it.componentName.packageName == context.packageName }
        .map { activity -> AppEntry(activity.componentName, activity.label.toString().ifBlank { activity.componentName.packageName }) { activity.getBadgedIcon(0) } }
        .sortedWith(compareBy<AppEntry> { it.label.lowercase(Locale.ROOT) }.thenBy { it.id })
    fun launch(entry: AppEntry): Boolean = try {
        launcher.startMainActivity(entry.component, Process.myUserHandle(), null, null); true
    } catch (_: SecurityException) { false } catch (_: android.content.ActivityNotFoundException) { false } catch (_: IllegalStateException) { false }
    fun homeSettings() = Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
}

class WorkspaceStore(context: Context) {
    private val prefs = context.getSharedPreferences("workspace_v1", Context.MODE_PRIVATE)
    fun load(): Workspace {
        val pins = try {
            val json = JSONArray(prefs.getString("pins", "[]") ?: "[]")
            (0 until minOf(json.length(), Workspace.MAX_PINS)).mapNotNull { i -> json.optString(i).takeIf { ComponentName.unflattenFromString(it) != null } }.distinct()
        } catch (_: Exception) { emptyList() }
        return Workspace(pins, prefs.getInt("columns", 4).coerceIn(3, 6), prefs.getBoolean("lite", false), prefs.getBoolean("light", false), prefs.getBoolean("labels", true))
    }
    fun save(state: Workspace) {
        prefs.edit().putString("pins", JSONArray(state.pins).toString()).putInt("columns", state.columns.coerceIn(3, 6))
            .putBoolean("lite", state.lite).putBoolean("light", state.light).putBoolean("labels", state.labels).apply()
    }
}
