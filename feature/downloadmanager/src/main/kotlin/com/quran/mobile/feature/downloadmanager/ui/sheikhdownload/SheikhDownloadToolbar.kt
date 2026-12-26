package com.quran.mobile.feature.downloadmanager.ui.sheikhdownload

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.feature.downloadmanager.R
import com.quran.mobile.feature.downloadmanager.ui.common.DownloadManagerToolbar
import java.util.Locale

@Composable
fun SheikhDownloadToolbar(
  titleResource: Int,
  isContextual: Boolean,
  downloadIcon: Boolean,
  removeIcon: Boolean,
  downloadAction: (() -> Unit),
  eraseAction: (() -> Unit),
  onBackAction: (() -> Unit)
) {
  val isDark = isAppDarkTheme()
  val isArabic = Locale.getDefault().language == "ar"
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val dangerRed = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
  val dangerBg = if (isDark) Color(0xFF2B181A) else Color(0xFFFEECEC)

  val actions: @Composable (RowScope.() -> Unit) = {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (downloadIcon) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = emerald,
          modifier = Modifier.clickable(onClick = downloadAction)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_download),
              contentDescription = stringResource(
                id = if (isContextual) R.string.audio_manager_download_selection else R.string.audio_manager_download_all
              ),
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isContextual) {
                if (isArabic) "تحميل المحدد" else "Download"
              } else {
                if (isArabic) "تحميل الكل" else "Download All"
              },
              color = Color.White,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      if (removeIcon) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(dangerBg)
            .clickable(onClick = eraseAction)
        ) {
          Icon(
            imageVector = QuranIcons.Close,
            contentDescription = stringResource(id = R.string.audio_manager_delete_selection),
            tint = dangerRed,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }

  DownloadManagerToolbar(
    title = if (isContextual) {
      if (isArabic) "تحديد السور" else "Selected"
    } else {
      stringResource(titleResource)
    },
    onBackPressed = onBackAction,
    actions = actions
  )
}
