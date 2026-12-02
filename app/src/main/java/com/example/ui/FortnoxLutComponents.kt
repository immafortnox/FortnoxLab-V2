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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.FortnoxUiState
import com.example.R
import com.example.ui.theme.GlassChipIdle
import com.example.ui.theme.GlassRimAccent
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Liquid Glass studio panel for 3D LUT (.cube) import, hardware GL_TEXTURE_3D strength blending,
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (activeLut == null) {
            val importInteraction = remember { MutableInteractionSource() }
            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .tactileGlassPress(interactionSource = importInteraction, pressedScale = 0.975f)
                    .clip(shape)
                    .background(GlassChipIdle)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.09f),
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(StudioAccentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = stringResource(R.string.cd_lut3d_import),
                        tint = StudioAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lut3d_import_title),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.lut3d_import_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            val cardShape = RoundedCornerShape(16.dp)
            val rimBrush = remember {
                Brush.verticalGradient(
                    listOf(GlassRimAccent, GlassRimAccent.copy(alpha = 0.25f))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(StudioAccent.copy(alpha = 0.14f))
                    .border(0.75.dp, rimBrush, cardShape)
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioAccent.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridOn,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = activeLut.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "3D LUT · ${activeLut.size}×${activeLut.size}×${activeLut.size} · GPU 3D",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = StudioAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("lut3d_replace_button")
                            .clickable {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onImportCubeLut()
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
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = stringResource(R.string.cd_lut3d_replace),
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("lut3d_clear_button")
                            .clickable {
                                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                onClearLut()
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
                                contentDescription = stringResource(R.string.cd_lut3d_clear),
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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
        val exportShape = RoundedCornerShape(16.dp)
        val isExportingLut = uiState.isExportingLut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .tactileGlassPress(interactionSource = exportInteraction, pressedScale = 0.975f)
                .clip(exportShape)
                .background(GlassChipIdle)
                .border(
                    width = 0.75.dp,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = exportShape
                )
                .testTag("lut3d_export_button")
                .clickable(
                    enabled = !isExportingLut,
                    interactionSource = exportInteraction,
                    indication = LocalIndication.current,
                    onClick = {
                        FortnoxHaptics.shutterConfirm(hostView)
                        onExportCubeLut()
                    }
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (isExportingLut) {
                    CircularProgressIndicator(
                        color = StudioAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(17.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(R.string.cd_lut3d_export),
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isExportingLut) {
                        stringResource(R.string.lut3d_export_in_progress)
                    } else {
                        stringResource(R.string.lut3d_export_title)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.8.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.lut3d_export_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.8.sp,
                        lineHeight = 13.5.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(StudioAccentSoft)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "33³",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = StudioAccent
                )
            }
        }
    }
}
