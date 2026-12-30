package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GlbLoadResult
import com.example.core.GlbSlotLoader
import com.example.core.MemoryManager
import com.example.core.MemorySnapshot
import com.example.core.ModelCategory
import com.example.core.ModelLoadState
import com.example.core.ModelRegistryRepository
import com.example.core.ModelSlot
import com.example.core.RegistryConfig
import com.example.ui.components.FlowerAnatomyBuilder
import com.example.ui.components.FlowerPartId
import com.example.ui.components.FlowerSceneData
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

const val FLOWER_MODEL_ID = "bio3d-flower-01"

/**
 * Top-level destinations in the Bio3D Vault app shell.
 */
enum class AppDestination {
    LIBRARY,
    VIEWER,
    MEMORY,
}

enum class LibraryLayoutMode {
    GRID,
    LIST,
}

/**
 * Lightweight viewport camera state prepared for interactive 3D orbit/zoom.
 */
data class ViewportCameraState(
    val yawDegrees: Float = 0f,
    val pitchDegrees: Float = 6f,
    val zoomScale: Float = 1.0f,
) {
    companion object {
        val DEFAULT = ViewportCameraState(yawDegrees = 0f, pitchDegrees = 6f, zoomScale = 1.0f)
        val PLACEHOLDER_DEFAULT = ViewportCameraState(yawDegrees = 32f, pitchDegrees = 24f, zoomScale = 1.0f)
    }
}

sealed interface RegistryLoadState {
    data object Loading : RegistryLoadState
    data class Ready(val config: RegistryConfig) : RegistryLoadState
    data class Error(val message: String) : RegistryLoadState
}

/**
 * Editor modal state for adding a new user-defined slot or replacing an existing slot.
 */
data class SlotEditorState(
    val targetSlotId: String? = null,
    val id: String = "",
    val name: String = "",
    val category: ModelCategory = ModelCategory.PLANT_ANATOMY,
    val modelPath: String = "",
    val description: String = "",
    val error: String? = null,
) {
    val isReplacing: Boolean get() = targetSlotId != null
}

data class Bio3DUiState(
    val destination: AppDestination = AppDestination.LIBRARY,
    val registryState: RegistryLoadState = RegistryLoadState.Loading,
    val selectedCategory: ModelCategory? = null, // null == All
    val searchQuery: String = "",
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.GRID,
    val activeSlot: ModelSlot? = null,
    val activeFlowerScene: FlowerSceneData? = null,
    val explodeFraction: Float = 0f,
    val wireframeMode: Boolean = false,
    val selectedFlowerPart: FlowerPartId? = null,
    val isSlotLoading: Boolean = false,
    val viewerLoadMessage: String? = null,
    val viewerGlbVerified: Boolean = false,
    val camera: ViewportCameraState = ViewportCameraState.DEFAULT,
    val infoDrawerExpanded: Boolean = false,
    val sessionNotes: Map<String, String> = emptyMap(),
    val slotEditor: SlotEditorState? = null,
    val statusMessage: String? = null,
) {
    val allModels: List<ModelSlot>
        get() = (registryState as? RegistryLoadState.Ready)?.config?.models.orEmpty()

    val filteredModels: List<ModelSlot>
        get() {
            val query = searchQuery.trim().lowercase()
            return allModels.filter { slot ->
                val matchesCat = selectedCategory == null || slot.category == selectedCategory
                val matchesQuery = query.isEmpty() ||
                    slot.name.lowercase().contains(query) ||
                    slot.id.lowercase().contains(query) ||
                    slot.modelPath.lowercase().contains(query) ||
                    slot.category.label.lowercase().contains(query)
                matchesCat && matchesQuery
            }
        }

    val activeSlotNote: String
        get() = activeSlot?.let { sessionNotes[it.id] }.orEmpty()
}

