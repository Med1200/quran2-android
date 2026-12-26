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

/**
 * Loads and caches all 8 official KFGQPC Qira'at Mushaf datasets (.bin.gz)
 * and Sheikh Uthman Taha TTF fonts from assets/kfgqpc/ completely offline.
 */
object KfgqpcMushafRepository {
  private val pagesCache = ConcurrentHashMap<String, Map<Int, List<KfgqpcVerse>>>()
  private val typefaceCache = ConcurrentHashMap<String, Typeface>()
  private val fontFamilyCache = ConcurrentHashMap<String, FontFamily>()
  private var suraTitleTypeface: Typeface? = null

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

  fun getSuraTitleFontFamily(context: Context): FontFamily? {
    val tf = suraTitleTypeface ?: runCatching {
      Typeface.createFromAsset(context.applicationContext.assets, "quran_titles.ttf").also {
        suraTitleTypeface = it
      }
    }.getOrNull()
    return tf?.let { FontFamily(it) }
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

  private fun loadEdition(appContext: Context, editionId: String): Map<Int, List<KfgqpcVerse>> {
    val result = HashMap<Int, MutableList<KfgqpcVerse>>(610)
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
            val list = result.getOrPut(page) { ArrayList(12) }
            list.add(KfgqpcVerse(page, sura, ayah, lineStart, lineEnd, text))
          }
        }
      }
    }
    return result
  }
}
