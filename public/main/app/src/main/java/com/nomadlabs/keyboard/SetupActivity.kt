package com.nomadlabs.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SetupActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 128, 64, 64)
            setBackgroundColor(0xFF0A0A0F.toInt())
        }

        val title = TextView(this).apply {
            text = "Nomad Keyboard"
            textSize = 28f
            setTextColor(0xFF00E5FF.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
            setPadding(0, 0, 0, 48)
        }

        val step1 = Button(this).apply {
            text = "1. Enable Nomad Keyboard"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }

        val step2 = Button(this).apply {
            text = "2. Switch to Nomad Keyboard"
            setPadding(0, 32, 0, 0)
            setOnClickListener {
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showInputMethodPicker()
            }
        }

        val hint = TextView(this).apply {
            text = "\nStep 1: Enable the keyboard in Android settings.\nStep 2: Switch your active keyboard to Nomad Keyboard."
            textSize = 14f
            setTextColor(0xFFAABBCC.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
        }

        layout.addView(title)
        layout.addView(step1)
        layout.addView(step2)
        layout.addView(hint)
        setContentView(layout)
    }
}