class Bio3DViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val repository = ModelRegistryRepository(application.applicationContext)
    val memoryManager = MemoryManager()

    private val _uiState = MutableStateFlow(Bio3DUiState())
    val uiState: StateFlow<Bio3DUiState> = _uiState.asStateFlow()

    val memorySnapshot: StateFlow<MemorySnapshot> = memoryManager.snapshot

    private var activeLoadJob: Job? = null

    init {
        loadRegistry()
    }

    fun loadRegistry() {
        viewModelScope.launch {
            _uiState.update { it.copy(registryState = RegistryLoadState.Loading) }
            runCatching { repository.loadRegistry() }
                .onSuccess { config ->
                    val synced = config.withLoadedModelId(memorySnapshot.value.activeModelId)
                    _uiState.update {
                        it.copy(registryState = RegistryLoadState.Ready(synced))
                    }
                    // Strictly zero auto-preloading: 0 models loaded on launch.
                    memoryManager.refreshHeap()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            registryState = RegistryLoadState.Error(
                                err.message ?: "Failed to load model_registry.json"
                            )
                        )
                    }
                }
        }
    }

    fun selectCategory(category: ModelCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setLayoutMode(mode: LibraryLayoutMode) {
        _uiState.update { it.copy(layoutMode = mode) }
    }

    fun navigateTo(destination: AppDestination) {
        val current = _uiState.value.destination
        if (current == destination) return

        // Dispose active scene strictly whenever leaving Viewer.
        if (current == AppDestination.VIEWER && destination != AppDestination.VIEWER) {
            disposeActiveAndSync(reason = "Navigated to ${destination.name}")
            _uiState.update {
                it.copy(
                    destination = destination,
                    activeSlot = null,
                    activeFlowerScene = null,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = false,
                    camera = ViewportCameraState.DEFAULT,
                )
            }
            return
        }

        if (destination == AppDestination.MEMORY) {
            memoryManager.refreshHeap()
        }
        _uiState.update { it.copy(destination = destination) }
    }

    /**
     * Loads ONLY the selected slot on demand.
     * Any previous slot is explicitly disposed before mounting the new handle.
     */
    fun openSlot(slot: ModelSlot) {
        if (!slot.isReady) {
            _uiState.update {
                it.copy(statusMessage = "${slot.name}: Coming Soon — zero assets loaded.")
            }
            return
        }

        // Always dispose previous scene cleanly first!
        activeLoadJob?.cancel()
        _uiState.value.activeFlowerScene?.disposeAll()

        if (slot.id == FLOWER_MODEL_ID) {
            val flowerScene = FlowerAnatomyBuilder.build()
            val (geos, mats, texs) = flowerScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Interactive cutaway • Low-Poly (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Angiosperm cutaway (${flowerScene.faces.size} faces • ${flowerScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = flowerScene,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = false,
                    statusMessage = null,
                )
            }
            return
        }

        // Standard single-slot .glb / empty placeholder path
        memoryManager.mountPlaceholderScene(
            slot = slot,
            loadDetail = if (slot.hasModelPath) "Loading ${slot.modelPath}…" else "Empty placeholder stage",
        )
        syncRegistryLoadedState(slot.id)

        _uiState.update {
            it.copy(
                activeSlot = slot.copy(loaded = true),
                activeFlowerScene = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                destination = AppDestination.VIEWER,
                isSlotLoading = slot.hasModelPath,
                viewerLoadMessage = if (slot.hasModelPath) "Reading .glb on demand…" else "Empty placeholder ready (no .glb path set)",
                viewerGlbVerified = false,
                camera = ViewportCameraState.PLACEHOLDER_DEFAULT,
                infoDrawerExpanded = true,
                statusMessage = null,
            )
        }

        if (!slot.hasModelPath) return

        activeLoadJob = viewModelScope.launch {
            val result = GlbSlotLoader.loadSingleSlot(getApplication(), slot)
            if (_uiState.value.activeSlot?.id != slot.id || _uiState.value.destination != AppDestination.VIEWER) {
                if (result is GlbLoadResult.Loaded) result.resource.dispose()
                return@launch
            }

            when (result) {
                GlbLoadResult.EmptyPlaceholder -> {
                    memoryManager.updateActiveLoadDetail(slot.id, "Empty placeholder stage")
                    _uiState.update {
                        it.copy(
                            isSlotLoading = false,
                            viewerLoadMessage = "Empty placeholder ready",
                            viewerGlbVerified = false,
                        )
                    }
                }

                is GlbLoadResult.Loaded -> {
                    memoryManager.attachGlbPayload(
                        modelId = slot.id,
                        resource = result.resource,
                        sourceType = result.sourceType,
                    )
                    val kb = result.resource.byteSize / 1024f
                    val msg = if (result.resource.isValidGlbHeader) {
                        String.format(
                            Locale.US,
                            "Loaded %s (glTF v%d • %.1f KB)",
                            result.sourceType,
                            result.resource.gltfVersion,
                            kb,
                        )
                    } else {
                        String.format(
                            Locale.US,
                            "Loaded %s (%.1f KB • non-GLB header)",
                            result.sourceType,
                            kb,
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isSlotLoading = false,
                            viewerLoadMessage = msg,
                            viewerGlbVerified = result.resource.isValidGlbHeader,
                        )
                    }
                }

                is GlbLoadResult.FallbackPlaceholder -> {
                    memoryManager.updateActiveLoadDetail(slot.id, "Fallback empty placeholder • ${result.reason}")
                    _uiState.update {
                        it.copy(
                            isSlotLoading = false,
                            viewerLoadMessage = result.reason,
                            viewerGlbVerified = false,
                        )
                    }
                }
            }
        }
    }

    /**
     * Explicit Dispose Model action: disposes geometries/materials/textures, stops the
     * render loop, clears scene/WebGL handles, and returns to LibraryScreen with 0 loaded.
     */
    fun disposeAndReturnToLibrary(reason: String = "Dispose Model button") {
        disposeActiveAndSync(reason = reason, requestGcHint = true)
        _uiState.update {
            it.copy(
                destination = AppDestination.LIBRARY,
                activeSlot = null,
                activeFlowerScene = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Model disposed — 0 active scenes, memory freed.",
            )
        }
    }

    fun exitViewerToLibrary() {
        disposeAndReturnToLibrary(reason = "Back navigation")
    }

    fun clearMemory() {
        activeLoadJob?.cancel()
        _uiState.value.activeFlowerScene?.disposeAll()
        memoryManager.clearMemoryManual()
        syncRegistryLoadedState(null)
        _uiState.update { state ->
            state.copy(
                activeSlot = null,
                activeFlowerScene = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Memory cleared — 0 active scenes.",
            )
        }
    }

    fun clearMemoryAndReturnIfMounted() {
        val wasInViewer = _uiState.value.destination == AppDestination.VIEWER
        activeLoadJob?.cancel()
        _uiState.value.activeFlowerScene?.disposeAll()
        memoryManager.clearMemoryManual()
        syncRegistryLoadedState(null)
        _uiState.update {
            it.copy(
                activeSlot = null,
                activeFlowerScene = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                destination = if (wasInViewer) AppDestination.LIBRARY else it.destination,
                statusMessage = "Memory cleared — scene disposed (0/1 loaded).",
            )
        }
    }

    // --- Flower 3D Interactive Controls ---

    fun setExplodeFraction(value: Float) {
        _uiState.update { it.copy(explodeFraction = value.coerceIn(0f, 1f)) }
    }

    fun toggleWireframe() {
        _uiState.update { it.copy(wireframeMode = !it.wireframeMode) }
    }

    fun selectFlowerPart(part: FlowerPartId?) {
        _uiState.update { it.copy(selectedFlowerPart = part) }
    }

    // --- User-defined slot Add / Replace / Remove ---

    fun openAddSlotDialog() {
        _uiState.update {
            it.copy(
                slotEditor = SlotEditorState(
                    targetSlotId = null,
                    id = "custom_slot_01",
                    name = "",
                    category = ModelCategory.PLANT_ANATOMY,
                    modelPath = "",
                    description = "User-defined on-demand .glb slot.",
                )
            )
        }
    }

    fun openReplaceSlotDialog(slot: ModelSlot) {
        _uiState.update {
            it.copy(
                slotEditor = SlotEditorState(
                    targetSlotId = slot.id,
                    id = slot.id,
                    name = slot.name,
                    category = slot.category,
                    modelPath = slot.modelPath,
                    description = slot.description,
                )
            )
        }
    }

    fun updateSlotEditor(transform: (SlotEditorState) -> SlotEditorState) {
        _uiState.update { state ->
            val current = state.slotEditor ?: return@update state
            state.copy(slotEditor = transform(current).copy(error = null))
        }
    }

    fun dismissSlotEditor() {
        _uiState.update { it.copy(slotEditor = null) }
    }

    fun saveSlotFromEditor() {
        val editor = _uiState.value.slotEditor ?: return
        val cleanId = editor.id.trim().replace(" ", "_")
        val cleanName = editor.name.trim()
        val cleanPath = editor.modelPath.trim()

        if (cleanId.isEmpty() || cleanName.isEmpty()) {
            _uiState.update {
                it.copy(slotEditor = editor.copy(error = "ID and Name are required."))
            }
            return
        }

        val currentConfig = (_uiState.value.registryState as? RegistryLoadState.Ready)?.config ?: return
        val newSlot = ModelSlot(
            id = cleanId,
            name = cleanName,
            category = editor.category,
            description = editor.description.trim().ifEmpty {
                if (cleanPath.isNotEmpty()) "On-demand .glb slot: $cleanPath"
                else "Empty placeholder slot ready for a .glb path."
            },
            modelPath = cleanPath,
            loadState = ModelLoadState.READY_PLACEHOLDER,
            loaded = false,
            glyph = ModelRegistryRepository.defaultGlyphFor(editor.category.label),
            polyBudget = "User Slot • On-demand",
            estRamMb = 0.0,
        )

        val activeId = memorySnapshot.value.activeModelId
        if (editor.targetSlotId != null && (activeId == editor.targetSlotId || activeId == cleanId)) {
            disposeActiveAndSync(reason = "Slot replaced")
        }

        viewModelScope.launch {
            val updated = if (editor.targetSlotId != null) {
                repository.replaceSlot(currentConfig, editor.targetSlotId, newSlot)
            } else {
                repository.addSlot(currentConfig, newSlot)
            }
            val synced = updated.withLoadedModelId(memorySnapshot.value.activeModelId)
            _uiState.update {
                it.copy(
                    registryState = RegistryLoadState.Ready(synced),
                    slotEditor = null,
                    statusMessage = if (editor.isReplacing) {
                        "Replaced slot: ${newSlot.name} (${newSlot.id})"
                    } else {
                        "Added slot: ${newSlot.name} (${newSlot.id})"
                    },
                )
            }
        }
    }

    fun removeSlot(slot: ModelSlot) {
        val currentConfig = (_uiState.value.registryState as? RegistryLoadState.Ready)?.config ?: return
        if (memorySnapshot.value.activeModelId == slot.id) {
            disposeActiveAndSync(reason = "Slot removed")
        }

        viewModelScope.launch {
            val updated = repository.removeSlot(currentConfig, slot.id)
            val synced = updated.withLoadedModelId(memorySnapshot.value.activeModelId)
            _uiState.update { state ->
                val removedActive = state.activeSlot?.id == slot.id
                state.copy(
                    registryState = RegistryLoadState.Ready(synced),
                    activeSlot = if (removedActive) null else state.activeSlot,
                    activeFlowerScene = if (removedActive) null else state.activeFlowerScene,
                    destination = if (removedActive) AppDestination.LIBRARY else state.destination,
                    slotEditor = null,
                    statusMessage = "Removed slot: ${slot.name}",
                )
            }
        }
    }

    fun resetCamera() {
        val isFlower = _uiState.value.activeFlowerScene != null
        _uiState.update {
            it.copy(
                camera = if (isFlower) ViewportCameraState.DEFAULT else ViewportCameraState.PLACEHOLDER_DEFAULT,
                explodeFraction = if (isFlower) 0f else it.explodeFraction,
                selectedFlowerPart = null,
                statusMessage = "View reset.",
            )
        }
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float) {
        _uiState.update { state ->
            val nextYaw = (state.camera.yawDegrees + deltaYaw) % 360f
            val nextPitch = (state.camera.pitchDegrees + deltaPitch).coerceIn(-65f, 65f)
            state.copy(
                camera = state.camera.copy(
                    yawDegrees = nextYaw,
                    pitchDegrees = nextPitch,
                )
            )
        }
    }

    fun zoomCamera(zoomFactor: Float) {
        _uiState.update { state ->
            val nextZoom = (state.camera.zoomScale * zoomFactor).coerceIn(0.6f, 2.4f)
            state.copy(camera = state.camera.copy(zoomScale = nextZoom))
        }
    }

    fun toggleInfoDrawer() {
        _uiState.update { it.copy(infoDrawerExpanded = !it.infoDrawerExpanded) }
    }

    fun updateNoteForActiveSlot(note: String) {
        val slotId = _uiState.value.activeSlot?.id ?: return
        _uiState.update { state ->
            state.copy(sessionNotes = state.sessionNotes + (slotId to note.take(120)))
        }
    }

    fun onActivityPaused() {
        memoryManager.pauseRenderLoop(reason = "App paused")
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun disposeActiveAndSync(reason: String, requestGcHint: Boolean = false) {
        activeLoadJob?.cancel()
        activeLoadJob = null
        _uiState.value.activeFlowerScene?.disposeAll()
        memoryManager.disposeActiveScene(reason = reason, requestGcHint = requestGcHint)
        syncRegistryLoadedState(null)
    }

    private fun syncRegistryLoadedState(activeModelId: String?) {
        _uiState.update { state ->
            val reg = state.registryState as? RegistryLoadState.Ready ?: return@update state
            state.copy(registryState = RegistryLoadState.Ready(reg.config.withLoadedModelId(activeModelId)))
        }
    }

    override fun onCleared() {
        activeLoadJob?.cancel()
        _uiState.value.activeFlowerScene?.disposeAll()
        memoryManager.disposeActiveScene(reason = "ViewModel cleared", requestGcHint = false)
        super.onCleared()
    }
}
