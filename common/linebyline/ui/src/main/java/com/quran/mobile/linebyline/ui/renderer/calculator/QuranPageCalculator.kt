package com.quran.mobile.linebyline.ui.renderer.calculator

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.round

class QuranPageCalculator : PageCalculator {

  override fun calculate(widthWithoutPadding: Int, heightWithoutPadding: Int): Measurements {
    val headerFooterHeight = (headerFooterHeightRatio * heightWithoutPadding).toInt().coerceAtLeast(1)
    val quranImageHeight = (heightWithoutPadding - 2 * headerFooterHeight).coerceAtLeast(1)
    val quranImageWidth = widthWithoutPadding.coerceAtLeast(1)
    val headerMargin = (quranImageWidth * headerFooterMarginRatio).toInt()
    val headerFooterWidth = (quranImageWidth - (2 * headerMargin)).coerceAtLeast(1)

    return Measurements(
      quranImageWidth = quranImageWidth,
      quranImageHeight = quranImageHeight,
      headerFooterWidth = headerFooterWidth,
      headerFooterHeight = headerFooterHeight
    )
  }

  companion object {
    private const val headerFooterHeightRatio = 0.036f
    private const val headerFooterMarginRatio = 0.032f
  }
}
