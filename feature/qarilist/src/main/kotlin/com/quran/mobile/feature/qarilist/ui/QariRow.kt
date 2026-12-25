package com.quran.mobile.feature.qarilist.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.audio.model.QariItem

@Composable
fun QariRow(
  qariItem: QariItem,
  isSelected: Boolean,
  onItemSelected: ((QariItem) -> Unit),
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .clickable { onItemSelected(qariItem) }
        .padding(horizontal = 20.dp, vertical = 15.dp)
    ) {
      Text(
        text = qariItem.name,
        fontSize = 15.5.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f)
      )

      Spacer(modifier = Modifier.width(12.dp))

      // Mint-emerald radio circle indicator matching 00:19 in the reference video
      val activeColor = Color(0xFF34D399)
      val inactiveColor = Color(0xFFD1D5DB)
      Canvas(modifier = Modifier.size(22.dp)) {
        val r = size.minDimension / 2f
        drawCircle(
          color = if (isSelected) activeColor else inactiveColor,
          radius = r - 1.dp.toPx(),
          style = Stroke(width = 1.8.dp.toPx())
        )
        if (isSelected) {
          drawCircle(
            color = activeColor,
            radius = r * 0.48f
          )
        }
      }
    }
    HorizontalDivider(
      color = MaterialTheme.colorScheme.surfaceVariant,
      thickness = 1.dp,
      modifier = Modifier.padding(horizontal = 16.dp)
    )
  }
}
