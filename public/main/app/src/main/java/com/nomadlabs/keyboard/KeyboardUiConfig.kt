package com.nomadlabs.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView
import android.widget.LinearLayout
import android.widget.TextView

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
        val preferredKeyHeightPx = dp(context, NomadKeyboardPrefs.getKeyHeight(context))
        val maxImeHeight = if (isLandscape) {
            (context.resources.displayMetrics.heightPixels * 0.45f).toInt()
        } else {
            Int.MAX_VALUE
        }

        val verticalGapPx = dp(context, BASE_VERTICAL_GAP_DP)
        val reservedOutsideKeys = dp(context, 56) + layout.paddingTop + layout.paddingBottom
        val maxKeyboardArea = (maxImeHeight - reservedOutsideKeys).coerceAtLeast(dp(context, 180))

        val maxAllowedKeyHeight = if (isLandscape) {
            ((maxKeyboardArea - (verticalGapPx * (ROW_COUNT - 1))) / ROW_COUNT).coerceAtLeast(dp(context, 26))
        } else {
            preferredKeyHeightPx
        }

        val finalKeyHeight = minOf(preferredKeyHeightPx, maxAllowedKeyHeight)
        keyboards.forEach { keyboard ->
            keyboard.keys.forEach { key ->
                key.height = finalKeyHeight
            }
        }

        if (isLandscape) {
            val keyboardHeight = finalKeyHeight * ROW_COUNT + (verticalGapPx * (ROW_COUNT - 1))
            keyboardView.layoutParams = keyboardView.layoutParams.apply {
                height = keyboardHeight
            }
        }

        keyboardView.invalidateAllKeys()
    }

    private fun applyColors(
        context: Context,
        layout: LinearLayout,
        keyboardView: KeyboardView,
        suggestionViews: List<TextView>
    ) {
        val primary = parseColorOrDefault(NomadKeyboardPrefs.getPrimaryColor(context), "#95FBFF")
        val accent = parseColorOrDefault(NomadKeyboardPrefs.getAccentColor(context), "#00E5FF")

        (layout.background?.mutate() as? GradientDrawable)?.setStroke(dp(context, 1), accent)
        (layout.findViewById<LinearLayout>(R.id.suggestion_strip)?.background?.mutate() as? GradientDrawable)
            ?.setStroke(dp(context, 1), accent)

        suggestionViews.forEach { textView ->
            textView.setTextColor(primary)
            (textView.background?.mutate() as? GradientDrawable)?.setStroke(dp(context, 1), accent)
        }

        try {
            val keyBackground = context.getDrawable(R.drawable.key_background)?.mutate()
            if (keyBackground is GradientDrawable) {
                keyBackground.setStroke(dp(context, 1), accent)
            }
            setField(keyboardView, "mKeyBackground", keyBackground)
            setField(keyboardView, "mKeyTextColor", primary)
            val paint = getField<Paint>(keyboardView, "mPaint")
            paint?.color = primary
            keyboardView.invalidateAllKeys()
        } catch (_: Throwable) {
            // Reflection can fail on some OEM builds; keep keyboard functional.
        }
    }

    private fun parseColorOrDefault(value: String, fallback: String): Int =
        runCatching { Color.parseColor(value) }.getOrElse { Color.parseColor(fallback) }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun setField(target: Any, fieldName: String, value: Any?) {
        val field = target.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true
        field.set(target, value)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getField(target: Any, fieldName: String): T? {
        val field = target.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true
        return field.get(target) as? T
    }
}
