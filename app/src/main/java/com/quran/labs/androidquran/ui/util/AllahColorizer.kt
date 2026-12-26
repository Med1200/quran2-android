package com.quran.labs.androidquran.ui.util

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan

/**
 * Permanently colors Lafz al-Jalalah (الله، لله، اللهم and valid prefixed forms)
 * in crisp fixed red across Arabic Quranic text views, index rows, and translations.
 */
object AllahColorizer {
  private val DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
  private val TARGETS = setOf(
    "الله", "والله", "فالله", "بالله", "تالله", "ابالله", "االله", "فبالله", "وبالله",
    "لله", "ولله", "فلله", "اللهم", "واللهم", "فاللهم"
  )

  fun redColor(context: Context, isNight: Boolean? = null): Int {
    val dark = isNight ?: ((context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES)
    return if (dark) Color.parseColor("#FFF87171") else Color.parseColor("#FFDC2626")
  }

  fun colorize(text: CharSequence, color: Int): CharSequence {
    if (text.isEmpty()) return text
    val str = text.toString()
    if (!str.contains('ل') || !str.contains('ه')) return text

    var spannable: Spannable? = text as? Spannable
    var i = 0
    val n = str.length
    while (i < n) {
      while (i < n && (str[i].isWhitespace() || isPunct(str[i]))) i++
      val start = i
      while (i < n && !str[i].isWhitespace() && !isPunct(str[i])) i++
      val end = i
      if (end > start) {
        val raw = str.substring(start, end)
        val normalized = DIACRITICS.replace(raw, "")
          .replace('ٱ', 'ا')
          .replace('آ', 'ا')
          .replace('أ', 'ا')
          .replace('إ', 'ا')
          .replace("ء", "")
        if (normalized in TARGETS) {
          if (spannable == null) {
            spannable = SpannableString(text)
          }
          spannable.setSpan(
            ForegroundColorSpan(color),
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
          )
        }
      }
    }
    return spannable ?: text
  }

  private fun isPunct(c: Char): Boolean {
    return c == '.' || c == '…' || c == '،' || c == ',' || c == ':' || c == ';' ||
      c == '(' || c == ')' || c == '[' || c == ']' || c == '«' || c == '»' ||
      c == '!' || c == '؟' || c == '?' || c == '"' || c == '\''
  }
}
