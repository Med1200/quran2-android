package com.quran.mobile.feature.downloadmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.mobile.feature.downloadmanager.model.DownloadedSheikhUiModel
import kotlinx.collections.immutable.ImmutableList

@Composable
fun ShuyookhList(
  shuyookh: ImmutableList<DownloadedSheikhUiModel>,
  onQariItemClicked: ((QariItem) -> Unit)
) {
  val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 2.dp,
      bottom = bottomInset + 20.dp
    ),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    items(shuyookh, key = { it.qariItem.id }) { item ->
      SheikhDownloadSummary(item, onQariItemClicked)
    }
  }
}
