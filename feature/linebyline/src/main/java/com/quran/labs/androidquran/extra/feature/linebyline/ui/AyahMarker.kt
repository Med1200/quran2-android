package com.quran.labs.androidquran.extra.feature.linebyline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AyahMarker(
  lineId: Int,
  centerX: Float,
  centerY: Float,
  ringColor: Color,
  innerColor: Color,
  text: String,
  textColor: Color,
  textWidthRatio: Float
) {
  val textMeasurer = rememberTextMeasurer()

  Canvas(modifier = Modifier.fillMaxSize()) {
    val width = this.size.width
    val outerStroke = 0.0024f * width
    val innerStroke = 0.0016f * width
    val markerDimen = (0.0255f * 2 * width).toInt()
    val radius = markerDimen / 2f

    val lastLineIndex = 14
    val lineHeight = this.size.width * 174 / 1080

    val xOffset = ((centerX * this.size.width) - (markerDimen / 2))
    val yStart = (this.size.height - lineHeight) / lastLineIndex * lineId
    val yOffset = (yStart + (centerY * lineHeight) - (markerDimen / 2))
    val center = Offset(xOffset + radius, yOffset + radius)

    // Ornate 8-lobed rosette outer contour + crisp inner ring matching the video's Mushaf ayah markers
    val rosettePath = Path()
    val steps = 64
    for (i in 0..steps) {
      val angle = (2.0 * PI * i) / steps
      val wave = 1.0f + 0.075f * cos(8.0 * angle).toFloat()
      val r = radius * wave
      val px = center.x + r * cos(angle).toFloat()
      val py = center.y + r * sin(angle).toFloat()
      if (i == 0) {
        rosettePath.moveTo(px, py)
      } else {
        rosettePath.lineTo(px, py)
      }
    }
    rosettePath.close()

    drawPath(path = rosettePath, color = innerColor)
    drawPath(path = rosettePath, color = ringColor, style = Stroke(width = outerStroke))

    // Four cardinal accent dots inside the rosette lobes
    val dotRadius = 0.0018f * width
    for (k in 0 until 8) {
      val angle = (2.0 * PI * k) / 8.0
      val rDot = radius * 0.90f
      drawCircle(
        color = ringColor,
        radius = dotRadius,
        center = Offset(
          center.x + rDot * cos(angle).toFloat(),
          center.y + rDot * sin(angle).toFloat()
        )
      )
    }

    drawCircle(
      color = ringColor,
      radius = radius * 0.77f,
      center = center,
      style = Stroke(width = innerStroke)
    )

    val fontSize = (width * textWidthRatio * 0.90f).toSp()
    val measurement = textMeasurer.measure(
      text,
      TextStyle.Default.copy(
        color = textColor,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold
      )
    )

    drawText(
      measurement,
      topLeft = Offset(
        center.x - (measurement.size.width / 2f),
        center.y - (measurement.size.height / 2f) + 1f
      )
    )
  }
}
