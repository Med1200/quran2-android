package com.quran.mobile.feature.qarilist.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme

@Composable
fun QariSection(@StringRes sectionHeader: Int) {
  val isDark = isAppDarkTheme()
  val bg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
  val titleColor = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val dotColor = if (isDark) Color(0xFF34D399) else Color(0xFF7ADBB0)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .background(bg)
      .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
  ) {
    Text(
      text = stringResource(sectionHeader),
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      color = titleColor
    )
    Spacer(modifier = Modifier.width(6.dp))
    Spacer(
      modifier = Modifier
        .size(5.dp)
        .clip(CircleShape)
        .background(dotColor)
    )
  }
}
