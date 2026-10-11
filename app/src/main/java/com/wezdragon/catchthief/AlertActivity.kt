package com.wezdragon.catchthief

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AlertActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val textView = TextView(this).apply {
            text = "Η συσκευή παρακολουθείται!"
            textSize = 28f
            setTextColor(android.graphics.Color.RED)
            gravity = android.view.Gravity.CENTER
        }
        
        setContentView(textView)
    }
}
