package com.quran.labs.androidquran.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import com.quran.labs.androidquran.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class JuzView(
  context: Context,
  private val type: Int,
  private val overlayText: String?
) : Drawable() {

  private var centerX = 0f
  private var centerY = 0f
  private var outerRadius = 0f
  private val percentage: Int
  private val displayText: String
  private var textOffset = 0f

  private val starPath = Path()
  private val arcRect = RectF()

  private val bgFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = Color.parseColor("#FFEAFBF2")
  }

  private val bgStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    color = Color.parseColor("#FFC3E8D5")
    strokeJoin = Paint.Join.ROUND
  }

  private val trackRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    color = Color.parseColor("#FFC8EBD9")
  }

  private val activeArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    color = Color.parseColor("#FF28C77E")
    strokeCap = Paint.Cap.ROUND
  }

  private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.parseColor("#FF111827")
    typeface = Typeface.DEFAULT_BOLD
    textAlign = Paint.Align.CENTER
  }

  init {
    val density = context.resources.displayMetrics.density
    bgStrokePaint.strokeWidth = 1.4f * density
    trackRingPaint.strokeWidth = 3.2f * density
    activeArcPaint.strokeWidth = 3.2f * density

    percentage = when (type) {
      TYPE_JUZ -> 100
      TYPE_THREE_QUARTERS -> 75
      TYPE_HALF -> 50
      TYPE_QUARTER -> 25
      else -> 0
    }

    displayText = when (type) {
      TYPE_JUZ -> overlayText.orEmpty()
      TYPE_QUARTER -> "¼"
      TYPE_HALF -> "½"
      TYPE_THREE_QUARTERS -> "¾"
      else -> overlayText.orEmpty()
    }

    val textSizePx = if (type == TYPE_JUZ) {
      context.resources.getDimensionPixelSize(R.dimen.juz_overlay_text_size).toFloat().coerceAtLeast(13.5f * density)
    } else {
      13.5f * density
    }
    labelPaint.textSize = textSizePx
    val textHeight = labelPaint.descent() - labelPaint.ascent()
    textOffset = textHeight / 2f - labelPaint.descent()
  }

  override fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
    super.setBounds(left, top, right, bottom)
    val w = (right - left).toFloat()
    val h = (bottom - top).toFloat()
    centerX = left + w / 2f
    centerY = top + h / 2f
    outerRadius = min(w, h) / 2f - bgStrokePaint.strokeWidth

    val ringRadius = if (type == TYPE_JUZ) outerRadius * 0.68f else outerRadius * 0.72f
    arcRect.set(
      centerX - ringRadius,
      centerY - ringRadius,
      centerX + ringRadius,
      centerY + ringRadius
    )

    if (type == TYPE_JUZ) {
      buildEightPointStar(starPath, centerX, centerY, outerRadius, outerRadius * 0.78f)
    }
  }

  private fun buildEightPointStar(path: Path, cx: Float, cy: Float, rOuter: Float, rInner: Float) {
    path.reset()
    val points = 16
    for (i in 0 until points) {
      val angle = Math.toRadians((i * 360.0 / points) - 90.0)
      val r = if (i % 2 == 0) rOuter else rInner
      val x = cx + (r * cos(angle)).toFloat()
      val y = cy + (r * sin(angle)).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
  }

  override fun draw(canvas: Canvas) {
    if (outerRadius <= 0f) return

    if (type == TYPE_JUZ) {
      canvas.drawPath(starPath, bgFillPaint)
      canvas.drawPath(starPath, bgStrokePaint)
      canvas.drawOval(arcRect, activeArcPaint)
    } else {
      canvas.drawCircle(centerX, centerY, outerRadius, bgFillPaint)
      canvas.drawCircle(centerX, centerY, outerRadius, bgStrokePaint)
      canvas.drawOval(arcRect, trackRingPaint)
      if (percentage > 0) {
        canvas.drawArc(arcRect, -90f, percentage * 3.6f, false, activeArcPaint)
      }
    }

    if (displayText.isNotEmpty()) {
      canvas.drawText(displayText, centerX, centerY + textOffset, labelPaint)
    }
  }

  @Deprecated("Deprecated in Java")
  override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

  override fun setAlpha(alpha: Int) {}

  override fun setColorFilter(cf: ColorFilter?) {}

  companion object {
    const val TYPE_JUZ = 1
    const val TYPE_QUARTER = 2
    const val TYPE_HALF = 3
    const val TYPE_THREE_QUARTERS = 4
  }
}
