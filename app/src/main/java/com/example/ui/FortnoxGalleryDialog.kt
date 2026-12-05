package com.example.ui

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.io.RecentPlateItem
import com.example.io.RecentPlatesStore
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GridHairline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StudioGallerySourceDialog(
    recentPlates: List<RecentPlateItem>,
    hostView: View,
    onDismiss: () -> Unit,
    onSelectRecent: (RecentPlateItem) -> Unit,
    onClearRecent: () -> Unit,
    onOpenVisualGallery: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .studioPane(MaterialTheme.shapes.extraLarge)
                .testTag("gallery_source_sheet")
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.gallery_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("gallery_sheet_close")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    FortnoxHaptics.apertureDetent(hostView)
                    onOpenVisualGallery()
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gallery_open_visual_albums")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.gallery_visual_albums_title))
            }

            if (recentPlates.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = GridHairline)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 380.dp)
                        .fillMaxWidth()
                        .testTag("gallery_recent_strip"),
                    contentPadding = PaddingValues(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("gallery_recent_header"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.gallery_recent_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onClearRecent,
                                modifier = Modifier.testTag("gallery_clear_recent_button")
                            ) {
                                Text(stringResource(R.string.gallery_clear_recent))
                            }
                        }
                    }
                    items(recentPlates, key = { it.id }) { item ->
                        RecentPlateRow(item, hostView, onClick = { onSelectRecent(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentPlateRow(
    item: RecentPlateItem,
    hostView: View,
    onClick: () -> Unit
) {
    var thumbnail by remember(item.thumbPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.thumbPath) {
        thumbnail = withContext(Dispatchers.IO) {
            RecentPlatesStore.decodeThumbnail(item.thumbPath)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .testTag("recent_plate_${item.id}")
            .clickable(role = Role.Button) {
                FortnoxHaptics.apertureDetent(hostView)
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(MaterialTheme.shapes.small)
                .background(GlassChipIdle),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = thumbnail
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TextSecondary)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            if (item.width > 0 && item.height > 0) {
                Text(
                    "${item.width} × ${item.height}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = TextSecondary
                )
            }
        }
    }
}
