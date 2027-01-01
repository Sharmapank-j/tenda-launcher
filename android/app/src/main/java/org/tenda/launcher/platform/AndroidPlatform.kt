package org.tenda.launcher.platform

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import org.json.JSONArray
import org.tenda.launcher.core.LegacyV1Snapshot
import org.tenda.launcher.core.LoadSource
import org.tenda.launcher.core.Workspace
import org.tenda.launcher.core.WorkspaceCodec
import org.tenda.launcher.core.WorkspaceLoadResult
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class AppEntry(
    val component: ComponentName,
    val label: String,
    val profileId: Int = Workspace.PERSONAL_PROFILE_ID,
    val icon: () -> Drawable,
) {
    val id: String get() = component.flattenToString()
}

/** Personal-profile only by design. Do not enumerate work/private profiles until isolated storage is implemented. */
class AndroidPlatform(private val context: Context) : AppCatalog {
    private val launcher = context.getSystemService(LauncherApps::class.java)

    override fun apps(): List<AppEntry> = launcher.getActivityList(null, Process.myUserHandle())
        .filterNot { it.componentName.packageName == context.packageName }
        .map { activity ->
            AppEntry(
                component = activity.componentName,
                label = activity.label.toString().ifBlank { activity.componentName.packageName },
                profileId = Workspace.PERSONAL_PROFILE_ID,
            ) { activity.getBadgedIcon(0) }
        }
        .sortedWith(compareBy<AppEntry> { it.label.lowercase(Locale.ROOT) }.thenBy { it.id })

    override fun launch(entry: AppEntry): Boolean {
        if (entry.profileId != Workspace.PERSONAL_PROFILE_ID) return false
        return try {
            launcher.startMainActivity(entry.component, Process.myUserHandle(), null, null)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: android.content.ActivityNotFoundException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun capabilities(): CapabilitySnapshot {
        val am = context.getSystemService(ActivityManager::class.java)
        return CapabilitySnapshot(
            apiLevel = Build.VERSION.SDK_INT,
            isLowRamDevice = am?.isLowRamDevice ?: false,
            supportsPredictiveBack = Build.VERSION.SDK_INT >= 33,
            supportsWidgets = false,
        )
    }

    fun homeSettings() = Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
}

/**
 * Atomic, versioned workspace repository with last-known-good fallback and non-destructive v1 migration.
 * Refuses to overwrite a file produced by a newer schema version.
 */
class WorkspaceStore(context: Context) : WorkspaceRepository {
    private val filesDir = context.filesDir
    private val primaryFile = File(filesDir, PRIMARY_FILE)
    private val lkgFile = File(filesDir, LKG_FILE)
    private val tempFile = File(filesDir, TEMP_FILE)
    private val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
    private var readOnlyFutureSchema = false

    override fun load(): Workspace = loadWithDiagnostics().state

    override fun loadWithDiagnostics(): WorkspaceLoadResult {
        val primaryRaw = readBounded(primaryFile)
        val lkgRaw = readBounded(lkgFile)
        val legacy = if (primaryRaw == null && lkgRaw == null) readLegacyV1() else null
        val result = WorkspaceCodec.resolveLoad(primaryRaw, lkgRaw, legacy, Workspace.PERSONAL_PROFILE_ID)
        readOnlyFutureSchema = result.readOnlyFutureSchema

        if (result.source == LoadSource.MIGRATED_V1 || result.source == LoadSource.LAST_KNOWN_GOOD) {
            persistAtomic(result.state, rotateLkg = false)
        }
        return result
    }

    override fun save(state: Workspace) {
        if (readOnlyFutureSchema) return
        persistAtomic(state.sanitized(), rotateLkg = true)
    }

    private fun readBounded(file: File): String? = try {
        if (!file.isFile || file.length() > WorkspaceCodec.MAX_PAYLOAD_BYTES) null
        else file.readText(Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private fun readLegacyV1(): LegacyV1Snapshot? {
        if (!legacyPrefs.contains("pins") && !legacyPrefs.contains("columns") &&
            !legacyPrefs.contains("lite") && !legacyPrefs.contains("light") && !legacyPrefs.contains("labels")
        ) {
            return null
        }
        val pins = try {
            val json = JSONArray(legacyPrefs.getString("pins", "[]") ?: "[]")
            (0 until minOf(json.length(), Workspace.MAX_PINS)).mapNotNull { i ->
                json.optString(i).takeIf { ComponentName.unflattenFromString(it) != null }
            }
        } catch (_: Exception) {
            emptyList()
        }
        return LegacyV1Snapshot(
            pins = pins,
            columns = legacyPrefs.getInt("columns", 4),
            lite = legacyPrefs.getBoolean("lite", false),
            light = legacyPrefs.getBoolean("light", false),
            labels = legacyPrefs.getBoolean("labels", true),
        )
    }

    private fun persistAtomic(state: Workspace, rotateLkg: Boolean) {
        val payload = WorkspaceCodec.encode(state).toByteArray(Charsets.UTF_8)
        if (payload.size > WorkspaceCodec.MAX_PAYLOAD_BYTES) return
        try {
            if (!filesDir.exists()) filesDir.mkdirs()
            if (rotateLkg) {
                val existing = readBounded(primaryFile)
                val existingValid = existing != null && WorkspaceCodec.decode(existing)?.let {
                    !it.readOnlyFutureSchema
                } == true
                if (existingValid) writeFileSync(lkgFile, existing!!.toByteArray(Charsets.UTF_8))
            }
            writeFileSync(tempFile, payload)
            if (!tempFile.renameTo(primaryFile)) {
                writeFileSync(primaryFile, payload)
                tempFile.delete()
            }
        } catch (_: Exception) {
            tempFile.delete()
        }
    }

    private fun writeFileSync(target: File, bytes: ByteArray) {
        FileOutputStream(target).use { out ->
            out.write(bytes)
            out.flush()
            out.fd.sync()
        }
    }

    companion object {
        private const val PRIMARY_FILE = "workspace_v2.json"
        private const val LKG_FILE = "workspace_v2.lkg.json"
        private const val TEMP_FILE = "workspace_v2.tmp"
        private const val LEGACY_PREFS = "workspace_v1"
    }
}

/** Detects consecutive incomplete startups and activates safe mode (Lite, Kotlin-only search). */
class CrashGuard(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun beginStart(): Boolean {
        val count = prefs.getInt(KEY_COUNT, 0) + 1
        prefs.edit().putInt(KEY_COUNT, count).commit()
        return count >= SAFE_MODE_THRESHOLD
    }

    fun markHealthy() {
        if (prefs.getInt(KEY_COUNT, 0) != 0) {
            prefs.edit().putInt(KEY_COUNT, 0).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "startup_guard_v1"
        private const val KEY_COUNT = "incomplete_starts"
        const val SAFE_MODE_THRESHOLD = 3
    }
}
