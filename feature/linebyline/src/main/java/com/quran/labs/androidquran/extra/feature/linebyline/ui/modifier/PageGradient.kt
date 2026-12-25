package com.quran.labs.androidquran.extra.feature.linebyline.ui.modifier

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

fun Modifier.pageGradient(startWithWidth: Boolean): Modifier {
  // Clean flat warm off-white page surface (#F9F7F8) matching the reference video
  return background(color = Color(0xFFF9F7F8))
}
