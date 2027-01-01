package com.fileseeker.app

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

object ScreenInsets {
    fun apply(view: View, extra: Int) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { target, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            target.setPadding(
                bars.left + extra,
                bars.top + extra,
                bars.right + extra,
                bars.bottom + extra,
            )
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }
}
