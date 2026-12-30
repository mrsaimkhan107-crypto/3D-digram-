package com.example.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight contract representing any disposable GPU/CPU resource container
 * (future 3D scene buffers, geometries, materials, textures).
 */
interface DisposableResource {
    val label: String
    fun dispose()
}

/**
 * Active scene container held by the MemoryManager.
 * Enforces strict single-scene residency (0 or 1 loaded model at any moment).
 */
class ActiveSceneHandle(
    val modelId: String,
    val modelName: String,
    val mountedAtMs: Long = System.currentTimeMillis(),
) {
    val geometries: MutableList<DisposableResource> = mutableListOf()
    val materials: MutableList<DisposableResource> = mutableListOf()
    val textures: MutableList<DisposableResource> = mutableListOf()

    @Volatile
    var renderLoopActive: Boolean = true
        private set

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun stopRenderLoop() {
        renderLoopActive = false
    }

    /**
     * Explicitly stops the render loop and disposes/clears all geometries,
     * materials, and textures attached to this scene handle.
     */
    fun disposeAll(): DisposedCounts {
        if (isDisposed) {
            return DisposedCounts(0, 0, 0)
        }
        renderLoopActive = false
        val geoCount = geometries.size
        val matCount = materials.size
        val texCount = textures.size

        geometries.forEach { it.dispose() }
        materials.forEach { it.dispose() }
        textures.forEach { it.dispose() }

        geometries.clear()
        materials.clear()
        textures.clear()
        isDisposed = true
        return DisposedCounts(geoCount, matCount, texCount)
    }
}

data class DisposedCounts(
    val geometries: Int,
    val materials: Int,
    val textures: Int,
)

enum class LifecycleEventType {
    MOUNT,
    DISPOSE,
    CLEAR_MEMORY,
    LOOP_STOP,
}

data class LifecycleEvent(
    val id: Long,
    val timestamp: String,
    val type: LifecycleEventType,
    val message: String,
)

data class RuntimeHeapStats(
    val usedMb: Float,
    val freeMb: Float,
    val maxMb: Float,
)

/**
 * Immutable UI snapshot of active scene residency, resource pools, and real JVM heap metrics.
 */
data class MemorySnapshot(
    val activeModelId: String? = null,
    val activeModelName: String? = null,
    val loadedModelCount: Int = 0,
    val renderLoopActive: Boolean = false,
    val activeGeometries: Int = 0,
    val activeMaterials: Int = 0,
    val activeTextures: Int = 0,
    val totalDisposals: Int = 0,
    val lastDisposeReason: String? = null,
    val runtimeHeap: RuntimeHeapStats = readRuntimeHeapStats(),
    val eventLog: List<LifecycleEvent> = emptyList(),
)

/**
 * Centralized low-RAM lifecycle utility for Bio3D Vault.
 *
 * Designed for 4 GB RAM Android tablets:
 * - Zero auto-preloading on startup (loadedModelCount starts at 0)
 * - Strictly 0 or 1 active scene handle at a time
 * - Explicit disposal hook for scene, geometries, materials, textures, and render loop
 */
