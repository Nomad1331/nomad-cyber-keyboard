package com.nomadlabs.keyboard

import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView

class NomadKeyboardService : InputMethodService(), KeyboardView.OnKeyboardActionListener {

    private lateinit var inputLayout: LinearLayout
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
        const val KEY_ARROW_LEFT = -1005
        const val KEY_ARROW_RIGHT = -1006
        const val KEY_SYM1 = -1101
        const val KEY_SYM2 = -1102
        const val KEY_ABC = -1103
    }

    override fun onCreateInputView(): View {
        inputLayout = layoutInflater.inflate(R.layout.input_view, null) as LinearLayout

        keyboardView = inputLayout.findViewById(R.id.keyboard_view)
        suggestion1 = inputLayout.findViewById(R.id.suggestion_1)
        suggestion2 = inputLayout.findViewById(R.id.suggestion_2)
        suggestion3 = inputLayout.findViewById(R.id.suggestion_3)

        alphaKeyboard = Keyboard(this, R.xml.keyboard_alpha)
        sym1Keyboard = Keyboard(this, R.xml.keyboard_sym1)
        sym2Keyboard = Keyboard(this, R.xml.keyboard_sym2)

        applyUiConfig()

        keyboardView.keyboard = alphaKeyboard
        keyboardView.setOnKeyboardActionListener(this)
        keyboardView.isPreviewEnabled = false

        suggestion1.setOnClickListener { applySuggestion(0) }
        suggestion2.setOnClickListener { applySuggestion(1) }
        suggestion3.setOnClickListener { applySuggestion(2) }

        suggestionEngine.init(this)

        return inputLayout
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::keyboardView.isInitialized) {
            applyUiConfig()
            keyboardView.invalidateAllKeys()
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onKey(primaryCode: Int, keyCodes: IntArray?) {
        val ic = currentInputConnection ?: return
        when (primaryCode) {
            KEY_TAB -> ic.commitText("\t", 1)
            KEY_ARROW_UP -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_UP)
            KEY_ARROW_DOWN -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
            KEY_ARROW_LEFT -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_LEFT)
            KEY_ARROW_RIGHT -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
            KEY_ESC -> sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_ESCAPE)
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
            10 -> {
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
            32 -> {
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

    private fun applyUiConfig() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val bottomPad = if (isLandscape) dp(4) else dp(20)
        inputLayout.setPadding(inputLayout.paddingLeft, inputLayout.paddingTop, inputLayout.paddingRight, bottomPad)

        KeyboardUiConfig.apply(
            context = this,
            layout = inputLayout,
            keyboardView = keyboardView,
            keyboards = listOf(alphaKeyboard, sym1Keyboard, sym2Keyboard),
            suggestionViews = listOf(suggestion1, suggestion2, suggestion3),
            isLandscape = isLandscape
        )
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
        ic.deleteSurroundingText(composingWord.length, 0)
        ic.commitText("$text ", 1)
        composingWord.clear()
        clearSuggestions()
    }

    override fun onPress(primaryCode: Int) {
        if (NomadKeyboardPrefs.isHapticEnabled(this)) {
            performHaptic()
        }
    }

    override fun onRelease(primaryCode: Int) {}
    override fun onText(text: CharSequence?) {}
    override fun swipeLeft() {}
    override fun swipeRight() {}
    override fun swipeDown() {}
    override fun swipeUp() {}

    private fun performHaptic() {
        try {
            val strength = NomadKeyboardPrefs.getHapticStrength(this).toLong()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(strength, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(strength)
            }
        } catch (_: SecurityException) {
            // Permission not granted, silently ignore
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
