package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.GridHairline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.material3.HorizontalDivider

internal data class WorkspaceTool(val label: String, val selected: Boolean, val onClick: () -> Unit)

@Composable
internal fun WorkspaceBar(
    title: String,
    expanded: Boolean,
    canResize: Boolean,
    onResize: () -> Unit,
    onDrag: (Float) -> Unit,
    tools: List<WorkspaceTool>,
    comparing: Boolean,
    onCompare: (() -> Unit)?,
    onPhotoOnly: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(DarkroomSurface)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val dragState = rememberDraggableState(onDrag)
        var showTools by remember { mutableStateOf(false) }
        Box(Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .draggable(dragState, orientation = Orientation.Vertical, enabled = canResize)
                    .then(
                        if (tools.isNotEmpty()) Modifier.testTag("workspace_tools")
                            .clickable(onClickLabel = "Выбрать инструмент") { showTools = true }
                        else Modifier
                    )
                    .heightIn(min = 48.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                if (tools.isNotEmpty()) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            DropdownMenu(expanded = showTools, onDismissRequest = { showTools = false }) {
                tools.forEach { tool ->
                    DropdownMenuItem(
                        text = { Text(tool.label, color = if (tool.selected) TextPrimary else TextSecondary) },
                        modifier = Modifier.testTag("workspace_tool_${tool.label}"),
                        trailingIcon = if (tool.selected) ({ Text("✓", color = TextPrimary) }) else null,
                        onClick = {
                            showTools = false
                            tool.onClick()
                        }
                    )
                }
            }
        }
        if (onCompare != null) {
            IconButton(onClick = onCompare, modifier = Modifier.size(48.dp).testTag("workspace_compare")) {
                Icon(
                    Icons.Default.Compare,
                    contentDescription = if (comparing) "Показать обработку" else "Сравнить с оригиналом",
                    tint = if (comparing) TextPrimary else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (canResize) {
            IconButton(onClick = onResize, modifier = Modifier.size(48.dp).testTag("workspace_resize")) {
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = if (expanded) "Уменьшить панель" else "Увеличить панель",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (onPhotoOnly != null) {
            IconButton(onClick = onPhotoOnly, modifier = Modifier.size(48.dp).testTag("workspace_photo_only")) {
                Icon(
                    Icons.Default.Fullscreen,
                    contentDescription = "Только фото",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
    HorizontalDivider(color = GridHairline)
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
