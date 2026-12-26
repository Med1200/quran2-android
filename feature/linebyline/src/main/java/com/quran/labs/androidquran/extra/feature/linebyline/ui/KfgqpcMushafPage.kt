package com.quran.labs.androidquran.extra.feature.linebyline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.data.model.SuraAyah
import com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcMushafRepository
import com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcVerse
import com.quran.labs.androidquran.extra.feature.linebyline.model.DisplaySettings
import com.quran.labs.androidquran.extra.feature.linebyline.model.DisplayText
import com.quran.labs.androidquran.extra.feature.linebyline.ui.modifier.pageGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ln1p
import kotlin.math.min

private val KFGQPC_DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
private val KFGQPC_ALLAH_TARGETS = setOf(
  "الله", "والله", "فالله", "بالله", "تالله", "ابالله", "االله", "فبالله", "وبالله",
  "لله", "ولله", "فلله", "اللهم", "واللهم", "فاللهم"
)
private const val TAG_AYAH = "AYAH"
private const val TAG_MARKER = "MARKER"
private const val BASMALAH_TEXT = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"

private fun isAllahWord(rawToken: String): Boolean {
  val norm = KFGQPC_DIACRITICS.replace(rawToken, "")
    .replace('ٱ', 'ا')
    .replace('آ', 'ا')
    .replace('أ', 'ا')
    .replace('إ', 'ا')
    .replace("ء", "")
  return norm in KFGQPC_ALLAH_TARGETS
}

private fun isBasmalahText(rawText: String): Boolean {
  val norm = KFGQPC_DIACRITICS.replace(rawText, "")
    .replace('ٱ', 'ا')
    .replace('آ', 'ا')
    .replace('أ', 'ا')
    .replace('إ', 'ا')
    .replace('\u00A0', ' ')
    .trim()
  return norm.startsWith("بسم الله")
}

private fun isFatihahBasmalahVerse(verse: KfgqpcVerse): Boolean {
  return verse.sura == 1 && verse.ayah == 1 && isBasmalahText(verse.text)
}

private fun parseSuraAyahTag(tag: String): SuraAyah? {
  val sep = tag.indexOf(':')
  if (sep <= 0 || sep >= tag.lastIndex) return null
  val sura = tag.substring(0, sep).toIntOrNull() ?: return null
  val ayah = tag.substring(sep + 1).toIntOrNull() ?: return null
  return SuraAyah(sura, ayah)
}

