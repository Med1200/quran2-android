package com.quran.mobile.feature.audiobar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.audiobar.state.AudioBarState
import com.quran.mobile.feature.audiobar.state.AudioBarUiEvent

@Composable
internal fun StoppedAudioBar(
  state: AudioBarState.Stopped,
  eventSink: (AudioBarUiEvent.StoppedPlaybackEvent) -> Unit,
  modifier: Modifier = Modifier,
  onToggleReadingMode: () -> Unit = {},
  onToggleNightMode: () -> Unit = {}
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
      verticalAlignment = Alignment.Bottom,
      modifier = modifier.fillMaxWidth()
    ) {
      // Bottom-left white circular quick control: [⌃] (plus optional Mic if enabled)
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        FloatingCircleIconButton(
          icon = QuranIcons.ExpandMore,
          rotateDegrees = 180f,
          onClick = { eventSink(AudioBarUiEvent.StoppedPlaybackEvent.ChangeQari) }
        )

        if (state.enableRecording) {
          FloatingCircleIconButton(
            icon = QuranIcons.Mic,
            onClick = { eventSink(AudioBarUiEvent.StoppedPlaybackEvent.Record) }
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f))

      // Bottom-right glowing Mint-Emerald circular Play FAB matching f_00_00.png
      GlowingMintFab(
        icon = QuranIcons.PlayArrow,
        onClick = { eventSink(AudioBarUiEvent.StoppedPlaybackEvent.Play) }
      )
    }
  }
}

@Composable
internal fun FloatingCircleIconButton(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  rotateDegrees: Float = 0f
) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 5.dp,
    tonalElevation = 0.dp,
    modifier = modifier.size(42.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .clip(CircleShape)
        .clickable(onClick = onClick)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
          .size(21.dp)
          .rotate(rotateDegrees)
      )
    }
  }
}

@Composable
internal fun GlowingMintFab(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier.size(60.dp)
  ) {
    // Soft glowing mint-emerald outer halo
    Canvas(modifier = Modifier.size(60.dp)) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0x886CE5A8),
            Color(0x386CE5A8),
            Color(0x006CE5A8)
          )
        ),
        radius = size.minDimension / 2f
      )
    }

    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(
          brush = Brush.linearGradient(
            colors = listOf(
              Color(0xFF7CEEAD),
              Color(0xFF5EE29E)
            )
          )
        )
        .clickable(onClick = onClick)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(24.dp)
      )
    }
  }
}

@Preview
@Composable
private fun StoppedAudioBarPreview() {
  QuranTheme {
    StoppedAudioBar(
      state = AudioBarState.Stopped(
        qariNameResource = com.quran.labs.androidquran.common.audio.R.string.qari_dussary,
        enableRecording = false
      ),
      eventSink = {}
    )
  }
}
