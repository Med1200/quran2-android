package com.quran.labs.androidquran.view

import android.content.Context
import android.util.AttributeSet
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.toolbar.R as ToolbarR
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme

class AyahActionSheetView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0
) : AbstractComposeView(context, attrs, defStyleAttr) {

  data class SheetData(
    val visible: Boolean = false,
    val badgeText: String = "",
    val titleText: String = "",
    val isBookmarked: Boolean = false
  )

  var sheetData by mutableStateOf(SheetData())
  var onDismiss: () -> Unit = {}
  var onActionSelected: (Int) -> Unit = {}

  @Composable
  override fun Content() {
    val state = sheetData
    QuranTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        AnimatedVisibility(
          visible = state.visible,
          enter = fadeIn(),
          exit = fadeOut()
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color(0x4D000000))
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
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 16.dp,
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
                ) {
                  // Header row matching f_01_17.png: [2:62]  - الآية 62 البقرة          ✕
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 10.dp)
                  ) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = Color.Transparent,
                      border = BorderStroke(1.dp, Color(0xFFD1D5DB))
                    ) {
                      Text(
                        text = state.badgeText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                      )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                      text = state.titleText,
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                      onClick = onDismiss,
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(
                        imageVector = QuranIcons.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        tint = Color(0xFF9CA3AF)
                      )
                    }
                  }

                  HorizontalDivider(color = Color(0xFFECEEEF), thickness = 1.dp)

                  SheetVectorRow(
                    icon = QuranIcons.PlayArrow,
                    label = stringResource(ToolbarR.string.play_from_here),
                    onClick = { onActionSelected(ToolbarR.id.cab_play_from_here) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetDrawableRow(
                    drawableRes = ToolbarR.drawable.ic_translation,
                    iconTint = Color(0xFF9CA3AF),
                    label = stringResource(R.string.menu_translation),
                    onClick = { onActionSelected(ToolbarR.id.cab_translate_ayah) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetVectorRow(
                    icon = QuranIcons.MenuBook,
                    label = stringResource(R.string.ayah_sheet_tafsir),
                    onClick = { onActionSelected(ToolbarR.id.cab_translate_ayah) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetDrawableRow(
                    drawableRes = if (state.isBookmarked) ToolbarR.drawable.ic_favorite else ToolbarR.drawable.ic_not_favorite,
                    iconTint = if (state.isBookmarked) Color(0xFF28C77E) else Color(0xFF9CA3AF),
                    label = stringResource(ToolbarR.string.bookmark_ayah),
                    onClick = { onActionSelected(ToolbarR.id.cab_bookmark_ayah) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetDrawableRow(
                    drawableRes = ToolbarR.drawable.ic_tag,
                    iconTint = Color(0xFF9CA3AF),
                    label = stringResource(ToolbarR.string.tag_ayah),
                    onClick = { onActionSelected(ToolbarR.id.cab_tag_ayah) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetDrawableRow(
                    drawableRes = ToolbarR.drawable.ic_copy,
                    iconTint = Color(0xFF9CA3AF),
                    label = stringResource(ToolbarR.string.copy_ayah),
                    onClick = { onActionSelected(ToolbarR.id.cab_copy_ayah) }
                  )
                  HorizontalDivider(color = Color(0xFFF1F2F4), thickness = 1.dp)

                  SheetDrawableRow(
                    drawableRes = ToolbarR.drawable.ic_share,
                    iconTint = Color(0xFF9CA3AF),
                    label = stringResource(ToolbarR.string.share_ayah_text),
                    onClick = { onActionSelected(ToolbarR.id.cab_share_ayah_text) }
                  )

                  Spacer(modifier = Modifier.height(6.dp))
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
private fun SheetVectorRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Start,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = Color(0xFF9CA3AF),
      modifier = Modifier.size(22.dp)
    )
    Spacer(modifier = Modifier.width(14.dp))
    Text(
      text = label,
      fontSize = 15.5.sp,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun SheetDrawableRow(
  drawableRes: Int,
  iconTint: Color,
  label: String,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Start,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp)
  ) {
    Icon(
      painter = painterResource(drawableRes),
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp)
    )
    Spacer(modifier = Modifier.width(14.dp))
    Text(
      text = label,
      fontSize = 15.5.sp,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}
