package com.quran.labs.androidquran.ui

import android.content.IntentFilter
import android.os.Bundle
import android.util.SparseIntArray
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.quran.labs.androidquran.common.ui.core.isAppDarkTheme
import com.quran.labs.androidquran.util.ThemeUtil
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.common.ui.core.modifier.autoMirror
import com.quran.labs.androidquran.dao.translation.TranslationItem
import com.quran.labs.androidquran.database.DatabaseHandler.Companion.clearDatabaseHandlerIfExists
import com.quran.labs.androidquran.presenter.translation.TranslationManagerPresenter
import com.quran.labs.androidquran.service.QuranDownloadService
import com.quran.labs.androidquran.service.util.DefaultDownloadReceiver
import com.quran.labs.androidquran.service.util.DefaultDownloadReceiver.SimpleDownloadListener
import com.quran.labs.androidquran.service.util.QuranDownloadNotifier
import com.quran.labs.androidquran.service.util.ServiceIntentHelper.getDownloadIntent
import com.quran.labs.androidquran.util.QuranFileUtils
import com.quran.labs.androidquran.util.QuranSettings
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.mobile.feature.downloadmanager.R as DownloadR
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

class TranslationManagerActivity : AppCompatActivity(), SimpleDownloadListener {
  private var allItems by mutableStateOf<List<TranslationItem>>(emptyList())
  private var isRefreshing by mutableStateOf(true)
  private var downloadingItemId by mutableStateOf<Int?>(null)
  private var pendingDeleteItem by mutableStateOf<TranslationItem?>(null)

  private var translationPositions: SparseIntArray = SparseIntArray()
  private var downloadingItem: TranslationItem? = null
  private var databaseDirectory: File? = null
  private var downloadReceiver: DefaultDownloadReceiver? = null

  @Inject
  lateinit var presenter: TranslationManagerPresenter

  @Inject
  lateinit var quranFileUtils: QuranFileUtils

  @Inject
  lateinit var quranSettings: QuranSettings

  private val scope = MainScope()

  public override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    (application as QuranApplication).applicationComponent.inject(this)
    databaseDirectory = quranFileUtils.getQuranDatabaseDirectory()

