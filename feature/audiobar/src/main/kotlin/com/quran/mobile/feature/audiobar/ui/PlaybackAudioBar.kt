package com.quran.mobile.feature.audiobar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.audiobar.state.AudioBarState
import com.quran.mobile.feature.audiobar.state.AudioBarUiEvent

@Composable
internal fun PlayingAudioBar(
  state: AudioBarState.Playing,
  eventSink: (AudioBarUiEvent.CommonPlaybackEvent) -> Unit,
  playbackEventSink: (AudioBarUiEvent.PlayingPlaybackEvent) -> Unit,
  modifier: Modifier = Modifier,
  onToggleReadingMode: () -> Unit = {},
  onToggleNightMode: () -> Unit = {}
) {
  ActivePlaybackDock(
    state = state,
    sink = eventSink,
    fabIcon = QuranIcons.Pause,
    onFabClick = { playbackEventSink(AudioBarUiEvent.PlayingPlaybackEvent.Pause) },
    onToggleReadingMode = onToggleReadingMode,
    onToggleNightMode = onToggleNightMode,
    modifier = modifier
  )
}

@Composable
internal fun PausedAudioBar(
  state: AudioBarState.Paused,
  eventSink: (AudioBarUiEvent.CommonPlaybackEvent) -> Unit,
  pausedEventSink: (AudioBarUiEvent.PausedPlaybackEvent) -> Unit,
  modifier: Modifier = Modifier,
  onToggleReadingMode: () -> Unit = {},
  onToggleNightMode: () -> Unit = {}
) {
  ActivePlaybackDock(
    state = state,
    sink = eventSink,
    fabIcon = QuranIcons.PlayArrow,
    onFabClick = { pausedEventSink(AudioBarUiEvent.PausedPlaybackEvent.Play) },
    onToggleReadingMode = onToggleReadingMode,
    onToggleNightMode = onToggleNightMode,
    modifier = modifier
  )
}

@Composable
private fun ActivePlaybackDock(
  state: AudioBarState.ActivePlayback,
  sink: (AudioBarUiEvent.CommonPlaybackEvent) -> Unit,
  fabIcon: ImageVector,
  onFabClick: () -> Unit,
  onToggleReadingMode: () -> Unit,
  onToggleNightMode: () -> Unit,
  modifier: Modifier = Modifier
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.weight(1f)
      ) {
        // Equalizer bars + Qari name row matching exact_01_23.png
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { sink(AudioBarUiEvent.CommonPlaybackEvent.ChangeQari) }
            .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
          // Mint-green mini equalizer bars
          Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
          ) {
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(Color(0xFF4ADE80))
            )
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(13.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(Color(0xFF4ADE80))
            )
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(Color(0xFF4ADE80))
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          Text(
            text = stringResource(state.qariNameResource),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Pill controls row matching exact_01_23.png: [⌃] [ 1x  (■) ] [📖] [👁‍🗨]
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FloatingCircleIconButton(
            icon = QuranIcons.ExpandMore,
            rotateDegrees = 180f,
            onClick = { sink(AudioBarUiEvent.CommonPlaybackEvent.ShowSettings) }
          )

          // White capsule holding speed toggle + dark circular Stop button
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 5.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.height(42.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 12.dp, end = 5.dp)
            ) {
              val nextSpeed = SPEED_VALUES[(SPEED_VALUES.indexOf(state.speed) + 1) % SPEED_VALUES.size]
              val speedLabel = if (state.speed % 1f == 0f) {
                "${state.speed.toInt()}X"
              } else {
                "${state.speed}X"
              }
              Text(
                text = speedLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { sink(AudioBarUiEvent.CommonPlaybackEvent.SetSpeed(nextSpeed)) }
                  .padding(horizontal = 6.dp, vertical = 4.dp)
              )

              Spacer(modifier = Modifier.width(8.dp))

              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF111827))
                  .clickable { sink(AudioBarUiEvent.CommonPlaybackEvent.Stop) }
              ) {
                Box(
                  modifier = Modifier
                    .size(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
                )
              }
            }
          }

          FloatingCircleIconButton(
            icon = QuranIcons.MenuBook,
            onClick = onToggleReadingMode
          )

          FloatingEyeToggleButton(onClick = onToggleNightMode)
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      // Glowing Mint-Emerald Pause / Play FAB on the right
      GlowingMintFab(
        icon = fabIcon,
        onClick = onFabClick
      )
    }
  }
}

private val SPEED_VALUES = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f)

@Preview
@Composable
private fun PlayingAudioBarPreview() {
  QuranTheme {
    PlayingAudioBar(
      state = AudioBarState.Playing(
        repeat = 0,
        speed = 1.0f
      ),
      eventSink = {},
      playbackEventSink = {}
    )
  }
}

@Preview
@Composable
private fun PausedAudioBarPreview() {
  QuranTheme {
    PausedAudioBar(
      state = AudioBarState.Paused(
        repeat = 1,
        speed = 0.5f
      ),
      eventSink = {},
      pausedEventSink = {}
    )
  }
}
