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
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.AppDestination
import com.example.ui.Bio3DUiState
import com.example.ui.ViewportCameraState
import com.example.ui.components.TopCornerStatusPill
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusAmber
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen dark-obsidian viewport prepared for future on-demand 3D loading.
 * Uses only lightweight Compose Canvas projection (zero heavy meshes or engines).
 */
@Composable
fun ViewerScreen(
    uiState: Bio3DUiState,
    memorySnapshot: MemorySnapshot,
    onBack: () -> Unit,
    onResetCamera: () -> Unit,
    onOrbitCamera: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    onZoomCamera: (zoomFactor: Float) -> Unit,
    onToggleDrawer: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onInspectMemory: () -> Unit,
    onClearMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hardware/gesture back explicitly disposes the active scene and exits to Library.
    BackHandler(onBack = onBack)

    val activeSlot = uiState.activeSlot

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        if (activeSlot == null) {
            EmptyViewerStage(
                onBrowseLibrary = onBack,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Interactive empty isometric placeholder viewport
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

            // Subtle centered placeholder tag (no fake anatomy mesh!)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BioTealContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = stringResource(R.string.viewer_placeholder_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = BioTeal,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.viewer_placeholder_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted.copy(alpha = 0.85f),
                )
            }
        }

        // Top overlay bar: Back, Reset Camera, Status Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ObsidianOutline),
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
                }

                if (activeSlot != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onResetCamera)
                            .testTag("viewer_reset_camera_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, ObsidianOutline),
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.viewer_reset_camera_cd),
                                tint = BioTeal,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.viewer_reset_camera),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            TopCornerStatusPill(
                activeDestination = AppDestination.VIEWER,
                loadedModelCount = memorySnapshot.loadedModelCount,
                onInspectMemory = onInspectMemory,
                onClearMemory = onClearMemory,
            )
        }

        // Bottom info drawer (minimal: title + 1-line note area + lifecycle readout)
        if (activeSlot != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Lightweight camera readout pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBase.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "YAW %.0f°  •  PITCH %.0f°  •  %.2f×  •  LOOP: %s",
                            uiState.camera.yawDegrees,
                            uiState.camera.pitchDegrees,
                            uiState.camera.zoomScale,
                            if (memorySnapshot.renderLoopActive) "ACTIVE" else "STOPPED",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (memorySnapshot.renderLoopActive) BioTeal else StatusAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                // Minimal collapsible bottom drawer
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("viewer_info_drawer"),
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, ObsidianOutline),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(BioTeal)
                                )
                                Column {
                                    Text(
                                        text = activeSlot.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = IceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${activeSlot.category.label} • ${activeSlot.id} • geo:${memorySnapshot.activeGeometries} mat:${memorySnapshot.activeMaterials} tex:${memorySnapshot.activeTextures}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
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
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = activeSlot.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianBase)
                                        .border(1.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.viewer_note_label).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BioTeal,
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (uiState.activeSlotNote.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.viewer_note_placeholder),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

/**
 * Lightweight 3D-projected wireframe bounding box + floor grid + XYZ axes gizmo.
 * Strictly procedural Compose Canvas (no meshes, no textures, zero extra RAM).
 */
@Composable
private fun PlaceholderStageCanvas(
    camera: ViewportCameraState,
    loopActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        // Subtle radial ambient studio glow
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

        // Ground stage grid (-2..2)
        val gridExtent = 2.4f
        val steps = 8
        for (i in 0..steps) {
            val t = -gridExtent + (gridExtent * 2f * i / steps)
            val isAxis = i == steps / 2
            val gridColor = if (isAxis) BioTeal.copy(alpha = 0.25f) else ObsidianOutline.copy(alpha = 0.5f)
            drawLine(
                color = gridColor,
                start = project(t, -1f, -gridExtent),
                end = project(t, -1f, gridExtent),
                strokeWidth = if (isAxis) 1.5.dp.toPx() else 1.dp.toPx(),
            )
            drawLine(
                color = gridColor,
                start = project(-gridExtent, -1f, t),
                end = project(gridExtent, -1f, t),
                strokeWidth = if (isAxis) 1.5.dp.toPx() else 1.dp.toPx(),
            )
        }

        // Empty bounding cube representing future mounted model container
        drawWireCube(
            halfExtent = 1.0f,
            yOffset = 0f,
            color = if (loopActive) BioTeal.copy(alpha = 0.55f) else SlateMuted.copy(alpha = 0.38f),
            strokeWidth = 1.4.dp.toPx(),
            project = ::project,
        )

        // Subtle XYZ axes gizmo anchored at cube center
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
