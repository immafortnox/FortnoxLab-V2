package com.example.ui

import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.GlassCardBottom
import com.example.ui.theme.GlassCardTop
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.GlassRimBottom
import com.example.ui.theme.GlassRimTop
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Liquid Glass darkroom frame-source sheet:
 * - Instant visual carousel of recently opened frames (app-private thumbnails, zero permissions)
 * - Direct native visual Gallery & Albums launcher (ACTION_PICK -> Google Photos / Samsung Gallery)
 * - Modern Android Photo Picker (PhotosTab) when available
 * - Camera capture & RAW/DNG document picker
 */
@Composable
internal fun StudioGallerySourceSheet(
    recentPlates: List<RecentPlateItem>,
    showAndroidPhotoPickerOption: Boolean,
    hostView: View,
    onDismiss: () -> Unit,
    onSelectRecent: (RecentPlateItem) -> Unit,
    onClearRecent: () -> Unit,
    onOpenVisualGallery: () -> Unit,
    onOpenAndroidPhotoPicker: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenRawFiles: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CarbonVoid.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassDialogEntrance(fromBottom = true) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .clip(sheetShape)
                        .background(Brush.verticalGradient(listOf(GlassCardTop, GlassCardBottom)))
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(listOf(GlassRimTop, GlassRimBottom)),
                            shape = sheetShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .navigationBarsPadding()
                        .testTag("gallery_source_sheet")
                        .padding(top = 12.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                    )

                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.gallery_sheet_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.5.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.gallery_sheet_subtitle),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("gallery_sheet_close")
                                .clickable {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(GlassChipIdle),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.action_cancel),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Recent frames strip (visual photo thumbnails right inside FortnoxLab)
                    if (recentPlates.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.gallery_recent_section),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    ),
                                    color = TextSecondary
                                )
                                Text(
                                    text = stringResource(R.string.gallery_clear_recent),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = TextMuted,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .testTag("gallery_clear_recent_button")
                                        .clickable {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onClearRecent()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gallery_recent_strip")
                            ) {
                                items(items = recentPlates, key = { it.id }) { item ->
                                    RecentPlateThumbCard(
                                        item = item,
                                        hostView = hostView,
                                        onClick = { onSelectRecent(item) }
                                    )
                                }
                            }
                        }
                    }

                    // Primary Visual Gallery action (native visual Gallery / Albums)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GallerySourcePrimaryCard(
                            icon = Icons.Default.PhotoLibrary,
                            title = stringResource(R.string.gallery_visual_albums_title),
                            subtitle = stringResource(R.string.gallery_visual_albums_subtitle),
                            highlighted = true,
                            testTag = "gallery_open_visual_albums",
                            hostView = hostView,
                            onClick = onOpenVisualGallery
                        )

                        if (showAndroidPhotoPickerOption) {
                            GallerySourcePrimaryCard(
                                icon = Icons.Default.Collections,
                                title = stringResource(R.string.gallery_android_picker_title),
                                subtitle = stringResource(R.string.gallery_android_picker_subtitle),
                                highlighted = false,
                                testTag = "gallery_open_photo_picker",
                                hostView = hostView,
                                onClick = onOpenAndroidPhotoPicker
                            )
                        }

                        // Secondary 2-column compact row: Camera + RAW / Files
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GallerySourceCompactTile(
                                icon = Icons.Default.CameraAlt,
                                title = stringResource(R.string.gallery_camera_title),
                                subtitle = stringResource(R.string.gallery_camera_subtitle),
                                testTag = "gallery_open_camera",
                                hostView = hostView,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenCamera
                            )
                            GallerySourceCompactTile(
                                icon = Icons.Default.FolderOpen,
                                title = stringResource(R.string.gallery_raw_files_title),
                                subtitle = stringResource(R.string.gallery_raw_files_subtitle),
                                testTag = "gallery_open_raw_files",
                                hostView = hostView,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenRawFiles
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentPlateThumbCard(
    item: RecentPlateItem,
    hostView: View,
    onClick: () -> Unit
) {
    var thumbBitmap by remember(item.thumbPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.thumbPath) {
        thumbBitmap = withContext(Dispatchers.IO) {
            RecentPlatesStore.decodeThumbnail(item.thumbPath)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(width = 86.dp, height = 98.dp)
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .background(DarkroomSurface)
            .border(0.75.dp, Color.White.copy(alpha = 0.10f), shape)
            .testTag("recent_plate_${item.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    onClick()
                }
            )
    ) {
        val bmp = thumbBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, CarbonVoid.copy(alpha = 0.82f))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (item.width > 0 && item.height > 0) "${item.width}×${item.height}" else item.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GallerySourcePrimaryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    testTag: String,
    hostView: View,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (highlighted) StudioAccent.copy(alpha = 0.16f) else GlassChipIdle
    val borderBrush = remember(highlighted) {
        if (highlighted) {
            Brush.verticalGradient(listOf(GlassRimAccent, GlassRimAccent.copy(alpha = 0.22f)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f)))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.975f)
            .clip(shape)
            .background(bgColor)
            .border(0.75.dp, borderBrush, shape)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (highlighted) StudioAccentSoft else Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) StudioAccent else TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GallerySourceCompactTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    hostView: View,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
            .clip(shape)
            .background(GlassChipIdle)
            .border(0.75.dp, Color.White.copy(alpha = 0.07f), shape)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