    setContentView(
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
          val isDark = isAppDarkTheme()
          androidx.compose.runtime.SideEffect {
            ThemeUtil.applySystemBarAppearance(this@TranslationManagerActivity, isDark)
          }
          QuranTheme(useDarkTheme = isDark) {
            TranslationManagerScreen(
              allItems = allItems,
              isRefreshing = isRefreshing,
              downloadingItemId = downloadingItemId,
              pendingDeleteItem = pendingDeleteItem,
              isDark = isDark,
              onBack = { finish() },
              onRefresh = { refreshTranslations(true) },
              onDownloadClick = { downloadItem(it) },
              onRequestDelete = { pendingDeleteItem = it },
              onDismissDelete = { pendingDeleteItem = null },
              onConfirmDelete = { item ->
                pendingDeleteItem = null
                performRemoveItem(item)
              }
            )
          }
        }
      }
    )

    refreshTranslations()
  }

  public override fun onStop() {
    val receiver = downloadReceiver
    if (receiver != null) {
      receiver.setListener(null)
      LocalBroadcastManager.getInstance(this)
        .unregisterReceiver(receiver)
      downloadReceiver = null
    }
    super.onStop()
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }

  override fun handleDownloadSuccess() {
    val downloading = downloadingItem
    if (downloading != null) {
      if (downloading.exists()) {
        try {
          val f = File(
            databaseDirectory,
            downloading.translation.fileName + UPGRADING_EXTENSION
          )
          if (f.exists()) {
            f.delete()
          }
        } catch (e: Exception) {
          Timber.d(e, "error removing old database file")
        }
      }

      val sortedItems = allItems.filter { it.exists() }.sortedBy { it.displayOrder }
      val lastDisplayOrder =
        if (sortedItems.isEmpty()) 0 else sortedItems[sortedItems.size - 1].displayOrder
      val (_, _, currentVersion) = downloading.translation
      updateTranslationItem(
        downloading.withLocalVersionAndDisplayOrder(
          currentVersion, lastDisplayOrder + 1
        )
      )

      val settings = QuranSettings.getInstance(this)
      val activeTranslations = settings.activeTranslations
      activeTranslations.add(downloading.translation.fileName)
      settings.activeTranslations = activeTranslations
    }
    this.downloadingItem = null
    this.downloadingItemId = null
    checkUpgradeFlag()
  }

  override fun handleDownloadFailure(errId: Int) {
    val downloading = downloadingItem
    if (downloading != null && downloading.exists()) {
      try {
        val f = File(
          databaseDirectory,
          downloading.translation.fileName + UPGRADING_EXTENSION
        )
        val destFile = File(databaseDirectory, downloading.translation.fileName)
        if (f.exists() && !destFile.exists()) {
          f.renameTo(destFile)
        } else {
          f.delete()
        }
      } catch (e: Exception) {
        Timber.d(e, "error restoring translation after failed download")
      }
    }
    this.downloadingItem = null
    this.downloadingItemId = null
  }

  private fun refreshTranslations(forceDownload: Boolean = false) {
    isRefreshing = true
    presenter.getTranslations(forceDownload)
      .onEach { onTranslationsUpdated(it) }
      .catch { onErrorDownloadTranslations() }
      .launchIn(scope)
  }

  private fun updateTranslationItem(updated: TranslationItem) {
    val id = updated.translation.id
    val allItemsIndex = translationPositions[id, -1]
    if (allItemsIndex >= 0 && allItems.size > allItemsIndex) {
      allItems = allItems.toMutableList().apply {
        removeAt(allItemsIndex)
        add(allItemsIndex, updated)
      }
    }
    scope.launch {
      presenter.updateItem(updated)
    }
  }

  private fun onErrorDownloadTranslations() {
    isRefreshing = false
    Toast.makeText(this, R.string.error_getting_translation_list, Toast.LENGTH_SHORT).show()
  }

  private fun onTranslationsUpdated(items: List<TranslationItem>) {
    isRefreshing = false
    val itemsSparseArray = SparseIntArray(items.size)
    items.forEachIndexed { idx, item ->
      itemsSparseArray.put(item.translation.id, idx)
    }
    translationPositions = itemsSparseArray
    allItems = items
    checkUpgradeFlag()
  }

  private fun checkUpgradeFlag() {
    val needsUpgrade = allItems.any { it.exists() && it.needsUpgrade() }
    if (!needsUpgrade) {
      quranSettings.setHaveUpdatedTranslations(false)
    }
  }

  private fun downloadItem(selectedItem: TranslationItem) {
    if (selectedItem.exists() && !selectedItem.needsUpgrade()) {
      return
    }
    downloadingItem = selectedItem
    downloadingItemId = selectedItem.translation.id
    val (_, _, _, _, _, fileName, url) = selectedItem.translation
    clearDatabaseHandlerIfExists(fileName)
    if (downloadReceiver == null) {
      val receiver = DefaultDownloadReceiver(
        this,
        QuranDownloadService.DOWNLOAD_TYPE_TRANSLATION
      )
      LocalBroadcastManager.getInstance(this).registerReceiver(
        receiver, IntentFilter(
          QuranDownloadNotifier.ProgressIntent.INTENT_NAME
        )
      )
      this.downloadReceiver = receiver
    }
    downloadReceiver!!.setListener(this)

    val destination = databaseDirectory
    Timber.d("downloading %s to %s", url, destination)
    if (selectedItem.exists()) {
      try {
        val f = File(destination, fileName)
        if (f.exists()) {
          val newPath = File(destination, fileName + UPGRADING_EXTENSION)
          if (newPath.exists()) {
            newPath.delete()
          }
          f.renameTo(newPath)
        }
      } catch (e: Exception) {
        Timber.d(e, "error backing database file up")
      }
    }

    val notificationTitle = selectedItem.name()
    val intent = getDownloadIntent(
      this, url,
      destination?.absolutePath ?: "", notificationTitle, TRANSLATION_DOWNLOAD_KEY,
      QuranDownloadService.DOWNLOAD_TYPE_TRANSLATION
    )
    var filename = selectedItem.translation.fileName
    if (url.endsWith("zip")) {
      filename += ".zip"
    }
    intent.putExtra(QuranDownloadService.EXTRA_OUTPUT_FILE_NAME, filename)
    intent.putExtra(QuranDownloadService.EXTRA_SILENT_BACKGROUND, true)
    startService(intent)
  }

  private fun performRemoveItem(selectedItem: TranslationItem) {
    if (removeTranslation(selectedItem.translation.fileName)) {
      val updatedItem = selectedItem.withTranslationRemoved()
      updateTranslationItem(updatedItem)

      val settings = QuranSettings.getInstance(this)
      val activeTranslations = settings.activeTranslations
      activeTranslations.remove(selectedItem.translation.fileName)
      settings.activeTranslations = activeTranslations
      checkUpgradeFlag()
    }
  }

  private fun removeTranslation(fileName: String): Boolean {
    val path = quranFileUtils.getQuranDatabaseDirectory()
    val f = File(path, fileName)
    return f.delete()
  }

  companion object {
    const val TRANSLATION_DOWNLOAD_KEY = "TRANSLATION_DOWNLOAD_KEY"
    private const val UPGRADING_EXTENSION = ".old"
  }
}

