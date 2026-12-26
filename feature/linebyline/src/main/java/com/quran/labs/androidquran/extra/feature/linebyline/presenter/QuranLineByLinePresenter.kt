package com.quran.labs.androidquran.extra.feature.linebyline.presenter

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import com.quran.analytics.CrashReporter
import com.quran.data.core.QuranFileManager
import com.quran.data.core.QuranInfo
import com.quran.data.core.QuranPageInfo
import com.quran.data.dao.BookmarksDao
import com.quran.data.dao.Settings
import com.quran.data.model.SuraAyah
import com.quran.data.model.selection.AyahSelection
import com.quran.data.model.selection.SelectionIndicator
import com.quran.data.model.selection.SelectionRectangle
import com.quran.data.model.selection.endSuraAyah
import com.quran.data.model.selection.selectionIndicator
import com.quran.data.model.selection.startSuraAyah
import com.quran.data.model.selection.withSelectionIndicator
import com.quran.data.model.selection.withYScroll
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.common.audio.model.playback.currentPlaybackAyah
import com.quran.labs.androidquran.common.audio.model.playback.currentPlaybackWord
import com.quran.labs.androidquran.common.audio.repository.AudioStatusRepository
import com.quran.labs.androidquran.extra.feature.linebyline.model.DisplayText
import com.quran.labs.androidquran.extra.feature.linebyline.model.EmptyPageInfo
import com.quran.labs.androidquran.extra.feature.linebyline.model.HighlightAyah
import com.quran.labs.androidquran.extra.feature.linebyline.model.HighlightType
import com.quran.labs.androidquran.extra.feature.linebyline.model.LineModel
import com.quran.labs.androidquran.extra.feature.linebyline.model.MissingLineByLineImagesException
import com.quran.labs.androidquran.extra.feature.linebyline.model.PageInfo
import com.quran.labs.androidquran.extra.feature.linebyline.model.SidelineDirection
import com.quran.labs.androidquran.extra.feature.linebyline.model.SidelineModel
import com.quran.labs.androidquran.extra.feature.linebyline.presenter.selection.SelectionHelper
import com.quran.labs.androidquran.extra.feature.linebyline.presenter.selection.mergeWith
import com.quran.mobile.linebyline.data.dao.AyahHighlight
import com.quran.mobile.linebyline.data.dao.AyahMarkerInfo
import com.quran.mobile.linebyline.data.dao.SuraHeader
import com.quran.mobile.linebyline.data.dao.WordHighlight
import com.quran.mobile.linebyline.data.dao.asAyahHighlight
import com.quran.mobile.linebyline.data.model.PageModel
import com.quran.mobile.mapper.imlaei.data.ImlaeiUthmaniMapper
import com.quran.mobile.mapper.imlaei.data.WordAlignment
import com.quran.mobile.mapper.imlaei.data.WordWeightsProvider
import com.quran.reading.common.ReadingEventPresenter
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