/**
 * Full-screen authentic Mushaf renderer powered by the 8 official KFGQPC Qira'at
 * Sheikh Uthman Taha TTF fonts and verified 604-page Uthmani datasets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KfgqpcMushafPage(
  page: Int,
  editionId: String,
  displayText: DisplayText,
  displaySettings: DisplaySettings,
  suraHeaderBitmap: ImageBitmap,
  activeAudioAyah: SuraAyah?,
  activeAudioWord: Int?,
  selectedAyah: SuraAyah? = null,
  bookmarkedAyahs: Set<SuraAyah> = emptySet(),
  onClick: () -> Unit,
  onAyahSelected: (SuraAyah) -> Unit = {}
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val textMeasurer = rememberTextMeasurer()
  val isNightMode = displaySettings.isNightMode
  val bgBrightness = displaySettings.nightModeBackgroundBrightness
  val adjustedBrightness = (50 * ln1p(bgBrightness.toDouble()) + displaySettings.textBrightness).toInt()
  val textAlpha = min(adjustedBrightness.toFloat(), 255f) / 255f

  val textColor = if (isNightMode) Color.White.copy(alpha = textAlpha) else Color(0xFF111827)
  val headerFooterColor = if (isNightMode) Color(0xFFD1D5DB) else Color(0xFF1F2328)
  val allahRedColor = if (isNightMode) Color(0xFFF87171) else Color(0xFFDC2626)
  val activeWordGreen = if (isNightMode) Color(0xFF5EE5A3) else Color(0xFF16A34A)
  val activeAyahBg = if (isNightMode) Color(0x225EE5A3) else Color(0x1816A34A)
  val selectedAyahBg = if (isNightMode) Color(0x455EE5A3) else Color(0x3D6BA38A)
  val bookmarkedAyahBg = if (isNightMode) Color(0x2628C77E) else Color(0x1C1FA868)

  val fontFamily = remember(editionId) { KfgqpcMushafRepository.getFontFamily(context, editionId) }
  val suraTitleTypeface = remember { KfgqpcMushafRepository.getSuraTitleTypeface(context) }
  val suraTitleFont = remember { KfgqpcMushafRepository.getSuraTitleFontFamily(context) }
  val ornateBoldFont = remember { KfgqpcMushafRepository.getOrnateBoldFontFamily(context) }

  val verses = produceState<List<KfgqpcVerse>>(initialValue = emptyList(), key1 = editionId, key2 = page) {
    value = withContext(Dispatchers.IO) {
      KfgqpcMushafRepository.getVersesForPage(context, editionId, page)
    }
  }.value

  val bgModifier = if (isNightMode) {
    Modifier.background(Color(bgBrightness, bgBrightness, bgBrightness))
  } else {
    Modifier.pageGradient(page % 2 == 0)
  }

  // Lock system bar insets independent of immersive bar visibility so toggling
  // top/bottom bars never stretches or shrinks the Mushaf page layout.
  val orientation = LocalConfiguration.current.orientation
  val rawTopInset = WindowInsets.statusBarsIgnoringVisibility
    .union(WindowInsets.displayCutout)
    .asPaddingValues()
    .calculateTopPadding()
  val rawBottomInset = WindowInsets.navigationBarsIgnoringVisibility
    .asPaddingValues()
    .calculateBottomPadding()
  var lockedTopInset by remember(orientation) { mutableStateOf(rawTopInset) }
  var lockedBottomInset by remember(orientation) { mutableStateOf(rawBottomInset) }
  if (rawTopInset > lockedTopInset) lockedTopInset = rawTopInset
  if (rawBottomInset > lockedBottomInset) lockedBottomInset = rawBottomInset
  val topInset = lockedTopInset
  val bottomInset = lockedBottomInset

  // Group contiguous verses by Sura so each new Sura starting at ayah==1 gets its ornamental banner + Basmalah
  val sections = remember(verses) {
    val list = mutableListOf<Pair<Int, List<KfgqpcVerse>>>()
    var curSura = -1
    var curList = mutableListOf<KfgqpcVerse>()
    for (v in verses) {
      if (v.sura != curSura) {
        if (curList.isNotEmpty()) list.add(curSura to curList)
        curSura = v.sura
        curList = mutableListOf(v)
      } else {
        curList.add(v)
      }
    }
    if (curList.isNotEmpty()) list.add(curSura to curList)
    list
  }

  val basmalahAnnotated = remember(allahRedColor) {
    buildBasmalahAnnotated(BASMALAH_TEXT, allahRedColor)
  }

  val sectionAnnotatedTexts = remember(
    sections,
    activeAudioAyah,
    activeAudioWord,
    selectedAyah,
    bookmarkedAyahs,
    isNightMode
  ) {
    sections.map { (_, suraVerses) ->
      buildVersesAnnotated(
        verses = suraVerses,
        activeAudioAyah = activeAudioAyah,
        activeAudioWord = activeAudioWord,
        selectedAyah = selectedAyah,
        bookmarkedAyahs = bookmarkedAyahs,
        allahRedColor = allahRedColor,
        activeWordGreen = activeWordGreen,
        activeAyahBg = activeAyahBg,
        selectedAyahBg = selectedAyahBg,
        bookmarkedAyahBg = bookmarkedAyahBg
      )
    }
  }

  val headerColorFilter = if (isNightMode) {
    ColorFilter.colorMatrix(
      ColorMatrix(
        floatArrayOf(
          0.86f, 0f, 0f, 0f, 12f,
          0f, 0.94f, 0f, 0f, 18f,
          0f, 0f, 0.86f, 0f, 12f,
          0f, 0f, 0f, 0.92f, 0f
        )
      )
    )
  } else {
    null
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
      modifier = bgModifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick
        )
        .padding(top = topInset + 4.dp, bottom = bottomInset + 4.dp)
    ) {
      // Top Mushaf Header (always fixed & protected)
      if (displaySettings.showHeaderFooter) {
        val headerSuraNum = verses.firstOrNull()?.sura ?: -1
        val useCalligraphy = suraTitleFont != null && headerSuraNum in 1..114
        QuranHeaderFooter(
          left = displayText.juzAreaText,
          right = if (useCalligraphy) {
            KfgqpcMushafRepository.suraCalligraphyGlyph(headerSuraNum)
          } else {
            displayText.suraText
          },
          color = headerFooterColor,
          leftFontFamily = ornateBoldFont,
          rightFontFamily = if (useCalligraphy) suraTitleFont else ornateBoldFont,
          leftFontScale = 1.15f,
          rightFontScale = if (useCalligraphy) 1.55f else 1.15f,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
        )
      }

      // Main Mushaf Body: fills 100% of available height between top header and bottom page number
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 14.dp, vertical = 2.dp)
      ) {
        val availWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val availHeightPx = constraints.maxHeight.coerceAtLeast(1)
        val bannerHeightDp = 46.dp
        val bannerHeightPx = with(density) { bannerHeightDp.roundToPx() }
        val smallGapPx = with(density) { 4.dp.roundToPx() }
        val basmalahPadPx = with(density) { 6.dp.roundToPx() }
        val sectionBottomPx = with(density) { 4.dp.roundToPx() }
        val align = if (page <= 2) TextAlign.Center else TextAlign.Justify

        val (fittedFontSp, fittedLineHeightSp) = remember(
          sections,
          editionId,
          page,
          availWidthPx,
          availHeightPx
        ) {
          if (sections.isEmpty()) {
            21f to (21f * 1.6f)
          } else {
            val plainTexts = sections.map { (_, suraVerses) ->
              buildString {
                suraVerses.forEachIndexed { vIdx, verse ->
                  append(verse.text)
                  if (vIdx < suraVerses.lastIndex) {
                    append(if (isFatihahBasmalahVerse(verse)) "\n" else " ")
                  }
                }
              }
            }
            val measureHeight: (Float, Float) -> Int = { fontSp, lineMult ->
              var total = 0
              sections.forEachIndexed { idx, (suraNum, suraVerses) ->
                val startsSura = suraVerses.firstOrNull()?.ayah == 1
                if (startsSura) {
                  total += smallGapPx + bannerHeightPx
                  val hasFatihahBasmalahAyah =
                    suraNum == 1 && suraVerses.firstOrNull()?.let(::isFatihahBasmalahVerse) == true
                  val showStandaloneBasmalah = suraNum != 9 && !hasFatihahBasmalahAyah
                  if (showStandaloneBasmalah) {
                    val basResult = textMeasurer.measure(
                      text = BASMALAH_TEXT,
                      style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = (fontSp * 0.94f).sp,
                        lineHeight = (fontSp * 1.4f).sp,
                        textAlign = TextAlign.Center
                      ),
                      constraints = Constraints(maxWidth = availWidthPx)
                    )
                    total += basResult.size.height + basmalahPadPx
                  } else {
                    total += smallGapPx
                  }
                }
                val textResult = textMeasurer.measure(
                  text = plainTexts[idx],
                  style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = fontSp.sp,
                    lineHeight = (fontSp * lineMult).sp,
                    textAlign = align
                  ),
                  constraints = Constraints(maxWidth = availWidthPx)
                )
                total += textResult.size.height + sectionBottomPx
              }
              total
            }

            val fitsLayout: (Float, Float) -> Boolean = { fontSp, lineMult ->
              var basmalahSingleLine = true
              sections.forEach { (suraNum, suraVerses) ->
                if (suraNum == 1 && suraVerses.firstOrNull()?.ayah == 1) {
                  val firstVerse = suraVerses.first()
                  val isAyah1Basmalah = isFatihahBasmalahVerse(firstVerse)
                  val basText = if (isAyah1Basmalah) firstVerse.text else BASMALAH_TEXT
                  val basFontSp = if (isAyah1Basmalah) fontSp else fontSp * 0.94f
                  val basMeasure = textMeasurer.measure(
                    text = basText,
                    style = TextStyle(
                      fontFamily = fontFamily,
                      fontSize = basFontSp.sp,
                      textAlign = TextAlign.Center
                    ),
                    constraints = Constraints(maxWidth = availWidthPx)
                  )
                  if (basMeasure.lineCount > 1) {
                    basmalahSingleLine = false
                  }
                }
              }
              basmalahSingleLine && measureHeight(fontSp, lineMult) <= availHeightPx
            }

            // 1. Binary search largest fontSizeSp that fits vertically with authentic 1.52x line height
            var lo = 13.5f
            var hi = if (page <= 2) 30.0f else 34.0f
            val baseLineMult = 1.52f
            repeat(8) {
              val mid = (lo + hi) * 0.5f
              if (fitsLayout(mid, baseLineMult)) {
                lo = mid
              } else {
                hi = mid
              }
            }
            val bestFontSp = lo

            // 2. For standard pages (3..604), expand line height cleanly to fill 97-100% of height
            var bestLineMult = baseLineMult
            if (page > 2) {
              var mLo = baseLineMult
              var mHi = 2.15f
              repeat(6) {
                val mMid = (mLo + mHi) * 0.5f
                if (measureHeight(bestFontSp, mMid) <= availHeightPx) {
                  mLo = mMid
                } else {
                  mHi = mMid
                }
              }
              bestLineMult = mLo
            }

            bestFontSp to (bestFontSp * bestLineMult)
          }
        }

        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = if (page <= 2) Arrangement.Center else Arrangement.SpaceBetween
        ) {
          sections.forEachIndexed { idx, (suraNum, suraVerses) ->
            Column(modifier = Modifier.fillMaxWidth()) {
              val startsSura = suraVerses.firstOrNull()?.ayah == 1
              if (startsSura) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(bannerHeightDp)
                    .pointerInput(suraNum) {
                      detectTapGestures(
                        onLongPress = {
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          onAyahSelected(SuraAyah(suraNum, 1))
                        },
                        onTap = { onClick() }
                      )
                    },
                  contentAlignment = Alignment.Center
                ) {
                  Image(
                    bitmap = suraHeaderBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = headerColorFilter,
                    modifier = Modifier.fillMaxSize()
                  )
                  if (suraTitleTypeface != null && suraNum in 1..114) {
                    val glyph = remember(suraNum) { KfgqpcMushafRepository.suraCalligraphyGlyph(suraNum) }
                    val inkArgb = textColor.toArgb()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                      val w = size.width
                      val h = size.height
                      if (w > 0f && h > 0f && glyph.isNotEmpty()) {
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                          typeface = suraTitleTypeface
                          color = inkArgb
                          textSize = h * 0.72f
                          textAlign = android.graphics.Paint.Align.LEFT
                        }
                        val bounds = android.graphics.Rect()
                        paint.getTextBounds(glyph, 0, glyph.length, bounds)
                        val inkW = bounds.width().toFloat().coerceAtLeast(1f)
                        val inkH = bounds.height().toFloat().coerceAtLeast(1f)
                        // Exact inner white cartouche of chapter_hdr: x=[0.283..0.747], y=[0.114..0.886]
                        val safeW = w * 0.39f
                        val safeH = h * 0.56f
                        val scale = min(safeW / inkW, safeH / inkH)
                        paint.textSize = (paint.textSize * scale).coerceAtMost(h * 0.85f)
                        paint.getTextBounds(glyph, 0, glyph.length, bounds)
                        val centerX = w * 0.515f
                        val centerY = h * 0.500f
                        val drawX = centerX - (bounds.left + bounds.right) * 0.5f
                        val drawY = centerY - (bounds.top + bounds.bottom) * 0.5f
                        drawIntoCanvas { canvas ->
                          canvas.nativeCanvas.drawText(glyph, drawX, drawY, paint)
                        }
                      }
                    }
                  }
                }

                // Standalone Basmalah on its own centered line for all Suras except At-Tawbah (9),
                // and for Al-Fatihah editions where ayah 1:1 does not include Basmalah (Warsh/Qaloon/Doori/Soosi).
                val hasFatihahBasmalahAyah =
                  suraNum == 1 && suraVerses.firstOrNull()?.let(::isFatihahBasmalahVerse) == true
                if (suraNum != 9 && !hasFatihahBasmalahAyah) {
                  Text(
                    text = basmalahAnnotated,
                    style = TextStyle(
                      fontFamily = fontFamily,
                      fontSize = (fittedFontSp * 0.94f).sp,
                      lineHeight = (fittedFontSp * 1.4f).sp,
                      color = textColor,
                      textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 2.dp, bottom = 4.dp)
                  )
                } else {
                  Spacer(modifier = Modifier.height(4.dp))
                }
              }

              val sectionText = sectionAnnotatedTexts.getOrElse(idx) { AnnotatedString("") }
              val textLayoutResult = remember(idx, page, editionId) { mutableStateOf<TextLayoutResult?>(null) }
              Text(
                text = sectionText,
                onTextLayout = { textLayoutResult.value = it },
                style = TextStyle(
                  fontFamily = fontFamily,
                  fontSize = fittedFontSp.sp,
                  lineHeight = fittedLineHeightSp.sp,
                  color = textColor,
                  textAlign = align
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 4.dp)
                  .pointerInput(sectionText, selectedAyah) {
                    detectTapGestures(
                      onLongPress = { offset ->
                        val layout = textLayoutResult.value ?: return@detectTapGestures
                        val charIdx = layout.getOffsetForPosition(offset)
                          .coerceIn(0, sectionText.length)
                        val hit = sectionText
                          .getStringAnnotations(TAG_AYAH, charIdx, charIdx)
                          .firstOrNull()
                          ?: sectionText
                            .getStringAnnotations(
                              TAG_AYAH,
                              (charIdx - 1).coerceAtLeast(0),
                              charIdx
                            )
                            .firstOrNull()
                        val target = hit?.item?.let(::parseSuraAyahTag)
                          ?: suraVerses.firstOrNull()?.let { SuraAyah(it.sura, it.ayah) }
                        if (target != null) {
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          onAyahSelected(target)
                        }
                      },
                      onTap = { offset ->
                        val layout = textLayoutResult.value
                        val markerTarget = if (layout != null && selectedAyah == null) {
                          val charIdx = layout.getOffsetForPosition(offset)
                            .coerceIn(0, sectionText.length)
                          sectionText
                            .getStringAnnotations(TAG_MARKER, charIdx, charIdx)
                            .firstOrNull()
                            ?: sectionText
                              .getStringAnnotations(
                                TAG_MARKER,
                                (charIdx - 1).coerceAtLeast(0),
                                (charIdx + 1).coerceAtMost(sectionText.length)
                              )
                              .firstOrNull()
                        } else {
                          null
                        }?.item?.let(::parseSuraAyahTag)

                        if (markerTarget != null) {
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          onAyahSelected(markerTarget)
                        } else {
                          onClick()
                        }
                      }
                    )
                  }
              )
            }
          }
        }
      }

      // Bottom Mushaf Page Number Footer
      if (displaySettings.showHeaderFooter) {
        val (leftText, rightText) = if (page % 2 == 0) {
          displayText.localizedPageText to ""
        } else {
          "" to displayText.localizedPageText
        }
        QuranHeaderFooter(
          left = leftText,
          right = rightText,
          color = headerFooterColor,
          leftFontFamily = ornateBoldFont,
          rightFontFamily = ornateBoldFont,
          leftFontScale = 1.15f,
          rightFontScale = 1.15f,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
        )
      }
    }
  }
}

private fun buildBasmalahAnnotated(text: String, allahRedColor: Color): AnnotatedString {
  return buildAnnotatedString {
    append(text)
    var i = 0
    val n = text.length
    while (i < n) {
      while (i < n && text[i].isWhitespace()) i++
      val s = i
      while (i < n && !text[i].isWhitespace()) i++
      if (i > s && isAllahWord(text.substring(s, i))) {
        addStyle(SpanStyle(color = allahRedColor), s, i)
      }
    }
  }
}

private fun buildVersesAnnotated(
  verses: List<KfgqpcVerse>,
  activeAudioAyah: SuraAyah?,
  activeAudioWord: Int?,
  selectedAyah: SuraAyah?,
  bookmarkedAyahs: Set<SuraAyah>,
  allahRedColor: Color,
  activeWordGreen: Color,
  activeAyahBg: Color,
  selectedAyahBg: Color,
  bookmarkedAyahBg: Color
): AnnotatedString {
  return buildAnnotatedString {
    verses.forEachIndexed { vIdx, verse ->
      val suraAyah = SuraAyah(verse.sura, verse.ayah)
      val isPlayingAyah = activeAudioAyah != null &&
        activeAudioAyah.sura == verse.sura &&
        activeAudioAyah.ayah == verse.ayah
      val isSelectedAyah = selectedAyah != null &&
        selectedAyah.sura == verse.sura &&
        selectedAyah.ayah == verse.ayah
      val isBookmarked = suraAyah in bookmarkedAyahs
      val ayahTag = "${verse.sura}:${verse.ayah}"

      val verseStart = length
      val text = verse.text
      append(text)
      val verseEnd = length

      addStringAnnotation(TAG_AYAH, ayahTag, verseStart, verseEnd)

      val bgColor = when {
        isSelectedAyah -> selectedAyahBg
        isPlayingAyah -> activeAyahBg
        isBookmarked -> bookmarkedAyahBg
        else -> null
      }
      if (bgColor != null) {
        addStyle(SpanStyle(background = bgColor), verseStart, verseEnd)
      }

      // Scan words once: apply green to active audio word, and ALWAYS fixed red to Allah/Lillah/Allahumma
      var wordIdx = 0
      var i = 0
      val n = text.length
      while (i < n) {
        while (i < n && (text[i].isWhitespace() || text[i] == '\u00A0')) i++
        val ws = i
        while (i < n && !text[i].isWhitespace() && text[i] != '\u00A0') i++
        val we = i
        if (we > ws) {
          val tok = text.substring(ws, we)
          val stripped = KFGQPC_DIACRITICS.replace(tok, "")
          val isNumberOrMark = stripped.all { it.isDigit() || it in '\u0660'..'\u0669' || it == '۝' }
          val absStart = verseStart + ws
          val absEnd = verseStart + we
          if (!isNumberOrMark) {
            wordIdx++
          } else {
            val markerStart = (absStart - 1).coerceAtLeast(verseStart)
            addStringAnnotation(TAG_MARKER, ayahTag, markerStart, absEnd)
          }
          if (isAllahWord(tok)) {
            // Fixed red ALWAYS wins for Lafz al-Jalalah
            addStyle(SpanStyle(color = allahRedColor), absStart, absEnd)
          } else if (isPlayingAyah && activeAudioWord != null && !isNumberOrMark && wordIdx == activeAudioWord) {
            addStyle(SpanStyle(color = activeWordGreen), absStart, absEnd)
          }
        }
      }

      if (vIdx < verses.lastIndex) {
        append(if (isFatihahBasmalahVerse(verse)) "\n" else " ")
      }
    }
  }
}
