package cn.yzdoit.vortex.mock

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.io.File
import java.io.FileOutputStream

const val FAVORITE_EXTERNAL_DIR_NAME = "Vortex"
const val FAVORITE_EXTERNAL_FILE_NAME = "favorites.json"
const val FAVORITE_EXTERNAL_DISPLAY_PATH =
    "Documents/$FAVORITE_EXTERNAL_DIR_NAME/$FAVORITE_EXTERNAL_FILE_NAME"

fun hasFavoriteExternalStoragePermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        readGranted && writeGranted
    }
}

fun openFavoriteExternalStorageSettings(context: Context): Boolean {
    val packageUri = Uri.parse("package:${context.packageName}")
    val candidates = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        add(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    for (intent in candidates) {
        try {
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Try next fallback.
        } catch (_: SecurityException) {
            // Try next fallback.
        }
    }
    return false
}

@Suppress("DEPRECATION")
fun defaultFavoriteExternalFile(): File {
    val docsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
    return File(File(docsDir, FAVORITE_EXTERNAL_DIR_NAME), FAVORITE_EXTERNAL_FILE_NAME)
}

internal interface LocalFavoriteCache {
    fun readJson(): String?
    fun writeJson(json: String)
    var hasSyncedExternal: Boolean
    var dirtyExternal: Boolean
    var lastExternalModifiedMillis: Long
}

internal class SharedPrefsFavoriteCache(
    private val prefs: SharedPreferences
) : LocalFavoriteCache {

    override fun readJson(): String? = prefs.getString(KEY_FAVORITES_JSON, null)

    override fun writeJson(json: String) {
        prefs.edit { putString(KEY_FAVORITES_JSON, json) }
    }

    override var hasSyncedExternal: Boolean
        get() = prefs.getBoolean(KEY_HAS_SYNCED_EXTERNAL, false)
        set(value) {
            prefs.edit { putBoolean(KEY_HAS_SYNCED_EXTERNAL, value) }
        }

    override var dirtyExternal: Boolean
        get() = prefs.getBoolean(KEY_DIRTY_EXTERNAL, false)
        set(value) {
            prefs.edit { putBoolean(KEY_DIRTY_EXTERNAL, value) }
        }

    override var lastExternalModifiedMillis: Long
        get() = prefs.getLong(KEY_LAST_EXTERNAL_MODIFIED, 0L)
        set(value) {
            prefs.edit { putLong(KEY_LAST_EXTERNAL_MODIFIED, value) }
        }

    companion object {
        internal const val PREFS_NAME = "vortex_favorite_locations"
        internal const val KEY_FAVORITES_JSON = "favorites_json"
        internal const val KEY_HAS_SYNCED_EXTERNAL = "external_synced_once"
        internal const val KEY_DIRTY_EXTERNAL = "external_dirty"
        internal const val KEY_LAST_EXTERNAL_MODIFIED = "external_last_modified"
    }
}

internal class ExternalFileMirror(
    private val file: File,
    private val canAccess: () -> Boolean
) {
    fun isAccessible(): Boolean = runCatching { canAccess() }.getOrDefault(false)

    fun exists(): Boolean = isAccessible() && runCatching { file.isFile }.getOrDefault(false)

    fun lastModified(): Long =
        if (exists()) runCatching { file.lastModified() }.getOrDefault(0L) else 0L

    fun readTextOrNull(): String? {
        if (!exists()) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun writeTextAtomically(content: String): Boolean {
        if (!isAccessible()) return false
        val parent = file.parentFile ?: return false
        val tmpFile = File(parent, "${file.name}.tmp")
        return runCatching {
            if (!parent.exists() && !parent.mkdirs()) {
                return false
            }
            FileOutputStream(tmpFile).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
                out.fd.sync()
            }
            if (!tmpFile.renameTo(file)) {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
            }
            true
        }.onFailure {
            runCatching {
                if (tmpFile.exists()) tmpFile.delete()
            }
        }.getOrDefault(false)
    }
}
