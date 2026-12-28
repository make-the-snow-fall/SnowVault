package io.github.make_the_snow_fall.snowvault.diagnostics

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.time.Instant

/**
 * Opt-in, local diagnostics. Callers pass fixed event names and short error
 * types only. Never pass a password, path, volume name, URI, or exception message.
 */
object AppLog {
    private const val PREFS = "vera_settings"
    private const val ENABLED = "diagnostic_logging"
    private const val MAX_BYTES = 256 * 1024L
    private val lock = Any()
    @Volatile private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        initialize(context)
        synchronized(lock) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(ENABLED, enabled).apply()
            if (!enabled) clearFiles(context)
        }
        if (enabled) record("diagnostics_enabled")
    }

    fun record(event: String, result: String = "ok") {
        val context = appContext ?: return
        if (!event.matches(Regex("[a-z_]{1,48}")) || !result.matches(Regex("[A-Za-z_0-9]{1,48}"))) return
        synchronized(lock) {
            if (!isEnabled(context)) return
            try {
                val current = File(context.noBackupFilesDir, "diagnostics.log")
                val previous = File(context.noBackupFilesDir, "diagnostics.old.log")
                if (current.length() >= MAX_BYTES) {
                    previous.delete()
                    current.renameTo(previous)
                }
                FileOutputStream(current, true).bufferedWriter(Charsets.UTF_8).use {
                    it.append(Instant.now().toString()).append(' ')
                        .append(event).append(' ').append(result).append('\n')
                }
            } catch (_: Exception) {
                // Diagnostics must never interrupt volume operations.
            }
        }
    }

    fun snapshot(context: Context): String = synchronized(lock) {
        val base = context.noBackupFilesDir
        listOf("diagnostics.old.log", "diagnostics.log")
            .map { File(base, it) }
            .filter(File::isFile)
            .joinToString(separator = "") { it.readText(Charsets.UTF_8) }
    }

    fun clear(context: Context) = synchronized(lock) { clearFiles(context) }

    private fun clearFiles(context: Context) {
        File(context.noBackupFilesDir, "diagnostics.log").delete()
        File(context.noBackupFilesDir, "diagnostics.old.log").delete()
    }
}
