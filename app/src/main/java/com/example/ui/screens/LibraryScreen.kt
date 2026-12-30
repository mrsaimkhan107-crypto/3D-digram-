package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.BlurCircular
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MemorySnapshot
import com.example.core.ModelCategory
import com.example.core.ModelSlot
import com.example.ui.AppDestination
import com.example.ui.Bio3DUiState
import com.example.ui.LibraryLayoutMode
import com.example.ui.RegistryLoadState
import com.example.ui.components.OfflineSafetyBadge
import com.example.ui.components.SlotWireframeGlyph
import com.example.ui.components.TopCornerStatusPill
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
import com.example.ui.theme.StatusAmberContainer

@Composable
fun LibraryScreen(
    uiState: Bio3DUiState,
    memorySnapshot: MemorySnapshot,
    showInlineSafetyBadge: Boolean,
    onCategorySelected: (ModelCategory) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onLayoutModeChanged: (LibraryLayoutMode) -> Unit,
    onSlotClicked: (ModelSlot) -> Unit,
    onAddSlot: () -> Unit,
    onEditSlot: (ModelSlot) -> Unit,
    onInspectMemory: () -> Unit,
    onClearMemory: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 420.dp -> 2
            else -> 1
        }
        val compactHeader = maxWidth < 520.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Library heading and persistent top-corner status pill
            if (compactHeader) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.library_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.library_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TopCornerStatusPill(
                            activeDestination = AppDestination.LIBRARY,
                            loadedModelCount = memorySnapshot.loadedModelCount,
                            onInspectMemory = onInspectMemory,
                            onClearMemory = onClearMemory,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.library_title),
                            style = MaterialTheme.typography.displaySmall,
                            color = IceWhite,
                        )
                        Text(
                            text = stringResource(R.string.library_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateMuted,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    TopCornerStatusPill(
                        activeDestination = AppDestination.LIBRARY,
                        loadedModelCount = memorySnapshot.loadedModelCount,
                        onInspectMemory = onInspectMemory,
                        onClearMemory = onClearMemory,
                    )
                }
            }

            // Search bar + Grid/List mode switch + Add Slot CTA
            val hPad = if (compactHeader) 16.dp else 24.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchBarField(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChanged,
                    modifier = Modifier.weight(1f),
                )
                LayoutModeToggle(
                    mode = uiState.layoutMode,
                    onModeChange = onLayoutModeChanged,
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onAddSlot)
                        .testTag("add_slot_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = BioTealContainer,
                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = if (compactHeader) 10.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_slot_label),
                            tint = BioTeal,
                            modifier = Modifier.size(18.dp),
                        )
                        if (!compactHeader) {
                            Text(
                                text = stringResource(R.string.add_slot_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = BioTeal,
                            )
                        }
                    }
                }
            }

            // Category filter pills with counts
            CategoryFilterStrip(
                models = uiState.allModels,
                selected = uiState.selectedCategory,
                onSelect = onCategorySelected,
                contentPadding = PaddingValues(horizontal = hPad, vertical = 6.dp),
            )

            // Main registry content
            when (val regState = uiState.registryState) {
                RegistryLoadState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = BioTeal, strokeWidth = 2.5.dp)
                    }
                }

                is RegistryLoadState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = StatusAmber,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = regState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateLight,
                            )
                            Button(
                                onClick = onRetryLoad,
                                modifier = Modifier.testTag("retry_registry_button"),
                            ) {
                                Text("Retry Registry")
                            }
                        }
                    }
                }

                is RegistryLoadState.Ready -> {
                    val activeFolder = uiState.selectedCategory
                    val filtered = uiState.filteredModels
                    if (filtered.isEmpty()) {
                        EmptyFolderState(
                            folder = activeFolder,
                            isSearchFiltered = uiState.searchQuery.isNotBlank(),
                            onAddSlot = onAddSlot,
                            onClearSearch = { onSearchQueryChanged("") },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = hPad,
                                end = hPad,
                                top = 8.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item(key = "header_${activeFolder.name}") {
                                CategorySectionHeader(
                                    title = activeFolder.label,
                                    count = filtered.size,
                                    readyCount = filtered.count { it.isReady },
                                )
                            }

                            if (uiState.layoutMode == LibraryLayoutMode.LIST) {
                                items(filtered, key = { it.id }) { slot ->
                                    ModelSlotListRow(
                                        slot = slot,
                                        isLoaded = slot.loaded || memorySnapshot.activeModelId == slot.id,
                                        onClick = { onSlotClicked(slot) },
                                        onEdit = { onEditSlot(slot) },
                                    )
                                }
                            } else {
                                val chunked = filtered.chunked(columns)
                                items(
                                    items = chunked,
                                    key = { row -> "${activeFolder.name}_${row.joinToString("_") { it.id }}" },
                                ) { rowSlots ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowSlots.forEach { slot ->
                                            ModelSlotGridCard(
                                                slot = slot,
                                                isLoaded = slot.loaded || memorySnapshot.activeModelId == slot.id,
                                                onClick = { onSlotClicked(slot) },
                                                onEdit = { onEditSlot(slot) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(columns - rowSlots.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            if (showInlineSafetyBadge) {
                                item(key = "inline_safety_badge") {
                                    OfflineSafetyBadge(modifier = Modifier.fillMaxWidth())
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
private fun SearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .testTag("library_search_input"),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = IceWhite),
                    cursorBrush = SolidColor(BioTeal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear_search_cd),
                        tint = SlateMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutModeToggle(
    mode: LibraryLayoutMode,
    onModeChange: (LibraryLayoutMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onModeChange(LibraryLayoutMode.GRID) },
                modifier = Modifier
                    .background(if (mode == LibraryLayoutMode.GRID) BioTealContainer else ObsidianSurface)
                    .testTag("layout_grid_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = stringResource(R.string.view_grid_cd),
                    tint = if (mode == LibraryLayoutMode.GRID) BioTeal else SlateMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(
                onClick = { onModeChange(LibraryLayoutMode.LIST) },
                modifier = Modifier
                    .background(if (mode == LibraryLayoutMode.LIST) BioTealContainer else ObsidianSurface)
                    .testTag("layout_list_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ViewList,
                    contentDescription = stringResource(R.string.view_list_cd),
                    tint = if (mode == LibraryLayoutMode.LIST) BioTeal else SlateMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterStrip(
    models: List<ModelSlot>,
    selected: ModelCategory?,
    onSelect: (ModelCategory) -> Unit,
    contentPadding: PaddingValues,
) {
    val active = selected ?: ModelCategory.ZOOLOGY
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ModelCategory.entries.forEach { category ->
            val count = models.count { it.category == category }
            val isSelected = active == category
            val icon = folderIconFor(category)
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Tab) { onSelect(category) }
                    .testTag("folder_tab_${category.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) BioTealContainer else ObsidianSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) BioTeal else ObsidianOutline,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) BioTeal else SlateLight,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${category.label} [$count]",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) BioTeal else IceWhite,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

fun folderIconFor(category: ModelCategory): androidx.compose.ui.graphics.vector.ImageVector =
    when (category) {
        ModelCategory.PHYSICS -> Icons.Outlined.BlurCircular
        ModelCategory.CHEMISTRY -> Icons.Outlined.Science
        ModelCategory.BOTANY -> Icons.Outlined.Eco
        ModelCategory.ZOOLOGY -> Icons.Outlined.Biotech
    }

@Composable
private fun CategorySectionHeader(
    title: String,
    count: Int,
    readyCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = IceWhite,
            )
            Text(
                text = "$count slots",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
        }
        if (readyCount > 0) {
            Text(
                text = "$readyCount ready",
                style = MaterialTheme.typography.labelSmall,
                color = BioTeal,
            )
        }
    }
}

@Composable
private fun ModelSlotGridCard(
    slot: ModelSlot,
    isLoaded: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = when {
        isLoaded -> BioTeal
        slot.isReady -> BioTeal.copy(alpha = 0.65f)
        else -> ObsidianOutline
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("slot_card_${slot.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (slot.isReady) ObsidianSurface else ObsidianBase,
        border = BorderStroke(if (slot.isReady || isLoaded) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                SlotWireframeGlyph(
                    glyph = slot.glyph,
                    isReady = slot.isReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                )
                // Top-right edit/replace button (48dp touch target)
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("edit_slot_${slot.id}"),
                ) {
                    Icon(
                        imageVector = if (slot.isReady) Icons.Outlined.Edit else Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.replace_slot_cd),
                        tint = if (slot.isReady) BioTeal else SlateMuted.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (slot.isReady) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(BioTealContainer)
                            .border(1.dp, BioTeal.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(BioTeal)
                        )
                        Text(
                            text = if (isLoaded) "LOADED" else "READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = BioTeal,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = slot.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (slot.isReady) IceWhite else SlateLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (slot.estimatedSize.isNotBlank() && slot.estimatedSize != "—") {
                        "${slot.id} • ${slot.estimatedSize}"
                    } else {
                        slot.id
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (slot.hasModelPath) {
                        slot.modelPath
                    } else if (slot.isReady) {
                        stringResource(R.string.slot_status_ready)
                    } else {
                        stringResource(R.string.slot_status_coming_soon)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (slot.isReady) BioTeal.copy(alpha = 0.9f) else SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (slot.isReady) {
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_slot_${slot.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BioTeal),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BioTealContainer.copy(alpha = 0.45f),
                        contentColor = BioTeal,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ViewInAr,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLoaded) {
                            stringResource(R.string.slot_action_active)
                        } else {
                            stringResource(R.string.slot_action_open)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurfaceElevated.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.slot_action_locked),
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelSlotListRow(
    slot: ModelSlot,
    isLoaded: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("slot_row_${slot.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (slot.isReady) ObsidianSurface else ObsidianBase,
        border = BorderStroke(
            width = if (slot.isReady || isLoaded) 1.5.dp else 1.dp,
            color = if (slot.isReady || isLoaded) BioTeal.copy(alpha = 0.7f) else ObsidianOutline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SlotWireframeGlyph(
                glyph = slot.glyph,
                isReady = slot.isReady,
                modifier = Modifier.size(60.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = slot.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (slot.isReady) IceWhite else SlateLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = slot.modelPath.ifBlank { slot.description },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (slot.hasModelPath) BioTeal.copy(alpha = 0.85f) else SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${slot.id} • loaded:${if (isLoaded) "1" else "0"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (slot.isReady) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BioTealContainer,
                    border = BorderStroke(1.dp, BioTeal.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = if (isLoaded) "LOADED" else "READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = BioTeal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StatusAmberContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "SOON",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusAmber.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_row_${slot.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.replace_slot_cd),
                    tint = SlateLight,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyFolderState(
    folder: ModelCategory,
    isSearchFiltered: Boolean,
    onAddSlot: () -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isSearchFiltered) Icons.Outlined.Inventory2 else folderIconFor(folder),
                contentDescription = null,
                tint = BioTeal.copy(alpha = 0.78f),
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = if (isSearchFiltered) {
                    stringResource(R.string.empty_search_title)
                } else {
                    "${folder.label} folder is empty"
                },
                style = MaterialTheme.typography.titleMedium,
                color = IceWhite,
            )
            Text(
                text = if (isSearchFiltered) {
                    stringResource(R.string.empty_search_hint)
                } else {
                    "Add a custom .glb slot to ${folder.label} on demand."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
            )
            if (isSearchFiltered) {
                OutlinedButton(
                    onClick = onClearSearch,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BioTeal),
                    modifier = Modifier.testTag("reset_filter_button"),
                ) {
                    Text("Clear Search", color = BioTeal)
                }
            } else {
                Button(
                    onClick = onAddSlot,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BioTeal,
                        contentColor = ObsidianVoid,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_folder_add_slot"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add ${folder.label} Slot")
                }
            }
        }
    }
}
