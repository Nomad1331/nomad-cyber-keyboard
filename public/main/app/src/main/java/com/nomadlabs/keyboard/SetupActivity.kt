package com.nomadlabs.keyboard

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SetupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        setupButtons()
        setupHeightSlider()
        setupColorPickers()
        setupHapticControls()
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btn_enable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btn_switch).setOnClickListener {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()
        }
    }

    private fun setupHeightSlider() {
        val seekbar = findViewById<SeekBar>(R.id.seekbar_height)
        val label = findViewById<TextView>(R.id.tv_height_value)
        val heights = NomadKeyboardPrefs.HEIGHT_OPTIONS

        val currentHeight = NomadKeyboardPrefs.getKeyHeight(this)
        val index = heights.indexOf(currentHeight).coerceAtLeast(0)
        seekbar.progress = index
        label.text = "${currentHeight}dp"

        seekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {
                val h = heights[progress]
                label.text = "${h}dp"
                NomadKeyboardPrefs.setKeyHeight(this@SetupActivity, h)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun setupColorPickers() {
        val primaryRow = findViewById<LinearLayout>(R.id.primary_color_row)
        val accentRow = findViewById<LinearLayout>(R.id.accent_color_row)

        val currentPrimary = NomadKeyboardPrefs.getPrimaryColor(this)
        val currentAccent = NomadKeyboardPrefs.getAccentColor(this)

        NomadKeyboardPrefs.PRIMARY_COLORS.forEach { (color, name) ->
            primaryRow.addView(createColorSwatch(color, name, color == currentPrimary) {
                NomadKeyboardPrefs.setPrimaryColor(this, color)
                refreshColorRow(primaryRow, NomadKeyboardPrefs.PRIMARY_COLORS, color)
            })
        }

        NomadKeyboardPrefs.ACCENT_COLORS.forEach { (color, name) ->
            accentRow.addView(createColorSwatch(color, name, color == currentAccent) {
                NomadKeyboardPrefs.setAccentColor(this, color)
                refreshColorRow(accentRow, NomadKeyboardPrefs.ACCENT_COLORS, color)
            })
        }
    }

    private fun createColorSwatch(
        color: String,
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ): FrameLayout {
        val size = (48 * resources.displayMetrics.density).toInt()
        val margin = (6 * resources.displayMetrics.density).toInt()

        val frame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                setMargins(margin, 0, margin, 0)
            }
        }

        val circle = android.view.View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(color))
                if (selected) {
                    setStroke((3 * resources.displayMetrics.density).toInt(), Color.WHITE)
                } else {
                    setStroke((1 * resources.displayMetrics.density).toInt(), Color.parseColor("#333333"))
                }
            }
        }

        frame.addView(circle)
        frame.setOnClickListener { onClick() }
        frame.contentDescription = label

        return frame
    }

    private fun refreshColorRow(
        row: LinearLayout,
        colors: List<Pair<String, String>>,
        selectedColor: String
    ) {
        row.removeAllViews()
        colors.forEach { (color, name) ->
            val isPrimary = colors === NomadKeyboardPrefs.PRIMARY_COLORS
            row.addView(createColorSwatch(color, name, color == selectedColor) {
                if (isPrimary) {
                    NomadKeyboardPrefs.setPrimaryColor(this, color)
                } else {
                    NomadKeyboardPrefs.setAccentColor(this, color)
                }
                refreshColorRow(row, colors, color)
            })
        }
    }

    private fun setupHapticControls() {
        val switchHaptic = findViewById<Switch>(R.id.switch_haptic)
        val seekbar = findViewById<SeekBar>(R.id.seekbar_haptic)
        val label = findViewById<TextView>(R.id.tv_haptic_value)

        switchHaptic.isChecked = NomadKeyboardPrefs.isHapticEnabled(this)
        val strength = NomadKeyboardPrefs.getHapticStrength(this)
        seekbar.progress = strength
        label.text = "Strength: ${strength}ms"
        seekbar.isEnabled = switchHaptic.isChecked

        switchHaptic.setOnCheckedChangeListener { _, isChecked ->
            NomadKeyboardPrefs.setHapticEnabled(this, isChecked)
            seekbar.isEnabled = isChecked
        }

        seekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {
                val v = progress.coerceAtLeast(1)
                label.text = "Strength: ${v}ms"
                NomadKeyboardPrefs.setHapticStrength(this@SetupActivity, v)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }
}
