package com.example.ui.settings

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.WatermarkCardStyle
import com.example.domain.model.WatermarkFontSize
import com.example.domain.model.WatermarkPosition
import com.example.domain.model.WatermarkTemplate
import com.example.engine.WatermarkPayload
import com.example.ui.components.WatermarkOverlayPreview
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val wm = prefs.watermarkConfig

    val samplePayload = WatermarkPayload(
        dateTimeText = "30-11-2026 09:45:12 AM IST",
        addressText = "District Hospital Campus, Civil Lines, Robertsganj, Sonbhadra, UP 231216",
        coordinatesText = "24.691482° N, 83.068419° E",
        accuracyText = "±8m",
        mapsUrlText = "maps.google.com/?q=24.691482,83.068419",
        customNote = "Field Inspection Site A"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Watermark Studio Preview
                Text(
                    text = stringResource(R.string.watermark_studio_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1F3B31),
                                    Color(0xFF335C67),
                                    Color(0xFF283618)
                                )
                            )
                        )
                        .padding(12.dp)
                        .testTag("settings_watermark_preview")
                ) {
                    WatermarkOverlayPreview(
                        payload = samplePayload,
                        config = wm,
                        modifier = Modifier.align(
                            if (wm.position == WatermarkPosition.TOP) {
                                Alignment.TopCenter
                            } else {
                                Alignment.BottomCenter
                            }
                        )
                    )
                }

                // Watermark Styling Controls
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.watermark_template_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val templates = listOf(
                                WatermarkTemplate.MINIMAL_PROFESSIONAL to stringResource(R.string.template_minimal),
                                WatermarkTemplate.CLASSIC_LOCATION_CARD to stringResource(R.string.template_classic),
                                WatermarkTemplate.COMPACT_CORNER to stringResource(R.string.template_compact),
                                WatermarkTemplate.MODERN_GLASS_BANNER to stringResource(R.string.template_glass),
                                WatermarkTemplate.CLEAN_TEXT_OVERLAY to stringResource(R.string.template_clean_text)
                            )
                            templates.forEach { (tpl, label) ->
                                FilterChip(
                                    selected = wm.template == tpl,
                                    onClick = { viewModel.setTemplate(tpl) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("template_chip_${tpl.storageKey}")
                                )
                            }
                        }

                        HorizontalDivider()

                        // Position
                        Text(stringResource(R.string.watermark_position_label), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = wm.position == WatermarkPosition.BOTTOM,
                                onClick = { viewModel.setPosition(WatermarkPosition.BOTTOM) },
                                label = { Text(stringResource(R.string.position_bottom)) }
                            )
                            FilterChip(
                                selected = wm.position == WatermarkPosition.TOP,
                                onClick = { viewModel.setPosition(WatermarkPosition.TOP) },
                                label = { Text(stringResource(R.string.position_top)) }
                            )
                        }

                        // Card Style
                        Text(stringResource(R.string.watermark_card_style_label), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = wm.cardStyle == WatermarkCardStyle.DARK,
                                onClick = { viewModel.setCardStyle(WatermarkCardStyle.DARK) },
                                label = { Text(stringResource(R.string.style_dark)) }
                            )
                            FilterChip(
                                selected = wm.cardStyle == WatermarkCardStyle.LIGHT,
                                onClick = { viewModel.setCardStyle(WatermarkCardStyle.LIGHT) },
                                label = { Text(stringResource(R.string.style_light)) }
                            )
                            FilterChip(
                                selected = wm.cardStyle == WatermarkCardStyle.TRANSPARENT,
                                onClick = { viewModel.setCardStyle(WatermarkCardStyle.TRANSPARENT) },
                                label = { Text(stringResource(R.string.style_transparent)) }
                            )
                        }

                        // Font Size
                        Text(stringResource(R.string.watermark_font_size_label), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = wm.fontSize == WatermarkFontSize.SMALL,
                                onClick = { viewModel.setFontSize(WatermarkFontSize.SMALL) },
                                label = { Text(stringResource(R.string.size_small)) }
                            )
                            FilterChip(
                                selected = wm.fontSize == WatermarkFontSize.MEDIUM,
                                onClick = { viewModel.setFontSize(WatermarkFontSize.MEDIUM) },
                                label = { Text(stringResource(R.string.size_medium)) }
                            )
                            FilterChip(
                                selected = wm.fontSize == WatermarkFontSize.LARGE,
                                onClick = { viewModel.setFontSize(WatermarkFontSize.LARGE) },
                                label = { Text(stringResource(R.string.size_large)) }
                            )
                        }

                        // Opacity Slider (40% - 100%)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.watermark_opacity_label), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${(wm.opacity * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = wm.opacity,
                            onValueChange = { viewModel.setOpacity(it) },
                            valueRange = 0.4f..1.0f,
                            modifier = Modifier.testTag("settings_opacity_slider")
                        )

                        HorizontalDivider()

                        Text(stringResource(R.string.watermark_fields_label), style = MaterialTheme.typography.titleSmall)
                        SettingSwitchRow(
                            title = stringResource(R.string.field_date_time),
                            checked = wm.showDateTime,
                            onCheckedChange = viewModel::toggleShowDateTime
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.field_address),
                            checked = wm.showAddress,
                            onCheckedChange = viewModel::toggleShowAddress
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.field_coordinates),
                            checked = wm.showCoordinates,
                            onCheckedChange = viewModel::toggleShowCoordinates
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.field_accuracy),
                            checked = wm.showAccuracy,
                            onCheckedChange = viewModel::toggleShowAccuracy
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.field_maps_url),
                            checked = wm.showMapsUrl,
                            onCheckedChange = viewModel::toggleShowMapsUrl
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.field_custom_note),
                            checked = wm.showCustomNote,
                            onCheckedChange = viewModel::toggleShowCustomNote
                        )
                    }
                }

                // Camera & GPS Settings
                Text(
                    text = stringResource(R.string.camera_gps_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_shutter_sound),
                            checked = prefs.shutterSoundEnabled,
                            onCheckedChange = viewModel::setShutterSound
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.setting_grid_lines),
                            checked = prefs.gridLinesEnabled,
                            onCheckedChange = viewModel::setGridLines
                        )

                        HorizontalDivider()

                        Text(
                            text = stringResource(R.string.setting_gps_threshold_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                25 to "25m",
                                40 to "40m",
                                60 to "60m",
                                0 to stringResource(R.string.off)
                            ).forEach { (meters, label) ->
                                FilterChip(
                                    selected = prefs.gpsWarningThresholdMeters == meters,
                                    onClick = { viewModel.setGpsWarningThreshold(meters) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                // App Preferences & Privacy
                Text(
                    text = stringResource(R.string.app_preferences_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(stringResource(R.string.setting_theme_label), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.themeMode == AppThemeMode.SYSTEM,
                                onClick = { viewModel.setThemeMode(AppThemeMode.SYSTEM) },
                                label = { Text(stringResource(R.string.theme_system)) }
                            )
                            FilterChip(
                                selected = prefs.themeMode == AppThemeMode.LIGHT,
                                onClick = { viewModel.setThemeMode(AppThemeMode.LIGHT) },
                                label = { Text(stringResource(R.string.theme_light)) }
                            )
                            FilterChip(
                                selected = prefs.themeMode == AppThemeMode.DARK,
                                onClick = { viewModel.setThemeMode(AppThemeMode.DARK) },
                                label = { Text(stringResource(R.string.theme_dark)) }
                            )
                        }

                        HorizontalDivider()

                        Text(stringResource(R.string.setting_language_label), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.language == AppLanguage.ENGLISH,
                                onClick = {
                                    if (prefs.language != AppLanguage.ENGLISH) {
                                        viewModel.setLanguage(AppLanguage.ENGLISH) {
                                            (context as? Activity)?.recreate()
                                        }
                                    }
                                },
                                label = { Text("English") },
                                modifier = Modifier.testTag("language_chip_en")
                            )
                            FilterChip(
                                selected = prefs.language == AppLanguage.HINDI,
                                onClick = {
                                    if (prefs.language != AppLanguage.HINDI) {
                                        viewModel.setLanguage(AppLanguage.HINDI) {
                                            (context as? Activity)?.recreate()
                                        }
                                    }
                                },
                                label = { Text("हिन्दी") },
                                modifier = Modifier.testTag("language_chip_hi")
                            )
                        }

                        HorizontalDivider()

                        Text(stringResource(R.string.storage_path_label), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Pictures/GeoCam/",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Privacy & GPS Reliability Disclaimer
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_disclaimer_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.privacy_disclaimer_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
