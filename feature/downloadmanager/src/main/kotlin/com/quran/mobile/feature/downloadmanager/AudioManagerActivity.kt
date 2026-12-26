package com.quran.mobile.feature.downloadmanager

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.mobile.di.QuranApplicationComponentProvider
import com.quran.mobile.feature.downloadmanager.di.DownloadManagerComponentInterface
import com.quran.mobile.feature.downloadmanager.presenter.AudioManagerPresenter
import com.quran.mobile.feature.downloadmanager.ui.LoadingIndicator
import com.quran.mobile.feature.downloadmanager.ui.ShuyookhList
import com.quran.mobile.feature.downloadmanager.ui.common.DownloadManagerToolbar
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.util.Locale

class AudioManagerActivity : ComponentActivity() {

  @Inject
  lateinit var audioManagerPresenter: AudioManagerPresenter

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val injector = (application as? QuranApplicationComponentProvider)
      ?.provideQuranApplicationComponent() as? DownloadManagerComponentInterface
    injector?.downloadManagerComponentFactory()?.generate()?.inject(this)

    val downloadedShuyookhFlow =
      audioManagerPresenter.downloadedShuyookh { QariItem.fromQari(this, it) }

    enableEdgeToEdge()

    setContent {
      val downloadedShuyookhState = downloadedShuyookhFlow.collectAsState(persistentListOf())
      val isDark = isAppDarkTheme()
      SideEffect {
        WindowInsetsControllerCompat(window, window.decorView).apply {
          isAppearanceLightStatusBars = !isDark
          isAppearanceLightNavigationBars = !isDark
        }
      }
      val isArabic = Locale.getDefault().language == "ar"
      val screenBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
      val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
      val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
      val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
      val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
      val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

      var searchQuery by remember { mutableStateOf("") }

      QuranTheme(useDarkTheme = isDark) {
        Column(
          modifier = Modifier
            .background(screenBg)
            .fillMaxSize()
            .windowInsetsPadding(
              WindowInsets.systemBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)
            )
        ) {
          DownloadManagerToolbar(
            title = stringResource(R.string.audio_manager),
            onBackPressed = { finish() }
          )

          // Sleek Nano Banana Search Pill
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardStroke),
            shadowElevation = 1.dp,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .padding(bottom = 12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
              Icon(
                imageVector = QuranIcons.Search,
                contentDescription = null,
                tint = emerald,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = if (isArabic) "ابحث عن قارئ..." else "Search reciters...",
                    color = subtitleColor,
                    fontSize = 14.sp
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  singleLine = true,
                  textStyle = TextStyle(
                    color = titleColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                  ),
                  cursorBrush = SolidColor(emerald),
                  modifier = Modifier.fillMaxWidth()
                )
              }
              if (searchQuery.isNotEmpty()) {
                Icon(
                  imageVector = QuranIcons.Close,
                  contentDescription = null,
                  tint = subtitleColor,
                  modifier = Modifier
                    .size(18.dp)
                    .clickable { searchQuery = "" }
                )
              }
            }
          }

          val shuyookhDownloadInfo = downloadedShuyookhState.value
          if (shuyookhDownloadInfo.isEmpty()) {
            LoadingIndicator()
          } else {
            val filtered = remember(shuyookhDownloadInfo, searchQuery) {
              val q = searchQuery.trim()
              if (q.isEmpty()) {
                shuyookhDownloadInfo
              } else {
                shuyookhDownloadInfo
                  .filter { it.qariItem.name.contains(q, ignoreCase = true) }
                  .toImmutableList()
              }
            }
            ShuyookhList(shuyookh = filtered, onQariItemClicked = ::onQariClicked)
          }
        }
      }
    }
  }

  private fun onQariClicked(item: QariItem) {
    val intent = Intent(this, SheikhAudioDownloadsActivity::class.java).apply {
      putExtra(SheikhAudioDownloadsActivity.EXTRA_QARI_ID, item.id)
    }
    startActivity(intent)
  }
}
