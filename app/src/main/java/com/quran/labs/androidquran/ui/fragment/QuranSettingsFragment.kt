package com.quran.labs.androidquran.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.quran.data.source.PageProvider
import com.quran.labs.androidquran.QuranApplication
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.data.Constants
import com.quran.labs.androidquran.pageselect.PageSelectActivity
import com.quran.labs.androidquran.ui.TranslationManagerActivity
import com.quran.labs.androidquran.util.QuranUtils
import com.quran.mobile.di.ExtraPreferencesProvider
import com.quran.mobile.feature.downloadmanager.AudioManagerActivity
import dev.zacsweers.metro.Inject

class QuranSettingsFragment : Fragment() {

  @Inject
  lateinit var pageTypes: Map<@JvmSuppressWildcards String, @JvmSuppressWildcards PageProvider>

  @Inject
  lateinit var extraPreferences: Set<@JvmSuppressWildcards ExtraPreferencesProvider>

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    (requireContext().applicationContext as QuranApplication).applicationComponent.inject(this)
  }

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View {
    val ctx = requireContext()
    val prefs = PreferenceManager.getDefaultSharedPreferences(ctx)
    val downloadLabels = resources.getStringArray(R.array.download_amount_preference)
    val downloadValues = resources.getStringArray(R.array.download_amount_preference_values)

    return ComposeView(ctx).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        val isDark = isSystemInDarkTheme()
        val isRtl = QuranUtils.isRtl()
        val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

        var isArabic by remember { mutableStateOf(isCurrentlyArabic()) }
        var preferStreaming by remember {
          mutableStateOf(prefs.getBoolean(Constants.PREF_PREFER_STREAMING, false))
        }
        var downloadAmountValue by remember {
          mutableStateOf(prefs.getString(Constants.PREF_DOWNLOAD_AMOUNT, "1") ?: "1")
        }
        var showDownloadAmountDialog by remember { mutableStateOf(false) }

        val currentDownloadLabel = remember(downloadAmountValue) {
          val idx = downloadValues.indexOf(downloadAmountValue).coerceAtLeast(0)
          downloadLabels.getOrElse(idx) { downloadLabels.firstOrNull() ?: "" }
        }

        QuranTheme {
          CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            val screenBg = if (isDark) Color(0xFF111315) else Color(0xFFF4FAF7)
            val cardBg = if (isDark) Color(0xFF1B1F23) else Color.White
            val cardStroke = if (isDark) Color(0xFF264738) else Color(0xFFDDF3E8)
            val dividerColor = if (isDark) Color(0xFF23382E) else Color(0xFFE8F5EE)
            val sectionColor = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
            val titleColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111827)
            val subtitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
            val badgeBg = if (isDark) Color(0xFF152B21) else Color(0xFFE3F9ED)
            val iconTint = if (isDark) Color(0xFF5EE5A3) else Color(0xFF1FA868)
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            Column(
              modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .padding(bottom = bottomInset + 16.dp)
            ) {
              // 1. Display Settings
              SettingsSectionTitle(
                text = stringResource(R.string.prefs_category_display_settings),
                color = sectionColor
              )
              SettingsCard(cardBg = cardBg, cardStroke = cardStroke) {
                SettingsToggleRow(
                  iconRes = R.drawable.ic_settings_globe,
                  title = stringResource(R.string.prefs_use_arabic_title),
                  subtitle = stringResource(R.string.prefs_use_arabic_summary_on),
                  checked = isArabic,
                  badgeBg = badgeBg,
                  iconTint = iconTint,
                  titleColor = titleColor,
                  subtitleColor = subtitleColor,
                  onCheckedChange = { enabled ->
                    isArabic = enabled
                    val localeList = if (!enabled) {
                      val locales = LocaleListCompat.getDefault()
                      val tags = locales.toLanguageTags().split(",")
                        .filter { it != "ar" && !it.startsWith("ar-") }
                      val tagString = tags.joinToString(",").ifEmpty { "en" }
                      LocaleListCompat.forLanguageTags(tagString)
                    } else {
                      LocaleListCompat.forLanguageTags("ar-EG")
                    }
                    AppCompatDelegate.setApplicationLocales(localeList)
                  }
                )
              }

              // 2. Reading Settings
              if (pageTypes.size >= 2) {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsSectionTitle(
                  text = stringResource(R.string.prefs_category_reading),
                  color = sectionColor
                )
                SettingsCard(cardBg = cardBg, cardStroke = cardStroke) {
                  SettingsNavigationRow(
                    iconRes = R.drawable.ic_settings_mushaf,
                    title = stringResource(R.string.prefs_page_type_title),
                    subtitle = stringResource(R.string.prefs_page_type_summary),
                    badgeBg = badgeBg,
                    iconTint = iconTint,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    onClick = {
                      startActivity(Intent(requireContext(), PageSelectActivity::class.java))
                    }
                  )
                }
              }

              // 3. Translation & Tafsir Settings
              Spacer(modifier = Modifier.height(16.dp))
              SettingsSectionTitle(
                text = stringResource(R.string.prefs_category_translation),
                color = sectionColor
              )
              SettingsCard(cardBg = cardBg, cardStroke = cardStroke) {
                SettingsNavigationRow(
                  iconRes = R.drawable.ic_settings_translation,
                  title = stringResource(R.string.prefs_translations),
                  subtitle = stringResource(R.string.prefs_translations_summary),
                  badgeBg = badgeBg,
                  iconTint = iconTint,
                  titleColor = titleColor,
                  subtitleColor = subtitleColor,
                  onClick = {
                    startActivity(Intent(requireContext(), TranslationManagerActivity::class.java))
                  }
                )
              }

              // 4. Download Options
              Spacer(modifier = Modifier.height(16.dp))
              SettingsSectionTitle(
                text = stringResource(R.string.prefs_category_download),
                color = sectionColor
              )
              SettingsCard(cardBg = cardBg, cardStroke = cardStroke) {
                SettingsToggleRow(
                  iconRes = R.drawable.ic_settings_stream,
                  title = stringResource(R.string.prefs_streaming_title),
                  subtitle = stringResource(R.string.prefs_streaming_summary),
                  checked = preferStreaming,
                  badgeBg = badgeBg,
                  iconTint = iconTint,
                  titleColor = titleColor,
                  subtitleColor = subtitleColor,
                  onCheckedChange = { enabled ->
                    preferStreaming = enabled
                    prefs.edit().putBoolean(Constants.PREF_PREFER_STREAMING, enabled).apply()
                  }
                )

                HorizontalDivider(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  thickness = 1.dp,
                  color = dividerColor
                )

                SettingsNavigationRow(
                  iconRes = R.drawable.ic_settings_download_layers,
                  title = stringResource(R.string.prefs_download_amount_title),
                  subtitle = stringResource(R.string.prefs_download_amount_summary),
                  pillText = currentDownloadLabel,
                  badgeBg = badgeBg,
                  iconTint = iconTint,
                  titleColor = titleColor,
                  subtitleColor = subtitleColor,
                  onClick = { showDownloadAmountDialog = true }
                )

                HorizontalDivider(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  thickness = 1.dp,
                  color = dividerColor
                )

                SettingsNavigationRow(
                  iconRes = R.drawable.ic_settings_audio_manager,
                  title = stringResource(R.string.prefs_audio_manager),
                  subtitle = stringResource(R.string.prefs_audio_manager_summary),
                  badgeBg = badgeBg,
                  iconTint = iconTint,
                  titleColor = titleColor,
                  subtitleColor = subtitleColor,
                  onClick = {
                    startActivity(Intent(requireContext(), AudioManagerActivity::class.java))
                  }
                )
              }
            }

            if (showDownloadAmountDialog) {
              AlertDialog(
                onDismissRequest = { showDownloadAmountDialog = false },
                containerColor = cardBg,
                title = {
                  Text(
                    text = stringResource(R.string.prefs_download_amount_title),
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                  )
                },
                text = {
                  Column {
                    downloadLabels.forEachIndexed { index, label ->
                      val value = downloadValues.getOrNull(index) ?: return@forEachIndexed
                      val selected = value == downloadAmountValue
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .clip(RoundedCornerShape(12.dp))
                          .clickable {
                            downloadAmountValue = value
                            prefs.edit().putString(Constants.PREF_DOWNLOAD_AMOUNT, value).apply()
                            showDownloadAmountDialog = false
                          }
                          .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        RadioButton(
                          selected = selected,
                          onClick = {
                            downloadAmountValue = value
                            prefs.edit().putString(Constants.PREF_DOWNLOAD_AMOUNT, value).apply()
                            showDownloadAmountDialog = false
                          },
                          colors = RadioButtonDefaults.colors(
                            selectedColor = iconTint,
                            unselectedColor = subtitleColor
                          )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text = label,
                          color = titleColor,
                          fontSize = 15.sp,
                          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                      }
                    }
                  }
                },
                confirmButton = {
                  TextButton(onClick = { showDownloadAmountDialog = false }) {
                    Text(
                      text = stringResource(android.R.string.cancel),
                      color = iconTint,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }
              )
            }
          }
        }
      }
    }
  }

  private fun isCurrentlyArabic(): Boolean {
    val locale = QuranUtils.getCurrentLocale()
    return locale.language == "ar"
  }
}