class QuranLineByLinePresenter @Inject constructor(
  private val quranFileManager: QuranFileManager,
  private val pageModel: PageModel,
  private val pageProvider: PageProvider,
  private val bookmarksDao: BookmarksDao,
  private val readingEventPresenter: ReadingEventPresenter,
  private val audioStatusRepository: AudioStatusRepository,
  private val selectionHelper: SelectionHelper,
  private val quranPageInfo: QuranPageInfo,
  private val settings: Settings,
  private val lineByLineSettings: QuranLineByLineSettingsPresenter,
  private val crashReporter: CrashReporter,
  private val quranInfo: QuranInfo,
  private val imlaeiUthmaniMapper: ImlaeiUthmaniMapper,
  private val wordWeightsProvider: WordWeightsProvider,
  pages: IntArray
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val page = pages[0]

  private var lastXOffset: Float = 0f
  private var lastYOffset: Float = 0f
  private var selectionStartSuraAyah: SuraAyah? = null

  private data class PageDetails(
    val lines: ImmutableList<LineModel>,
    val lineInkProfiles: Map<Int, FloatArray>,
    val suraHeaders: ImmutableList<SuraHeader>,
    val ayahMarkers: ImmutableList<AyahMarkerInfo>,
    val ayahBounds: ImmutableList<AyahHighlight>,
    val wordBounds: ImmutableList<WordHighlight>,
    val imlaeiUthmaniMappings: List<WordAlignment>
  )

  private val pageDetailsFetcher: Deferred<PageDetails> by lazy {
    scope.async {
      withContext(Dispatchers.IO) {
        val range = quranInfo.getVerseRangeForPage(page)
        val startAyah = SuraAyah(range.startSura, range.startAyah)
        val endAyah = SuraAyah(range.endingSura, range.endingAyah)
        val (lines, inkProfiles) = linesForPage(page)

        PageDetails(
          lines = lines,
          lineInkProfiles = inkProfiles,
          suraHeaders = pageModel.suraHeaders(page),
          ayahMarkers = pageModel.ayahMarkers(page),
          ayahBounds = pageModel.ayahHighlight(page),
          wordBounds = pageModel.wordHighlights(page),
          imlaeiUthmaniMappings = imlaeiUthmaniMapper.mapWords(startAyah, endAyah)
        )
      }
    }
  }

  data class KfgqpcState(
    val displayText: DisplayText,
    val displaySettings: com.quran.labs.androidquran.extra.feature.linebyline.model.DisplaySettings,
    val activeAudioAyah: SuraAyah?,
    val activeAudioWord: Int?,
    val selectedAyah: SuraAyah? = null,
    val bookmarkedAyahs: Set<SuraAyah> = emptySet()
  )

  fun emptyKfgqpcState(): KfgqpcState = KfgqpcState(
    displayText = DisplayText(
      quranPageInfo.suraName(page),
      quranPageInfo.juz(page),
      quranPageInfo.displayRub3(page),
      manzilText = quranPageInfo.manzilForPage(page),
      localizedPageText = quranPageInfo.localizedPage(page)
    ),
    displaySettings = com.quran.labs.androidquran.extra.feature.linebyline.model.EmptySettings,
    activeAudioAyah = null,
    activeAudioWord = null,
    selectedAyah = null,
    bookmarkedAyahs = emptySet()
  )

  fun loadKfgqpcState(): Flow<KfgqpcState> {
    return combine(
      lineByLineSettings.displaySettingsFlow,
      audioStatusRepository.audioPlaybackFlow,
      readingEventPresenter.ayahSelectionFlow,
      bookmarksDao.bookmarksForPage(page)
    ) { displaySettings, audioStatus, ayahSelection, bookmarks ->
      val showBookmarks = settings.shouldShowBookmarks()
      val bookmarkedSet = if (showBookmarks) {
        bookmarks.mapNotNull { b ->
          val s = b.sura
          val a = b.ayah
          if (s != null && a != null) SuraAyah(s, a) else null
        }.toSet()
      } else {
        emptySet()
      }
      KfgqpcState(
        displayText = DisplayText(
          quranPageInfo.suraName(page),
          quranPageInfo.juz(page),
          quranPageInfo.displayRub3(page),
          manzilText = quranPageInfo.manzilForPage(page),
          localizedPageText = quranPageInfo.localizedPage(page)
        ),
        displaySettings = displaySettings,
        activeAudioAyah = audioStatus.currentPlaybackAyah(),
        activeAudioWord = audioStatus.currentPlaybackWord(),
        selectedAyah = ayahSelection.startSuraAyah(),
        bookmarkedAyahs = bookmarkedSet
      )
    }
  }

  fun selectKfgqpcAyah(suraAyah: SuraAyah) {
    val rect = SelectionRectangle(0f, 0f, 1f, 1f)
    readingEventPresenter.onAyahSelection(
      AyahSelection.Ayah(
        suraAyah = suraAyah,
        selectionIndicator = SelectionIndicator.SelectedItemPosition(
          firstItem = rect,
          lastItem = rect,
          yScroll = 0f
        )
      )
    )
  }

  fun loadPage(): Flow<PageInfo> {
    return combine(
      pageSelection(),
      lineByLineSettings.displaySettingsFlow
    ) { highlights, displaySettings ->
      val displayText = DisplayText(
        quranPageInfo.suraName(page),
        quranPageInfo.juz(page),
        quranPageInfo.displayRub3(page),
        manzilText = quranPageInfo.manzilForPage(page),
        localizedPageText = quranPageInfo.localizedPage(page)
      )

      val showSidelines = displaySettings.showSidelines && pageProvider.getDataSource().haveSidelines
      val sidelines = if (showSidelines) {
        sidelinesForPage(page)
      } else {
        persistentListOf()
      }

      val scrollItem = highlights.firstOrNull { it.shouldScroll }
      val targetScrollPosition = if (scrollItem != null) {
        selectionHelper.yForLine(scrollItem.ayahHighlights.first().lineId)
      } else {
        -1
      }

      val pageDetails = pageDetailsFetcher.await()
      PageInfo(
        page,
        pageProvider.pageType(),
        displayText,
        displaySettings,
        pageDetails.lines,
        pageDetails.suraHeaders,
        pageDetails.ayahMarkers,
        highlights,
        sidelines,
        targetScrollPosition,
        showSidelines,
        quranPageInfo.skippedPagesCount()
      )
    }
  }

  fun emptyState(): PageInfo {
    return EmptyPageInfo.copy(displaySettings = lineByLineSettings.latestDisplaySettings())
  }

  suspend fun fallbackToImageType(): Boolean {
    val currentPageType = settings.pageType()
    val fallbackType = pageProvider.getFallbackPageType()
    return if (fallbackType != null && currentPageType != fallbackType) {
      settings.setPageType(fallbackType)
      crashReporter.log("Line-by-line fallback from $currentPageType to $fallbackType")
      true
    } else {
      false
    }
  }

  fun onClick() {
    readingEventPresenter.onClick()
    if (readingEventPresenter.ayahSelectionFlow.value !is AyahSelection.None) {
      readingEventPresenter.onAyahSelection(AyahSelection.None)
    }
  }

  suspend fun startSelection(x: Float, y: Float) {
    selectionStartSuraAyah = null
    selectionHelper.startSelection(x, y)
    modifySelectionRange(0f, 0f)
  }

  fun onPagePositioned(x: Float, y: Float, width: Int, height: Int) {
    selectionHelper.setPageDimensions(width, height)
    val changeScrollY = y != lastYOffset
    lastXOffset = x
    lastYOffset = y

    if (changeScrollY) {
      applyUpdatedSelectionScrollY(y)
    }
  }

  suspend fun modifySelectionRange(offsetX: Float, offsetY: Float) {
    val previousSelection = readingEventPresenter.ayahSelectionFlow.value
    val ayahHighlights = pageDetailsFetcher.await().ayahBounds
    val selectedAyah = selectionHelper.modifySelectionRange(offsetX, offsetY, ayahHighlights)
    if (selectedAyah != null) {
      val selectionStart = selectionStartSuraAyah ?: selectedAyah
      selectionStartSuraAyah = selectionStart

      val updatedSelection =
        previousSelection.mergeWith(AyahSelection.Ayah(selectedAyah), selectionStart)
      if (updatedSelection != previousSelection) {
        // clear the selection when the page changes for a selection range
        val clearSelection = doesSpanMultiplePages(updatedSelection)
        val selectionToUpdate =
          if (clearSelection) { updatedSelection.withSelectionIndicator(SelectionIndicator.None) }
          else { updatedSelection }
        readingEventPresenter.onAyahSelection(selectionToUpdate)
      }
    }
  }

  private fun doesSpanMultiplePages(ayahSelection: AyahSelection): Boolean {
    return if (ayahSelection is AyahSelection.AyahRange) {
      val startSuraAyah = ayahSelection.startSuraAyah
      val endSuraAyah = ayahSelection.endSuraAyah
      val start = quranPageInfo.pageForSuraAyah(startSuraAyah.sura, startSuraAyah.ayah)
      val end = quranPageInfo.pageForSuraAyah(endSuraAyah.sura, endSuraAyah.ayah)
      start != end
    } else {
      false
    }
  }

  suspend fun endSelection() {
    selectionStartSuraAyah = null
    selectionHelper.endSelection()
    val currentSelection = readingEventPresenter.ayahSelectionFlow.value
    if (currentSelection !is AyahSelection.None &&
      (currentSelection.selectionIndicator() is SelectionIndicator.None ||
          currentSelection.selectionIndicator() is SelectionIndicator.ScrollOnly)
    ) {
      val bounds = boundsFor(currentSelection)
      if (bounds != null) {
        val (firstBounds, lastBounds) = bounds
        val updated = currentSelection.withSelectionIndicator(
          SelectionIndicator.SelectedItemPosition(
            firstBounds,
            lastBounds,
            yScroll = lastYOffset
          )
        )

        if (updated != currentSelection) {
          readingEventPresenter.onAyahSelection(updated)
        }
      }
    }
  }

  private fun applyUpdatedSelectionScrollY(y: Float) {
    val currentSelection = readingEventPresenter.ayahSelectionFlow.value
    val selectionIndicator = currentSelection.selectionIndicator()
    if (selectionIndicator !is SelectionIndicator.None && selectionIndicator !is SelectionIndicator.ScrollOnly) {
      val updatedSelectionIndicator = selectionIndicator.withYScroll(y)
      val updatedSelection = currentSelection.withSelectionIndicator(updatedSelectionIndicator)
      readingEventPresenter.onAyahSelection(updatedSelection)
    }
  }

  private suspend fun boundsFor(selection: AyahSelection): Pair<SelectionRectangle, SelectionRectangle>? {
    val startAyah = selection.startSuraAyah() ?: return null
    val endAyah = selection.endSuraAyah() ?: return null

    val highlights = pageDetailsFetcher.await().ayahBounds
    val initialStartBounds = highlights.firstOrNull { it.sura == startAyah.sura && it.ayah == startAyah.ayah }
    val initialEndBounds = highlights.lastOrNull { it.sura == endAyah.sura && it.ayah == endAyah.ayah }

    // if the selection spans multiple pages, we might have either a start or
    // an end - use the one we have for the other one in this case.
    val startBounds = initialStartBounds ?: initialEndBounds
    val endBounds = initialEndBounds ?: initialStartBounds

    return if (startBounds != null && endBounds != null) {
      val startRectangle = selectionHelper.selectionRectangle(startBounds)
      val endRectangle = selectionHelper.selectionRectangle(endBounds)
      if (startRectangle != null && endRectangle != null) {
        // for now only offset by x, we'll use scrollY for y
        // when tablet is implemented, we should reconsider
        startRectangle.offset(lastXOffset, 0f) to
            endRectangle.offset(lastXOffset, 0f)
      } else {
        null
      }
    } else {
      null
    }
  }

  private fun pageSelection(): Flow<ImmutableList<HighlightAyah>> {
    return combine(
      bookmarksDao.bookmarksForPage(page),
      readingEventPresenter.ayahSelectionFlow,
      audioStatusRepository.audioPlaybackFlow,
    ) { bookmarks, selectedAyah, audioPlaybackStatus ->
      val pageDetails = pageDetailsFetcher.await()
      val ayahHighlights = pageDetails.ayahBounds
      val currentBookmarkHighlights = bookmarks.map {
          bookmark -> ayahHighlights.filter { it.sura == bookmark.sura && it.ayah == bookmark.ayah }
      }.map { HighlightAyah(HighlightType.BOOKMARK, it) }

      val bookmarkHighlights =
        if (currentBookmarkHighlights.isEmpty() || settings.shouldShowBookmarks()) {
          currentBookmarkHighlights
        }
        else {
          emptyList()
        }

      val selectedAyahHighlights =
        when (selectedAyah) {
          is AyahSelection.Ayah -> {
            val suraAyah = selectedAyah.suraAyah
            ayahHighlights.filter { it.sura == suraAyah.sura && it.ayah == suraAyah.ayah }
          }
          is AyahSelection.AyahRange -> {
            val start = selectedAyah.startSuraAyah
            val end = selectedAyah.endSuraAyah
            ayahHighlights.filter { isAyahWithin(it.sura, it.ayah, start, end) }
          }
          AyahSelection.None -> emptyList()
        }
      val shouldScroll = selectedAyah is AyahSelection.Ayah &&
          selectedAyah.selectionIndicator is SelectionIndicator.ScrollOnly
      val selectedHighlights = HighlightAyah(HighlightType.SELECTION, selectedAyahHighlights, shouldScroll)

      val audioPlaybackAyah = audioPlaybackStatus.currentPlaybackAyah()
      val audioHighlight = if (audioPlaybackAyah == null) {
        emptyList()
      } else {
        ayahHighlights.filter {
          it.sura == audioPlaybackAyah.sura && it.ayah == audioPlaybackAyah.ayah
        }
      }

      val audioPlaybackWord = audioPlaybackStatus.currentPlaybackWord()
      val wordHighlights = if (audioPlaybackAyah == null || audioPlaybackWord == null) {
        emptyList()
      } else {
        val ayahWords = pageDetails.wordBounds.filter { it.sura == audioPlaybackAyah.sura && it.ayah == audioPlaybackAyah.ayah }

        if (ayahWords.isNotEmpty()) {
          // find the corresponding mapping from imlaei => uthmani, since audioWordNumber is imlaei
          val targetWord = pageDetails.imlaeiUthmaniMappings.find {
            it.sura == audioPlaybackAyah.sura && it.ayah == audioPlaybackAyah.ayah && it.audioWordNumber == audioPlaybackWord
          }

          // each word in imlaei might correspond to one or more words in uthmani
          targetWord?.glyphWordNumbers.orEmpty()
            .mapNotNull { ayahWords.getOrNull(it - 1) }
            .map { it.asAyahHighlight() }
        } else {
          estimateWordHighlights(
            sura = audioPlaybackAyah.sura,
            ayah = audioPlaybackAyah.ayah,
            audioWordNumber = audioPlaybackWord,
            ayahSegments = audioHighlight,
            ayahMarkers = pageDetails.ayahMarkers,
            mappings = pageDetails.imlaeiUthmaniMappings,
            inkProfiles = pageDetails.lineInkProfiles
          )
        }
      }

      val audioAyahHighlights = HighlightAyah(HighlightType.AUDIO, audioHighlight, wordHighlights.isEmpty())
      val audioWordHighlights = HighlightAyah(HighlightType.AUDIO_WORD, wordHighlights, true)
      val allahHighlights = HighlightAyah(
        HighlightType.ALLAH_WORD,
        getOrComputeAllahHighlights(pageDetails),
        shouldScroll = false
      )

      (bookmarkHighlights + selectedHighlights + audioAyahHighlights + audioWordHighlights + allahHighlights)
        .filter { it.ayahHighlights.isNotEmpty() }
        .toImmutableList()
    }
  }

  @Volatile
  private var cachedAllahHighlights: List<AyahHighlight>? = null

  private fun getOrComputeAllahHighlights(pageDetails: PageDetails): List<AyahHighlight> {
    cachedAllahHighlights?.let { return it }
    val allBounds = pageDetails.ayahBounds
    if (allBounds.isEmpty()) return emptyList()

    val result = mutableListOf<AyahHighlight>()
    val byAyah = allBounds.groupBy { it.sura * 1000 + it.ayah }
    for ((key, segments) in byAyah) {
      val sura = key / 1000
      val ayah = key % 1000
      val spans = wordWeightsProvider.allahSpansForAyah(sura, ayah) ?: continue
      if (spans.isEmpty()) continue
      val sorted = segments.sortedBy { it.lineId }
      val marker = pageDetails.ayahMarkers.firstOrNull { it.sura == sura && it.ayah == ayah }
      val cleanSegments = sorted.mapIndexed { idx, seg ->
        if (idx == sorted.lastIndex && marker != null && marker.lineId == seg.lineId) {
          val markerRightEdge = (marker.centerX + 0.034f).coerceAtMost(seg.right - 0.02f)
          if (markerRightEdge > seg.left && markerRightEdge < seg.right - 0.015f) {
            seg.copy(left = markerRightEdge)
          } else {
            seg
          }
        } else {
          seg
        }
      }
      val totalLen = cleanSegments.sumOf { (it.right - it.left).coerceAtLeast(0f).toDouble() }.toFloat()
      if (totalLen <= 0.001f) continue

      fun snapFracDist(idealDist: Float, maxRadius: Float): Float {
        var accum = 0f
        for (seg in cleanSegments) {
          val segLen = (seg.right - seg.left).coerceAtLeast(0f)
          if (idealDist <= accum + segLen || seg === cleanSegments.last()) {
            val localOffset = (idealDist - accum).coerceIn(0f, segLen)
            val profile = pageDetails.lineInkProfiles[seg.lineId] ?: return idealDist
            if (profile.isEmpty()) return idealDist

            val idealX = (seg.right - localOffset).coerceIn(seg.left, seg.right)
            val searchRadius = maxRadius.coerceAtMost(segLen * 0.40f)
            val minX = (idealX - searchRadius).coerceAtLeast(seg.left + 0.002f)
            val maxX = (idealX + searchRadius).coerceAtMost(seg.right - 0.002f)
            if (minX >= maxX) return idealDist

            val bins = profile.size
            val minBin = (minX * bins).toInt().coerceIn(0, bins - 1)
            val maxBin = (maxX * bins).toInt().coerceIn(0, bins - 1)
            val idealBin = (idealX * bins).toInt().coerceIn(minBin, maxBin)

            var bestBin = idealBin
            var bestScore = Float.MAX_VALUE
            val span = (maxBin - minBin).coerceAtLeast(1).toFloat()
            for (b in minBin..maxBin) {
              val distNorm = kotlin.math.abs(b - idealBin) / span
              val score = profile[b] + distNorm * 0.20f
              if (score < bestScore) {
                bestScore = score
                bestBin = b
              }
            }
            val snappedX = (bestBin + 0.5f) / bins.toFloat()
            return (accum + (seg.right - snappedX)).coerceIn(0f, totalLen)
          }
          accum += segLen
        }
        return idealDist
      }

      var sIdx = 0
      while (sIdx + 1 < spans.size) {
        val startFrac = spans[sIdx]
        val endFrac = spans[sIdx + 1]
        val idealStart = totalLen * startFrac
        val idealEnd = totalLen * endFrac
        val wordLen = (idealEnd - idealStart).coerceAtLeast(0.018f)
        val snapRadius = (wordLen * 0.36f).coerceIn(0.008f, 0.042f)

        val snappedStart = if (startFrac <= 0.002f) 0f else snapFracDist(idealStart, snapRadius)
        val snappedEnd = if (endFrac >= 0.998f) totalLen else snapFracDist(idealEnd, snapRadius)
        val (startDist, endDist) = if (snappedEnd > snappedStart + 0.006f) {
          snappedStart to snappedEnd
        } else {
          idealStart to idealEnd
        }

        var accum = 0f
        for (seg in cleanSegments) {
          val segLen = (seg.right - seg.left).coerceAtLeast(0f)
          val segStart = accum
          val segEnd = accum + segLen
          val overlapStart = maxOf(startDist, segStart)
          val overlapEnd = minOf(endDist, segEnd)
          if (overlapEnd > overlapStart + 0.002f) {
            val wordRight = (seg.right - (overlapStart - segStart)).coerceIn(seg.left, seg.right)
            val wordLeft = (seg.right - (overlapEnd - segStart)).coerceIn(seg.left, wordRight)
            if (wordRight > wordLeft + 0.002f) {
              result.add(seg.copy(left = wordLeft, right = wordRight))
            }
          }
          accum = segEnd
        }
        sIdx += 2
      }
    }
    cachedAllahHighlights = result
    return result
  }

  private fun estimateWordHighlights(
    sura: Int,
    ayah: Int,
    audioWordNumber: Int,
    ayahSegments: List<AyahHighlight>,
    ayahMarkers: List<AyahMarkerInfo>,
    mappings: List<WordAlignment>,
    inkProfiles: Map<Int, FloatArray>
  ): List<AyahHighlight> {
    if (ayahSegments.isEmpty()) return emptyList()
    val weights = wordWeightsProvider.weightsForAyah(sura, ayah)
    val totalWords = weights?.size ?: mappings
      .asSequence()
      .filter { it.sura == sura && it.ayah == ayah }
      .maxOfOrNull { it.audioWordNumber }
      ?: return emptyList()
    if (totalWords <= 0) return emptyList()

    val clampedWord = audioWordNumber.coerceIn(1, totalWords)
    val sorted = ayahSegments.sortedBy { it.lineId }
    val marker = ayahMarkers.firstOrNull { it.sura == sura && it.ayah == ayah }

    // Exclude the ayah rosette marker cleanly from the last segment's left edge
    val cleanSegments = sorted.mapIndexed { idx, seg ->
      if (idx == sorted.lastIndex && marker != null && marker.lineId == seg.lineId) {
        val markerRightEdge = (marker.centerX + 0.034f).coerceAtMost(seg.right - 0.02f)
        if (markerRightEdge > seg.left && markerRightEdge < seg.right - 0.015f) {
          seg.copy(left = markerRightEdge)
        } else {
          seg
        }
      } else {
        seg
      }
    }

    val totalLen = cleanSegments.sumOf { (it.right - it.left).coerceAtLeast(0f).toDouble() }.toFloat()
    if (totalLen <= 0.001f) return emptyList()

    // Cumulative visual calligraphic width proportions from word_weights.bin
    val cum = FloatArray(totalWords + 1)
    if (weights != null && weights.size == totalWords) {
      var sum = 0f
      for (i in 0 until totalWords) {
        sum += weights[i].toFloat()
        cum[i + 1] = sum
      }
      if (sum > 0f) {
        for (i in 1..totalWords) cum[i] /= sum
      } else {
        for (i in 1..totalWords) cum[i] = i.toFloat() / totalWords.toFloat()
      }
    } else {
      for (i in 1..totalWords) cum[i] = i.toFloat() / totalWords.toFloat()
    }

    val idealStart = totalLen * cum[clampedWord - 1]
    val idealEnd = totalLen * cum[clampedWord]
    val thisWordLen = (idealEnd - idealStart).coerceAtLeast(0.018f)

    fun snapDistance(idealDist: Float, maxRadius: Float): Float {
      var accum = 0f
      for (seg in cleanSegments) {
        val segLen = (seg.right - seg.left).coerceAtLeast(0f)
        if (idealDist <= accum + segLen || seg === cleanSegments.last()) {
          val localOffset = (idealDist - accum).coerceIn(0f, segLen)
          val profile = inkProfiles[seg.lineId] ?: return idealDist
          if (profile.isEmpty()) return idealDist

          val idealX = (seg.right - localOffset).coerceIn(seg.left, seg.right)
          val searchRadius = maxRadius.coerceAtMost(segLen * 0.40f)
          val minX = (idealX - searchRadius).coerceAtLeast(seg.left + 0.003f)
          val maxX = (idealX + searchRadius).coerceAtMost(seg.right - 0.003f)
          if (minX >= maxX) return idealDist

          val bins = profile.size
          val minBin = (minX * bins).toInt().coerceIn(0, bins - 1)
          val maxBin = (maxX * bins).toInt().coerceIn(0, bins - 1)
          val idealBin = (idealX * bins).toInt().coerceIn(minBin, maxBin)

          var bestBin = idealBin
          var bestScore = Float.MAX_VALUE
          val span = (maxBin - minBin).coerceAtLeast(1).toFloat()
          for (b in minBin..maxBin) {
            val distNorm = kotlin.math.abs(b - idealBin) / span
            val score = profile[b] + distNorm * 0.22f
            if (score < bestScore) {
              bestScore = score
              bestBin = b
            }
          }
          val snappedX = (bestBin + 0.5f) / bins.toFloat()
          return (accum + (seg.right - snappedX)).coerceIn(0f, totalLen)
        }
        accum += segLen
      }
      return idealDist
    }

    val snapRadius = (thisWordLen * 0.35f).coerceIn(0.008f, 0.042f)
    val snappedStart = if (clampedWord == 1) 0f else snapDistance(idealStart, snapRadius)
    val snappedEnd = if (clampedWord == totalWords) totalLen else snapDistance(idealEnd, snapRadius)
    val (startDist, endDist) = if (snappedEnd > snappedStart + 0.006f) {
      snappedStart to snappedEnd
    } else {
      idealStart to idealEnd
    }

    val result = mutableListOf<AyahHighlight>()
    var accum = 0f
    for (seg in cleanSegments) {
      val segLen = (seg.right - seg.left).coerceAtLeast(0f)
      val segStart = accum
      val segEnd = accum + segLen
      val overlapStart = maxOf(startDist, segStart)
      val overlapEnd = minOf(endDist, segEnd)
      if (overlapEnd > overlapStart + 0.002f) {
        val wordRight = (seg.right - (overlapStart - segStart)).coerceIn(seg.left, seg.right)
        val wordLeft = (seg.right - (overlapEnd - segStart)).coerceIn(seg.left, wordRight)
        if (wordRight > wordLeft + 0.002f) {
          result.add(seg.copy(left = wordLeft, right = wordRight))
        }
      }
      accum = segEnd
    }
    return result
  }

  private fun isAyahWithin(sura: Int, ayah: Int, start: SuraAyah, end: SuraAyah): Boolean {
    return SuraAyah(sura, ayah) in start..end
  }

  private fun computeLineInkProfile(alphaBitmap: Bitmap): FloatArray {
    val bins = 360
    val profile = FloatArray(bins)
    runCatching {
      val width = alphaBitmap.width
      val height = alphaBitmap.height
      if (width <= 0 || height <= 0 || alphaBitmap.config != Bitmap.Config.ALPHA_8) {
        return profile
      }
      val rowBytes = alphaBitmap.rowBytes
      val buffer = java.nio.ByteBuffer.allocate(alphaBitmap.byteCount)
      alphaBitmap.copyPixelsToBuffer(buffer)
      val bytes = buffer.array()
      val yStart = (height * 22) / 100
      val yEnd = (height * 78) / 100
      var maxVal = 1f
      var y = yStart
      while (y < yEnd) {
        val rowOffset = y * rowBytes
        for (b in 0 until bins) {
          val x = (b * width) / bins
          val idx = rowOffset + x
          if (idx in bytes.indices) {
            profile[b] += (bytes[idx].toInt() and 0xFF).toFloat()
          }
        }
        y += 2
      }
      for (b in 0 until bins) {
        if (profile[b] > maxVal) maxVal = profile[b]
      }
      for (b in 0 until bins) {
        profile[b] /= maxVal
      }
    }
    return profile
  }

  private suspend fun linesForPage(page: Int): Pair<ImmutableList<LineModel>, Map<Int, FloatArray>> {
    return withContext(Dispatchers.IO) {
      val lines = mutableListOf<LineModel>()
      val inkProfiles = mutableMapOf<Int, FloatArray>()
      val whence = quranFileManager.quranImagesDirectory()
      for (lineNumber in 1..15) {
        val file = File(File(whence, page.toString()), "$lineNumber.png")

        val fileName = file.toString()
        val sourceBitmap = BitmapFactory.decodeFile(fileName, options)
        if (sourceBitmap != null) {
          val bitmap = sourceBitmap.extractAlpha()
          sourceBitmap.recycle()
          inkProfiles[lineNumber - 1] = computeLineInkProfile(bitmap)
          lines.add(LineModel(lineNumber - 1, bitmap.asImageBitmap()))
        } else {
          val status = if (file.exists()) {
            "exists: ${file.name} with length ${file.length()}"
          } else {
            "missing"
          }
          throw MissingLineByLineImagesException("Failed to load line $lineNumber for page $page - file $status")
        }
      }
      lines.toImmutableList() to inkProfiles
    }
  }

  private suspend fun sidelinesForPage(page: Int): ImmutableList<SidelineModel> {
    return withContext(Dispatchers.IO) {
      val whence = quranFileManager.quranImagesDirectory()
      val direction = if (page % 2 == 0) SidelineDirection.DOWN else SidelineDirection.UP
      val sidelinesDirectory = File(File(whence, page.toString()), "sidelines")
      if (sidelinesDirectory.isDirectory) {
        val files = sidelinesDirectory.listFiles()
          ?.filter {
            val filenameWithoutOverrides =
              it.nameWithoutExtension.replace("_down", "").replace("_up", "")
            it.extension == "png" &&
                filenameWithoutOverrides.toIntOrNull() != null
          } ?: emptyList()
        files.mapNotNull {
          val filenameWithoutOverrides =
            it.nameWithoutExtension.replace("_down", "").replace("_up", "")
          val number = filenameWithoutOverrides.toInt()

          val actualDirection = if ("_up" in it.nameWithoutExtension) {
            SidelineDirection.UP
          } else if ("_down" in it.nameWithoutExtension) {
            SidelineDirection.DOWN
          } else {
            direction
          }

          val sourceBitmap = BitmapFactory.decodeFile(it.toString(), options)
          if (sourceBitmap != null) {
            val bitmap = sourceBitmap.extractAlpha()
            sourceBitmap.recycle()
            SidelineModel(bitmap.asImageBitmap(), number, actualDirection)
          } else {
            crashReporter.log("failed to load sideline image [$it] on page [$page]")
            null
          }
        }.toImmutableList()
      } else {
        persistentListOf()
      }
    }
  }

  companion object {
    private val options = BitmapFactory.Options()
      .apply {
        inPreferredConfig = Bitmap.Config.ALPHA_8
      }
  }
}
