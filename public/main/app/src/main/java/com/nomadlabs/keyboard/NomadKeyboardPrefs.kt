package com.nomadlabs.keyboard

import android.content.Context
import android.content.SharedPreferences

object NomadKeyboardPrefs {
    private const val PREFS_NAME = "nomad_keyboard_prefs"

    private const val KEY_HEIGHT = "key_height"
    private const val KEY_PRIMARY_COLOR = "primary_color"
    private const val KEY_ACCENT_COLOR = "accent_color"
    private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
    private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
    private const val KEY_SOUND_ENABLED = "sound_enabled"

    // Default values
    const val DEFAULT_KEY_HEIGHT = 52
    const val DEFAULT_PRIMARY_COLOR = "#00E5FF"   // Cyan
    const val DEFAULT_ACCENT_COLOR = "#FF1744"     // Red
    const val DEFAULT_HAPTIC_ENABLED = true
    const val DEFAULT_HAPTIC_STRENGTH = 12
    const val DEFAULT_SOUND_ENABLED = false

    // Height presets
    val HEIGHT_OPTIONS = listOf(44, 48, 52, 56, 60)

    // Primary color presets
    val PRIMARY_COLORS = listOf(
        "#00E5FF" to "Cyan",
        "#00BCD4" to "Teal",
        "#18FFFF" to "Light Cyan",
        "#00FF9C" to "Green",
        "#76FF03" to "Lime",
        "#FFEA00" to "Yellow",
        "#FF9100" to "Orange",
        "#E040FB" to "Purple",
        "#FFFFFF" to "White"
    )

    // Accent color presets
    val ACCENT_COLORS = listOf(
        "#FF1744" to "Red",
        "#FF4081" to "Pink",
        "#E040FB" to "Purple",
        "#FF6D00" to "Orange",
        "#FFEA00" to "Yellow",
        "#00E5FF" to "Cyan",
        "#00FF9C" to "Green",
        "#76FF03" to "Lime",
        "#FFFFFF" to "White"
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getKeyHeight(context: Context): Int =
        prefs(context).getInt(KEY_HEIGHT, DEFAULT_KEY_HEIGHT)

    fun setKeyHeight(context: Context, height: Int) =
        prefs(context).edit().putInt(KEY_HEIGHT, height).apply()

    fun getPrimaryColor(context: Context): String =
        prefs(context).getString(KEY_PRIMARY_COLOR, DEFAULT_PRIMARY_COLOR) ?: DEFAULT_PRIMARY_COLOR

    fun setPrimaryColor(context: Context, color: String) =
        prefs(context).edit().putString(KEY_PRIMARY_COLOR, color).apply()

    fun getAccentColor(context: Context): String =
        prefs(context).getString(KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR) ?: DEFAULT_ACCENT_COLOR

    fun setAccentColor(context: Context, color: String) =
        prefs(context).edit().putString(KEY_ACCENT_COLOR, color).apply()

    fun isHapticEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAPTIC_ENABLED, DEFAULT_HAPTIC_ENABLED)

    fun setHapticEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()

    fun getHapticStrength(context: Context): Int =
        prefs(context).getInt(KEY_HAPTIC_STRENGTH, DEFAULT_HAPTIC_STRENGTH)

    fun setHapticStrength(context: Context, strength: Int) =
        prefs(context).edit().putInt(KEY_HAPTIC_STRENGTH, strength).apply()

    fun isSoundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED)

    fun setSoundEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
}
