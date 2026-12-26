package com.quran.mobile.feature.downloadmanager.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.labs.androidquran.common.ui.core.modifier.autoMirror

@Composable
fun DownloadManagerToolbar(
  title: String,
  onBackPressed: (() -> Unit),
  actions: @Composable (RowScope.() -> Unit) = {}
) {
  val isDark = isAppDarkTheme()
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = topInset)
      .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(badgeBg)
        .clickable(onClick = onBackPressed)
    ) {
      Icon(
        imageVector = QuranIcons.ArrowBack,
        contentDescription = null,
        tint = emerald,
        modifier = Modifier
          .size(20.dp)
          .autoMirror()
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Text(
      text = title,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold,
      color = titleColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )

    actions()
  }
}
