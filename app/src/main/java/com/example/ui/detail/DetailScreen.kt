package com.example.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.GeoFormatters
import com.example.engine.ShareHelper
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGeoCamSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val semantic = LocalGeoCamSemanticColors.current

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val scaffoldState = rememberBottomSheetScaffoldState()

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_photo_title)) },
            text = { Text(stringResource(R.string.delete_photo_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deletePhoto(onDeleted = onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val currentPhoto = photo
    if (currentPhoto == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 164.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Authenticity Status Banner
                val isClean = !currentPhoto.isMockLocation && !currentPhoto.isClockMismatch
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isClean) {
                        semantic.gpsHigh.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isClean) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isClean) semantic.gpsHigh else MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = if (isClean) {
                                stringResource(R.string.authenticity_verified)
                            } else {
                                buildList {
                                    if (currentPhoto.isMockLocation) add(stringResource(R.string.mock_warning_short))
                                    if (currentPhoto.isClockMismatch) add(stringResource(R.string.clock_mismatch_short))
                                }.joinToString(" • ")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isClean) semantic.gpsHigh else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                // Quick Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { ShareHelper.shareToWhatsApp(context, currentPhoto) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.whatsApp,
                            contentColor = semantic.onWhatsApp
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("detail_whatsapp_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.share_on_whatsapp), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { ShareHelper.shareMore(context, currentPhoto) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_share_more_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.share_more), maxLines = 1)
                    }
                }

                HorizontalDivider()

                DetailMetadataRow(
                    label = stringResource(R.string.detail_ist_capture_time),
                    value = GeoFormatters.formatIstDateTime(currentPhoto.captureTimeMillis),
                    mono = true
                )
                DetailMetadataRow(
                    label = stringResource(R.string.detail_gps_satellite_time),
                    value = if (currentPhoto.gpsTimeMillis > 0L) {
                        GeoFormatters.formatIstDateTime(currentPhoto.gpsTimeMillis)
                    } else {
                        "--"
                    },
                    mono = true
                )
                DetailMetadataRow(
                    label = stringResource(R.string.detail_full_address),
                    value = if (currentPhoto.isAddressPending || currentPhoto.address.isBlank()) {
                        stringResource(R.string.offline_watermark_address)
                    } else {
                        currentPhoto.address
                    }
                )
                if (currentPhoto.customNote.isNotBlank()) {
                    DetailMetadataRow(
                        label = stringResource(R.string.detail_custom_note),
                        value = currentPhoto.customNote
                    )
                }

                val formattedCoords = GeoFormatters.formatCoordinates(
                    currentPhoto.latitude,
                    currentPhoto.longitude
                )
                DetailActionRow(
                    label = stringResource(R.string.detail_coordinates),
                    value = formattedCoords,
                    actionIcon = Icons.Rounded.ContentCopy,
                    actionDesc = stringResource(R.string.copy_coordinates),
                    onAction = {
                        ShareHelper.copyToClipboard(
                            context,
                            "Coordinates",
                            formattedCoords,
                            context.getString(R.string.coordinates_copied)
                        )
                    }
                )

                val mapsUrl = GeoFormatters.buildGoogleMapsUrl(
                    currentPhoto.latitude,
                    currentPhoto.longitude
                )
                DetailActionRow(
                    label = stringResource(R.string.detail_maps_url),
                    value = mapsUrl,
                    actionIcon = Icons.Rounded.Map,
                    actionDesc = stringResource(R.string.open_in_maps_short),
                    onAction = {
                        ShareHelper.openInMaps(context, currentPhoto.latitude, currentPhoto.longitude)
                    }
                )

                DetailMetadataRow(
                    label = stringResource(R.string.detail_accuracy),
                    value = GeoFormatters.formatAccuracy(currentPhoto.accuracyMeters),
                    mono = true
                )
                DetailMetadataRow(
                    label = stringResource(R.string.detail_resolution_size),
                    value = "${GeoFormatters.formatResolution(currentPhoto.widthPx, currentPhoto.heightPx)} • ${GeoFormatters.formatFileSize(currentPhoto.fileSizeBytes)}",
                    mono = true
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Black)
        ) {
            AsyncImage(
                model = currentPhoto.mediaStoreUri,
                contentDescription = currentPhoto.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) offset + pan else Offset.Zero
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledIconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("detail_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                }

                FilledIconButton(
                    onClick = { showDeleteDialog = true },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color(0xFFF87171)
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("detail_delete_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete))
                }
            }
        }
    }
}

@Composable
private fun DetailMetadataRow(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DetailActionRow(
    label: String,
    value: String,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector,
    actionDesc: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium
            )
        }
        IconButton(
            onClick = onAction,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = actionIcon,
                contentDescription = actionDesc,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
