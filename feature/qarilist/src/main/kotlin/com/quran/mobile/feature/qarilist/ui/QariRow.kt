package com.quran.mobile.feature.qarilist.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.feature.qarilist.R

@Composable
fun QariRow(
  qariItem: QariItem,
  isSelected: Boolean,
  onItemSelected: ((QariItem) -> Unit),
  modifier: Modifier = Modifier
) {
  val isDark = isAppDarkTheme()
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val cardBg = when {
    isSelected && isDark -> Color(0xFF152B21)
    isSelected -> Color(0xFFE3F9ED)
    isDark -> Color(0xFF1B1F23)
    else -> Color.White
  }
  val cardBorder = when {
    isSelected -> BorderStroke(1.5.dp, emerald)
    isDark -> BorderStroke(1.dp, Color(0xFF264738))
    else -> BorderStroke(1.dp, Color(0xFFDDF3E8))
  }
  val badgeBg = when {
    isSelected && isDark -> Color(0xFF1E3E2F)
    isSelected -> Color(0xFFC8F3DC)
    isDark -> Color(0xFF152B21)
    else -> Color(0xFFE3F9ED)
  }
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isSelected) emerald else if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
  val inactiveRing = if (isDark) Color(0xFF4B5563) else Color(0xFFBBD3C7)

  val subtitleText = if (isSelected) {
    stringResource(R.string.qarilist_selected)
  } else if (qariItem.isGapless) {
    stringResource(R.string.qarilist_gapless)
  } else {
    stringResource(R.string.qarilist_gapped)
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 5.dp),
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = cardBorder,
    shadowElevation = if (isSelected) 2.5.dp else 1.dp
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .clickable { onItemSelected(qariItem) }
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(13.dp))
          .background(badgeBg)
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_qari_mic_wave),
          contentDescription = null,
          tint = emerald,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = qariItem.name,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = titleColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitleText,
          fontSize = 12.5.sp,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
          color = subtitleColor
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Canvas(modifier = Modifier.size(24.dp)) {
        val r = size.minDimension / 2f
        if (isSelected) {
          drawCircle(color = emerald, radius = r)
          val checkColor = if (isDark) Color(0xFF0E1F17) else Color.White
          val strokeW = 2.2.dp.toPx()
          drawLine(
            color = checkColor,
            start = Offset(size.width * 0.28f, size.height * 0.52f),
            end = Offset(size.width * 0.44f, size.height * 0.68f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
          )
          drawLine(
            color = checkColor,
            start = Offset(size.width * 0.44f, size.height * 0.68f),
            end = Offset(size.width * 0.73f, size.height * 0.35f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
          )
        } else {
          drawCircle(
            color = inactiveRing,
            radius = r - 1.5.dp.toPx(),
            style = Stroke(width = 1.8.dp.toPx())
          )
        }
      }
    }
  }
}
