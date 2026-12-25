package com.quran.labs.androidquran.util

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.quran.labs.androidquran.data.Constants

object ThemeUtil {

  fun setTheme(theme: String) {
    val mappedTheme = when (theme) {
      Constants.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
      Constants.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
      Constants.THEME_DEFAULT -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
      else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }
    AppCompatDelegate.setDefaultNightMode(mappedTheme)
  }

  fun isNightModeActive(context: Context): Boolean {
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    val theme = prefs.getString(Constants.PREF_APP_THEME, Constants.THEME_DEFAULT)
    return when (theme) {
      Constants.THEME_DARK -> true
      Constants.THEME_LIGHT -> false
      else -> {
        val uiNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
          Configuration.UI_MODE_NIGHT_YES
        uiNight || prefs.getBoolean(Constants.PREF_NIGHT_MODE, false)
      }
    }
  }

  fun applyUnifiedNightMode(context: Context, isNight: Boolean) {
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    val theme = if (isNight) Constants.THEME_DARK else Constants.THEME_LIGHT
    prefs.edit()
      .putBoolean(Constants.PREF_NIGHT_MODE, isNight)
      .putString(Constants.PREF_APP_THEME, theme)
      .apply()
    setTheme(theme)
  }

  fun toggleUnifiedNightMode(context: Context): Boolean {
    val nextNight = !isNightModeActive(context)
    applyUnifiedNightMode(context, nextNight)
    return nextNight
  }
}
