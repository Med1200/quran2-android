package com.quran.labs.androidquran.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Region
import android.os.Build
import android.util.TypedValue
import android.util.TypedValue.COMPLEX_UNIT_DIP
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.quran.data.model.highlight.HighlightType
import com.quran.data.model.highlight.HighlightType.Mode.BACKGROUND
import com.quran.data.model.highlight.HighlightType.Mode.COLOR
import com.quran.data.model.highlight.HighlightType.Mode.HIDE
import com.quran.data.model.highlight.HighlightType.Mode.HIGHLIGHT
import com.quran.data.model.highlight.HighlightType.Mode.UNDERLINE
import com.quran.labs.androidquran.ui.helpers.AyahHighlight
import com.quran.labs.androidquran.ui.helpers.AyahHighlight.TransitionAyahHighlight
import com.quran.page.common.data.AyahBounds
import com.quran.page.common.data.AyahCoordinates
import com.quran.page.common.data.PageCoordinates
import com.quran.page.common.draw.ImageDrawHelper
import java.util.SortedMap

class HighlightsDrawer(
  private val ayahCoordinates: () -> AyahCoordinates?,
  private val highlightCoordinates: () -> Map<AyahHighlight, List<AyahBounds>>?,
  private val currentHighlights: () -> SortedMap<HighlightType, Set<AyahHighlight>>?,
  private val superOnDraw: (Canvas) -> Unit,
  private vararg val highlightTypesFilter: HighlightType.Mode = HighlightType.Mode.entries.toTypedArray(),
) : ImageDrawHelper {

  // cached objects for onDraw
  private val scaledRect = RectF()
  private val alreadyHighlighted = mutableMapOf<HighlightType.Mode, MutableSet<AyahHighlight>>()

  // Singleton object so we can share the cache across all pages
  private object PaintCache {
    private val cache = mutableMapOf<Pair<HighlightType.Mode, /* @ColorInt */ Int>, Paint>()

    fun getPaintForHighlightType(context: Context, type: HighlightType): Paint =
      cache.getOrPut(Pair(type.mode, type.colorResId)) {
        Paint().apply {
          val color = ContextCompat.getColor(context, type.colorResId)
          when (type.mode) {
            COLOR -> this.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_ATOP)
            else -> this.color = color
          }
        }
      }
  }

  private fun alreadyHighlightedContains(
    highlightType: HighlightType,
    highlight: AyahHighlight
  ): Boolean {
    val alreadyHighlighted = alreadyHighlighted.getOrElse(highlightType.mode) { emptySet() }
    if (highlight in alreadyHighlighted) {
      return true
    }
    if (highlight.isTransition()) {
      val transitionHighlight = highlight as TransitionAyahHighlight
      // if x -> y, either x or y is already highlighted, then we don't show the highlight
      return transitionHighlight.source in alreadyHighlighted
          || transitionHighlight.destination in alreadyHighlighted
    }
    return false
  }

  override fun draw(pageCoordinates: PageCoordinates, canvas: Canvas, image: ImageView) {
    val highlightCoordinates = highlightCoordinates() ?: return
    val glyphsCoords = ayahCoordinates()?.glyphCoordinates
    val currentHighlights = currentHighlights() ?: return

    alreadyHighlighted.clear()

    val filteredHighlights = currentHighlights.filterKeys { it.mode in highlightTypesFilter }

    for ((highlightType, highlights) in filteredHighlights) {
      val paint = PaintCache.getPaintForHighlightType(image.context, highlightType)

      for (highlight in highlights) {
        if (alreadyHighlightedContains(highlightType, highlight)) continue

        val keyParts = if (highlight is AyahHighlight.SingleAyahHighlight) highlight.key.split(":") else emptyList()
        val parsedSura = keyParts.getOrNull(0)?.toIntOrNull()
        val parsedAyah = keyParts.getOrNull(1)?.toIntOrNull()
        val parsedWord = keyParts.getOrNull(2)?.toIntOrNull()
        val isWordAudioHighlight = parsedSura != null && parsedAyah != null && parsedWord != null && parsedWord > 0
        val ayahLookupKey = if (isWordAudioHighlight) {
          AyahHighlight.SingleAyahHighlight("$parsedSura:$parsedAyah")
        } else {
          highlight
        }

        val rangesToDraw = glyphsCoords?.takeIf { !highlightType.isTransitionAnimated }
          ?.getBounds(highlight.key, true, highlightType.mode == BACKGROUND)
          ?: highlightCoordinates[ayahLookupKey]?.map { it.bounds }

        if (rangesToDraw != null && rangesToDraw.isNotEmpty()) {
          val cornerPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 6f, image.resources.displayMetrics
          )
          if (isWordAudioHighlight && highlightType.mode == HIGHLIGHT) {
            // 1. Subtle backdrop across the whole ayah
            val backdropPaint = android.graphics.Paint(paint).apply {
              color = android.graphics.Color.argb(0x45, 0xDC, 0xDC, 0xE2)
            }
            for (bounds in rangesToDraw) {
              image.imageMatrix.mapRect(scaledRect, bounds)
              scaledRect.offset(image.paddingLeft.toFloat(), image.paddingTop.toFloat())
              canvas.drawRoundRect(scaledRect, cornerPx, cornerPx, backdropPaint)
            }
            // 2. Character-weighted RTL slice for active word
            val wordRects = sliceWordRects(image.context, parsedSura!!, parsedAyah!!, parsedWord!!, rangesToDraw)
            val wordPaint = android.graphics.Paint(paint).apply {
              color = android.graphics.Color.argb(0x8C, 0x34, 0xD3, 0x99)
            }
            for (wRect in wordRects) {
              image.imageMatrix.mapRect(scaledRect, wRect)
              scaledRect.offset(image.paddingLeft.toFloat(), image.paddingTop.toFloat())
              canvas.drawRoundRect(scaledRect, cornerPx, cornerPx, wordPaint)
            }
            alreadyHighlighted.getOrPut(highlightType.mode, { mutableSetOf() }).add(highlight)
            continue
          }

          for (bounds in rangesToDraw) {
            if (highlightType.mode == UNDERLINE) {
              val underlineThickness = TypedValue.applyDimension(
                COMPLEX_UNIT_DIP, UNDERLINE_THICKNESS_DIPS, image.resources.displayMetrics)
              bounds.top = bounds.bottom
              bounds.bottom += underlineThickness
            }

            image.imageMatrix.mapRect(scaledRect, bounds)
            scaledRect.offset(image.paddingLeft.toFloat(), image.paddingTop.toFloat())

            when (highlightType.mode) {
              HIDE -> {
                // Clip out the bounds to be hidden so they don't get drawn
                clipOutRect(canvas, scaledRect)
              }

              COLOR -> {
                // 1. save previously applied clips, and clip to just the bounds we want to colorize
                canvas.save()
                canvas.clipRect(scaledRect)
                // 2. save previously applied color filter, and draw this clipped part with the color we want
                val appliedFilter = image.colorFilter
                image.colorFilter = paint.colorFilter
                superOnDraw(canvas)
                // 3. restore sate (previously applied color filter + previous canvas clips)
                image.colorFilter = appliedFilter
                canvas.restore()
                // 4. clip out the bounds we just colorized so it doesn't get drawn again
                clipOutRect(canvas, scaledRect)
              }

              HIGHLIGHT, BACKGROUND, UNDERLINE -> {
                // Draw a rounded rectangle with the specified paint
                canvas.drawRoundRect(scaledRect, cornerPx, cornerPx, paint)
              }
            }
          }

          alreadyHighlighted.getOrPut(highlightType.mode, { mutableSetOf() }).add(highlight)
        }
      }
    }
  }

  private fun sliceWordRects(
    context: android.content.Context,
    sura: Int,
    ayah: Int,
    word: Int,
    ayahRects: List<RectF>
  ): List<RectF> {
    val provider = cachedWeightsProvider ?: com.quran.mobile.mapper.imlaei.data.WordWeightsProvider(context.applicationContext)
      .also { cachedWeightsProvider = it }
    val weights = provider.weightsForAyah(sura, ayah) ?: return ayahRects
    val totalWords = weights.size
    if (totalWords <= 0) return ayahRects
    val clampedWord = word.coerceIn(1, totalWords)

    // Order top-to-bottom by line, trimming small ayah-number marker width on the left of last rect
    val sorted = ayahRects.sortedBy { it.top }
    val cleaned = sorted.mapIndexed { idx, r ->
      if (idx == sorted.lastIndex && r.width() > 60f) {
        RectF(r.left + (r.width() * 0.055f).coerceAtMost(70f), r.top, r.right, r.bottom)
      } else {
        RectF(r)
      }
    }

    val totalLen = cleaned.sumOf { it.width().coerceAtLeast(0f).toDouble() }.toFloat()
    if (totalLen <= 1f) return ayahRects

    var totalWeight = 0f
    for (w in weights) totalWeight += w.toFloat()
    if (totalWeight <= 0f) return ayahRects

    var beforeWeight = 0f
    for (i in 0 until clampedWord - 1) beforeWeight += weights[i].toFloat()
    val startDist = totalLen * (beforeWeight / totalWeight)
    val endDist = totalLen * ((beforeWeight + weights[clampedWord - 1].toFloat()) / totalWeight)

    val out = mutableListOf<RectF>()
    var accum = 0f
    for (seg in cleaned) {
      val segLen = seg.width().coerceAtLeast(0f)
      val segStart = accum
      val segEnd = accum + segLen
      val overlapStart = maxOf(startDist, segStart)
      val overlapEnd = minOf(endDist, segEnd)
      if (overlapEnd > overlapStart + 1f) {
        val wordRight = (seg.right - (overlapStart - segStart)).coerceIn(seg.left, seg.right)
        val wordLeft = (seg.right - (overlapEnd - segStart)).coerceIn(seg.left, wordRight)
        if (wordRight > wordLeft + 1f) {
          out.add(RectF(wordLeft, seg.top, wordRight, seg.bottom))
        }
      }
      accum = segEnd
    }
    return out
  }

  private var cachedWeightsProvider: com.quran.mobile.mapper.imlaei.data.WordWeightsProvider? = null

  private fun clipOutRect(canvas: Canvas, rect: RectF) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      canvas.clipOutRect(rect)
    } else {
      canvas.clipRect(rect, Region.Op.DIFFERENCE)
    }
  }

  companion object {
    private const val UNDERLINE_THICKNESS_DIPS = 3f // dp
  }
}
