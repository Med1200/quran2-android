package com.quran.labs.androidquran.pageselect

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.QuranDataActivity
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PageSelectActivity : AppCompatActivity() {
  @Inject lateinit var presenter: PageSelectPresenter
  @Inject lateinit var quranSettings: QuranSettings

  private val scope = MainScope()
  private var isProcessing by mutableStateOf(false)
  private var pageItems by mutableStateOf<List<PageTypeItem>>(emptyList())

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()

    super.onCreate(savedInstanceState)
    (application as QuranApplication).applicationComponent.inject(this)

    setContentView(
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
          QuranTheme {
            PageSelectScreen(
              items = pageItems,
              currentPageType = quranSettings.pageType,
              isProcessing = isProcessing,
              onBack = { finish() },
              onSelect = { onPageTypeSelected(it) }
            )
          }
        }
      }
    )
  }

  override fun onResume() {
    super.onResume()
    presenter.bind(this)
  }

  override fun onPause() {
    presenter.unbind(this)
    super.onPause()
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  fun onUpdatedData(data: List<PageTypeItem>) {
    pageItems = data
  }

  private fun onPageTypeSelected(type: String) {
    if (isProcessing) return
    val pageType = quranSettings.pageType
    if (pageType != type) {
      isProcessing = true
      scope.launch {
        presenter.migrateBookmarksData(pageType, type)
        quranSettings.pageType = type

        val intent = Intent(this@PageSelectActivity, QuranDataActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
        finish()
      }
    } else {
      finish()
    }
  }
}

@Composable
private fun PageSelectScreen(
  items: List<PageTypeItem>,
  currentPageType: String,
  isProcessing: Boolean,
  onBack: () -> Unit,
  onSelect: (String) -> Unit
) {
  val isDark = isSystemInDarkTheme()
  val isRtl = QuranUtils.isRtl()
  val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  val screenBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
  val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
  val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
  val inactiveDot = if (isDark) Color(0xFF2E4A3D) else Color(0xFFC8DDD2)

  val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(screenBg)
        .padding(top = topInset, bottom = bottomInset)
    ) {
      // Top header bar matching Nano Banana mockup
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(badgeBg)
            .clickable(onClick = onBack)
        ) {
          Icon(
            imageVector = QuranIcons.ArrowBack,
            contentDescription = null,
            tint = titleColor,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = if (isRtl) "اختيار طباعة المصحف" else stringResource(R.string.prefs_page_type_title),
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = titleColor
        )
      }

      if (items.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = emerald)
        }
      } else {
        val initialIndex = items.indexOfFirst { it.pageType == currentPageType }.coerceAtLeast(0)
        val pagerState = rememberPagerState(initialPage = initialIndex) { items.size }
        val chipListState = rememberLazyListState()
        val uiScope = rememberCoroutineScope()

        LaunchedEffect(items.size, currentPageType) {
          val idx = items.indexOfFirst { it.pageType == currentPageType }
          if (idx >= 0 && pagerState.currentPage != idx && items.size > idx) {
            pagerState.scrollToPage(idx)
          }
        }

        LaunchedEffect(pagerState.currentPage) {
          if (items.isNotEmpty()) {
            chipListState.animateScrollToItem(pagerState.currentPage.coerceIn(0, items.lastIndex))
          }
        }

        val activeItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
        val isCurrentActive = activeItem.pageType == currentPageType

        // Quick Qiraat / Edition selector strip
        LazyRow(
          state = chipListState,
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
        ) {
          itemsIndexed(items) { idx, chipItem ->
            val selected = idx == pagerState.currentPage
            val shortLabel = when (chipItem.pageType) {
              "madani_1441_lines" -> if (isRtl) "المدينة ١٤٤١" else "Madani 1441"
              "new_madani_1439_lines" -> if (isRtl) "المدينة ١٤٣٩" else "Madani 1439"
              "kfgqpc_hafs" -> if (isRtl) "حفص (المجمع)" else "Hafs"
              "kfgqpc_warsh" -> if (isRtl) "ورش" else "Warsh"
              "kfgqpc_qaloon" -> if (isRtl) "قالون" else "Qaloon"
              "kfgqpc_shouba" -> if (isRtl) "شعبة" else "Shubah"
              "kfgqpc_doori" -> if (isRtl) "الدوري" else "Ad-Duri"
              "kfgqpc_soosi" -> if (isRtl) "السوسي" else "As-Susi"
              "kfgqpc_bazzi" -> if (isRtl) "البزي" else "Al-Bazzi"
              "kfgqpc_qumbul" -> if (isRtl) "قنبل" else "Qunbul"
              else -> chipItem.pageType
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (selected) emerald else badgeBg,
              border = if (selected) null else BorderStroke(1.dp, cardStroke),
              modifier = Modifier.clickable {
                uiScope.launch { pagerState.animateScrollToPage(idx) }
              }
            ) {
              Text(
                text = shortLabel,
                color = if (selected) Color.White else titleColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
              )
            }
          }
        }

        // Hero Mushaf Preview Pager
        HorizontalPager(
          state = pagerState,
          contentPadding = PaddingValues(horizontal = 20.dp),
          pageSpacing = 14.dp,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) { pageIndex ->
          val item = items[pageIndex]
          val previewPath = item.previewImage?.path
          val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = previewPath) {
            value = if (previewPath != null) {
              withContext(Dispatchers.IO) {
                runCatching {
                  BitmapFactory.decodeFile(previewPath)?.asImageBitmap()
                }.getOrNull()
              }
            } else {
              null
            }
          }

          val isKfgqpc = item.pageType.startsWith("kfgqpc_")
          val editionBadge = when (item.pageType) {
            "kfgqpc_hafs" -> if (isRtl) "حفص • خط المجمع الحديث" else "Hafs • KFGQPC Offline"
            "kfgqpc_warsh" -> if (isRtl) "ورش عن نافع • أوفلاين" else "Warsh • KFGQPC Offline"
            "kfgqpc_qaloon" -> if (isRtl) "قالون عن نافع • أوفلاين" else "Qaloon • KFGQPC Offline"
            "kfgqpc_shouba" -> if (isRtl) "شعبة عن عاصم • أوفلاين" else "Shubah • KFGQPC Offline"
            "kfgqpc_doori" -> if (isRtl) "الدوري عن أبي عمرو • أوفلاين" else "Ad-Duri • KFGQPC Offline"
            "kfgqpc_soosi" -> if (isRtl) "السوسي عن أبي عمرو • أوفلاين" else "As-Susi • KFGQPC Offline"
            "kfgqpc_bazzi" -> if (isRtl) "البزي عن ابن كثير • أوفلاين" else "Al-Bazzi • KFGQPC Offline"
            "kfgqpc_qumbul" -> if (isRtl) "قنبل عن ابن كثير • أوفلاين" else "Qunbul • KFGQPC Offline"
            else -> when {
              item.pageType.contains("1441") -> if (isRtl) "نسخة ١٤٤١ هـ" else "1441H Edition"
              item.pageType.contains("1439") -> if (isRtl) "نسخة ١٤٣٩ هـ" else "1439H Edition"
              else -> if (isRtl) "مصحف المدينة" else "Madani"
            }
          }

          Surface(
            modifier = Modifier
              .fillMaxSize()
              .padding(vertical = 4.dp),
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardStroke),
            shadowElevation = 2.dp
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = badgeBg
                ) {
                  Text(
                    text = editionBadge,
                    color = emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                  )
                }

                if (item.pageType == currentPageType) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = emerald.copy(alpha = 0.14f)
                  ) {
                    Text(
                      text = if (isRtl) "المصحف الحالي" else "Active",
                      color = emerald,
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (isDark) Color(0xFF141816) else Color(0xFFFAF9F5)),
                contentAlignment = Alignment.Center
              ) {
                if (isKfgqpc) {
                  val ctx = androidx.compose.ui.platform.LocalContext.current
                  val editionId = com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcMushafRepository.editionIdFromPageType(item.pageType)
                  val kfgqpcFont = androidx.compose.runtime.remember(editionId) {
                    com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcMushafRepository.getFontFamily(ctx, editionId)
                  }
                  val previewVerses by produceState<List<com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcVerse>>(
                    initialValue = emptyList(),
                    key1 = editionId
                  ) {
                    value = withContext(Dispatchers.IO) {
                      com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcMushafRepository
                        .getVersesForPage(ctx, editionId, 604)
                        .take(9)
                    }
                  }
                  val previewTextColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
                  val allahRed = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                  val previewSample = androidx.compose.runtime.remember(previewVerses, isDark) {
                    androidx.compose.ui.text.buildAnnotatedString {
                      val sampleStr = if (previewVerses.isNotEmpty()) {
                        previewVerses.joinToString(" ") { it.text }
                      } else {
                        "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ ۝١ قُلۡ هُوَ ٱللَّهُ أَحَدٌ ۝١ ٱللَّهُ ٱلصَّمَدُ ۝٢ لَمۡ يَلِدۡ وَلَمۡ يُولَدۡ ۝٣ وَلَمۡ يَكُن لَّهُۥ كُفُوًا أَحَدُۢ ۝٤"
                      }
                      append(sampleStr)
                      val diacritics = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
                      val targets = setOf("الله", "والله", "فالله", "بالله", "تالله", "لله", "ولله", "فلله", "اللهم")
                      var idx = 0
                      val len = sampleStr.length
                      while (idx < len) {
                        while (idx < len && (sampleStr[idx].isWhitespace() || sampleStr[idx] == '\u00A0')) idx++
                        val s = idx
                        while (idx < len && !sampleStr[idx].isWhitespace() && sampleStr[idx] != '\u00A0') idx++
                        if (idx > s) {
                          val norm = diacritics.replace(sampleStr.substring(s, idx), "")
                            .replace('ٱ', 'ا').replace('آ', 'ا').replace('أ', 'ا').replace('إ', 'ا').replace("ء", "")
                          if (norm in targets) {
                            addStyle(androidx.compose.ui.text.SpanStyle(color = allahRed), s, idx)
                          }
                        }
                      }
                    }
                  }

                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                  ) {
                    Text(
                      text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
                      fontFamily = kfgqpcFont,
                      fontSize = 20.sp,
                      color = emerald,
                      textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                      text = previewSample,
                      fontFamily = kfgqpcFont,
                      fontSize = 21.sp,
                      lineHeight = 35.sp,
                      color = previewTextColor,
                      textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                  }
                } else {
                  val bmp = bitmap
                  if (bmp != null) {
                    Image(
                      bitmap = bmp,
                      contentDescription = stringResource(item.title),
                      contentScale = ContentScale.Fit,
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                    )
                  } else {
                    CircularProgressIndicator(color = emerald, strokeWidth = 2.5.dp)
                  }
                }
              }
            }
          }
        }

        // Pager indicator dots
        if (items.size > 1) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            items.indices.forEach { idx ->
              val selected = idx == pagerState.currentPage
              Box(
                modifier = Modifier
                  .padding(horizontal = 4.dp)
                  .height(7.dp)
                  .width(if (selected) 26.dp else 7.dp)
                  .clip(CircleShape)
                  .background(if (selected) emerald else inactiveDot)
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.height(12.dp))
        }

        // Spacious, unclipped Info Card
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          shape = RoundedCornerShape(20.dp),
          color = cardBg,
          border = BorderStroke(1.dp, cardStroke),
          shadowElevation = 1.5.dp
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 16.dp)
          ) {
            Text(
              text = stringResource(activeItem.title),
              color = titleColor,
              fontSize = 17.5.sp,
              fontWeight = FontWeight.Bold,
              lineHeight = 24.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(activeItem.description),
              color = subtitleColor,
              fontSize = 13.5.sp,
              lineHeight = 21.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Full-width vibrant emerald CTA pill button
        Button(
          onClick = { onSelect(activeItem.pageType) },
          enabled = !isProcessing,
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF1FA868),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF1FA868).copy(alpha = 0.6f),
            disabledContentColor = Color.White
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
            .height(54.dp)
        ) {
          if (isProcessing) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(20.dp)
            )
          } else {
            Icon(
              painter = painterResource(id = R.drawable.ic_done),
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = when {
                isCurrentActive && isRtl -> "هذا هو المصحف المعتمد حالياً"
                isCurrentActive -> "Currently Selected"
                isRtl -> "اعتماد هذا المصحف"
                else -> "Use This Mushaf"
              },
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}
