package com.quran.labs.androidquran.view

import android.content.Context
import android.util.AttributeSet
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.toolbar.R as ToolbarR
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.extra.feature.linebyline.kfgqpc.KfgqpcMushafRepository
import com.quran.labs.androidquran.util.QuranUtils

class AyahActionSheetView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0
) : AbstractComposeView(context, attrs, defStyleAttr) {

  data class SimilarVerseItem(
    val page: Int,
    val sura: Int,
    val ayah: Int,
    val suraName: String,
    val badgeText: String,
    val text: String
  )

  data class SheetData(
    val visible: Boolean = false,
    val badgeText: String = "",
    val titleText: String = "",
    val isBookmarked: Boolean = false,
    val isNightMode: Boolean = false,
    val editionId: String = "hafs",
    val similarVerses: List<SimilarVerseItem> = emptyList(),
    val isLoadingSimilar: Boolean = false
  )

  var sheetData by mutableStateOf(SheetData())
  var onDismiss: () -> Unit = {}
  var onActionSelected: (Int) -> Unit = {}
  var onSimilarVerseSelected: (SimilarVerseItem) -> Unit = {}

  @Composable
  override fun Content() {
    val state = sheetData
    val isRtl = QuranUtils.isRtl()
    val isDark = state.isNightMode || isSystemInDarkTheme()

    val sheetBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
    val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
    val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
    val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
    val emerald = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
    val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
    val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val dividerColor = if (isDark) Color(0xFF24302B) else Color(0xFFEEF5F1)
    val handleColor = if (isDark) Color(0xFF2E4A3D) else Color(0xFFC8DDD2)
    val chevronTint = if (isDark) Color(0xFF6B8F7E) else Color(0xFF7AA895)

    var showSimilarList by remember(state.badgeText, state.visible) { mutableStateOf(false) }
    val ctx = LocalContext.current
    val uthmaniFont = remember(state.editionId) {
      KfgqpcMushafRepository.getFontFamily(ctx, state.editionId)
    }

    QuranTheme(useDarkTheme = isDark) {
      CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
      ) {
        AnimatedVisibility(
          visible = state.visible,
          enter = fadeIn(),
          exit = fadeOut()
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color(0x52000000))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
              ) { onDismiss() }
          ) {
            AnimatedVisibility(
              visible = state.visible,
              modifier = Modifier.align(Alignment.BottomCenter),
              enter = slideInVertically { it },
              exit = slideOutVertically { it }
            ) {
              Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = sheetBg,
                tonalElevation = 0.dp,
                shadowElevation = 20.dp,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                  ) { }
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(WindowInsets.navigationBars.asPaddingValues())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 14.dp)
                ) {
                  // Drag handle pill matching Nano Banana mockup
                  Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                  ) {
                    Box(
                      modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(handleColor)
                    )
                  }

                  Spacer(modifier = Modifier.height(12.dp))

                  // Header Row (RTL: Close circle on start/right, Title in middle, Verse badge pill on end/left)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 2.dp)
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .clickable(onClick = onDismiss)
                    ) {
                      Icon(
                        imageVector = QuranIcons.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        tint = emerald,
                        modifier = Modifier.size(19.dp)
                      )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                      text = state.titleText,
                      fontSize = 17.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = titleColor,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = badgeBg
                    ) {
                      Text(
                        text = state.badgeText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = emerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                      )
                    }
                  }

                  Spacer(modifier = Modifier.height(14.dp))

                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(max = 520.dp)
                      .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    // Card 1: Primary Listen / Play Action
                    SheetCard(cardBg = cardBg, cardStroke = cardStroke) {
                      SheetVectorRow(
                        icon = QuranIcons.PlayArrow,
                        label = stringResource(R.string.ayah_sheet_listen),
                        subtitle = stringResource(R.string.ayah_sheet_listen_subtitle),
                        badgeBg = badgeBg,
                        iconTint = emerald,
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        chevronTint = chevronTint,
                        onClick = { onActionSelected(ToolbarR.id.cab_play_from_here) }
                      )
                    }

                    // Card 2: Study & Bookmark Grouped Card (Translation, Tafsir, Bookmark)
                    SheetCard(cardBg = cardBg, cardStroke = cardStroke) {
                      SheetDrawableRow(
                        drawableRes = R.drawable.ic_settings_translation,
                        label = stringResource(R.string.ayah_sheet_translation),
                        badgeBg = badgeBg,
                        iconTint = emerald,
                        titleColor = titleColor,
                        chevronTint = chevronTint,
                        onClick = { onActionSelected(ToolbarR.id.cab_translate_ayah) }
                      )

                      HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = dividerColor
                      )

                      SheetVectorRow(
                        icon = QuranIcons.MenuBook,
                        label = stringResource(R.string.ayah_sheet_tafsir),
                        subtitle = null,
                        badgeBg = badgeBg,
                        iconTint = emerald,
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        chevronTint = chevronTint,
                        onClick = { onActionSelected(ToolbarR.id.cab_translate_ayah) }
                      )

                      HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = dividerColor
                      )

                      SheetDrawableRow(
                        drawableRes = if (state.isBookmarked) {
                          ToolbarR.drawable.ic_favorite
                        } else {
                          ToolbarR.drawable.ic_not_favorite
                        },
                        label = stringResource(
                          if (state.isBookmarked) {
                            R.string.ayah_sheet_bookmark_remove
                          } else {
                            R.string.ayah_sheet_bookmark_add
                          }
                        ),
                        badgeBg = if (state.isBookmarked) emerald else badgeBg,
                        iconTint = if (state.isBookmarked) Color.White else emerald,
                        titleColor = titleColor,
                        chevronTint = chevronTint,
                        onClick = { onActionSelected(ToolbarR.id.cab_bookmark_ayah) }
                      )
                    }

                    // Card 3: Mutashabihat (Similar Verses) with inline live pill & expandable verse list
                    val hasSimilar = state.similarVerses.isNotEmpty()
                    val statusLabel = when {
                      state.isLoadingSimilar -> "..."
                      state.similarVerses.isEmpty() -> stringResource(R.string.ayah_sheet_no_similar_verses)
                      state.similarVerses.size == 1 -> stringResource(R.string.ayah_sheet_similar_verse_single)
                      else -> stringResource(
                        R.string.ayah_sheet_similar_verses_count,
                        QuranUtils.getLocalizedNumber(state.similarVerses.size)
                      )
                    }

                    SheetCard(
                      cardBg = cardBg,
                      cardStroke = cardStroke,
                      modifier = Modifier.animateContentSize()
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                          .fillMaxWidth()
                          .clickable(enabled = hasSimilar) {
                            showSimilarList = !showSimilarList
                          }
                          .padding(horizontal = 14.dp, vertical = 12.dp)
                      ) {
                        Box(
                          contentAlignment = Alignment.Center,
                          modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                        ) {
                          Icon(
                            painter = painterResource(R.drawable.ic_ayah_mutashabihat),
                            contentDescription = null,
                            tint = emerald,
                            modifier = Modifier.size(21.dp)
                          )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                          text = stringResource(R.string.ayah_sheet_mutashabihat),
                          fontSize = 15.5.sp,
                          fontWeight = FontWeight.Bold,
                          color = titleColor
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Surface(
                          shape = RoundedCornerShape(999.dp),
                          color = badgeBg
                        ) {
                          Text(
                            text = statusLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasSimilar) emerald else subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                          )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (hasSimilar) {
                          Icon(
                            imageVector = QuranIcons.ExpandMore,
                            contentDescription = null,
                            tint = chevronTint,
                            modifier = Modifier
                              .size(20.dp)
                              .rotate(if (showSimilarList) 180f else 0f)
                          )
                        }
                      }

                      AnimatedVisibility(
                        visible = hasSimilar && showSimilarList,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                      ) {
                        Column(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                        ) {
                          state.similarVerses.forEachIndexed { index, similar ->
                            HorizontalDivider(
                              modifier = Modifier.padding(horizontal = 14.dp),
                              thickness = 1.dp,
                              color = dividerColor
                            )
                            Column(
                              modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSimilarVerseSelected(similar) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                              Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                              ) {
                                Surface(
                                  shape = RoundedCornerShape(999.dp),
                                  color = badgeBg
                                ) {
                                  Text(
                                    text = similar.badgeText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                  )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                  text = similar.suraName,
                                  fontSize = 13.5.sp,
                                  fontWeight = FontWeight.SemiBold,
                                  color = titleColor,
                                  modifier = Modifier.weight(1f)
                                )
                                Icon(
                                  painter = painterResource(R.drawable.ic_settings_chevron),
                                  contentDescription = null,
                                  tint = chevronTint,
                                  modifier = Modifier.size(16.dp)
                                )
                              }
                              Spacer(modifier = Modifier.height(5.dp))
                              Text(
                                text = similar.text,
                                fontFamily = uthmaniFont,
                                fontSize = 16.sp,
                                lineHeight = 28.sp,
                                color = subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                              )
                            }
                          }
                        }
                      }
                    }

                    // Card 4: Side-by-side Copy & Share Pill Cards matching Nano Banana mockup
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      CompactActionPill(
                        drawableRes = ToolbarR.drawable.ic_copy,
                        label = stringResource(R.string.ayah_sheet_copy),
                        cardBg = cardBg,
                        cardStroke = cardStroke,
                        badgeBg = badgeBg,
                        iconTint = emerald,
                        titleColor = titleColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionSelected(ToolbarR.id.cab_copy_ayah) }
                      )

                      CompactActionPill(
                        drawableRes = ToolbarR.drawable.ic_share,
                        label = stringResource(R.string.ayah_sheet_share),
                        cardBg = cardBg,
                        cardStroke = cardStroke,
                        badgeBg = badgeBg,
                        iconTint = emerald,
                        titleColor = titleColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionSelected(ToolbarR.id.cab_share_ayah_text) }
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
  }
}

