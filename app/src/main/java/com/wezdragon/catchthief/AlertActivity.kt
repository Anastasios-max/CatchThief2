package com.wezdragon.catchthief

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class AlertActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val textView = TextView(this).apply {
            setText(R.string.msg_device_monitored)
            textSize = 28f
            setTextColor(Color.RED)
            gravity = Gravity.CENTER
        }
        
        setContentView(textView)
    }
}
