package com.quran.data.page.provider.size

import com.quran.data.source.PageSizeCalculator

class FixedPageSizeCalculator(private val width: String) : PageSizeCalculator {
  override fun getWidthParameter(): String = width
  override fun getTabletWidthParameter(): String = width
  override fun setOverrideParameter(parameter: String) = Unit
}
