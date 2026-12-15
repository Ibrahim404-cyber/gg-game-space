package com.zjx.gamebox.keymap

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/** Fullscreen black "screen off" with tap-to-exit. */
class ScreenOffActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val v = View(this).apply { setBackgroundColor(Color.BLACK) }
        v.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_UP) finish()
            true
        }
        setContentView(v)
    }
}
