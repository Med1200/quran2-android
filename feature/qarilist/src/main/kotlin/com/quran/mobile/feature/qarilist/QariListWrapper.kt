package com.quran.mobile.feature.qarilist

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.data.model.SuraAyah
import com.quran.labs.androidquran.common.audio.model.QariItem
import com.quran.labs.androidquran.common.audio.repository.CurrentQariManager
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.qarilist.di.QariListWrapperInjector
import com.quran.mobile.feature.qarilist.presenter.QariListPresenter
import com.quran.mobile.feature.qarilist.ui.QariList
import dev.zacsweers.metro.Inject
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class QariListWrapper(
  context: Context,
  private val startAyah: SuraAyah,
  private val endAyah: SuraAyah,
) : FrameLayout(context) {

  @Inject
  lateinit var qariListPresenter: QariListPresenter

  @Inject
  lateinit var currentQariManager: CurrentQariManager

  init {
    (context as? QariListWrapperInjector)?.injectQariListWrapper(this)

    val composeView = ComposeView(context).apply {
      setContent {
        val isArabicOrRtl = remember {
          val cfgDir = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
          val lang = java.util.Locale.getDefault().language
          cfgDir || lang == "ar" || lang == "fa" || lang == "ur"
        }
        QuranTheme {
          androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
              if (isArabicOrRtl) androidx.compose.ui.unit.LayoutDirection.Rtl
              else androidx.compose.ui.unit.LayoutDirection.Ltr
          ) {
            QariListBottomSheet()
          }
        }
      }
    }
    addView(composeView, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
  }

  @Composable
  fun QariListBottomSheet() {
    val state = rememberBottomSheetScaffoldState(
      bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.Hidden,
        skipHiddenState = false
      )
    )
    val qariListFlow =
      qariListPresenter.qariList(startAyah, endAyah) { QariItem.fromQari(context, it) }
    val qariListState = qariListFlow.collectAsState(persistentListOf())
    val currentQariFlow = currentQariManager.flow()
    val currentQariState = currentQariFlow.collectAsState(null)

    val coroutineScope: CoroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val closeDialog = {
      focusManager.clearFocus()
      coroutineScope.launch {
        state.bottomSheetState.hide()
      }
    }

    val onQariSelected = { qari: QariItem ->
      closeDialog()
      currentQariManager.setCurrentQari(qari.id)
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredQaris by remember(qariListState.value) {
      derivedStateOf {
        val query = searchQuery
        if (query.isBlank()) {
          qariListState.value
        } else {
          qariListState.value
            .filter { it.qariItem.name.contains(query, ignoreCase = true) }
            .toImmutableList()
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .displayCutoutPadding()
    ) {
      val isDark = com.quran.labs.androidquran.common.ui.core.isAppDarkTheme()
      val sheetBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
      val searchBg = if (isDark) Color(0xFF1B1F23) else Color.White
      val searchBorder = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
      val accentEmerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
      val backBadgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
      val handleColor = if (isDark) Color(0xFF2E4A3D) else Color(0xFFC8DDD2)

      BottomSheetScaffold(
        scaffoldState = state,
        sheetPeekHeight = 0.dp,
        sheetDragHandle = null,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.Transparent,
        sheetContainerColor = sheetBg,
        sheetContentColor = MaterialTheme.colorScheme.contentColorFor(MaterialTheme.colorScheme.background),
        sheetContent = {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .imePadding()
          ) {
            // Centered pill drag handle
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 2.dp),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(width = 40.dp, height = 4.dp)
                  .clip(CircleShape)
                  .background(handleColor)
              )
            }

            // Header row: circular soft-mint back button + bold title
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
                  .background(backBadgeBg)
                  .clickable { closeDialog() }
              ) {
                Icon(
                  imageVector = QuranIcons.ArrowBack,
                  contentDescription = stringResource(R.string.qarilist_dismiss),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp)
                )
              }

              Spacer(modifier = Modifier.width(12.dp))

              Text(
                text = stringResource(R.string.qarilist_select_qari),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            // Pill white search bar with soft-mint border matching Nano Banana mockup
            androidx.compose.material3.Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
              shape = RoundedCornerShape(26.dp),
              color = searchBg,
              border = androidx.compose.foundation.BorderStroke(1.dp, searchBorder),
              shadowElevation = 2.dp
            ) {
              TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  disabledContainerColor = Color.Transparent,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                  disabledIndicatorColor = Color.Transparent
                ),
                placeholder = {
                  Text(
                    text = stringResource(R.string.qarilist_search_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = QuranIcons.Search,
                    contentDescription = null,
                    tint = accentEmerald
                  )
                },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                      Icon(
                        imageVector = QuranIcons.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                },
                singleLine = true
              )
            }

            QariList(
              filteredQaris,
              selectedQariId = currentQariState.value?.id ?: -1,
              onQariSelected = onQariSelected,
              modifier = Modifier.weight(1f)
            )
          }
        }
      ) {
        val hasExpanded = remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
          delay(50)
          state.bottomSheetState.expand()
          hasExpanded.value = true
        }

        if (hasExpanded.value && state.bottomSheetState.currentValue == SheetValue.PartiallyExpanded) {
          closeDialog()
        }
      }
    }
  }
}
