package com.example.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.FortnoxUiState
import com.example.R
import com.example.ui.theme.ControlActive
import com.example.ui.theme.ControlSelectedCard
import com.example.ui.theme.ControlSubtle
import com.example.ui.theme.FortnoxShapes
import com.example.ui.theme.HairlineMedium
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

/**
 * Matte darkroom panel for 3D LUT (.cube) import, hardware GL_TEXTURE_3D strength blending,
 * and 1-tap GPU baking of the active FortnoxLab color grade into a standard 33×33×33 .cube file.
 */
@Composable
internal fun Lut3dStudioSection(
    uiState: FortnoxUiState,
    hostView: View,
    onImportCubeLut: () -> Unit,
    onUpdateIntensity: (Float) -> Unit,
    onClearLut: () -> Unit,
    onExportCubeLut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLut = uiState.customLut
    val intensity = uiState.params.customLutIntensity.coerceIn(0.0f, 1.0f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FortnoxGlassMetrics.ContentHorizontalPadding)
            .testTag("lut3d_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (activeLut == null) {
            val importInteraction = remember { MutableInteractionSource() }
            val shape = FortnoxShapes.Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .tactileGlassPress(interactionSource = importInteraction, pressedScale = 0.975f)
                    .clip(shape)
                    .background(ControlSubtle)
                    .border(
                        width = FortnoxGlassMetrics.OutlineWidth,
                        color = HairlineSubtle,
                        shape = shape
                    )
                    .testTag("lut3d_import_button")
                    .clickable(
                        interactionSource = importInteraction,
                        indication = LocalIndication.current,
                        onClick = {
                            FortnoxHaptics.apertureDetent(hostView)
                            onImportCubeLut()
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(FortnoxShapes.InnerTile)
                        .background(ControlActive),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.lut3d_import_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        } else {
            val cardShape = FortnoxShapes.Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(ControlSelectedCard)
                    .border(FortnoxGlassMetrics.OutlineWidth, HairlineStrong, cardShape)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(FortnoxShapes.InnerTile)
                            .background(ControlActive),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = activeLut.title,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_lut3d_replace),
                        isActive = true,
                        testTag = "lut3d_replace_button",
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onImportCubeLut()
                        }
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_lut3d_clear),
                        isActive = false,
                        testTag = "lut3d_clear_button",
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        onClick = {
                            hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onClearLut()
                        }
                    )
                }

                Box(modifier = Modifier.padding(end = 6.dp)) {
                    StudioParameterSlider(
                        label = stringResource(R.string.param_custom_lut_intensity),
                        value = intensity,
                        defaultValue = 1.0f,
                        valueRange = 0.0f..1.0f,
                        formattedValue = "${(intensity * 100f).roundToInt()}%",
                        accentColor = StudioAccent,
                        testTag = "slider_custom_lut_intensity",
                        hostView = hostView,
                        onValueChange = onUpdateIntensity
                    )
                }
            }
        }

        // Export current color grade & preset as standard 33×33×33 .cube 3D LUT
        val exportInteraction = remember { MutableInteractionSource() }
        val exportShape = FortnoxShapes.Card
        val isExportingLut = uiState.isExportingLut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .tactileGlassPress(interactionSource = exportInteraction, pressedScale = 0.975f)
                .clip(exportShape)
                .background(ControlSubtle)
                .border(
                    width = FortnoxGlassMetrics.OutlineWidth,
                    color = HairlineSubtle,
                    shape = exportShape
                )
                .testTag("lut3d_export_button")
                .clickable(
                    enabled = !uiState.exportBusy,
                    interactionSource = exportInteraction,
                    indication = LocalIndication.current,
                    onClick = {
                        FortnoxHaptics.shutterConfirm(hostView)
                        onExportCubeLut()
                    }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(FortnoxShapes.InnerTile)
                    .background(ControlActive),
                contentAlignment = Alignment.Center
            ) {
                if (isExportingLut) {
                    CircularProgressIndicator(
                        color = StudioAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = stringResource(
                    if (isExportingLut) R.string.lut3d_export_in_progress else R.string.lut3d_export_title
                ),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
        }
    }
}
