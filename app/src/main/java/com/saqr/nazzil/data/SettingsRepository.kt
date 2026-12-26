package com.saqr.nazzil.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class AppTheme { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: String = "ar",
    val outputFolder: String = OutputFolder.DEFAULT,
    val maxConcurrent: Int = 2,
    val defaultTemplate: String = com.saqr.nazzil.engine.DownloadOptions.DEFAULT_TEMPLATE,
    val updateChannel: String = "stable",
    val autoUpdateEngine: Boolean = true,
    val cookiesName: String? = null,
)

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read(): AppSettings = AppSettings(
        theme = runCatching { AppTheme.valueOf(prefs.getString(KEY_THEME, null) ?: AppTheme.SYSTEM.name) }
            .getOrDefault(AppTheme.SYSTEM),
        language = prefs.getString(KEY_LANGUAGE, null) ?: "ar",
        outputFolder = OutputFolder.sanitize(prefs.getString(KEY_OUTPUT_FOLDER, null) ?: OutputFolder.DEFAULT),
        maxConcurrent = (prefs.getInt(KEY_MAX_CONCURRENT, 2)).coerceIn(1, 3),
        defaultTemplate = com.saqr.nazzil.engine.OutputTemplate.migrate(prefs.getString(KEY_DEFAULT_TEMPLATE, null)),
        updateChannel = prefs.getString(KEY_UPDATE_CHANNEL, null) ?: "stable",
        autoUpdateEngine = prefs.getBoolean(KEY_AUTO_UPDATE, true),
        cookiesName = prefs.getString(KEY_COOKIES_NAME, null),
    )

    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString(KEY_THEME, next.theme.name)
            .putString(KEY_LANGUAGE, next.language)
            .putString(KEY_OUTPUT_FOLDER, next.outputFolder)
            .putInt(KEY_MAX_CONCURRENT, next.maxConcurrent.coerceIn(1, 3))
            .putString(KEY_DEFAULT_TEMPLATE, next.defaultTemplate)
            .putString(KEY_UPDATE_CHANNEL, next.updateChannel)
            .putBoolean(KEY_AUTO_UPDATE, next.autoUpdateEngine)
            .putString(KEY_COOKIES_NAME, next.cookiesName)
            .apply()
        _settings.value = next.copy(maxConcurrent = next.maxConcurrent.coerceIn(1, 3))
    }

    fun setTheme(theme: AppTheme) = update { it.copy(theme = theme) }

    fun setLanguage(language: String) = update { it.copy(language = if (language == "en") "en" else "ar") }

    fun setOutputFolder(folder: String) = update { it.copy(outputFolder = OutputFolder.sanitize(folder)) }

    fun setMaxConcurrent(value: Int) = update { it.copy(maxConcurrent = value.coerceIn(1, 3)) }

    fun setDefaultTemplate(template: String) = update {
        val cleaned = template.trim()
        it.copy(defaultTemplate = cleaned.ifEmpty { com.saqr.nazzil.engine.DownloadOptions.DEFAULT_TEMPLATE })
    }

    fun setUpdateChannel(channel: String) = update {
        it.copy(updateChannel = if (channel in setOf("stable", "nightly", "master")) channel else "stable")
    }

    fun setAutoUpdateEngine(enabled: Boolean) = update { it.copy(autoUpdateEngine = enabled) }

    fun setCookiesName(name: String?) = update { it.copy(cookiesName = name) }

    /** Last automatic engine update attempt (wall clock), or 0 for never. */
    fun lastAutoUpdateAt(): Long = prefs.getLong(KEY_LAST_AUTO_UPDATE, 0L)

    fun markAutoUpdateAttempt(now: Long) {
        prefs.edit().putLong(KEY_LAST_AUTO_UPDATE, now).apply()
    }

    fun publicDownloadsDir(): File =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

    fun resolveOutputDir(folder: String = _settings.value.outputFolder): File =
        OutputFolder.resolve(publicDownloadsDir(), folder)

    fun cookiesFile(): File? = File(appContext.noBackupFilesDir, COOKIES_FILE).takeIf { it.isFile && it.length() > 0 }

    fun cookiesPath(): String = File(appContext.noBackupFilesDir, COOKIES_FILE).absolutePath

    fun saveCookies(uri: Uri, displayName: String?): Result<Unit> = runCatching {
        val target = File(appContext.noBackupFilesDir, COOKIES_FILE)
        val tmp = File(appContext.noBackupFilesDir, "$COOKIES_FILE.tmp")
        val input = appContext.contentResolver.openInputStream(uri) ?: error("cannot open selected file")
        input.use { src ->
            tmp.outputStream().use { dst ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = src.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_COOKIES_BYTES) error("cookies file is too large")
                    dst.write(buffer, 0, read)
                }
            }
        }
        if (tmp.length() == 0L) {
            tmp.delete()
            error("cookies file is empty")
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
        setCookiesName(displayName?.takeIf { it.isNotBlank() } ?: "cookies.txt")
    }

    fun clearCookies() {
        File(appContext.noBackupFilesDir, COOKIES_FILE).delete()
        setCookiesName(null)
    }

    companion object {
        const val PREFS_NAME = "nazzil_settings"
        const val COOKIES_FILE = "cookies.txt"

        /** Language stored in prefs, Arabic unless the user explicitly picked English. */
        fun savedLanguage(context: Context): String =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, null)
                ?.takeIf { it == "en" } ?: "ar"

        private const val MAX_COOKIES_BYTES = 2L * 1024 * 1024
        private const val KEY_THEME = "theme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_OUTPUT_FOLDER = "output_folder"
        private const val KEY_MAX_CONCURRENT = "max_concurrent"
        private const val KEY_DEFAULT_TEMPLATE = "default_template"
        private const val KEY_UPDATE_CHANNEL = "update_channel"
        private const val KEY_AUTO_UPDATE = "auto_update_engine"
        private const val KEY_LAST_AUTO_UPDATE = "last_auto_update_at"
        private const val KEY_COOKIES_NAME = "cookies_name"
    }
}
