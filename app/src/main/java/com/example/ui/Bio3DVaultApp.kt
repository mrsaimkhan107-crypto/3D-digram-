package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.Bio3DVaultLogoMark
import com.example.ui.components.OfflineSafetyBadge
import com.example.ui.components.SlotEditorDialog
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ViewerScreen
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianRail
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateMuted

@Composable
fun Bio3DVaultApp(
    viewModel: Bio3DViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val memorySnapshot by viewModel.memorySnapshot.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Pause render loop immediately when the app leaves foreground (4 GB RAM safety).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onActivityPaused()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    val isViewerFullScreen = uiState.destination == AppDestination.VIEWER

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useSideRail = maxWidth >= 700.dp && !isViewerFullScreen

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
            bottomBar = {
                if (!useSideRail && !isViewerFullScreen) {
                    VaultBottomNavBar(
                        active = uiState.destination,
                        onSelect = viewModel::navigateTo,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useSideRail) {
                    VaultSideNavigationRail(
                        active = uiState.destination,
                        onSelect = viewModel::navigateTo,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(224.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (isViewerFullScreen) {
                                Modifier
                            } else {
                                Modifier.statusBarsPadding()
                            }
                        )
                ) {
                    Crossfade(
                        targetState = uiState.destination,
                        animationSpec = tween(durationMillis = 200),
                        label = "destination_crossfade",
                    ) { destination ->
                        when (destination) {
                            AppDestination.LIBRARY -> {
                                LibraryScreen(
                                    uiState = uiState,
                                    memorySnapshot = memorySnapshot,
                                    showInlineSafetyBadge = !useSideRail,
                                    onCategorySelected = viewModel::selectCategory,
                                    onSearchQueryChanged = viewModel::updateSearchQuery,
                                    onLayoutModeChanged = viewModel::setLayoutMode,
                                    onSlotClicked = viewModel::openSlot,
                                    onAddSlot = viewModel::openAddSlotDialog,
                                    onEditSlot = viewModel::openReplaceSlotDialog,
                                    onInspectMemory = { viewModel.navigateTo(AppDestination.MEMORY) },
                                    onClearMemory = viewModel::clearMemoryAndReturnIfMounted,
                                    onRetryLoad = viewModel::loadRegistry,
                                )
                            }

                            AppDestination.VIEWER -> {
                                ViewerScreen(
                                    uiState = uiState,
                                    memorySnapshot = memorySnapshot,
                                    onBack = viewModel::exitViewerToLibrary,
                                    onDisposeAndUnload = { viewModel.disposeAndReturnToLibrary() },
                                    onResetCamera = viewModel::resetCamera,
                                    onOrbitCamera = viewModel::orbitCamera,
                                    onZoomCamera = viewModel::zoomCamera,
                                    onExplodeChanged = viewModel::setExplodeFraction,
                                    onToggleWireframe = viewModel::toggleWireframe,
                                    onSelectFlowerPart = viewModel::selectFlowerPart,
                                    onSelectEmbryoSacPart = viewModel::selectEmbryoSacPart,
                                    onSelectOvulePart = viewModel::selectOvulePart,
                                    onSelectMaleReproPart = viewModel::selectMaleReproPart,
                                    onSelectFemaleReproPart = viewModel::selectFemaleReproPart,
                                    onSelectHumanSpermPart = viewModel::selectHumanSpermPart,
                                    onSelectTubulePart = viewModel::selectTubulePart,
                                    onSelectOvaryPart = viewModel::selectOvaryPart,
                                    onSelectSpermatoPart = viewModel::selectSpermatoPart,
                                    onSelectOogenesisPart = viewModel::selectOogenesisPart,
                                    onMenstrualDayChanged = viewModel::setMenstrualDay,
                                    onToggleMenstrualPlayback = viewModel::toggleMenstrualPlayback,
                                    onSelectMenstrualBand = viewModel::selectMenstrualBand,
                                    onSelectFolder = viewModel::selectCategory,
                                    onToggleDrawer = viewModel::toggleInfoDrawer,
                                    onNoteChanged = viewModel::updateNoteForActiveSlot,
                                    onInspectMemory = { viewModel.navigateTo(AppDestination.MEMORY) },
                                )
                            }

                            AppDestination.MEMORY -> {
                                MemoryScreen(
                                    memorySnapshot = memorySnapshot,
                                    onBack = { viewModel.navigateTo(AppDestination.LIBRARY) },
                                    onClearMemory = viewModel::clearMemory,
                                    onRefreshHeap = { viewModel.memoryManager.refreshHeap() },
                                )
                            }
                        }
                    }
                }
            }
        }

        val editor = uiState.slotEditor
        if (editor != null) {
            val targetSlot = editor.targetSlotId?.let { targetId ->
                uiState.allModels.firstOrNull { it.id == targetId }
            }
            SlotEditorDialog(
                editor = editor,
                onUpdate = viewModel::updateSlotEditor,
                onSave = viewModel::saveSlotFromEditor,
                onRemove = targetSlot?.let { slot -> { viewModel.removeSlot(slot) } },
                onDismiss = viewModel::dismissSlotEditor,
            )
        }
    }
}

private data class NavEntry(
    val destination: AppDestination,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String,
)

private val vaultNavEntries = listOf(
    NavEntry(
        destination = AppDestination.LIBRARY,
        labelRes = R.string.nav_library,
        activeIcon = Icons.Filled.CollectionsBookmark,
        inactiveIcon = Icons.Outlined.CollectionsBookmark,
        testTag = "nav_library",
    ),
    NavEntry(
        destination = AppDestination.VIEWER,
        labelRes = R.string.nav_viewer,
        activeIcon = Icons.Filled.ViewInAr,
        inactiveIcon = Icons.Outlined.ViewInAr,
        testTag = "nav_viewer",
    ),
    NavEntry(
        destination = AppDestination.MEMORY,
        labelRes = R.string.nav_memory,
        activeIcon = Icons.Filled.Memory,
        inactiveIcon = Icons.Outlined.Memory,
        testTag = "nav_memory",
    ),
)

@Composable
private fun VaultSideNavigationRail(
    active: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(ObsidianRail)
            .border(width = 1.dp, color = ObsidianOutlineSubtle)
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Bio3DVaultLogoMark(modifier = Modifier.size(56.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                vaultNavEntries.forEach { entry ->
                    val selected = entry.destination == active
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) BioTealContainer else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) BioTeal.copy(alpha = 0.45f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable(role = Role.Tab) { onSelect(entry.destination) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("rail_${entry.testTag}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) entry.activeIcon else entry.inactiveIcon,
                            contentDescription = null,
                            tint = if (selected) BioTeal else SlateMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(entry.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IceWhite else SlateMuted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        OfflineSafetyBadge(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun VaultBottomNavBar(
    active: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianRail)
            .border(width = 1.dp, color = ObsidianOutlineSubtle)
    ) {
        NavigationBar(
            containerColor = ObsidianRail,
            contentColor = IceWhite,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
            modifier = Modifier.height(72.dp),
        ) {
            vaultNavEntries.forEach { entry ->
                val selected = entry.destination == active
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(entry.destination) },
                    modifier = Modifier.testTag("bottom_${entry.testTag}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) entry.activeIcon else entry.inactiveIcon,
                            contentDescription = stringResource(entry.labelRes),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(entry.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BioTeal,
                        selectedTextColor = BioTeal,
                        indicatorColor = BioTealContainer,
                        unselectedIconColor = SlateMuted,
                        unselectedTextColor = SlateMuted,
                    ),
                )
            }
        }
    }
}
