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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
 * Лаконичный лист выбора фото в эстетике Liquid Glass:
 * быстрая лента недавних кадров и прямой переход в системную галерею.
 */
@Composable
internal fun StudioGallerySourceSheet(
    recentPlates: List<RecentPlateItem>,
    hostView: View,
    onDismiss: () -> Unit,
    onSelectRecent: (RecentPlateItem) -> Unit,
    onClearRecent: () -> Unit,
    onOpenVisualGallery: () -> Unit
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
                        .statusBarsPadding()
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
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .testTag("gallery_source_sheet")
                        .padding(top = 12.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.gallery_sheet_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            ),
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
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

                    // Единая кнопка открытия системной галереи без лишних карточек и подзаголовков
                    val interactionSource = remember { MutableInteractionSource() }
                    val ctaShape = RoundedCornerShape(18.dp)
                    val rimBrush = remember {
                        Brush.verticalGradient(listOf(GlassRimAccent, GlassRimAccent.copy(alpha = 0.22f)))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .heightIn(min = 54.dp)
                            .tactileGlassPress(interactionSource = interactionSource, pressedScale = 0.975f)
                            .clip(ctaShape)
                            .background(StudioAccent.copy(alpha = 0.17f))
                            .border(0.75.dp, rimBrush, ctaShape)
                            .testTag("gallery_open_visual_albums")
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                onClick = {
                                    FortnoxHaptics.apertureDetent(hostView)
                                    onOpenVisualGallery()
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioAccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.gallery_visual_albums_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
            .size(width = 124.dp, height = 116.dp)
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
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(CarbonVoid.copy(alpha = 0.60f), CarbonVoid.copy(alpha = 0.94f))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = TextPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.width > 0 && item.height > 0) {
                Text(
                    text = "${item.width} × ${item.height}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