@Composable
private fun SettingsSectionTitle(text: String, color: Color) {
  Text(
    text = text,
    color = color,
    fontSize = 14.sp,
    fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 8.dp)
  )
}

@Composable
private fun SettingsCard(
  cardBg: Color,
  cardStroke: Color,
  content: @Composable () -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = cardBg,
    border = BorderStroke(1.dp, cardStroke),
    shadowElevation = 2.dp
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      content()
    }
  }
}

@Composable
private fun SettingsIconBadge(
  @DrawableRes iconRes: Int,
  badgeBg: Color,
  iconTint: Color
) {
  Box(
    modifier = Modifier
      .size(44.dp)
      .clip(RoundedCornerShape(13.dp))
      .background(badgeBg),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      painter = painterResource(id = iconRes),
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(22.dp)
    )
  }
}

@Composable
private fun SettingsToggleRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  checked: Boolean,
  badgeBg: Color,
  iconTint: Color,
  titleColor: Color,
  subtitleColor: Color,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    SettingsIconBadge(iconRes = iconRes, badgeBg = badgeBg, iconTint = iconTint)
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = titleColor,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = subtitleColor,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = Color(0xFF1FA868),
        checkedBorderColor = Color(0xFF1FA868),
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = Color(0xFFCBD5E1),
        uncheckedBorderColor = Color(0xFFCBD5E1)
      )
    )
  }
}

@Composable
private fun SettingsNavigationRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  pillText: String? = null,
  badgeBg: Color,
  iconTint: Color,
  titleColor: Color,
  subtitleColor: Color,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    SettingsIconBadge(iconRes = iconRes, badgeBg = badgeBg, iconTint = iconTint)
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = titleColor,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = subtitleColor,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
      )
    }
    if (!pillText.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = badgeBg
      ) {
        Text(
          text = pillText,
          color = iconTint,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Icon(
      painter = painterResource(id = R.drawable.ic_settings_chevron),
      contentDescription = null,
      tint = subtitleColor.copy(alpha = 0.7f),
      modifier = Modifier.size(18.dp)
    )
  }
}
