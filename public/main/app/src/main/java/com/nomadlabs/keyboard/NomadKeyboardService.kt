package com.nomadlabs.keyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

class NomadKeyboardService : InputMethodService(), KeyboardView.OnKeyboardActionListener {

    private lateinit var keyboardView: KeyboardView
    private lateinit var alphaKeyboard: Keyboard
    private lateinit var sym1Keyboard: Keyboard
    private lateinit var sym2Keyboard: Keyboard
    private var isShifted = false
    private lateinit var suggestion1: TextView
    private lateinit var suggestion2: TextView
    private lateinit var suggestion3: TextView
    private val suggestionEngine = LatinImeSuggestionEngine()
    private var composingWord = StringBuilder()

    companion object {
        const val KEY_TAB = -1001
        const val KEY_ARROW_UP = -1002
        const val KEY_ARROW_DOWN = -1003
        const val KEY_ESC = -1004
        const val KEY_HIDE = -1005
        const val KEY_SETTINGS = -1006
        const val KEY_SYM1 = -1101
        const val KEY_SYM2 = -1102
        const val KEY_ABC = -1103
    }

    override fun onCreateInputView(): View {
        val layout = layoutInflater.inflate(R.layout.input_view, null) as LinearLayout

        keyboardView = layout.findViewById(R.id.keyboard_view)
        suggestion1 = layout.findViewById(R.id.suggestion_1)
        suggestion2 = layout.findViewById(R.id.suggestion_2)
        suggestion3 = layout.findViewById(R.id.suggestion_3)

        alphaKeyboard = Keyboard(this, R.xml.keyboard_alpha)
        sym1Keyboard = Keyboard(this, R.xml.keyboard_sym1)
        sym2Keyboard = Keyboard(this, R.xml.keyboard_sym2)

        keyboardView.keyboard = alphaKeyboard
        keyboardView.setOnKeyboardActionListener(this)
        keyboardView.isPreviewEnabled = false

        // Apply Orbitron font to KeyboardView
        val orbitronTypeface = android.graphics.Typeface.createFromAsset(assets, "fonts/orbitron.ttf")
        try {
            val field = android.inputmethodservice.KeyboardView::class.java.getDeclaredField("mPaint")
            field.isAccessible = true
            val paint = field.get(keyboardView) as android.graphics.Paint
            paint.typeface = orbitronTypeface
        } catch (_: Exception) {
            // Fallback: some Android versions may not have this field
        }

        suggestion1.setOnClickListener { applySuggestion(0) }
        suggestion2.setOnClickListener { applySuggestion(1) }
        suggestion3.setOnClickListener { applySuggestion(2) }

        suggestionEngine.init(this)

        return layout
    }

    override fun onKey(primaryCode: Int, keyCodes: IntArray?) {
        val ic = currentInputConnection ?: return
        when (primaryCode) {
            KEY_TAB -> ic.commitText("\t", 1)
            KEY_ARROW_UP -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_UP)
            KEY_ARROW_DOWN -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
            KEY_ESC -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_ESCAPE)
            KEY_HIDE -> requestHideSelf(0)
            KEY_SETTINGS -> {
                val intent = android.content.Intent(this, SetupActivity::class.java)
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
            KEY_SYM1 -> keyboardView.keyboard = sym1Keyboard
            KEY_SYM2 -> keyboardView.keyboard = sym2Keyboard
            KEY_ABC -> {
                keyboardView.keyboard = alphaKeyboard
                updateShiftState()
            }
            Keyboard.KEYCODE_SHIFT -> {
                isShifted = !isShifted
                updateShiftState()
            }
            Keyboard.KEYCODE_DELETE -> {
                if (composingWord.isNotEmpty()) {
                    composingWord.deleteCharAt(composingWord.length - 1)
                    ic.setComposingText(composingWord, 1)
                    updateSuggestions()
                } else {
                    ic.deleteSurroundingText(1, 0)
                }
            }
            10 -> { // Enter
                finishComposing()
                ic.sendKeyEvent(
                    android.view.KeyEvent(
                        android.view.KeyEvent.ACTION_DOWN,
                        android.view.KeyEvent.KEYCODE_ENTER
                    )
                )
                ic.sendKeyEvent(
                    android.view.KeyEvent(
                        android.view.KeyEvent.ACTION_UP,
                        android.view.KeyEvent.KEYCODE_ENTER
                    )
                )
            }
            32 -> { // Space
                finishComposing()
                ic.commitText(" ", 1)
            }
            else -> {
                var char = primaryCode.toChar()
                if (isShifted && char.isLetter()) {
                    char = char.uppercaseChar()
                    isShifted = false
                    updateShiftState()
                }
                composingWord.append(char)
                ic.setComposingText(composingWord, 1)
                updateSuggestions()
            }
        }
    }

    private fun finishComposing() {
        if (composingWord.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            composingWord.clear()
            clearSuggestions()
        }
    }

    private fun updateShiftState() {
        alphaKeyboard.isShifted = isShifted
        keyboardView.invalidateAllKeys()
    }

    private fun updateSuggestions() {
        val suggestions = suggestionEngine.getSuggestions(composingWord.toString())
        suggestion1.text = suggestions.getOrElse(0) { "-" }
        suggestion2.text = suggestions.getOrElse(1) { "-" }
        suggestion3.text = suggestions.getOrElse(2) { "-" }
    }

    private fun clearSuggestions() {
        suggestion1.text = "-"
        suggestion2.text = "-"
        suggestion3.text = "-"
    }

    private fun applySuggestion(index: Int) {
        val text = when (index) {
            0 -> suggestion1.text
            1 -> suggestion2.text
            2 -> suggestion3.text
            else -> return
        }
        if (text == "-") return
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        // Replace current composing word with chosen suggestion
        ic.deleteSurroundingText(composingWord.length, 0)
        ic.commitText("$text ", 1)
        composingWord.clear()
        clearSuggestions()
    }

    override fun onPress(primaryCode: Int) {
        performHaptic()
    }

    override fun onRelease(primaryCode: Int) {}
    override fun onText(text: CharSequence?) {}
    override fun swipeLeft() {}
    override fun swipeRight() {}
    override fun swipeDown() {}
    override fun swipeUp() {}

    private fun performHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(12)
            }
        } catch (_: SecurityException) {
            // Permission not granted, skip haptics silently
        }
    }
}
