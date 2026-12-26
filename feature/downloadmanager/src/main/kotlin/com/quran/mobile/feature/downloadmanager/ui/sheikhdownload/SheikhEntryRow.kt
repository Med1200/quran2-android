package com.quran.mobile.feature.downloadmanager.ui.sheikhdownload

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.feature.downloadmanager.model.sheikhdownload.EntryForQari
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SheikhEntryRow(
  sheikhEntryUiModel: EntryForQari,
  isSelected: Boolean,
  suraNaming: (Context, Int) -> String,
  databaseNaming: (Context) -> String,
  @StringRes downloadEntryResourceId: Int,
  @StringRes deleteEntryResourceId: Int,
  onEntryClicked: ((EntryForQari) -> Unit),
  onEntryLongClicked: ((EntryForQari) -> Unit)
) {
  val isDark = isAppDarkTheme()
  val isArabic = Locale.getDefault().language == "ar"
  val cardBg = when {
    isSelected && isDark -> Color(0xFF173125)
    isSelected -> Color(0xFFECFAF2)
    isDark -> Color(0xFF1B1F23)
    else -> Color.White
  }
  val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
  val dangerRed = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
  val dangerBg = if (isDark) Color(0xFF2B181A) else Color(0xFFFEECEC)

  val context = LocalContext.current
  val title = when (sheikhEntryUiModel) {
    is EntryForQari.SuraForQari -> suraNaming(context, sheikhEntryUiModel.sura)
    is EntryForQari.DatabaseForQari -> databaseNaming(context)
  }
  val subtitle = stringResource(
    id = if (sheikhEntryUiModel.isDownloaded) deleteEntryResourceId else downloadEntryResourceId
  )
  val isDownloaded = sheikhEntryUiModel.isDownloaded

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (isSelected) emerald else cardStroke
    ),
    shadowElevation = 0.7.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(
          onClick = { onEntryClicked(sheikhEntryUiModel) },
          onLongClick = { onEntryLongClicked(sheikhEntryUiModel) }
        )
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      // Leading badge: Surah number pill or Database icon badge
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(13.dp))
          .background(if (isDownloaded) emerald else badgeBg)
      ) {
        when (sheikhEntryUiModel) {
          is EntryForQari.SuraForQari -> {
            val numStr = NumberFormat.getIntegerInstance(Locale.getDefault())
              .format(sheikhEntryUiModel.sura)
            Text(
              text = numStr,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDownloaded) Color.White else emerald
            )
          }

          is EntryForQari.DatabaseForQari -> {
            Icon(
              painter = painterResource(id = R.drawable.ic_download),
              contentDescription = null,
              tint = if (isDownloaded) Color.White else emerald,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = titleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          fontSize = 12.5.sp,
          color = if (isDownloaded) emerald else subtitleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      if (isDownloaded) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = badgeBg
          ) {
            Icon(
              imageVector = QuranIcons.Check,
              contentDescription = null,
              tint = emerald,
              modifier = Modifier
                .padding(7.dp)
                .size(16.dp)
            )
          }
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(dangerBg)
          ) {
            Icon(
              imageVector = QuranIcons.Close,
              contentDescription = stringResource(deleteEntryResourceId),
              tint = dangerRed,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = badgeBg
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_download),
              contentDescription = stringResource(downloadEntryResourceId),
              tint = emerald,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (isArabic) "تحميل" else "Get",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = emerald
            )
          }
        }
      }
    }
  }
}
