package com.quran.labs.androidquran.common.drawing

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AyahMarkerDrawable(
  @ColorInt val ringColor: Int,
  @ColorInt val innerColor: Int
) : Drawable() {
  private val ringPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = ringColor
    style = Paint.Style.STROKE
  }

  private val innerRingPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = ringColor
    style = Paint.Style.STROKE
  }

  private val dotPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = ringColor
    style = Paint.Style.FILL
  }

  private val internalPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = innerColor
    style = Paint.Style.FILL
  }

  private val rosettePath = Path()
  private var lastWidth: Int = 0
  private var dotRadius: Float = 0f

  override fun draw(canvas: Canvas) {
    val width = bounds.width()
    if (width <= 0) return

    val radius = width / 2.0f
    if (width != lastWidth) {
      lastWidth = width
      val imageWidth = width / (2 * 0.025f)
      ringPaint.strokeWidth = 0.0024f * imageWidth
      innerRingPaint.strokeWidth = 0.0016f * imageWidth
      dotRadius = 0.0017f * imageWidth

      rosettePath.reset()
      val steps = 64
      for (i in 0..steps) {
        val angle = (2.0 * PI * i) / steps
        val wave = 1.0f + 0.075f * cos(8.0 * angle).toFloat()
        val r = radius * wave
        val px = radius + r * cos(angle).toFloat()
        val py = radius + r * sin(angle).toFloat()
        if (i == 0) rosettePath.moveTo(px, py) else rosettePath.lineTo(px, py)
      }
      rosettePath.close()
    }

    canvas.drawPath(rosettePath, internalPaint)
    canvas.drawPath(rosettePath, ringPaint)

    val rDot = radius * 0.90f
    for (k in 0 until 8) {
      val angle = (2.0 * PI * k) / 8.0
      canvas.drawCircle(
        radius + rDot * cos(angle).toFloat(),
        radius + rDot * sin(angle).toFloat(),
        dotRadius,
        dotPaint
      )
    }

    canvas.drawCircle(radius, radius, radius * 0.77f, innerRingPaint)
  }

  override fun setAlpha(alpha: Int) {
    ringPaint.alpha = alpha
    innerRingPaint.alpha = alpha
    dotPaint.alpha = alpha
    internalPaint.alpha = alpha
  }

  @Deprecated("Deprecated in Java")
  override fun getOpacity() = PixelFormat.TRANSLUCENT

  override fun setColorFilter(colorFilter: ColorFilter?) {
    ringPaint.colorFilter = colorFilter
    innerRingPaint.colorFilter = colorFilter
    dotPaint.colorFilter = colorFilter
    internalPaint.colorFilter = colorFilter
  }
}