@Composable
private fun SheetCard(
  cardBg: Color,
  cardStroke: Color,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = cardBg,
    border = BorderStroke(1.dp, cardStroke),
    shadowElevation = 0.5.dp,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      content()
    }
  }
}

@Composable
private fun SheetVectorRow(
  icon: ImageVector,
  label: String,
  subtitle: String?,
  badgeBg: Color,
  iconTint: Color,
  titleColor: Color,
  subtitleColor: Color,
  chevronTint: Color,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(badgeBg)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp)
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Bold,
        color = titleColor
      )
      if (!subtitle.isNullOrEmpty()) {
        Text(
          text = subtitle,
          fontSize = 12.5.sp,
          color = subtitleColor
        )
      }
    }

    Icon(
      painter = painterResource(R.drawable.ic_settings_chevron),
      contentDescription = null,
      tint = chevronTint,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
private fun SheetDrawableRow(
  drawableRes: Int,
  label: String,
  badgeBg: Color,
  iconTint: Color,
  titleColor: Color,
  chevronTint: Color,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(badgeBg)
    ) {
      Icon(
        painter = painterResource(drawableRes),
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(20.dp)
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Text(
      text = label,
      fontSize = 15.5.sp,
      fontWeight = FontWeight.Bold,
      color = titleColor,
      modifier = Modifier.weight(1f)
    )

    Icon(
      painter = painterResource(R.drawable.ic_settings_chevron),
      contentDescription = null,
      tint = chevronTint,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
private fun CompactActionPill(
  drawableRes: Int,
  label: String,
  cardBg: Color,
  cardStroke: Color,
  badgeBg: Color,
  iconTint: Color,
  titleColor: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = BorderStroke(1.dp, cardStroke),
    shadowElevation = 0.5.dp,
    modifier = modifier
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(badgeBg)
      ) {
        Icon(
          painter = painterResource(drawableRes),
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(18.dp)
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = label,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = titleColor
      )
    }
  }
}
