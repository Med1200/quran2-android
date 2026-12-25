package com.quran.mobile.feature.qarilist.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.mobile.feature.qarilist.model.QariUiModel
import kotlinx.collections.immutable.ImmutableList

@Composable
fun QariList(
  qaris: ImmutableList<QariUiModel>,
  selectedQariId: Int,
  onQariSelected: ((QariItem) -> Unit),
  modifier: Modifier = Modifier
) {
  val qarisBySection = qaris.groupBy { it.sectionHeader }
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(bottom = 24.dp)
  ) {
    qarisBySection.forEach { (section, sectionQaris) ->
      stickyHeader {
        QariSection(section)
      }

      items(sectionQaris) { qariUiModel ->
        QariRow(qariUiModel.qariItem, selectedQariId == qariUiModel.qariItem.id, onQariSelected)
      }
    }
  }
}
