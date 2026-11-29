package com.varq.scanner.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val onboarded: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val defaultSize: SizePreset = SizePreset.WHATSAPP,
    val folders: List<String> = DEFAULT_FOLDERS,
) {
    companion object {
        val DEFAULT_FOLDERS = listOf("Bills", "ID documents", "Work", "Study")
    }
}

/** Small key-value settings. SharedPreferences is enough for a handful of values. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("varq_settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = state.asStateFlow()

    private fun load(): AppSettings {
        val folders = prefs.getString(KEY_FOLDERS, null)
            ?.split(FOLDER_SEPARATOR)
            ?.filter { it.isNotBlank() }
            ?: AppSettings.DEFAULT_FOLDERS
        return AppSettings(
            onboarded = prefs.getBoolean(KEY_ONBOARDED, false),
            theme = ThemeMode.entries.getOrElse(prefs.getInt(KEY_THEME, 0)) { ThemeMode.SYSTEM },
            defaultSize = SizePreset.entries.getOrElse(prefs.getInt(KEY_SIZE, 0)) { SizePreset.WHATSAPP },
            folders = folders,
        )
    }

    private fun update(change: AppSettings.() -> AppSettings) {
        val next = state.value.change()
        prefs.edit()
            .putBoolean(KEY_ONBOARDED, next.onboarded)
            .putInt(KEY_THEME, next.theme.ordinal)
            .putInt(KEY_SIZE, next.defaultSize.ordinal)
            .putString(KEY_FOLDERS, next.folders.joinToString(FOLDER_SEPARATOR))
            .apply()
        state.value = next
    }

    fun finishOnboarding() = update { copy(onboarded = true) }
    fun setTheme(mode: ThemeMode) = update { copy(theme = mode) }
    fun setDefaultSize(size: SizePreset) = update { copy(defaultSize = size) }

    fun addFolder(name: String) {
        val clean = name.trim().replace(FOLDER_SEPARATOR, " ")
        if (clean.isEmpty() || clean in state.value.folders) return
        update { copy(folders = folders + clean) }
    }

    private companion object {
        const val KEY_ONBOARDED = "onboarded"
        const val KEY_THEME = "theme"
        const val KEY_SIZE = "default_size"
        const val KEY_FOLDERS = "folders"
        const val FOLDER_SEPARATOR = "\u001F"
    }
}
