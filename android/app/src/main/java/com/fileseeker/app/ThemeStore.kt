package com.fileseeker.app

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeStore {
    fun applySaved(context: Context) {
        AppCompatDelegate.setDefaultNightMode(if (isDark(context)) nightYes() else nightNo())
    }

    fun toggle(context: Context) {
        val dark = !isDark(context)
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, dark)
            .apply()
        AppCompatDelegate.setDefaultNightMode(if (dark) nightYes() else nightNo())
    }

    private fun isDark(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)
    }

    private fun nightYes(): Int = AppCompatDelegate.MODE_NIGHT_YES

    private fun nightNo(): Int = AppCompatDelegate.MODE_NIGHT_NO

    private const val PREFS = "ui"
    private const val KEY = "dark"
}
