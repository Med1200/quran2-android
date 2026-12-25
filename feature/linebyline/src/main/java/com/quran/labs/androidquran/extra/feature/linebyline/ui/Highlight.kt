package com.quran.labs.androidquran.extra.feature.linebyline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun Highlight(lineId: Int, left: Float, right: Float, lineRatio: Float, color: Color) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    val highlightWidth = ceil((right - left) * this.size.width)

    val lineHeight = this.size.width * lineRatio
    val lastLineIndex = 14f
    val lineHeightWithoutOverlap = (this.size.height - lineHeight) / lastLineIndex

    val yStart = (lineHeight - lineHeightWithoutOverlap) / 2
    val y = (yStart + lineHeightWithoutOverlap * lineId)

    val x = left * this.size.width
    val radius = 6.dp.toPx()
    drawRoundRect(
      color = color,
      topLeft = Offset(x, y),
      size = Size(highlightWidth, lineHeightWithoutOverlap),
      cornerRadius = CornerRadius(radius, radius)
    )
  }
}

@Composable
fun WordLetterHighlight(
  lineImage: ImageBitmap,
  lineId: Int,
  left: Float,
  right: Float,
  lineRatio: Float,
  letterColor: Color
) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    val totalWidth = this.size.width
    val totalHeight = this.size.height
    val lineHeight = totalWidth * lineRatio
    val lastLineIndex = 14f
    val y = floor((totalHeight - lineHeight) / lastLineIndex * lineId).toInt()

    val xLeft = (left * totalWidth).coerceIn(0f, totalWidth)
    val xRight = (right * totalWidth).coerceIn(xLeft, totalWidth)
    if (xRight <= xLeft) return@Canvas

    clipRect(
      left = xLeft,
      top = y.toFloat(),
      right = xRight,
      bottom = y + lineHeight
    ) {
      drawImage(
        image = lineImage,
        dstOffset = IntOffset(0, y),
        dstSize = IntSize(totalWidth.toInt(), lineHeight.toInt()),
        colorFilter = ColorFilter.tint(letterColor)
      )
    }
  }
}
