package com.quran.labs.androidquran.util

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowInsetsControllerCompat
import androidx.preference.PreferenceManager
import com.quran.labs.androidquran.common.ui.core.QuranThemeState
import com.quran.labs.androidquran.data.Constants

object ThemeUtil {

  fun setTheme(theme: String) {
    val (mappedTheme, darkOverride) = when (theme) {
      Constants.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO to false
      Constants.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES to true
      Constants.THEME_DEFAULT -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM to null
      else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM to null
    }
    QuranThemeState.isDarkOverride = darkOverride
    AppCompatDelegate.setDefaultNightMode(mappedTheme)
  }

  fun syncOnStartup(context: Context, theme: String) {
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    val resolvedNight = when (theme) {
      Constants.THEME_DARK -> true
      Constants.THEME_LIGHT -> false
      else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    }
    if (prefs.getBoolean(Constants.PREF_NIGHT_MODE, !resolvedNight) != resolvedNight) {
      prefs.edit().putBoolean(Constants.PREF_NIGHT_MODE, resolvedNight).apply()
    }
    setTheme(theme)
  }

  fun onSystemConfigurationChanged(context: Context, newConfig: Configuration) {
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    val theme = prefs.getString(Constants.PREF_APP_THEME, Constants.THEME_DEFAULT)
    if (theme != Constants.THEME_DARK && theme != Constants.THEME_LIGHT) {
      val systemNight = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
      if (prefs.getBoolean(Constants.PREF_NIGHT_MODE, !systemNight) != systemNight) {
        prefs.edit().putBoolean(Constants.PREF_NIGHT_MODE, systemNight).apply()
      }
    }
  }

  fun isNightModeActive(context: Context): Boolean {
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    val theme = prefs.getString(Constants.PREF_APP_THEME, Constants.THEME_DEFAULT)
    return when (theme) {
      Constants.THEME_DARK -> true
      Constants.THEME_LIGHT -> false
      else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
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

  fun applySystemBarAppearance(activity: Activity, isNight: Boolean = isNightModeActive(activity)) {
    WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
      isAppearanceLightStatusBars = !isNight
      isAppearanceLightNavigationBars = !isNight
    }
  }
}
