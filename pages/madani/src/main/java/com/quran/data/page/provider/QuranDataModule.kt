package com.quran.data.page.provider

import com.quran.common.upgrade.LocalDataUpgrade
import com.quran.common.upgrade.PreferencesUpgrade
import com.quran.data.constant.DependencyInjectionConstants
import com.quran.data.page.provider.factory.LineByLinePageViewFactory
import com.quran.data.page.provider.madani.Madani1439LinesPageProvider
import com.quran.data.page.provider.madani.Madani1440PageProvider
import com.quran.data.page.provider.madani.Madani1441LinesPageProvider
import com.quran.data.page.provider.madani.MadaniPageProvider
import com.quran.data.page.provider.madani.NewMadaniPageProvider
import com.quran.data.page.provider.madani.ShemerlyPageProvider
import com.quran.data.page.provider.madani.TajweedPageProvider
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
      if (pageType.contains("lines")) {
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
  @StringKey("new_madani_1441")
  fun provideMadani1440PageSet(): PageProvider = Madani1440PageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("new_madani")
  fun provideNewMadaniPageSet(): PageProvider = NewMadaniPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("madani")
  fun provideMadaniPageSet(): PageProvider = MadaniPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("tajweed")
  fun provideTajweedPageSet(): PageProvider = TajweedPageProvider()

  @JvmStatic
  @Provides
  @IntoMap
  @StringKey("shemerly")
  fun provideShemerlyPageSet(): PageProvider = ShemerlyPageProvider()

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
