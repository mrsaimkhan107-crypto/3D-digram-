package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MemorySnapshot
import com.example.ui.Bio3DUiState
import com.example.ui.ViewportCameraState
import com.example.ui.components.Flower3DViewport
import com.example.ui.components.FlowerPartId
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianRail
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusDanger
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val DisposeCrimson = Color(0xFFD9444B)

/**
 * Full-screen dark-obsidian 3D viewport.
 * Renders the interactive Angiosperm Flower cutaway for `bio3d-flower-01` or the
 * lightweight single-slot placeholder stage for other slots.
 */
@Composable
fun ViewerScreen(
    uiState: Bio3DUiState,
    memorySnapshot: MemorySnapshot,
    onBack: () -> Unit,
    onDisposeAndUnload: () -> Unit,
    onResetCamera: () -> Unit,
    onOrbitCamera: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    onZoomCamera: (zoomFactor: Float) -> Unit,
    onExplodeChanged: (Float) -> Unit,
    onToggleWireframe: () -> Unit,
    onSelectFlowerPart: (FlowerPartId?) -> Unit,
    onToggleDrawer: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onInspectMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hardware/gesture back explicitly invokes MemoryManager cleanup before returning to Library.
    BackHandler(onBack = onBack)

    val activeSlot = uiState.activeSlot
    val flowerScene = uiState.activeFlowerScene

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val wideToolbar = maxWidth >= 820.dp

        if (activeSlot == null) {
            EmptyViewerStage(
                onBrowseLibrary = onBack,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (flowerScene != null) {
            Flower3DViewport(
                sceneData = flowerScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedFlowerPart,
                onSelectPart = onSelectFlowerPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PlaceholderStageCanvas(
                camera = uiState.camera,
                loopActive = memorySnapshot.renderLoopActive,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeSlot.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (pan != Offset.Zero) {
                                onOrbitCamera(pan.x * 0.35f, -pan.y * 0.28f)
                            }
                            if (zoom != 1f) {
                                onZoomCamera(zoom)
                            }
                        }
                    }
                    .testTag("viewer_canvas"),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BioTealContainer.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.viewerGlbVerified) BioTeal else BioTeal.copy(alpha = 0.45f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.isSlotLoading) {
                            CircularProgressIndicator(
                                color = BioTeal,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = if (uiState.viewerGlbVerified) {
                                "GLB LOADED • ${activeSlot.id.uppercase()}"
                            } else {
                                stringResource(R.string.viewer_placeholder_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BioTeal,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (!uiState.viewerLoadMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.viewerLoadMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite.copy(alpha = 0.9f),
                    )
                }
                Text(
                    text = stringResource(R.string.viewer_placeholder_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted.copy(alpha = 0.85f),
                )
            }
        }

        // Sleek dark-obsidian top bar matching the reference screenshot
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            Surface(
                color = ObsidianRail.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.85f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("viewer_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.viewer_back_cd),
                                tint = IceWhite,
                            )
                        }

                        Text(
                            text = if (activeSlot != null) {
                                "Bio3D Vault • ${activeSlot.name}"
                            } else {
                                "Bio3D Vault • Stage"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        if (activeSlot != null) {
                            // Reset View
                            ToolbarActionChip(
                                icon = Icons.Filled.Refresh,
                                label = if (wideToolbar) "Reset View" else null,
                                contentDescription = "Reset View",
                                active = false,
                                onClick = onResetCamera,
                                testTag = "viewer_reset_camera_button",
                            )

                            if (flowerScene != null && wideToolbar) {
                                // Inline Explode/Layers slider on tablet landscape
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInFull,
                                        contentDescription = null,
                                        tint = SlateLight,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Explode/Layers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceWhite,
                                    )
                                    Slider(
                                        value = uiState.explodeFraction,
                                        onValueChange = onExplodeChanged,
                                        modifier = Modifier
                                            .width(120.dp)
                                            .testTag("explode_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = BioCyan,
                                            activeTrackColor = BioCyan,
                                            inactiveTrackColor = ObsidianOutline,
                                        ),
                                    )
                                }
                            }

                            if (flowerScene != null) {
                                ToolbarActionChip(
                                    icon = Icons.Outlined.GridOn,
                                    label = if (wideToolbar) "Wireframe" else null,
                                    contentDescription = "Toggle Wireframe",
                                    active = uiState.wireframeMode,
                                    onClick = onToggleWireframe,
                                    testTag = "wireframe_toggle_button",
                                )
                            }

                            // Prominent crimson Dispose Model button
                            Button(
                                onClick = onDisposeAndUnload,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DisposeCrimson,
                                    contentColor = Color.White,
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = if (wideToolbar) 14.dp else 10.dp,
                                    vertical = 0.dp,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("viewer_dispose_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.viewer_dispose_unload_cd),
                                    modifier = Modifier.size(18.dp),
                                )
                                if (wideToolbar) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Dispose Model",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Compact secondary row for Explode/Layers slider on narrow portrait screens
                    if (flowerScene != null && !wideToolbar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = null,
                                tint = BioCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Explode",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateLight,
                            )
                            Slider(
                                value = uiState.explodeFraction,
                                onValueChange = onExplodeChanged,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("explode_slider_compact"),
                                colors = SliderDefaults.colors(
                                    thumbColor = BioCyan,
                                    activeTrackColor = BioCyan,
                                    inactiveTrackColor = ObsidianOutline,
                                ),
                            )
                            Text(
                                text = "${(uiState.explodeFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = BioCyan,
                            )
                        }
                    }
                }
            }

            // Compact top-right Active Memory telemetry pill matching reference image
            if (activeSlot != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp, end = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onInspectMemory)
                        .testTag("viewer_memory_badge"),
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ObsidianOutline),
                ) {
                    val usedMb = memorySnapshot.runtimeHeap.usedMb
                    Text(
                        text = String.format(
                            Locale.US,
                            "ACTIVE MEMORY: %.1f MB  •  LOAD: %d/1  •  LOOP: %s",
                            usedMb,
                            memorySnapshot.loadedModelCount,
                            if (memorySnapshot.renderLoopActive) "ON" else "STOP",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (memorySnapshot.loadedModelCount > 0) SlateLight else StatusDanger,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Bottom metadata bar + collapsible 1-line note drawer
        if (activeSlot != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 880.dp)
                    .testTag("viewer_info_drawer"),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = BioTeal,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Viewing: ${activeSlot.name} (${activeSlot.category.label}) • " +
                                    "ID: ${activeSlot.id} • Size: ${activeSlot.sizeBadge} • " +
                                    "Status: ${if (memorySnapshot.loadedModelCount > 0) "Active (1 Model Loaded)" else "Disposed (0 Loaded)"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceWhite.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onToggleDrawer,
                            modifier = Modifier.testTag("viewer_drawer_toggle"),
                        ) {
                            Icon(
                                imageVector = if (uiState.infoDrawerExpanded) {
                                    Icons.Filled.KeyboardArrowDown
                                } else {
                                    Icons.Filled.KeyboardArrowUp
                                },
                                contentDescription = stringResource(R.string.viewer_drawer_toggle_cd),
                                tint = SlateLight,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.infoDrawerExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically(),
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = activeSlot.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateLight,
                            )
                            Text(
                                text = "Source: ${activeSlot.modelPath.ifBlank { "(placeholder)" }} • " +
                                    "geo:${memorySnapshot.activeGeometries} mat:${memorySnapshot.activeMaterials} tex:${memorySnapshot.activeTextures}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BioTeal.copy(alpha = 0.9f),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ObsidianBase)
                                    .border(1.dp, ObsidianOutline, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "NOTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BioTeal,
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (uiState.activeSlotNote.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.viewer_note_placeholder),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted,
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.activeSlotNote,
                                        onValueChange = onNoteChanged,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = IceWhite),
                                        cursorBrush = SolidColor(BioTeal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("viewer_note_input"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (active) BioTealContainer else ObsidianSurface,
        border = BorderStroke(1.dp, if (active) BioTeal else ObsidianOutline),
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = if (label != null) 12.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) BioTeal else IceWhite,
                modifier = Modifier.size(18.dp),
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) BioTeal else IceWhite,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyViewerStage(
    onBrowseLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceElevated)
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewInAr,
                    contentDescription = null,
                    tint = BioTeal,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = stringResource(R.string.viewer_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = IceWhite,
            )
            Text(
                text = stringResource(R.string.viewer_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
            )
            Button(
                onClick = onBrowseLibrary,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BioTeal,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("viewer_empty_browse_button"),
            ) {
                Text(
                    text = stringResource(R.string.viewer_empty_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PlaceholderStageCanvas(
    camera: ViewportCameraState,
    loopActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (loopActive) BioTeal.copy(alpha = 0.08f) else ObsidianSurfaceElevated.copy(alpha = 0.3f),
                    ObsidianVoid,
                ),
                center = Offset(size.width / 2f, size.height * 0.45f),
                radius = size.minDimension * 0.68f,
            )
        )

        val cx = size.width / 2f
        val cy = size.height * 0.45f
        val unit = (size.minDimension * 0.14f) * camera.zoomScale

        val yaw = Math.toRadians(camera.yawDegrees.toDouble())
        val pitch = Math.toRadians(camera.pitchDegrees.toDouble())
        val cosY = cos(yaw).toFloat()
        val sinY = sin(yaw).toFloat()
        val cosP = cos(pitch).toFloat()
        val sinP = sin(pitch).toFloat()

        fun project(x: Float, y: Float, z: Float): Offset {
            val rx = x * cosY - z * sinY
            val rz = x * sinY + z * cosY
            val ry = y * cosP - rz * sinP
            val depth = rz * cosP + y * sinP
            val perspective = 5.5f / (5.5f + depth * 0.35f)
            return Offset(
                x = cx + rx * unit * perspective,
                y = cy - ry * unit * perspective,
            )
        }

        val gridExtent = 2.4f
        val steps = 8
        for (i in 0..steps) {
            val t = -gridExtent + (gridExtent * 2f * i / steps)
            val isAxis = i == steps / 2
            val gridColor = if (isAxis) BioTeal.copy(alpha = 0.25f) else ObsidianOutline.copy(alpha = 0.5f)
            drawLine(gridColor, project(t, -1f, -gridExtent), project(t, -1f, gridExtent), if (isAxis) 1.5.dp.toPx() else 1.dp.toPx())
            drawLine(gridColor, project(-gridExtent, -1f, t), project(gridExtent, -1f, t), if (isAxis) 1.5.dp.toPx() else 1.dp.toPx())
        }

        drawWireCube(
            halfExtent = 1.0f,
            yOffset = 0f,
            color = if (loopActive) BioTeal.copy(alpha = 0.55f) else SlateMuted.copy(alpha = 0.38f),
            strokeWidth = 1.4.dp.toPx(),
            project = ::project,
        )

        val origin = project(0f, 0f, 0f)
        drawLine(Color(0xFFFF6B7A).copy(alpha = 0.8f), origin, project(0.75f, 0f, 0f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(BioTeal.copy(alpha = 0.85f), origin, project(0f, 0.75f, 0f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(BioCyan.copy(alpha = 0.85f), origin, project(0f, 0f, 0.75f), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(IceWhite.copy(alpha = 0.9f), radius = 3.5.dp.toPx(), center = origin)
    }
}

private fun DrawScope.drawWireCube(
    halfExtent: Float,
    yOffset: Float,
    color: Color,
    strokeWidth: Float,
    project: (Float, Float, Float) -> Offset,
) {
    val s = halfExtent
    val corners = listOf(
        project(-s, -s + yOffset, -s),
        project(s, -s + yOffset, -s),
        project(s, s + yOffset, -s),
        project(-s, s + yOffset, -s),
        project(-s, -s + yOffset, s),
        project(s, -s + yOffset, s),
        project(s, s + yOffset, s),
        project(-s, s + yOffset, s),
    )
    val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7,
    )
    edges.forEach { (a, b) ->
        drawLine(color = color, start = corners[a], end = corners[b], strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
}
