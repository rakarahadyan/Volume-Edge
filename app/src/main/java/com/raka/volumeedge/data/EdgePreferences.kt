package com.raka.volumeedge.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Immutable snapshot of user-configurable Volume Edge settings.
 */
data class EdgeSettings(
    val isEnabled: Boolean = false,
    val isLeftSide: Boolean = false,
    val handleHeightDp: Int = DEFAULT_HEIGHT_DP,
    val handleWidthDp: Int = DEFAULT_WIDTH_DP,
    val handleOffsetPercent: Int = DEFAULT_OFFSET_PERCENT,
    val handleOpacityPercent: Int = DEFAULT_OPACITY_PERCENT,
    val autoCloseSeconds: Int = DEFAULT_AUTO_CLOSE_SEC,
    val hapticFeedback: Boolean = true,
    val useSystemVolumePanel: Boolean = false
) {
    companion object {
        const val DEFAULT_HEIGHT_DP = 140
        const val DEFAULT_WIDTH_DP = 4
        const val DEFAULT_OFFSET_PERCENT = 0
        const val DEFAULT_OPACITY_PERCENT = 65
        const val DEFAULT_AUTO_CLOSE_SEC = 5
    }
}

/**
 * Thin wrapper around SharedPreferences ("cfg") preserving existing keys ("on", "left")
 * while exposing new customization options.
 */
class EdgePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): EdgeSettings = EdgeSettings(
        isEnabled = prefs.getBoolean(KEY_ENABLED, false),
        isLeftSide = prefs.getBoolean(KEY_LEFT_SIDE, false),
        handleHeightDp = prefs.getInt(KEY_HEIGHT_DP, EdgeSettings.DEFAULT_HEIGHT_DP).coerceIn(80, 240),
        handleWidthDp = prefs.getInt(KEY_WIDTH_DP, EdgeSettings.DEFAULT_WIDTH_DP).coerceIn(3, 8),
        handleOffsetPercent = prefs.getInt(KEY_OFFSET_PCT, EdgeSettings.DEFAULT_OFFSET_PERCENT).coerceIn(-40, 40),
        handleOpacityPercent = prefs.getInt(KEY_OPACITY_PCT, EdgeSettings.DEFAULT_OPACITY_PERCENT).coerceIn(20, 100),
        autoCloseSeconds = prefs.getInt(KEY_AUTO_CLOSE_SEC, EdgeSettings.DEFAULT_AUTO_CLOSE_SEC),
        hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
        useSystemVolumePanel = prefs.getBoolean(KEY_USE_SYSTEM_PANEL, false)
    )

    fun save(settings: EdgeSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.isEnabled)
            .putBoolean(KEY_LEFT_SIDE, settings.isLeftSide)
            .putInt(KEY_HEIGHT_DP, settings.handleHeightDp)
            .putInt(KEY_WIDTH_DP, settings.handleWidthDp)
            .putInt(KEY_OFFSET_PCT, settings.handleOffsetPercent)
            .putInt(KEY_OPACITY_PCT, settings.handleOpacityPercent)
            .putInt(KEY_AUTO_CLOSE_SEC, settings.autoCloseSeconds)
            .putBoolean(KEY_HAPTIC, settings.hapticFeedback)
            .putBoolean(KEY_USE_SYSTEM_PANEL, settings.useSystemVolumePanel)
            .apply()
    }

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "cfg"
        private const val KEY_ENABLED = "on"
        private const val KEY_LEFT_SIDE = "left"
        private const val KEY_HEIGHT_DP = "handle_height_dp"
        private const val KEY_WIDTH_DP = "handle_width_dp"
        private const val KEY_OFFSET_PCT = "handle_offset_pct"
        private const val KEY_OPACITY_PCT = "handle_opacity_pct"
        private const val KEY_AUTO_CLOSE_SEC = "auto_close_sec"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_USE_SYSTEM_PANEL = "use_system_panel"
    }
}
