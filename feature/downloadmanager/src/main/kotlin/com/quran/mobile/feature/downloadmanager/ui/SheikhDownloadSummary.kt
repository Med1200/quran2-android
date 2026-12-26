package com.quran.mobile.feature.downloadmanager.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.data.model.audio.Qari
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.feature.downloadmanager.model.DownloadedSheikhUiModel

@Composable
fun SheikhDownloadSummary(
  downloadedSheikhUiModel: DownloadedSheikhUiModel,
  onQariItemClicked: ((QariItem) -> Unit)
) {
  val isDark = isAppDarkTheme()
  val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
  val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

  val hasDownloads = downloadedSheikhUiModel.downloadedSuras > 0

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = BorderStroke(
      width = if (hasDownloads) 1.25.dp else 1.dp,
      color = if (hasDownloads) emerald.copy(alpha = 0.55f) else cardStroke
    ),
    shadowElevation = 0.8.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .clickable { onQariItemClicked(downloadedSheikhUiModel.qariItem) }
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(13.dp))
          .background(if (hasDownloads) emerald else badgeBg)
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_download),
          contentDescription = null,
          tint = if (hasDownloads) Color.White else emerald,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = downloadedSheikhUiModel.qariItem.name,
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = titleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = pluralStringResource(
            R.plurals.audio_manager_files_downloaded,
            downloadedSheikhUiModel.downloadedSuras,
            downloadedSheikhUiModel.downloadedSuras
          ),
          fontSize = 12.5.sp,
          color = if (hasDownloads) emerald else subtitleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = badgeBg
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Icon(
            imageVector = if (hasDownloads) QuranIcons.Check else QuranIcons.PlayArrow,
            contentDescription = null,
            tint = emerald,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${downloadedSheikhUiModel.downloadedSuras}/114",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = emerald
          )
        }
      }
    }
  }
}

@Preview
@Preview("arabic", locale = "ar")
@Preview("dark theme", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SheikhDownloadSummaryPreview() {
  val qari = Qari(
    id = 1,
    nameResource = com.quran.labs.androidquran.common.audio.R.string.qari_minshawi_murattal_gapless,
    url = "https://download.quranicaudio.com/quran/muhammad_siddeeq_al-minshaawee/",
    path = "minshawi_murattal",
    hasGaplessAlternative = false,
    db = "minshawi_murattal"
  )

  val downloadedSheikhModel = DownloadedSheikhUiModel(
    QariItem.fromQari(LocalContext.current, qari),
    downloadedSuras = 1
  )

  QuranTheme {
    Surface(color = MaterialTheme.colorScheme.surface) {
      SheikhDownloadSummary(downloadedSheikhUiModel = downloadedSheikhModel) { }
    }
  }
}
