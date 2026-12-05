package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.FortnoxUiState
import com.example.R
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun PhotoCommandRail(
    uiState: FortnoxUiState,
    comparing: Boolean,
    expanded: Boolean,
    onResize: () -> Unit,
    onResizeDrag: ((Float) -> Unit)?,
    onCompare: () -> Unit,
    onPhotoOnly: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit
) {
    val hasPhoto = uiState.bitmap != null
    val hasEdits = uiState.params.hasAnyEffectOrEdit ||
        uiState.params.hasLightAdjustments ||
        uiState.activeFilterId != "bypass_raw" ||
        uiState.activePresetId != "bypass_raw" ||
        uiState.params.diagnosticMode != 0
    BoxWithConstraints(Modifier.fillMaxWidth().background(CarbonVoid), contentAlignment = Alignment.Center) {
        val buttons = Modifier.horizontalScroll(rememberScrollState())
        Row(
            buttons,
            horizontalArrangement = Arrangement.spacedBy(if (maxWidth >= 360.dp) 6.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PhotoRailButton(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.cd_undo_step), "undo_button", uiState.canUndo, onClick = onUndo)
            PhotoRailButton(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.cd_redo_step), "redo_button", uiState.canRedo, onClick = onRedo)
            PhotoRailButton(Icons.Default.RestartAlt, stringResource(R.string.cd_reset_params), "reset_parameters_button", hasEdits, onClick = onResetAll)
            val resizeDrag = onResizeDrag?.let { onDelta ->
                val dragState = rememberDraggableState(onDelta)
                Modifier.draggable(dragState, Orientation.Vertical)
            } ?: Modifier
            Box(resizeDrag) {
                PhotoRailButton(
                    if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    if (expanded) "Уменьшить панель" else "Увеличить панель",
                    "workspace_resize",
                    onClick = onResize
                )
            }
            PhotoRailButton(
                Icons.Default.Compare,
                if (comparing) "Показать обработку" else "Сравнить с оригиналом",
                "workspace_compare",
                enabled = hasPhoto,
                selected = comparing,
                onClick = onCompare
            )
            PhotoRailButton(Icons.Default.Fullscreen, "Только фото", "workspace_photo_only", hasPhoto, onClick = onPhotoOnly)
        }
    }
}

@Composable
private fun PhotoRailButton(
    icon: ImageVector,
    description: String,
    tag: String,
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (selected) DarkroomElevated else CarbonVoid,
            contentColor = if (selected) TextPrimary else TextSecondary,
            disabledContentColor = TextDisabled
        ),
        modifier = Modifier.size(48.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun RestoreWorkspaceButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .studioPane(RoundedCornerShape(16.dp))
            .heightIn(min = 48.dp)
            .testTag("workspace_restore")
    ) { Text("К инструментам", color = TextPrimary) }
}
