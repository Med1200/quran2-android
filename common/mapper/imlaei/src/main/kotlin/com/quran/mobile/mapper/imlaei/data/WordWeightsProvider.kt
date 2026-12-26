package com.quran.mobile.mapper.imlaei.data

import android.content.Context
import android.util.SparseArray
import com.quran.data.di.AppScope
import com.quran.mobile.di.qualifier.ApplicationContext
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.BufferedInputStream
import java.io.DataInputStream

/**
 * Loads precomputed per-word visual calligraphic width weights for all 6,236 ayahs
 * from bundled assets/word_weights.bin (~106 KB) to power accurate word-by-word
 * Mushaf segmentation and recitation timing fallback.
 */
@SingleIn(AppScope::class)
class WordWeightsProvider @Inject constructor(
  @param:ApplicationContext private val appContext: Context
) {
  @Volatile
  private var weightsMap: SparseArray<IntArray>? = null

  private fun ensureLoaded(): SparseArray<IntArray> {
    weightsMap?.let { return it }
    synchronized(this) {
      weightsMap?.let { return it }
      val map = SparseArray<IntArray>(6240)
      runCatching {
        appContext.assets.open("word_weights.bin").use { raw ->
          DataInputStream(BufferedInputStream(raw, 16384)).use { dis ->
            val count = dis.readUnsignedShort()
            for (i in 0 until count) {
              val sura = dis.readUnsignedByte()
              val ayah = dis.readUnsignedShort()
              val nWords = dis.readUnsignedShort()
              val arr = IntArray(nWords)
              for (w in 0 until nWords) {
                arr[w] = dis.readUnsignedByte().coerceAtLeast(8)
              }
              map.put(sura * 1000 + ayah, arr)
            }
          }
        }
      }
      weightsMap = map
      return map
    }
  }

  @Volatile
  private var allahSpansMap: SparseArray<FloatArray>? = null

  private fun ensureAllahLoaded(): SparseArray<FloatArray> {
    allahSpansMap?.let { return it }
    synchronized(this) {
      allahSpansMap?.let { return it }
      val map = SparseArray<FloatArray>(1850)
      runCatching {
        appContext.assets.open("allah_words.bin").use { raw ->
          DataInputStream(BufferedInputStream(raw, 8192)).use { dis ->
            val count = dis.readUnsignedShort()
            for (i in 0 until count) {
              val sura = dis.readUnsignedByte()
              val ayah = dis.readUnsignedShort()
              val nSpans = dis.readUnsignedByte()
              val arr = FloatArray(nSpans * 2)
              for (s in 0 until nSpans) {
                arr[s * 2] = dis.readUnsignedShort() / 65535f
                arr[s * 2 + 1] = dis.readUnsignedShort() / 65535f
              }
              map.put(sura * 1000 + ayah, arr)
            }
          }
        }
      }
      allahSpansMap = map
      return map
    }
  }

  fun weightsForAyah(sura: Int, ayah: Int): IntArray? {
    return ensureLoaded().get(sura * 1000 + ayah)
  }

  fun allahSpansForAyah(sura: Int, ayah: Int): FloatArray? {
    return ensureAllahLoaded().get(sura * 1000 + ayah)
  }
}
