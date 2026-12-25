package com.quran.labs.androidquran.ui.util

import android.content.Context
import android.graphics.Typeface

object SuraCalligraphyUtil {
  @Volatile
  private var cachedTypeface: Typeface? = null

  fun typeface(context: Context): Typeface? {
    cachedTypeface?.let { return it }
    return try {
      Typeface.createFromAsset(context.applicationContext.assets, "quran_titles.ttf").also {
        cachedTypeface = it
      }
    } catch (_: Exception) {
      null
    }
  }

  fun suraGlyph(sura: Int): String {
    if (sura !in 1..114) return ""
    val i = sura - 1
    val codePoint = 0xFB8D + i + if (i >= 37) 0x21 else 0
    return String(Character.toChars(codePoint))
  }
}
