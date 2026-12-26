package com.quran.labs.androidquran.extra.feature.linebyline.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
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

private fun isAllahWord(rawToken: String): Boolean {
  val norm = KFGQPC_DIACRITICS.replace(rawToken, "")
    .replace('ٱ', 'ا')
    .replace('آ', 'ا')
    .replace('أ', 'ا')
    .replace('إ', 'ا')
    .replace("ء", "")
  return norm in KFGQPC_ALLAH_TARGETS
}

/**
 * Full-screen authentic Mushaf renderer powered by the 8 official KFGQPC Qira'at
 * Sheikh Uthman Taha TTF fonts and verified 604-page Uthmani datasets.
 */
@Composable
fun KfgqpcMushafPage(
  page: Int,
  editionId: String,
  displayText: DisplayText,
  displaySettings: DisplaySettings,
  suraHeaderBitmap: ImageBitmap,
  activeAudioAyah: SuraAyah?,
  activeAudioWord: Int?,
  onClick: () -> Unit
) {
  val context = LocalContext.current
  val density = LocalDensity.current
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

  val fontFamily = remember(editionId) { KfgqpcMushafRepository.getFontFamily(context, editionId) }
  val suraTitleFont = remember { KfgqpcMushafRepository.getSuraTitleFontFamily(context) }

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

  val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
    buildBasmalahAnnotated("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", allahRedColor)
  }

  val sectionAnnotatedTexts = remember(
    sections,
    activeAudioAyah,
    activeAudioWord,
    isNightMode
  ) {
    sections.map { (_, suraVerses) ->
      buildVersesAnnotated(
        verses = suraVerses,
        activeAudioAyah = activeAudioAyah,
        activeAudioWord = activeAudioWord,
        allahRedColor = allahRedColor,
        activeWordGreen = activeWordGreen,
        activeAyahBg = activeAyahBg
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
        QuranHeaderFooter(
          left = displayText.juzAreaText,
          right = displayText.suraText,
          color = headerFooterColor,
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
              suraVerses.joinToString(" ") { it.text }
            }
            val measureHeight: (Float, Float) -> Int = { fontSp, lineMult ->
              var total = 0
              sections.forEachIndexed { idx, (suraNum, suraVerses) ->
                val startsSura = suraVerses.firstOrNull()?.ayah == 1
                if (startsSura) {
                  total += smallGapPx + bannerHeightPx
                  if (suraNum != 1 && suraNum != 9) {
                    val basResult = textMeasurer.measure(
                      text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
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

            // 1. Binary search largest fontSizeSp that fits vertically with authentic 1.52x line height
            var lo = 13.5f
            var hi = if (page <= 2) 30.0f else 34.0f
            val baseLineMult = 1.52f
            repeat(8) {
              val mid = (lo + hi) * 0.5f
              if (measureHeight(mid, baseLineMult) <= availHeightPx) {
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
                    .height(bannerHeightDp),
                  contentAlignment = Alignment.Center
                ) {
                  Image(
                    bitmap = suraHeaderBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = headerColorFilter,
                    modifier = Modifier.fillMaxSize()
                  )
                  if (suraTitleFont != null && suraNum in 1..114) {
                    Text(
                      text = KfgqpcMushafRepository.suraCalligraphyGlyph(suraNum),
                      style = TextStyle(
                        fontFamily = suraTitleFont,
                        fontSize = 27.sp,
                        color = textColor,
                        textAlign = TextAlign.Center
                      )
                    )
                  }
                }

                // Basmalah for all Suras except Al-Fatihah (included as ayah 1) and At-Tawbah (9)
                if (suraNum != 1 && suraNum != 9) {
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

              Text(
                text = sectionAnnotatedTexts.getOrElse(idx) { AnnotatedString("") },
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
  allahRedColor: Color,
  activeWordGreen: Color,
  activeAyahBg: Color
): AnnotatedString {
  return buildAnnotatedString {
    verses.forEachIndexed { vIdx, verse ->
      val isPlayingAyah = activeAudioAyah != null &&
        activeAudioAyah.sura == verse.sura &&
        activeAudioAyah.ayah == verse.ayah
      val verseStart = length
      val text = verse.text
      append(text)
      val verseEnd = length

      if (isPlayingAyah) {
        addStyle(SpanStyle(background = activeAyahBg), verseStart, verseEnd)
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
          if (!isNumberOrMark) {
            wordIdx++
          }
          val absStart = verseStart + ws
          val absEnd = verseStart + we
          if (isAllahWord(tok)) {
            // Fixed red ALWAYS wins for Lafz al-Jalalah
            addStyle(SpanStyle(color = allahRedColor), absStart, absEnd)
          } else if (isPlayingAyah && activeAudioWord != null && !isNumberOrMark && wordIdx == activeAudioWord) {
            addStyle(SpanStyle(color = activeWordGreen), absStart, absEnd)
          }
        }
      }

      if (vIdx < verses.lastIndex) {
        append(" ")
      }
    }
  }
}
