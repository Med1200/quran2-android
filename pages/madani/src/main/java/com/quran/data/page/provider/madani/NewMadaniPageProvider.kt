package com.quran.data.page.provider.madani

import com.quran.data.model.audio.Qari
import com.quran.data.page.provider.datasource.NewMadaniDataSource
import com.quran.data.page.provider.qari.MadaniQaris
import com.quran.data.page.provider.size.FixedPageSizeCalculator
import com.quran.data.source.DisplaySize
import com.quran.data.source.PageContentType
import com.quran.data.source.PageProvider
import com.quran.data.source.PageSizeCalculator
import com.quran.labs.androidquran.pages.madani.R

open class NewMadaniPageProvider : PageProvider {

  protected open fun baseUrl(): String = "https://files.quran.app/hafs/madani_1421"

  override fun getDataSource() = dataSource

  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1120")

  override fun getImageVersion(): Int = 2

  override fun getImagesBaseUrl(): String = baseUrl() + "/"

  override fun getImagesZipBaseUrl(): String = baseUrl() + "/zips/"

  override fun getPatchBaseUrl(): String = baseUrl() + "/patches/v"

  override fun getAyahInfoBaseUrl(): String = baseUrl() + "/databases/ayahinfo/"

  override fun getDatabasesBaseUrl(): String = databasesUrl

  override fun getAudioDatabasesBaseUrl(): String = getDatabasesBaseUrl() + "/audio/"

  override fun getAudioDirectoryName(): String = "audio"

  override fun getDatabaseDirectoryName(): String = "databases"

  override fun getAyahInfoDirectoryName(): String = "new_madani/databases"

  override fun getImagesDirectoryName(): String = "new_madani"

  override fun getPreviewTitle(): Int = R.string.new_madani_title

  override fun getPreviewDescription(): Int = R.string.new_madani_description

  override fun getDefaultQariId(): Int = 0

  override fun getQaris(): List<Qari> = MadaniQaris.qaris

  companion object {
    private const val databasesUrl = "https://files.quran.app/hafs/databases/"
    private val dataSource by lazy { NewMadaniDataSource() }
  }
}

class Madani1440PageProvider : NewMadaniPageProvider() {
  override fun baseUrl(): String = "https://files.quran.app/hafs/madani_1440"
  override fun getImageVersion(): Int = 4
  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1352")
  override fun getPreviewTitle(): Int = R.string.newer_new_madani_title
  override fun getPreviewDescription(): Int = R.string.newer_new_madani_description
}

class Madani1439LinesPageProvider : NewMadaniPageProvider() {
  override fun baseUrl(): String = "https://files.quran.app/hafs/madani_1439"
  override fun getImageVersion(): Int = 1
  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1080")
  override fun getPageContentType(): PageContentType =
    PageContentType.Line(ratio = 0.16111112f, lineHeight = 174, allowOverlapOfLines = true)
  override fun pageType(): String = "madani_1439"
  override fun getFallbackPageType(): String = "new_madani_1441"
  override fun getPreviewTitle(): Int = R.string.newer_new_madani_lines_title
  override fun getPreviewDescription(): Int = R.string.newer_new_madani_lines_description
}

class Madani1441LinesPageProvider : NewMadaniPageProvider() {
  override fun baseUrl(): String = "https://files.quran.app/hafs/madani_1441"
  override fun getImageVersion(): Int = 1
  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1440")
  override fun getPageContentType(): PageContentType =
    PageContentType.Line(ratio = 0.16111112f, lineHeight = 174, allowOverlapOfLines = true)
  override fun pageType(): String = "madani_1441"
  override fun getFallbackPageType(): String = "new_madani_1441"
  override fun getPreviewTitle(): Int = R.string.madani_1441_lines_title
  override fun getPreviewDescription(): Int = R.string.madani_1441_lines_description
}