@Composable
private fun TranslationManagerScreen(
  allItems: List<TranslationItem>,
  isRefreshing: Boolean,
  downloadingItemId: Int?,
  pendingDeleteItem: TranslationItem?,
  isDark: Boolean,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onDownloadClick: (TranslationItem) -> Unit,
  onRequestDelete: (TranslationItem) -> Unit,
  onDismissDelete: () -> Unit,
  onConfirmDelete: (TranslationItem) -> Unit
) {
  val isRtl = QuranUtils.isRtl()
  val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  val screenBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
  val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
  val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
  val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
  val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
  val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
  val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
  val dividerColor = if (isDark) Color(0xFF24302B) else Color(0xFFEEF5F1)
  val dangerRed = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
  val dangerBg = if (isDark) Color(0xFF2B181A) else Color(0xFFFEECEC)

  var searchQuery by remember { mutableStateOf("") }

  val filteredItems = remember(allItems, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) {
      allItems
    } else {
      allItems.filter { item ->
        item.name().contains(q, ignoreCase = true) ||
          (item.translation.translatorNameLocalized?.contains(q, ignoreCase = true) == true) ||
          (item.translation.translator?.contains(q, ignoreCase = true) == true)
      }
    }
  }

  val downloadedItems = remember(filteredItems) {
    filteredItems.filter { it.exists() }.sortedBy { it.displayOrder }
  }
  val availableItems = remember(filteredItems) {
    filteredItems.filter { !it.exists() }
  }

  val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(screenBg)
        .padding(top = topInset)
    ) {
      // Nano Banana Top Header Bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(badgeBg)
            .clickable(onClick = onBack)
        ) {
          Icon(
            imageVector = QuranIcons.ArrowBack,
            contentDescription = null,
            tint = emerald,
            modifier = Modifier
              .size(20.dp)
              .autoMirror()
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.prefs_translations),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(badgeBg)
            .clickable(enabled = !isRefreshing, onClick = onRefresh)
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(
              color = emerald,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp)
            )
          } else {
            Icon(
              imageVector = QuranIcons.Repeat,
              contentDescription = null,
              tint = emerald,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      // Sleek Pill Search Bar matching Nano Banana mockup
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
                text = if (isRtl) "ابحث في التفاسير والترجمات..." else "Search tafsirs & translations...",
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

      if (isRefreshing && allItems.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = emerald)
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 2.dp,
            bottom = bottomInset + 20.dp
          ),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          if (downloadedItems.isNotEmpty()) {
            item(key = "hdr_downloaded") {
              SectionHeaderRow(
                title = stringResource(R.string.downloaded_translations),
                count = downloadedItems.size,
                emerald = emerald,
                badgeBg = badgeBg
              )
            }

            item(key = "card_downloaded") {
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardStroke),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  downloadedItems.forEachIndexed { idx, item ->
                    TranslationCardRow(
                      item = item,
                      isDownloading = downloadingItemId == item.translation.id,
                      isRtl = isRtl,
                      badgeBg = badgeBg,
                      emerald = emerald,
                      titleColor = titleColor,
                      subtitleColor = subtitleColor,
                      dangerRed = dangerRed,
                      dangerBg = dangerBg,
                      onDownloadClick = { onDownloadClick(item) },
                      onDeleteClick = { onRequestDelete(item) }
                    )
                    if (idx < downloadedItems.lastIndex) {
                      HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = dividerColor
                      )
                    }
                  }
                }
              }
            }
          }

          if (availableItems.isNotEmpty()) {
            item(key = "hdr_available") {
              SectionHeaderRow(
                title = stringResource(R.string.available_translations),
                count = availableItems.size,
                emerald = emerald,
                badgeBg = badgeBg,
                modifier = Modifier.padding(top = if (downloadedItems.isNotEmpty()) 4.dp else 0.dp)
              )
            }

            item(key = "card_available") {
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardStroke),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  availableItems.forEachIndexed { idx, item ->
                    TranslationCardRow(
                      item = item,
                      isDownloading = downloadingItemId == item.translation.id,
                      isRtl = isRtl,
                      badgeBg = badgeBg,
                      emerald = emerald,
                      titleColor = titleColor,
                      subtitleColor = subtitleColor,
                      dangerRed = dangerRed,
                      dangerBg = dangerBg,
                      onDownloadClick = { onDownloadClick(item) },
                      onDeleteClick = { onRequestDelete(item) }
                    )
                    if (idx < availableItems.lastIndex) {
                      HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = dividerColor
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    if (pendingDeleteItem != null) {
      Dialog(onDismissRequest = onDismissDelete) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = screenBg,
          border = BorderStroke(1.dp, cardStroke),
          shadowElevation = 12.dp,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp)
          ) {
            Text(
              text = stringResource(R.string.remove_dlg_title),
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = titleColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = String.format(
                stringResource(R.string.remove_dlg_msg),
                pendingDeleteItem.name()
              ),
              fontSize = 14.sp,
              lineHeight = 22.sp,
              color = subtitleColor
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              TextButton(
                onClick = onDismissDelete,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(999.dp))
                  .background(badgeBg)
              ) {
                Text(
                  text = stringResource(com.quran.mobile.common.ui.core.R.string.cancel),
                  color = emerald,
                  fontWeight = FontWeight.Bold
                )
              }
              Button(
                onClick = { onConfirmDelete(pendingDeleteItem) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = dangerRed,
                  contentColor = Color.White
                ),
                modifier = Modifier.weight(1f)
              ) {
                Text(
                  text = stringResource(com.quran.mobile.common.ui.core.R.string.remove_button),
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeaderRow(
  title: String,
  count: Int,
  emerald: Color,
  badgeBg: Color,
  modifier: Modifier = Modifier
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp)
  ) {
    Text(
      text = title,
      color = emerald,
      fontSize = 14.5.sp,
      fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.width(8.dp))
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = badgeBg
    ) {
      Text(
        text = QuranUtils.getLocalizedNumber(count),
        color = emerald,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
      )
    }
  }
}

@Composable
private fun TranslationCardRow(
  item: TranslationItem,
  isDownloading: Boolean,
  isRtl: Boolean,
  badgeBg: Color,
  emerald: Color,
  titleColor: Color,
  subtitleColor: Color,
  dangerRed: Color,
  dangerBg: Color,
  onDownloadClick: () -> Unit,
  onDeleteClick: () -> Unit
) {
  val subtitle = when {
    item.exists() && item.needsUpgrade() -> stringResource(R.string.update_available)
    !item.translation.translatorNameLocalized.isNullOrBlank() -> item.translation.translatorNameLocalized!!
    !item.translation.translator.isNullOrBlank() -> item.translation.translator!!
    else -> ""
  }
  val isTafsir = item.name().contains("تفسير") ||
    item.name().contains("tafs", ignoreCase = true) ||
    subtitle.contains("تفسير")

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = !isDownloading) {
        if (!item.exists() || item.needsUpgrade()) {
          onDownloadClick()
        }
      }
      .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(badgeBg)
    ) {
      if (isTafsir) {
        Icon(
          imageVector = QuranIcons.MenuBook,
          contentDescription = null,
          tint = emerald,
          modifier = Modifier.size(21.dp)
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.ic_settings_translation),
          contentDescription = null,
          tint = emerald,
          modifier = Modifier.size(21.dp)
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.name(),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = titleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      if (subtitle.isNotEmpty()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          fontSize = 12.5.sp,
          color = if (item.exists() && item.needsUpgrade()) emerald else subtitleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Spacer(modifier = Modifier.width(10.dp))

    when {
      isDownloading -> {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(badgeBg)
        ) {
          CircularProgressIndicator(
            color = emerald,
            strokeWidth = 2.2.dp,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      item.exists() && item.needsUpgrade() -> {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = emerald,
          modifier = Modifier.clickable(onClick = onDownloadClick)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          ) {
            Icon(
              painter = painterResource(DownloadR.drawable.ic_download),
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (isRtl) "تحديث" else "Update",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      item.exists() -> {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = badgeBg
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
              Icon(
                imageVector = QuranIcons.Check,
                contentDescription = null,
                tint = emerald,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (isRtl) "محمّل" else "Saved",
                color = emerald,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(dangerBg)
              .clickable(onClick = onDeleteClick)
          ) {
            Icon(
              imageVector = QuranIcons.Close,
              contentDescription = null,
              tint = dangerRed,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      else -> {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = badgeBg,
          modifier = Modifier.clickable(onClick = onDownloadClick)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
          ) {
            Icon(
              painter = painterResource(DownloadR.drawable.ic_download),
              contentDescription = null,
              tint = emerald,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (isRtl) "تحميل" else "Get",
              color = emerald,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}
