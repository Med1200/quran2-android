package com.quran.mobile.feature.audiobar

import android.content.Context
import android.util.AttributeSet
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.unit.dp
import app.cash.molecule.RecompositionMode
import app.cash.molecule.launchMolecule
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.audiobar.presenter.AudioBarPresenter
import com.quran.mobile.feature.audiobar.state.AudioBarState
import com.quran.mobile.feature.audiobar.ui.AudioBar
import dev.zacsweers.metro.Inject

class AudioBarWrapper @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0
) : AbstractComposeView(context, attrs, defStyleAttr) {

  @Inject
  lateinit var audioBarPresenter: AudioBarPresenter

  var onToggleReadingMode: () -> Unit = {}
  var onToggleNightMode: () -> Unit = {}

  init {
    (context as? AudioBarInjector)?.inject(this)
  }

  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  override fun Content() {
    QuranTheme {
      val scope = rememberCoroutineScope()
      val flow = remember {
        scope.launchMolecule(mode = RecompositionMode.ContextClock) {
          audioBarPresenter.audioBarPresenter()
        }
      }
      val eventListeners = remember(audioBarPresenter) { audioBarPresenter.eventListeners() }
      val currentState = flow.collectAsState().value
      val insetsPadding = WindowInsets.navigationBarsIgnoringVisibility.add(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal.plus(WindowInsetsSides.Bottom))
        .asPaddingValues()

      val isFloatingOverlay = currentState is AudioBarState.Stopped
      if (isFloatingOverlay) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(insetsPadding)
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 2.dp)
        ) {
          AudioBar(
            audioBarState = currentState,
            eventListeners = eventListeners,
            onToggleReadingMode = onToggleReadingMode,
            onToggleNightMode = onToggleNightMode,
            modifier = Modifier.fillMaxWidth()
          )
        }
      } else {
        Surface(
          shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.97f),
          shadowElevation = 8.dp,
          tonalElevation = 0.dp,
          modifier = Modifier.fillMaxWidth()
        ) {
          AudioBar(
            audioBarState = currentState,
            eventListeners = eventListeners,
            onToggleReadingMode = onToggleReadingMode,
            onToggleNightMode = onToggleNightMode,
            modifier = Modifier
              .fillMaxWidth()
              .padding(insetsPadding)
              .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 3.dp)
          )
        }
      }
    }
  }
}
