package com.nomadlabs.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.max

object KeyboardUiConfig {
    private const val ROW_COUNT = 6
    private const val BASE_VERTICAL_GAP_DP = 4

    fun apply(
        context: Context,
        layout: LinearLayout,
        keyboardView: KeyboardView,
        keyboards: List<Keyboard>,
        suggestionViews: List<TextView>,
        isLandscape: Boolean
    ) {
        applyKeyboardSizing(context, layout, keyboardView, keyboards, isLandscape)
        applyColors(context, layout, keyboardView, suggestionViews)
    }

    private fun applyKeyboardSizing(
        context: Context,
        layout: LinearLayout,
        keyboardView: KeyboardView,
        keyboards: List<Keyboard>,
        isLandscape: Boolean
    ) {
        val density = context.resources.displayMetrics.density
        val screenHeightPx = (context.resources.configuration.screenHeightDp * density).toInt()
        val screenWidthPx = (context.resources.configuration.screenWidthDp * density).toInt()

        val preferredKeyHeightPx = dp(context, NomadKeyboardPrefs.getKeyHeight(context))
        val maxImeHeight = if (isLandscape) {
            (screenHeightPx * 0.45f).toInt()
        } else {
            LinearLayout.LayoutParams.WRAP_CONTENT
        }

        val verticalGapPx = dp(context, BASE_VERTICAL_GAP_DP)
        val suggestionHeightPx = dp(context, 44)
        val outsidePaddingPx = layout.paddingTop + layout.paddingBottom + dp(context, 8)
        val maxKeyboardArea = if (isLandscape) {
            (maxImeHeight - suggestionHeightPx - outsidePaddingPx).coerceAtLeast(dp(context, 150))
        } else {
            Int.MAX_VALUE
        }

        val maxAllowedKeyHeight = if (isLandscape) {
            ((maxKeyboardArea - (verticalGapPx * (ROW_COUNT - 1))) / ROW_COUNT).coerceAtLeast(dp(context, 24))
        } else {
            preferredKeyHeightPx
        }

        val finalKeyHeight = minOf(preferredKeyHeightPx, maxAllowedKeyHeight)

        keyboards.forEach { keyboard ->
            keyboard.keys.forEach { key ->
                key.height = finalKeyHeight
            }
            fitRowsToWidth(keyboard, screenWidthPx)
        }

        val keyboardHeightPx = if (isLandscape) {
            finalKeyHeight * ROW_COUNT + (verticalGapPx * (ROW_COUNT - 1))
        } else {
            LinearLayout.LayoutParams.WRAP_CONTENT
        }

        val keyboardParams = keyboardView.layoutParams
            ?: LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        keyboardParams.height = keyboardHeightPx
        keyboardView.layoutParams = keyboardParams

        // Do not force root layout height; IME container controls this and forcing it can
        // produce fullscreen behavior or NPE when root LayoutParams are still null here.

        keyboardView.invalidateAllKeys()
    }

    private fun fitRowsToWidth(keyboard: Keyboard, availableWidthPx: Int) {
        val rows = keyboard.keys.groupBy { it.y }
        rows.values.forEach { rowKeys ->
            val totalRowWidth = rowKeys.sumOf { it.width + max(0, it.gap) }
            if (totalRowWidth <= availableWidthPx || totalRowWidth == 0) return@forEach

            val scale = availableWidthPx.toFloat() / totalRowWidth.toFloat()
            rowKeys.forEach { key ->
                key.width = max(1, (key.width * scale).toInt())
            }

            val adjustedTotal = rowKeys.sumOf { it.width + max(0, it.gap) }
            val overflow = adjustedTotal - availableWidthPx
            if (overflow > 0) {
                val widest = rowKeys.maxByOrNull { it.width }
                if (widest != null) {
                    widest.width = max(1, widest.width - overflow)
                }
            }
        }
    }

    private fun applyColors(
        context: Context,
        layout: LinearLayout,
        keyboardView: KeyboardView,
        suggestionViews: List<TextView>
    ) {
        val primary = parseColorOrDefault(NomadKeyboardPrefs.getPrimaryColor(context), "#95FBFF")
        val accent = parseColorOrDefault(NomadKeyboardPrefs.getAccentColor(context), "#00E5FF")
        val keyFill = if (isLight(primary)) Color.parseColor("#111A24") else Color.parseColor("#0D1822")
        val keyFillPressed = blend(accent, Color.BLACK, 0.35f)

        (layout.background?.mutate() as? GradientDrawable)?.setStroke(dp(context, 1), accent)
        (layout.findViewById<LinearLayout>(R.id.suggestion_strip)?.background?.mutate() as? GradientDrawable)
            ?.setStroke(dp(context, 1), accent)

        suggestionViews.forEach { textView ->
            textView.setTextColor(primary)
            (textView.background?.mutate() as? GradientDrawable)?.setStroke(dp(context, 1), accent)
        }

        val keyBackground = createKeyBackground(accent, keyFill, keyFillPressed, dp(context, 6))
        val bgApplied = setFieldIfExists(keyboardView, "mKeyBackground", keyBackground)
        val textApplied = setFieldIfExists(keyboardView, "mKeyTextColor", primary)
        if (!bgApplied || !textApplied) {
            // Fallback visual hint when OEM KeyboardView internals differ.
            keyboardView.setBackgroundColor(blend(accent, Color.BLACK, 0.12f))
        }
        keyboardView.invalidateAllKeys()
    }

    private fun createKeyBackground(
        accent: Int,
        fillNormal: Int,
        fillPressed: Int,
        cornerRadiusPx: Int
    ): StateListDrawable {
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx.toFloat()
            setColor(fillNormal)
            setStroke(1, accent)
        }
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusPx.toFloat()
            setColor(fillPressed)
            setStroke(2, accent)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun isLight(color: Int): Boolean {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val luminance = (0.299 * r) + (0.587 * g) + (0.114 * b)
        return luminance > 180
    }

    private fun blend(fg: Int, bg: Int, fgWeight: Float): Int {
        val w = fgWeight.coerceIn(0f, 1f)
        val r = (Color.red(fg) * w + Color.red(bg) * (1f - w)).toInt()
        val g = (Color.green(fg) * w + Color.green(bg) * (1f - w)).toInt()
        val b = (Color.blue(fg) * w + Color.blue(bg) * (1f - w)).toInt()
        return Color.rgb(r, g, b)
    }

    private fun parseColorOrDefault(value: String, fallback: String): Int =
        runCatching { Color.parseColor(value) }.getOrElse { Color.parseColor(fallback) }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun setFieldIfExists(target: Any, fieldName: String, value: Any?): Boolean {
        var current: Class<*>? = target.javaClass
        while (current != null) {
            runCatching {
                val field = current.getDeclaredField(fieldName)
                field.isAccessible = true
                field.set(target, value)
                return true
            }
            current = current.superclass
        }
        return false
    }
}
