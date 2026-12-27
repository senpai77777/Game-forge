package com.example.data.local

import android.content.Context
import com.example.ui.theme.StudioThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StudioPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("gameforge_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        StudioThemeMode.fromId(prefs.getString(KEY_THEME, StudioThemeMode.CHARCOAL.id) ?: StudioThemeMode.CHARCOAL.id)
    )
    val themeMode: StateFlow<StudioThemeMode> = _themeMode.asStateFlow()

    private val _autosaveEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTOSAVE, true))
    val autosaveEnabled: StateFlow<Boolean> = _autosaveEnabled.asStateFlow()

    private val _showGridDefault = MutableStateFlow(prefs.getBoolean(KEY_GRID, true))
    val showGridDefault: StateFlow<Boolean> = _showGridDefault.asStateFlow()

    fun setThemeMode(mode: StudioThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.id).apply()
        _themeMode.value = mode
    }

    fun setAutosaveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOSAVE, enabled).apply()
        _autosaveEnabled.value = enabled
    }

    fun setShowGridDefault(show: Boolean) {
        prefs.edit().putBoolean(KEY_GRID, show).apply()
        _showGridDefault.value = show
    }

    fun isDemoSeeded(): Boolean = prefs.getBoolean(KEY_DEMO_SEEDED, false)

    fun setDemoSeeded(seeded: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_SEEDED, seeded).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_AUTOSAVE = "autosave_enabled"
        private const val KEY_GRID = "show_grid_default"
        private const val KEY_DEMO_SEEDED = "forest_demo_seeded_v1"
    }
}
