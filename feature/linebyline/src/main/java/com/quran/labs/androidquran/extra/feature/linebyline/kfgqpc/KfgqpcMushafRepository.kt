package com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

data class KfgqpcVerse(
  val page: Int,
  val sura: Int,
  val ayah: Int,
  val lineStart: Int,
  val lineEnd: Int,
  val text: String
)

data class KfgqpcSimilarVerse(
  val page: Int,
  val sura: Int,
  val ayah: Int,
  val text: String
)

/**
 * Loads and caches all 8 official KFGQPC Qira'at Mushaf datasets (.bin.gz)
 * and Sheikh Uthman Taha TTF fonts from assets/kfgqpc/ completely offline.
 */
object KfgqpcMushafRepository {
  private val pagesCache = ConcurrentHashMap<String, Map<Int, List<KfgqpcVerse>>>()
  private val allVersesCache = ConcurrentHashMap<String, List<KfgqpcVerse>>()
  private val mutashabihatIndexCache = ConcurrentHashMap<String, MutashabihatIndex>()
  private val typefaceCache = ConcurrentHashMap<String, Typeface>()
  private val fontFamilyCache = ConcurrentHashMap<String, FontFamily>()
  private var suraTitleTypeface: Typeface? = null
  private var ornateBoldFontFamily: FontFamily? = null

