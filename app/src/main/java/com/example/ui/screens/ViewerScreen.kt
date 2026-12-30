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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import com.example.core.ModelCategory
import com.example.ui.Bio3DUiState
import com.example.ui.ViewportCameraState
import com.example.ui.components.AngiospermOvule3DViewport
import com.example.ui.components.EmbryoSac3DViewport
import com.example.ui.components.EmbryoSacPartId
import com.example.ui.components.FemaleRepro3DViewport
import com.example.ui.components.FemaleReproPartId
import com.example.ui.components.Flower3DViewport
import com.example.ui.components.FlowerPartId
import com.example.ui.components.HumanOvary3DViewport
import com.example.ui.components.HumanSperm3DViewport
import com.example.ui.components.MaleRepro3DViewport
import com.example.ui.components.MaleReproPartId
import com.example.ui.components.MenstrualBandId
import com.example.ui.components.MenstrualCycleEngine
import com.example.ui.components.MenstrualCycleViewport
import com.example.ui.components.Oogenesis3DViewport
import com.example.ui.components.OogenesisPartId
import com.example.ui.components.OvaryPartId
import com.example.ui.components.OvulePartId
import com.example.ui.components.SeminiferousTubule3DViewport
import com.example.ui.components.SpermPartId
import com.example.ui.components.Spermatogenesis3DViewport
import com.example.ui.components.SpermatoPartId
import com.example.ui.components.TubulePartId
import kotlin.math.roundToInt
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
    onSelectEmbryoSacPart: (EmbryoSacPartId?) -> Unit,
    onSelectOvulePart: (OvulePartId?) -> Unit,
    onSelectMaleReproPart: (MaleReproPartId?) -> Unit,
    onSelectFemaleReproPart: (FemaleReproPartId?) -> Unit,
    onSelectHumanSpermPart: (SpermPartId?) -> Unit,
    onSelectTubulePart: (TubulePartId?) -> Unit,
    onSelectOvaryPart: (OvaryPartId?) -> Unit,
    onSelectSpermatoPart: (SpermatoPartId?) -> Unit,
    onSelectOogenesisPart: (OogenesisPartId?) -> Unit,
    onMenstrualDayChanged: (Float) -> Unit,
    onToggleMenstrualPlayback: () -> Unit,
    onSelectMenstrualBand: (MenstrualBandId?) -> Unit,
    onSelectFolder: (ModelCategory) -> Unit,
    onToggleDrawer: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onInspectMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hardware/gesture back explicitly invokes MemoryManager cleanup before returning to Library.
    BackHandler(onBack = onBack)

    val activeSlot = uiState.activeSlot
    val flowerScene = uiState.activeFlowerScene
    val embryoSacScene = uiState.activeEmbryoSacScene
    val ovuleScene = uiState.activeOvuleScene
    val maleReproScene = uiState.activeMaleReproScene
    val femaleReproScene = uiState.activeFemaleReproScene
    val menstrualScene = uiState.activeMenstrualScene
    val humanSpermScene = uiState.activeHumanSpermScene
    val tubuleScene = uiState.activeTubuleScene
    val ovaryScene = uiState.activeOvaryScene
    val spermatoScene = uiState.activeSpermatoScene
    val oogenesisScene = uiState.activeOogenesisScene
    val has3DScene = flowerScene != null || embryoSacScene != null || ovuleScene != null ||
        maleReproScene != null || femaleReproScene != null || menstrualScene != null ||
        humanSpermScene != null || tubuleScene != null || ovaryScene != null ||
        spermatoScene != null || oogenesisScene != null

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
        } else if (oogenesisScene != null) {
            Oogenesis3DViewport(
                sceneData = oogenesisScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedOogenesisPart,
                onSelectPart = onSelectOogenesisPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (spermatoScene != null) {
            Spermatogenesis3DViewport(
                sceneData = spermatoScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedSpermatoPart,
                onSelectPart = onSelectSpermatoPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (ovaryScene != null) {
            HumanOvary3DViewport(
                sceneData = ovaryScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedOvaryPart,
                onSelectPart = onSelectOvaryPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (tubuleScene != null) {
            SeminiferousTubule3DViewport(
                sceneData = tubuleScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedTubulePart,
                onSelectPart = onSelectTubulePart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (humanSpermScene != null) {
            HumanSperm3DViewport(
                sceneData = humanSpermScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedHumanSpermPart,
                onSelectPart = onSelectHumanSpermPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (ovuleScene != null) {
            AngiospermOvule3DViewport(
                sceneData = ovuleScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedOvulePart,
                onSelectPart = onSelectOvulePart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (embryoSacScene != null) {
            EmbryoSac3DViewport(
                sceneData = embryoSacScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedEmbryoSacPart,
                onSelectPart = onSelectEmbryoSacPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (menstrualScene != null) {
            MenstrualCycleViewport(
                sceneData = menstrualScene,
                selectedDay = uiState.menstrualDay,
                wireframeMode = uiState.wireframeMode,
                selectedBand = uiState.selectedMenstrualBand,
                onDayChanged = onMenstrualDayChanged,
                onSelectBand = onSelectMenstrualBand,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (femaleReproScene != null) {
            FemaleRepro3DViewport(
                sceneData = femaleReproScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedFemaleReproPart,
                onSelectPart = onSelectFemaleReproPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (maleReproScene != null) {
            MaleRepro3DViewport(
                sceneData = maleReproScene,
                camera = uiState.camera,
                explodeFraction = uiState.explodeFraction,
                wireframeMode = uiState.wireframeMode,
                selectedPart = uiState.selectedMaleReproPart,
                onSelectPart = onSelectMaleReproPart,
                onOrbitCamera = onOrbitCamera,
                onZoomCamera = onZoomCamera,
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
                                "Bio3D Vault • ${activeSlot.category.label} • ${activeSlot.name}"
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
                            ToolbarActionChip(
                                icon = Icons.Filled.Refresh,
                                label = if (wideToolbar) "Reset View" else null,
                                contentDescription = "Reset View",
                                active = false,
                                onClick = onResetCamera,
                                testTag = "viewer_reset_camera_button",
                            )

                            if (menstrualScene != null && wideToolbar) {
                                val dayInt = uiState.menstrualDay.roundToInt().coerceIn(1, 28)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    IconButton(
                                        onClick = onToggleMenstrualPlayback,
                                        modifier = Modifier.testTag("cycle_play_pause_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isMenstrualPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (uiState.isMenstrualPlaying) "Pause Cycle" else "Play Cycle",
                                            tint = if (uiState.isMenstrualPlaying) Color(0xFFF5C94C) else BioCyan,
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Day $dayInt / Play",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceWhite,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Slider(
                                            value = uiState.menstrualDay,
                                            onValueChange = onMenstrualDayChanged,
                                            valueRange = 1f..28f,
                                            modifier = Modifier
                                                .width(126.dp)
                                                .height(24.dp)
                                                .testTag("cycle_day_slider"),
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFFF5C94C),
                                                activeTrackColor = BioCyan,
                                                inactiveTrackColor = ObsidianOutline,
                                            ),
                                        )
                                    }
                                }
                            } else if (has3DScene && wideToolbar) {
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
                                            .width(110.dp)
                                            .testTag("explode_slider"),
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

                            if (has3DScene) {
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

                    // Compact secondary row for Day/Play or Explode slider on narrow portrait screens
                    if (menstrualScene != null && !wideToolbar) {
                        val dayInt = uiState.menstrualDay.roundToInt().coerceIn(1, 28)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = onToggleMenstrualPlayback,
                                modifier = Modifier.testTag("cycle_play_pause_button_compact"),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMenstrualPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (uiState.isMenstrualPlaying) "Pause Cycle" else "Play Cycle",
                                    tint = if (uiState.isMenstrualPlaying) Color(0xFFF5C94C) else BioCyan,
                                )
                            }
                            Text(
                                text = "Day $dayInt",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5C94C),
                                fontWeight = FontWeight.Bold,
                            )
                            Slider(
                                value = uiState.menstrualDay,
                                onValueChange = onMenstrualDayChanged,
                                valueRange = 1f..28f,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cycle_day_slider_compact"),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFF5C94C),
                                    activeTrackColor = BioCyan,
                                    inactiveTrackColor = ObsidianOutline,
                                ),
                            )
                        }
                    } else if (has3DScene && !wideToolbar) {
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

            // Secondary row: 4-folder pill bar (wide) + Active Memory pill
            if (activeSlot != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (wideToolbar) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ModelCategory.entries.forEach { cat ->
                                val count = uiState.allModels.count { it.category == cat }
                                val isCurrent = activeSlot.category == cat
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Tab) { onSelectFolder(cat) }
                                        .testTag("viewer_folder_${cat.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) BioTealContainer else ObsidianSurface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, if (isCurrent) BioTeal else ObsidianOutline),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = folderIconFor(cat),
                                            contentDescription = null,
                                            tint = if (isCurrent) BioTeal else SlateLight,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (isCurrent) "${cat.label} [$count] • Active" else "${cat.label} [$count]",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) BioTeal else SlateLight,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onInspectMemory)
                            .testTag("viewer_memory_badge"),
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianSurface.copy(alpha = 0.88f),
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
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
                            val selectedOogenesis = uiState.selectedOogenesisPart
                            val selectedSpermato = uiState.selectedSpermatoPart
                            val selectedOvary = uiState.selectedOvaryPart
                            val selectedTubule = uiState.selectedTubulePart
                            val selectedHumanSperm = uiState.selectedHumanSpermPart
                            val selectedOvule = uiState.selectedOvulePart
                            val selectedEmbryoSac = uiState.selectedEmbryoSacPart
                            val selectedFemaleRepro = uiState.selectedFemaleReproPart
                            val selectedRepro = uiState.selectedMaleReproPart
                            val selectedFlower = uiState.selectedFlowerPart

                            if (selectedOogenesis != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("oogenesis_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedOogenesis.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedOogenesis.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedOogenesis.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedSpermato != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spermato_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedSpermato.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedSpermato.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedSpermato.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedOvary != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ovary_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedOvary.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedOvary.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedOvary.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedTubule != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tubule_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedTubule.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedTubule.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedTubule.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedHumanSperm != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sperm_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedHumanSperm.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedHumanSperm.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedHumanSperm.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedOvule != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ovule_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedOvule.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedOvule.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedOvule.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedEmbryoSac != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("embryo_sac_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedEmbryoSac.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedEmbryoSac.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedEmbryoSac.ncertDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (menstrualScene != null) {
                                val dayInt = uiState.menstrualDay.roundToInt().coerceIn(1, 28)
                                val phase = MenstrualCycleEngine.phaseForDay(dayInt)
                                val note = MenstrualCycleEngine.ncertNoteFor(dayInt, uiState.selectedMenstrualBand)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = phase.bannerColor.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, phase.accentColor.copy(alpha = 0.72f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("menstrual_ncert_note_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(phase.accentColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "Day $dayInt • ${phase.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = phase.accentColor,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedFemaleRepro != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("female_repro_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedFemaleRepro.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedFemaleRepro.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedFemaleRepro.ncertFunction,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedRepro != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("repro_ncert_function_panel"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(selectedRepro.wireColor)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "${selectedRepro.title} (Class 12 NCERT)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BioTeal,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = selectedRepro.ncertFunction,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IceWhite,
                                            )
                                        }
                                    }
                                }
                            } else if (selectedFlower != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BioTealContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "${selectedFlower.title} — ${selectedFlower.subtitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BioTeal,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = selectedFlower.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IceWhite,
                                        )
                                    }
                                }
                            } else if (oogenesisScene != null) {
                                Text(
                                    text = "Oogenesis begins during embryonic development. 1 Primary Oocyte (2n) produces 1 large functional Ovum (n) and polar bodies via unequal meiosis. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (spermatoScene != null) {
                                Text(
                                    text = "1 Primary Spermatocyte (2n) produces 4 haploid Spermatozoa (n) via Meiosis I, Meiosis II, and Spermiogenesis. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (ovaryScene != null) {
                                Text(
                                    text = "Ovarian stroma is divided into outer cortex (follicles) and inner medulla (blood vessels). Mature Graafian follicle ruptures to release ovum. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (tubuleScene != null) {
                                Text(
                                    text = "Inside each seminiferous tubule: male germ cells (spermatogenesis) and Sertoli cells (nutrition). Leydig cells outside secrete androgens. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (humanSpermScene != null) {
                                Text(
                                    text = "Acrosome is filled with enzymes that help fertilization of ovum. Middle piece possesses numerous mitochondria producing ATP for tail movement. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (ovuleScene != null) {
                                Text(
                                    text = "Inverted (anatropous) ovule attached to placenta via funicle. Protective integuments encircle the nucellus except at the micropyle. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (embryoSacScene != null) {
                                Text(
                                    text = "Typical angiosperm embryo sac at maturity is 8-nucleate and 7-celled. Filiform apparatus guides pollen tube entry into synergid. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (femaleReproScene != null) {
                                Text(
                                    text = "Primary sex organs (ovaries) produce female gametes & hormones. Accessory ducts include oviducts (fallopian tubes), uterus, and vagina. Fertilization takes place at the ampullary-isthmic junction. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else if (maleReproScene != null) {
                                Text(
                                    text = "Accessory ducts pathway: Testis → Rete Testis → Vasa Efferentia → Epididymis → Vas Deferens → Ejaculatory Duct → Urethra. Tap any pin for NCERT details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            } else {
                                Text(
                                    text = activeSlot.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateLight,
                                )
                            }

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
