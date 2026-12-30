package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LifecycleEvent
import com.example.core.LifecycleEventType
import com.example.core.MemorySnapshot
import com.example.ui.AppDestination
import com.example.ui.components.OfflineSafetyBadge
import com.example.ui.components.TopCornerStatusPill
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusDanger
import java.util.Locale

@Composable
fun MemoryScreen(
    memorySnapshot: MemorySnapshot,
    onBack: () -> Unit,
    onClearMemory: () -> Unit,
    onRefreshHeap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val wide = maxWidth >= 680.dp
        val hPad = if (wide) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Status Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = hPad, end = hPad, top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.memory_title),
                        style = if (wide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
                        color = IceWhite,
                    )
                    Text(
                        text = stringResource(R.string.memory_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                TopCornerStatusPill(
                    activeDestination = AppDestination.MEMORY,
                    loadedModelCount = memorySnapshot.loadedModelCount,
                    onInspectMemory = onRefreshHeap,
                    onClearMemory = onClearMemory,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "metrics_section") {
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RuntimeHeapCard(
                                snapshot = memorySnapshot,
                                onRefresh = onRefreshHeap,
                                modifier = Modifier.weight(1f),
                            )
                            ActiveSceneCard(
                                snapshot = memorySnapshot,
                                onClearMemory = onClearMemory,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RuntimeHeapCard(
                                snapshot = memorySnapshot,
                                onRefresh = onRefreshHeap,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ActiveSceneCard(
                                snapshot = memorySnapshot,
                                onClearMemory = onClearMemory,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item(key = "policy_badge") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianBase,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Low-RAM Safety Guarantees",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite,
                            )
                            Text(
                                text = "Assets are never preloaded. Only 0 or 1 scene handle may reside in memory, and exiting the Viewer or switching slots immediately clears geometries, materials, textures, and halts the render loop.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateLight,
                            )
                            OfflineSafetyBadge(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                item(key = "log_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.memory_lifecycle_log),
                            style = MaterialTheme.typography.titleLarge,
                            color = IceWhite,
                        )
                        Text(
                            text = "${memorySnapshot.eventLog.size} events",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }

                if (memorySnapshot.eventLog.isEmpty()) {
                    item(key = "log_empty") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.memory_log_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(memorySnapshot.eventLog, key = { it.id }) { event ->
                        LifecycleLogRow(event = event)
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeHeapCard(
    snapshot: MemorySnapshot,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heap = snapshot.runtimeHeap
    val progress = if (heap.maxMb > 0f) (heap.usedMb / heap.maxMb).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = BioCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.memory_jvm_heap),
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite,
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.1f MB", heap.usedMb),
                    style = MaterialTheme.typography.labelMedium,
                    color = BioCyan,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = BioTeal,
                trackColor = ObsidianBase,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = String.format(Locale.US, "Free: %.1f MB", heap.freeMb),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Text(
                    text = String.format(Locale.US, "Max: %.0f MB", heap.maxMb),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }

            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("memory_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = SlateLight,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Sample Heap Now", color = SlateLight)
            }
        }
    }
}

@Composable
private fun ActiveSceneCard(
    snapshot: MemorySnapshot,
    onClearMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasScene = snapshot.loadedModelCount > 0

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, if (hasScene) BioTeal.copy(alpha = 0.65f) else ObsidianOutline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.memory_scene_state),
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (hasScene) BioTealContainer else ObsidianBase,
                ) {
                    Text(
                        text = "${snapshot.loadedModelCount}/1 LOADED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasScene) BioTeal else SlateMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = if (hasScene) {
                    "${snapshot.activeModelName} (${snapshot.activeModelId})"
                } else {
                    stringResource(R.string.memory_no_scene)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (hasScene) IceWhite else SlateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (hasScene) {
                val pathDisplay = snapshot.activeModelPath?.ifBlank { "(empty placeholder path)" } ?: "(empty)"
                Text(
                    text = "Path: $pathDisplay",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!snapshot.activeLoadDetail.isNullOrBlank()) {
                    Text(
                        text = snapshot.activeLoadDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = BioTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Loop: ${if (snapshot.renderLoopActive) stringResource(R.string.memory_loop_active) else stringResource(R.string.memory_loop_stopped)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snapshot.renderLoopActive) BioTeal else StatusAmber,
                )
                Text(
                    text = "Disposals: ${snapshot.totalDisposals}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }

            Button(
                onClick = onClearMemory,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BioTeal,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("memory_screen_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CleaningServices,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hasScene) {
                        stringResource(R.string.memory_dispose_scene)
                    } else {
                        stringResource(R.string.memory_clear_all)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun LifecycleLogRow(event: LifecycleEvent) {
    val dotColor = when (event.type) {
        LifecycleEventType.MOUNT -> BioTeal
        LifecycleEventType.DISPOSE -> StatusAmber
        LifecycleEventType.CLEAR_MEMORY -> BioCyan
        LifecycleEventType.LOOP_STOP -> StatusDanger
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBase,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = event.type.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = dotColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = event.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                }
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateLight,
                )
            }
        }
    }
}
