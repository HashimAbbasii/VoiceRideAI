package com.voiceride.ai

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Test-only record of what the Yango app exposes. Stays in private app storage. */
object CaptureStore {

    const val YANGO_PACKAGE = "com.yango.driver"

    private const val FILE = "capture.txt"
    private const val MAX_BYTES = 2_000_000L
    private const val PREFS = "capture"
    private const val ENABLED = "enabled"

    /** Our own package is included so the helper can check that capture works without Yango. */
    fun isTarget(context: Context, packageName: CharSequence?): Boolean =
        packageName?.toString().let { it == YANGO_PACKAGE || it == context.packageName }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(ENABLED, enabled).apply()
    }

    @Synchronized
    fun add(context: Context, source: String, packageName: CharSequence, body: String) {
        val file = File(context.filesDir, FILE)
        if (file.length() > MAX_BYTES) return
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        file.appendText("=== $time $source $packageName\n$body\n")
    }

    @Synchronized
    fun count(context: Context, source: String): Int {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return 0
        return file.useLines { lines ->
            lines.count { it.startsWith("=== ") && it.contains(" $source ") }
        }
    }

    /** Copies the record to the Download folder so it can be moved to the PC by USB. */
    @Synchronized
    fun export(context: Context): String? {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return null
        val name = "VoiceRide-capture-" +
            SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".txt"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        val output = resolver.openOutputStream(uri) ?: return null
        output.use { out -> file.inputStream().use { it.copyTo(out) } }
        return name
    }

    @Synchronized
    fun clear(context: Context) {
        File(context.filesDir, FILE).delete()
    }
}