  private val DIACRITICS_REGEX =
    Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u0653-\\u0655\\u06E5\\u06E6]")
  private val NON_ARABIC_LETTER_REGEX = Regex("[^\\u0621-\\u064A]")
  private val TRAILING_AYAH_NUMBER_REGEX = Regex("[\\s\\u00A0]*[۝]?[0-9\\u0660-\\u0669]+\\s*$")

  private class MutashabihatIndex(
    val verses: List<KfgqpcVerse>,
    val normalizedWords: List<List<String>>,
    val trigrams: Map<String, IntArray>,
    val bigrams: Map<String, IntArray>,
    val keyToIndex: Map<Long, Int>
  )

  fun editionIdFromPageType(pageType: String): String {
    return pageType.removePrefix("kfgqpc_").ifBlank { "hafs" }
  }

  fun isKfgqpcPageType(pageType: String): Boolean = pageType.startsWith("kfgqpc_")

  fun getTypeface(context: Context, editionId: String): Typeface {
    return typefaceCache.getOrPut(editionId) {
      runCatching {
        Typeface.createFromAsset(context.applicationContext.assets, "kfgqpc/$editionId.ttf")
      }.getOrElse {
        Typeface.DEFAULT
      }
    }
  }

  fun getFontFamily(context: Context, editionId: String): FontFamily {
    return fontFamilyCache.getOrPut(editionId) {
      FontFamily(getTypeface(context, editionId))
    }
  }

  fun getSuraTitleTypeface(context: Context): Typeface? {
    return suraTitleTypeface ?: runCatching {
      Typeface.createFromAsset(context.applicationContext.assets, "quran_titles.ttf").also {
        suraTitleTypeface = it
      }
    }.getOrNull()
  }

  fun getSuraTitleFontFamily(context: Context): FontFamily? {
    return getSuraTitleTypeface(context)?.let { FontFamily(it) }
  }

  fun getOrnateBoldFontFamily(context: Context): FontFamily {
    return ornateBoldFontFamily ?: runCatching {
      FontFamily(Typeface.createFromAsset(context.applicationContext.assets, "aref_ruqaa_bold.ttf"))
    }.getOrElse {
      getFontFamily(context, "hafs")
    }.also { ornateBoldFontFamily = it }
  }

  fun suraCalligraphyGlyph(sura: Int): String {
    if (sura !in 1..114) return ""
    val i = sura - 1
    val codePoint = 0xFB8D + i + if (i >= 37) 0x21 else 0
    return String(Character.toChars(codePoint))
  }

  fun getVersesForPage(context: Context, editionId: String, page: Int): List<KfgqpcVerse> {
    val pagesMap = pagesCache.getOrPut(editionId) {
      loadEdition(context.applicationContext, editionId)
    }
    return pagesMap[page].orEmpty()
  }

  fun stripAyahNumberSuffix(text: String): String {
    return TRAILING_AYAH_NUMBER_REGEX.replace(text, "").trim()
  }

  fun getVersesInRange(
    context: Context,
    editionId: String,
    startSura: Int,
    startAyah: Int,
    endSura: Int,
    endAyah: Int
  ): List<KfgqpcVerse> {
    val allVerses = getAllVerses(context, editionId)
    val startKey = startSura * 1000 + startAyah
    val endKey = endSura * 1000 + endAyah
    return allVerses.filter { v ->
      val key = v.sura * 1000 + v.ayah
      key in startKey..endKey
    }
  }

  fun findSimilarVerses(
    context: Context,
    editionId: String,
    targetSura: Int,
    targetAyah: Int,
    maxResults: Int = 12
  ): List<KfgqpcSimilarVerse> {
    val index = mutashabihatIndexCache.getOrPut(editionId) {
      buildMutashabihatIndex(getAllVerses(context.applicationContext, editionId))
    }
    val targetIdx = index.keyToIndex[verseKey(targetSura, targetAyah)] ?: return emptyList()
    val tw = index.normalizedWords[targetIdx]
    if (tw.size < 2) return emptyList()

    val candidateSet = HashSet<Int>(64)
    if (tw.size >= 3) {
      for (i in 0 until tw.size - 2) {
        val key = "${tw[i]}|${tw[i + 1]}|${tw[i + 2]}"
        index.trigrams[key]?.forEach { c ->
          if (c != targetIdx) candidateSet.add(c)
        }
      }
    } else {
      val key = "${tw[0]}|${tw[1]}"
      index.bigrams[key]?.forEach { c ->
        if (c != targetIdx) candidateSet.add(c)
      }
    }

    if (candidateSet.isEmpty()) return emptyList()

    data class ScoredCandidate(
      val exact: Boolean,
      val maxContig: Int,
      val jaccard: Float,
      val verse: KfgqpcVerse
    )

    val twSet = tw.toHashSet()
    val scored = ArrayList<ScoredCandidate>(candidateSet.size)
    for (cIdx in candidateSet) {
      val cw = index.normalizedWords[cIdx]
      val exact = tw == cw
      val mc = longestCommonContiguousWords(tw, cw)
      val cwSet = cw.toHashSet()
      var inter = 0
      for (w in twSet) {
        if (w in cwSet) inter++
      }
      val union = (twSet.size + cwSet.size - inter).coerceAtLeast(1)
      val jac = inter.toFloat() / union.toFloat()
      val startsSame3 = tw.size >= 3 && cw.size >= 3 &&
        tw[0] == cw[0] && tw[1] == cw[1] && tw[2] == cw[2]

      val matches = exact ||
        mc >= 4 ||
        (mc >= 3 && (jac >= 0.30f || startsSame3)) ||
        (tw.size <= 3 && mc >= 2 && jac >= 0.65f)

      if (matches) {
        scored.add(ScoredCandidate(exact, mc, jac, index.verses[cIdx]))
      }
    }

    scored.sortWith(
      compareByDescending<ScoredCandidate> { it.exact }
        .thenByDescending { it.maxContig }
        .thenByDescending { it.jaccard }
        .thenBy { it.verse.sura }
        .thenBy { it.verse.ayah }
    )

    return scored.take(maxResults).map { item ->
      KfgqpcSimilarVerse(
        page = item.verse.page,
        sura = item.verse.sura,
        ayah = item.verse.ayah,
        text = stripAyahNumberSuffix(item.verse.text)
      )
    }
  }

  private fun getAllVerses(context: Context, editionId: String): List<KfgqpcVerse> {
    allVersesCache[editionId]?.let { return it }
    val pagesMap = pagesCache.getOrPut(editionId) {
      loadEdition(context.applicationContext, editionId)
    }
    return allVersesCache.getOrPut(editionId) {
      pagesMap.entries
        .sortedBy { it.key }
        .flatMap { it.value }
    }
  }

  private fun verseKey(sura: Int, ayah: Int): Long = (sura.toLong() shl 16) or ayah.toLong()

  private fun normalizeWords(text: String): List<String> {
    val cleaned = DIACRITICS_REGEX.replace(stripAyahNumberSuffix(text), "")
      .replace('ٱ', 'ا')
      .replace('أ', 'ا')
      .replace('إ', 'ا')
      .replace('آ', 'ا')
      .replace('ى', 'ي')
      .replace('ة', 'ه')
      .replace('ؤ', 'و')
      .replace('ئ', 'ي')
      .replace("ء", "")
      .replace('\u00A0', ' ')
    val result = ArrayList<String>(16)
    for (raw in cleaned.split(' ')) {
      if (raw.isEmpty()) continue
      val w = NON_ARABIC_LETTER_REGEX.replace(raw, "")
      if (w.isNotEmpty()) result.add(w)
    }
    return result
  }

  private fun buildMutashabihatIndex(verses: List<KfgqpcVerse>): MutashabihatIndex {
    val normWords = ArrayList<List<String>>(verses.size)
    val triLists = HashMap<String, MutableList<Int>>(verses.size * 6)
    val biLists = HashMap<String, MutableList<Int>>(verses.size)
    val keyToIndex = HashMap<Long, Int>(verses.size)

    verses.forEachIndexed { idx, verse ->
      keyToIndex[verseKey(verse.sura, verse.ayah)] = idx
      val words = normalizeWords(verse.text)
      normWords.add(words)
      if (words.size >= 3) {
        for (i in 0 until words.size - 2) {
          val key = "${words[i]}|${words[i + 1]}|${words[i + 2]}"
          triLists.getOrPut(key) { ArrayList(2) }.add(idx)
        }
      } else if (words.size == 2) {
        val key = "${words[0]}|${words[1]}"
        biLists.getOrPut(key) { ArrayList(2) }.add(idx)
      }
    }

    val trigrams = HashMap<String, IntArray>(triLists.size)
    triLists.forEach { (k, v) -> if (v.size > 1) trigrams[k] = v.toIntArray() }
    val bigrams = HashMap<String, IntArray>(biLists.size)
    biLists.forEach { (k, v) -> if (v.size > 1) bigrams[k] = v.toIntArray() }

    return MutashabihatIndex(verses, normWords, trigrams, bigrams, keyToIndex)
  }

  private fun longestCommonContiguousWords(a: List<String>, b: List<String>): Int {
    var best = 0
    var prev = IntArray(b.size + 1)
    var curr = IntArray(b.size + 1)
    for (i in a.indices) {
      val ai = a[i]
      curr.fill(0)
      for (j in b.indices) {
        if (ai == b[j]) {
          val v = prev[j] + 1
          curr[j + 1] = v
          if (v > best) best = v
        }
      }
      val tmp = prev
      prev = curr
      curr = tmp
    }
    return best
  }

  private fun loadEdition(appContext: Context, editionId: String): Map<Int, List<KfgqpcVerse>> {
    val result = HashMap<Int, MutableList<KfgqpcVerse>>(610)
    val flatList = ArrayList<KfgqpcVerse>(6240)
    runCatching {
      appContext.assets.open("kfgqpc/$editionId.qdb").use { raw ->
        DataInputStream(BufferedInputStream(GZIPInputStream(raw), 16384)).use { dis ->
          val count = dis.readUnsignedShort()
          for (i in 0 until count) {
            val page = dis.readUnsignedShort()
            val sura = dis.readUnsignedByte()
            val ayah = dis.readUnsignedShort()
            val lineStart = dis.readUnsignedByte()
            val lineEnd = dis.readUnsignedByte()
            val len = dis.readUnsignedShort()
            val bytes = ByteArray(len)
            dis.readFully(bytes)
            val text = String(bytes, Charsets.UTF_8)
            val verse = KfgqpcVerse(page, sura, ayah, lineStart, lineEnd, text)
            flatList.add(verse)
            val list = result.getOrPut(page) { ArrayList(12) }
            list.add(verse)
          }
        }
      }
    }
    if (flatList.isNotEmpty()) {
      allVersesCache[editionId] = flatList
    }
    return result
  }
}
