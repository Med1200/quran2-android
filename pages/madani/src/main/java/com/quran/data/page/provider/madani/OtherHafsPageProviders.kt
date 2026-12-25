package com.quran.data.page.provider.madani

import com.quran.data.model.audio.Qari
import com.quran.data.page.provider.datasource.ShemerlyDataSource
import com.quran.data.page.provider.datasource.TajweedDataSource
import com.quran.data.page.provider.qari.MadaniQaris
import com.quran.data.page.provider.size.FixedPageSizeCalculator
import com.quran.data.source.DisplaySize
import com.quran.data.source.PageProvider
import com.quran.data.source.PageSizeCalculator
import com.quran.labs.androidquran.pages.madani.R

class TajweedPageProvider : PageProvider {
  override fun getDataSource() = dataSource

  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1280")

  override fun getImageVersion(): Int = 7

  override fun getImagesBaseUrl(): String = "$baseUrl/"

  override fun getImagesZipBaseUrl(): String = "$baseUrl/zips/"

  override fun getPatchBaseUrl(): String = "$baseUrl/patches/v"

  override fun getAyahInfoBaseUrl(): String = "$baseUrl/databases/ayahinfo/"

  override fun getDatabasesBaseUrl(): String = databasesUrl

  override fun getAudioDatabasesBaseUrl(): String = getDatabasesBaseUrl() + "/audio/"

  override fun getAudioDirectoryName(): String = "audio"

  override fun getDatabaseDirectoryName(): String = "databases"

  override fun getAyahInfoDirectoryName(): String = "tajweed/databases"

  override fun getImagesDirectoryName(): String = "tajweed"

  override fun getPreviewTitle(): Int = R.string.tajweed_title

  override fun getPreviewDescription(): Int = R.string.tajweed_description

  override fun getDefaultQariId(): Int = 0

  override fun getQaris(): List<Qari> = MadaniQaris.qaris

  companion object {
    private const val baseUrl = "https://files.quran.app/hafs/tajweed"
    private const val databasesUrl = "https://files.quran.app/hafs/databases/"
    private val dataSource by lazy { TajweedDataSource() }
  }
}

class ShemerlyPageProvider : PageProvider {
  override fun getDataSource() = dataSource

  override fun getPageSizeCalculator(displaySize: DisplaySize): PageSizeCalculator =
    FixedPageSizeCalculator("1200")

  override fun getImageVersion(): Int = 1

  override fun getImagesBaseUrl(): String = "$baseUrl/"

  override fun getImagesZipBaseUrl(): String = "$baseUrl/zips/"

  override fun getPatchBaseUrl(): String = "$baseUrl/patches/v"

  override fun getAyahInfoBaseUrl(): String = "$baseUrl/databases/ayahinfo/"

  override fun getDatabasesBaseUrl(): String = databasesUrl

  override fun getAudioDatabasesBaseUrl(): String = getDatabasesBaseUrl() + "/audio/"

  override fun getAudioDirectoryName(): String = "audio"

  override fun getDatabaseDirectoryName(): String = "databases"

  override fun getAyahInfoDirectoryName(): String = "shemerly/databases"

  override fun getImagesDirectoryName(): String = "shemerly"

  override fun getPreviewTitle(): Int = R.string.shemerly_title

  override fun getPreviewDescription(): Int = R.string.shemerly_description

  override fun getDefaultQariId(): Int = 0

  override fun getQaris(): List<Qari> = MadaniQaris.qaris

  companion object {
    private const val baseUrl = "https://files.quran.app/hafs/shemerly"
    private const val databasesUrl = "https://files.quran.app/hafs/databases/"
    private val dataSource by lazy { ShemerlyDataSource() }
  }
}