class MemoryManager(
    private val runtimeHeapReader: () -> RuntimeHeapStats = ::readRuntimeHeapStats,
    private val clockFormatter: () -> String = ::formatNow,
    private val maxLogEntries: Int = 24,
) {
    private var activeScene: ActiveSceneHandle? = null
    private var nextEventId = 1L

    private val _snapshot = MutableStateFlow(
        MemorySnapshot(runtimeHeap = runtimeHeapReader())
    )
    val snapshot: StateFlow<MemorySnapshot> = _snapshot.asStateFlow()

    /**
     * Mounts a lightweight empty placeholder scene for the selected slot.
     * Any previously mounted scene is explicitly disposed BEFORE mounting the new one.
     */
    fun mountPlaceholderScene(slot: ModelSlot): ActiveSceneHandle {
        val current = activeScene
        if (current != null && !current.isDisposed && current.modelId == slot.id) {
            refreshHeap()
            return current
        }

        if (current != null) {
            disposeActiveScene(reason = "Switched model to ${slot.name}")
        }

        val handle = ActiveSceneHandle(
            modelId = slot.id,
            modelName = slot.name,
        )
        activeScene = handle

        appendEvent(
            type = LifecycleEventType.MOUNT,
            message = "Mounted empty placeholder: ${slot.name} (${slot.id}) • 0 meshes",
        )
        publishState()
        return handle
    }

    /**
     * Halts the render loop without unmounting the scene (e.g., app backgrounded).
     */
    fun pauseRenderLoop(reason: String = "Activity paused") {
        val scene = activeScene ?: return
        if (!scene.renderLoopActive || scene.isDisposed) return
        scene.stopRenderLoop()
        appendEvent(
            type = LifecycleEventType.LOOP_STOP,
            message = "Stopped render loop ($reason)",
        )
        publishState()
    }

    /**
     * Explicitly stops the render loop and clears geometries, materials, and textures
     * for the active scene handle, returning loaded model count to 0.
     */
    fun disposeActiveScene(
        reason: String = "Exited viewer",
        requestGcHint: Boolean = false,
    ) {
        val scene = activeScene
        if (scene != null) {
            val counts = scene.disposeAll()
            activeScene = null
            _snapshot.update { prev ->
                prev.copy(
                    totalDisposals = prev.totalDisposals + 1,
                    lastDisposeReason = reason,
                )
            }
            appendEvent(
                type = if (requestGcHint) LifecycleEventType.CLEAR_MEMORY else LifecycleEventType.DISPOSE,
                message = "Disposed ${scene.modelName} ($reason) • " +
                    "geo:${counts.geometries} mat:${counts.materials} tex:${counts.textures} • loop:STOP",
            )
        } else if (requestGcHint) {
            _snapshot.update { prev ->
                prev.copy(
                    totalDisposals = prev.totalDisposals + 1,
                    lastDisposeReason = reason,
                )
            }
            appendEvent(
                type = LifecycleEventType.CLEAR_MEMORY,
                message = "Manual clear ($reason) • vault already idle (0 scenes)",
            )
        }

        if (requestGcHint) {
            // Safe hint on explicit manual clear for 4 GB RAM tablets.
            System.gc()
        }
        publishState()
    }

    fun clearMemoryManual() {
        disposeActiveScene(reason = "Manual Clear Memory", requestGcHint = true)
    }

    fun refreshHeap() {
        _snapshot.update { it.copy(runtimeHeap = runtimeHeapReader()) }
    }

    private fun appendEvent(type: LifecycleEventType, message: String) {
        val event = LifecycleEvent(
            id = nextEventId++,
            timestamp = clockFormatter(),
            type = type,
            message = message,
        )
        _snapshot.update { prev ->
            prev.copy(eventLog = (listOf(event) + prev.eventLog).take(maxLogEntries))
        }
    }

    private fun publishState() {
        val scene = activeScene
        val isActive = scene != null && !scene.isDisposed
        _snapshot.update { prev ->
            prev.copy(
                activeModelId = if (isActive) scene?.modelId else null,
                activeModelName = if (isActive) scene?.modelName else null,
                loadedModelCount = if (isActive) 1 else 0,
                renderLoopActive = isActive && (scene?.renderLoopActive == true),
                activeGeometries = if (isActive) scene?.geometries?.size ?: 0 else 0,
                activeMaterials = if (isActive) scene?.materials?.size ?: 0 else 0,
                activeTextures = if (isActive) scene?.textures?.size ?: 0 else 0,
                runtimeHeap = runtimeHeapReader(),
            )
        }
    }
}

fun readRuntimeHeapStats(): RuntimeHeapStats {
    val runtime = Runtime.getRuntime()
    val bytesPerMb = 1024f * 1024f
    val total = runtime.totalMemory() / bytesPerMb
    val free = runtime.freeMemory() / bytesPerMb
    val max = runtime.maxMemory() / bytesPerMb
    val used = (total - free).coerceAtLeast(0f)
    return RuntimeHeapStats(usedMb = used, freeMb = (max - used).coerceAtLeast(0f), maxMb = max)
}

private fun formatNow(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
