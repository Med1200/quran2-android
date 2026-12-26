package com.quran.data.page.provider

import com.quran.common.upgrade.LocalDataUpgrade
import com.quran.common.upgrade.PreferencesUpgrade
import com.quran.data.constant.DependencyInjectionConstants
import com.quran.data.page.provider.factory.LineByLinePageViewFactory
import com.quran.data.page.provider.madani.KfgqpcBazziPageProvider
import com.quran.data.page.provider.madani.KfgqpcDooriPageProvider
import com.quran.data.page.provider.madani.KfgqpcHafsPageProvider
import com.quran.data.page.provider.madani.KfgqpcQaloonPageProvider
import com.quran.data.page.provider.madani.KfgqpcQumbulPageProvider
import com.quran.data.page.provider.madani.KfgqpcShoubaPageProvider
import com.quran.data.page.provider.madani.KfgqpcSoosiPageProvider
import com.quran.data.page.provider.madani.KfgqpcWarshPageProvider
import com.quran.data.page.provider.madani.Madani1439LinesPageProvider
import com.quran.data.page.provider.madani.Madani1441LinesPageProvider
import com.quran.data.pageinfo.mapper.AyahMapper
import com.quran.data.pageinfo.mapper.IdentityAyahMapper
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.common.drawing.AyahMarkerDrawable
import com.quran.labs.androidquran.common.drawing.R as drawingR
import com.quran.labs.androidquran.common.drawing.helper.AyahMarkerDrawer
import com.quran.labs.androidquran.common.drawing.helper.SuraHeaderDrawer
import com.quran.labs.androidquran.pages.common.madani.upgrade.MadaniDataUpgrade
import com.quran.labs.androidquran.pages.common.madani.upgrade.MadaniPreferencesUpgrade
import com.quran.page.common.draw.ImageDrawHelper
import com.quran.page.common.factory.PageViewFactoryProvider
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ElementsIntoSet
import dev.zacsweers.metro.IntoMap
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.StringKey

@BindingContainer
object QuranDataModule {

  @Provides
  fun providePageViewFactoryProvider(): PageViewFactoryProvider {
    return PageViewFactoryProvider { pageType ->
      if (pageType.contains("lines") || pageType.startsWith("kfgqpc_")) {
        LineByLinePageViewFactory()
      } else {
        null
      }
    }
  }

  @Named(DependencyInjectionConstants.FALLBACK_PAGE_TYPE)
  @JvmStatic
  @Provides
  fun provideFallbackPageType(): String = "madani_1441_lines"

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("madani_1441_lines")
  fun provideMadani1441LinesPageSet(): PageProvider = Madani1441LinesPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("new_madani_1439_lines")
  fun provideMadani1439LinesPageSet(): PageProvider = Madani1439LinesPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_hafs")
  fun provideKfgqpcHafsPageSet(): PageProvider = KfgqpcHafsPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_warsh")
  fun provideKfgqpcWarshPageSet(): PageProvider = KfgqpcWarshPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_qaloon")
  fun provideKfgqpcQaloonPageSet(): PageProvider = KfgqpcQaloonPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_shouba")
  fun provideKfgqpcShoubaPageSet(): PageProvider = KfgqpcShoubaPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_doori")
  fun provideKfgqpcDooriPageSet(): PageProvider = KfgqpcDooriPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_soosi")
  fun provideKfgqpcSoosiPageSet(): PageProvider = KfgqpcSoosiPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_bazzi")
  fun provideKfgqpcBazziPageSet(): PageProvider = KfgqpcBazziPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("kfgqpc_qumbul")
  fun provideKfgqpcQumbulPageSet(): PageProvider = KfgqpcQumbulPageProvider()

  @JvmStatic
  @Provides
  @ElementsIntoSet
  fun provideImageDrawHelpers(): Set<ImageDrawHelper> {
    return setOf(
      AyahMarkerDrawer(AyahMarkerDrawable(0xCC1F2328.toInt(), 0xCCF9F7F8.toInt())),
      SuraHeaderDrawer(drawingR.drawable.chapter_hdr, 0xff14181f.toInt())
    )
  }

  @JvmStatic
  @Provides
  fun provideLocalDataUpgrade(madaniDataUpgrade: MadaniDataUpgrade): LocalDataUpgrade =
    madaniDataUpgrade

  @JvmStatic
  @Provides
  fun providePreferencesUpgrade(madaniPreferencesUpgrade: MadaniPreferencesUpgrade): PreferencesUpgrade =
    madaniPreferencesUpgrade

  @JvmStatic
  @Provides
  fun provideAyahMapper(): AyahMapper = IdentityAyahMapper()
}
