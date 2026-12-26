package com.quran.mobile.feature.downloadmanager.ui.sheikhdownload

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.feature.downloadmanager.model.sheikhdownload.EntryForQari
import com.quran.mobile.feature.downloadmanager.model.sheikhdownload.SheikhUiModel
import com.quran.page.common.data.QuranNaming
import java.util.Locale

@Composable
fun SheikhSuraInfoList(
  sheikhUiModel: SheikhUiModel,
  currentSelection: List<EntryForQari>,
  quranNaming: QuranNaming,
  onEntryClicked: ((EntryForQari) -> Unit),
  onSelectionStarted: ((EntryForQari) -> Unit)
) {
  val isDark = isAppDarkTheme()
  val isArabic = Locale.getDefault().language == "ar"
  val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
  val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
  val trackBg = if (isDark) Color(0xFF23352D) else Color(0xFFE3F4EC)

  val suraEntries = sheikhUiModel.suraUiModel.filterIsInstance<EntryForQari.SuraForQari>()
  val downloadedCount = suraEntries.count { it.isDownloaded }
  val totalSuras = suraEntries.size.coerceAtLeast(114)
  val progress = (downloadedCount.toFloat() / totalSuras.toFloat()).coerceIn(0f, 1f)
  val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 2.dp,
      bottom = bottomInset + 20.dp
    ),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Summary progress banner card
    item(key = "progress_summary") {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardStroke),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (isArabic) "السور المحمّلة" else "Downloaded Surahs",
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = titleColor
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = badgeBg
            ) {
              Text(
                text = "$downloadedCount / $totalSuras",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = emerald,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(trackBg)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(progress)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(emerald)
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (isArabic) {
              "اضغط على أي سورة لتحميلها، أو اضغط مطوّلاً لتحديد عدة سور"
            } else {
              "Tap any surah to download, or long-press to select multiple"
            },
            fontSize = 12.sp,
            color = subtitleColor
          )
        }
      }
    }

    items(
      items = sheikhUiModel.suraUiModel,
      key = { entry ->
        when (entry) {
          is EntryForQari.SuraForQari -> "sura_${entry.sura}"
          is EntryForQari.DatabaseForQari -> "database"
        }
      }
    ) { uiModel ->
      if (uiModel is EntryForQari.SuraForQari) {
        val isSuraSelected = currentSelection
          .filterIsInstance<EntryForQari.SuraForQari>()
          .any { it.sura == uiModel.sura }

        SheikhSuraRow(
          sheikhSuraUiModel = uiModel,
          isSelected = isSuraSelected,
          quranNaming = quranNaming,
          onEntryClicked = { clickedSura -> onEntryClicked(clickedSura) },
          onEntryLongClicked = { clickedSura ->
            if (currentSelection.isEmpty()) {
              onSelectionStarted(clickedSura)
            }
          }
        )
      } else if (uiModel is EntryForQari.DatabaseForQari) {
        val isSelected = currentSelection.any { it is EntryForQari.DatabaseForQari }
        SheikhEntryRow(
          sheikhEntryUiModel = uiModel,
          isSelected = isSelected,
          suraNaming = { _, _ -> "" },
          databaseNaming = { context -> context.getString(R.string.audio_manager_database) },
          R.string.audio_manager_database_download,
          R.string.audio_manager_database_delete,
          onEntryClicked,
          onSelectionStarted
        )
      }
    }
  }
}
