package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AccuracyTier
import com.example.domain.model.GpsLocationSnapshot
import com.example.domain.model.GpsSignalState
import com.example.domain.model.WatermarkCardStyle
import com.example.domain.model.WatermarkConfig
import com.example.domain.model.WatermarkTemplate
import com.example.engine.GeoFormatters
import com.example.engine.WatermarkPayload
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGeoCamSemanticColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun GpsStatusPill(
    gpsState: GpsSignalState,
    modifier: Modifier = Modifier
) {
    val semantic = LocalGeoCamSemanticColors.current
    val (label, containerColor, contentColor, icon) = when (gpsState) {
        is GpsSignalState.Ready -> {
            if (gpsState.snapshot.isMockLocation) {
                Quadruple(
                    stringResource(R.string.gps_status_mock_warning),
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                    Icons.Rounded.WarningAmber
                )
            } else {
                Quadruple(
                    stringResource(R.string.gps_status_ready),
                    semantic.gpsHigh.copy(alpha = 0.16f),
                    semantic.gpsHigh,
                    Icons.Rounded.GpsFixed
                )
            }
        }
        is GpsSignalState.Searching -> Quadruple(
            stringResource(R.string.gps_status_searching),
            semantic.gpsModerate.copy(alpha = 0.16f),
            semantic.gpsModerate,
            Icons.Rounded.GpsNotFixed
        )
        is GpsSignalState.GpsDisabled,
        is GpsSignalState.PermissionDenied -> Quadruple(
            stringResource(R.string.gps_status_off),
            semantic.gpsWeak.copy(alpha = 0.15f),
            semantic.gpsWeak,
            Icons.Rounded.GpsOff
        )
    }

    Surface(
        modifier = modifier.testTag("gps_status_pill"),
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
fun GpsAccuracyBadge(
    snapshot: GpsLocationSnapshot,
    modifier: Modifier = Modifier
) {
    val semantic = LocalGeoCamSemanticColors.current
    val (tierColor, tierLabel) = when (snapshot.accuracyTier) {
        AccuracyTier.HIGH -> semantic.gpsHigh to stringResource(R.string.accuracy_high)
        AccuracyTier.MODERATE -> semantic.gpsModerate to stringResource(R.string.accuracy_moderate)
        AccuracyTier.WEAK -> semantic.gpsWeak to stringResource(R.string.accuracy_weak)
        AccuracyTier.UNKNOWN -> MaterialTheme.colorScheme.outline to stringResource(R.string.gps_status_searching)
    }

    val text = "${GeoFormatters.formatAccuracy(snapshot.accuracyMeters)} • $tierLabel"
    Surface(
        modifier = modifier.testTag("gps_accuracy_badge"),
        shape = RoundedCornerShape(8.dp),
        color = tierColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tierColor)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tierColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("rationale_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rationale_dismiss_button")
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun WatermarkOverlayPreview(
    payload: WatermarkPayload,
    config: WatermarkConfig,
    modifier: Modifier = Modifier
) {
    val fontScale = config.fontSize.multiplier
    val isLight = config.cardStyle == WatermarkCardStyle.LIGHT
    val isTransparent = config.cardStyle == WatermarkCardStyle.TRANSPARENT

    val effectiveAlpha = when {
        config.template == WatermarkTemplate.CLEAN_TEXT_OVERLAY -> 0f
        isTransparent -> config.opacity * 0.35f
        else -> config.opacity
    }

    val cardColor = if (isLight) {
        Color(0xFFF8FBF9).copy(alpha = effectiveAlpha)
    } else {
        Color(0xFF0B1210).copy(alpha = effectiveAlpha)
    }

    val primaryColor = if (isLight && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
        Color(0xFF121C18)
    } else {
        Color.White
    }

    val secondaryColor = if (isLight && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
        Color(0xFF3F4944)
    } else {
        Color(0xFFE6F0EC)
    }

    val accentColor = if (isLight && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
        Color(0xFF0B6E4F)
    } else {
        Color(0xFF5EE2B3)
    }

    val primarySize = (11.5f * fontScale).sp
    val metaSize = (9.5f * fontScale).sp
    val noteSize = (10f * fontScale).sp

    when (config.template) {
        WatermarkTemplate.MINIMAL_PROFESSIONAL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardColor)
                    .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size((18f * fontScale).dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (config.showAddress) {
                        Text(
                            text = payload.addressText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = primarySize,
                            lineHeight = (14.5f * fontScale).sp,
                            color = primaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val meta = buildMetaLine(payload, config)
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = metaSize,
                            lineHeight = (12.5f * fontScale).sp,
                            color = secondaryColor
                        )
                    }
                    if (config.showMapsUrl) {
                        Text(
                            text = payload.mapsUrlText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (9f * fontScale).sp,
                            color = accentColor
                        )
                    }
                    if (config.showCustomNote && payload.customNote.isNotBlank()) {
                        Text(
                            text = "Note: ${payload.customNote}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = noteSize,
                            color = accentColor
                        )
                    }
                }
            }
        }

        WatermarkTemplate.CLASSIC_LOCATION_CARD -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(cardColor)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val topLine = buildString {
                        if (config.showDateTime) append(payload.dateTimeText)
                        if (config.showAccuracy) {
                            if (isNotEmpty()) append(" • ")
                            append(payload.accuracyText)
                        }
                    }
                    if (topLine.isNotBlank()) {
                        Text(
                            text = topLine,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (10f * fontScale).sp,
                            color = accentColor
                        )
                    }
                    if (config.showAddress) {
                        Text(
                            text = payload.addressText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = primarySize,
                            lineHeight = (14f * fontScale).sp,
                            color = primaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (config.showCoordinates) {
                        Text(
                            text = payload.coordinatesText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = metaSize,
                            color = secondaryColor
                        )
                    }
                    if (config.showMapsUrl) {
                        Text(
                            text = payload.mapsUrlText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (9f * fontScale).sp,
                            color = secondaryColor
                        )
                    }
                    if (config.showCustomNote && payload.customNote.isNotBlank()) {
                        Text(
                            text = payload.customNote,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = noteSize,
                            color = primaryColor
                        )
                    }
                }
            }
        }

        WatermarkTemplate.COMPACT_CORNER -> {
            Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardColor)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (config.showAddress) {
                        Text(
                            text = payload.addressText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (10f * fontScale).sp,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val meta = buildMetaLine(payload, config)
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (8.5f * fontScale).sp,
                            color = secondaryColor
                        )
                    }
                    if (config.showMapsUrl) {
                        Text(
                            text = payload.mapsUrlText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (8.5f * fontScale).sp,
                            color = accentColor
                        )
                    }
                    if (config.showCustomNote && payload.customNote.isNotBlank()) {
                        Text(
                            text = payload.customNote,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = (9f * fontScale).sp,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        WatermarkTemplate.MODERN_GLASS_BANNER -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .background(cardColor)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (config.showAddress) {
                        Text(
                            text = payload.addressText,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (10.5f * fontScale).sp,
                            lineHeight = (13.5f * fontScale).sp,
                            color = primaryColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (config.showCustomNote && payload.customNote.isNotBlank()) {
                        Text(
                            text = "Note: ${payload.customNote}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (9.5f * fontScale).sp,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(38.dp)
                        .background(accentColor.copy(alpha = 0.4f))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (config.showDateTime) {
                        Text(
                            text = payload.dateTimeText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (9f * fontScale).sp,
                            color = accentColor,
                            textAlign = TextAlign.End
                        )
                    }
                    if (config.showCoordinates || config.showAccuracy) {
                        val line = buildString {
                            if (config.showCoordinates) append(payload.coordinatesText)
                            if (config.showAccuracy) {
                                if (isNotEmpty()) append(" • ")
                                append(payload.accuracyText)
                            }
                        }
                        Text(
                            text = line,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (8.5f * fontScale).sp,
                            color = secondaryColor,
                            textAlign = TextAlign.End
                        )
                    }
                    if (config.showMapsUrl) {
                        Text(
                            text = payload.mapsUrlText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (8.2f * fontScale).sp,
                            color = secondaryColor,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }

        WatermarkTemplate.CLEAN_TEXT_OVERLAY -> {
            val shadow = Shadow(
                color = Color.Black.copy(alpha = 0.9f),
                offset = Offset(1.5f, 1.5f),
                blurRadius = 4f
            )
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (config.showAddress) {
                    Text(
                        text = payload.addressText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = (12f * fontScale).sp,
                            color = Color.White,
                            shadow = shadow
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val meta = buildMetaLine(payload, config)
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9.5f * fontScale).sp,
                            color = Color.White,
                            shadow = shadow
                        )
                    )
                }
                if (config.showMapsUrl) {
                    Text(
                        text = payload.mapsUrlText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9.2f * fontScale).sp,
                            color = Color(0xFFA0FFD7),
                            shadow = shadow
                        )
                    )
                }
                if (config.showCustomNote && payload.customNote.isNotBlank()) {
                    Text(
                        text = "Note: ${payload.customNote}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (10f * fontScale).sp,
                            color = Color.White,
                            shadow = shadow
                        )
                    )
                }
            }
        }
    }
}

private fun buildMetaLine(payload: WatermarkPayload, config: WatermarkConfig): String {
    val parts = mutableListOf<String>()
    if (config.showDateTime) parts += payload.dateTimeText
    if (config.showCoordinates) parts += payload.coordinatesText
    if (config.showAccuracy) parts += payload.accuracyText
    return parts.joinToString(" • ")
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
