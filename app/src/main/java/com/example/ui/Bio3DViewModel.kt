package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MemoryManager
import com.example.core.MemorySnapshot
import com.example.core.ModelCategory
import com.example.core.ModelRegistryRepository
import com.example.core.ModelSlot
import com.example.core.RegistryConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
 * Lightweight viewport camera state prepared for future 3D engine integration.
 */
data class ViewportCameraState(
    val yawDegrees: Float = 32f,
    val pitchDegrees: Float = 24f,
    val zoomScale: Float = 1.0f,
) {
    companion object {
        val DEFAULT = ViewportCameraState()
    }
}

sealed interface RegistryLoadState {
    data object Loading : RegistryLoadState
    data class Ready(val config: RegistryConfig) : RegistryLoadState
    data class Error(val message: String) : RegistryLoadState
}

data class Bio3DUiState(
    val destination: AppDestination = AppDestination.LIBRARY,
    val registryState: RegistryLoadState = RegistryLoadState.Loading,
    val selectedCategory: ModelCategory? = null, // null == All
    val searchQuery: String = "",
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.GRID,
    val activeSlot: ModelSlot? = null,
    val camera: ViewportCameraState = ViewportCameraState.DEFAULT,
    val infoDrawerExpanded: Boolean = true,
    val sessionNotes: Map<String, String> = emptyMap(),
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

    init {
        loadRegistry()
    }

    fun loadRegistry() {
        viewModelScope.launch {
            _uiState.update { it.copy(registryState = RegistryLoadState.Loading) }
            runCatching { repository.loadRegistry() }
                .onSuccess { config ->
                    _uiState.update {
                        it.copy(registryState = RegistryLoadState.Ready(config))
                    }
                    // Strictly zero auto-preloading: memory remains at 0 loaded models.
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

        // Dispose active scene whenever leaving Viewer for Library or Memory.
        if (current == AppDestination.VIEWER && destination != AppDestination.VIEWER) {
            memoryManager.disposeActiveScene(reason = "Navigated to ${destination.name}")
            _uiState.update {
                it.copy(
                    destination = destination,
                    activeSlot = null,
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

    fun openSlot(slot: ModelSlot) {
        if (!slot.isReady) {
            _uiState.update {
                it.copy(statusMessage = "${slot.name}: Coming Soon — zero assets loaded.")
            }
            return
        }

        // Mount on-demand placeholder scene (disposes previous scene first if any).
        memoryManager.mountPlaceholderScene(slot)
        _uiState.update {
            it.copy(
                activeSlot = slot,
                destination = AppDestination.VIEWER,
                camera = ViewportCameraState.DEFAULT,
                infoDrawerExpanded = true,
                statusMessage = null,
            )
        }
    }

    fun exitViewerToLibrary() {
        memoryManager.disposeActiveScene(reason = "Exited Viewer")
        _uiState.update {
            it.copy(
                destination = AppDestination.LIBRARY,
                activeSlot = null,
                camera = ViewportCameraState.DEFAULT,
            )
        }
    }

    fun clearMemory() {
        memoryManager.clearMemoryManual()
        _uiState.update { state ->
            state.copy(
                activeSlot = if (state.destination == AppDestination.VIEWER) state.activeSlot else null,
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Memory cleared — 0 active scenes.",
            )
        }
    }

    fun clearMemoryAndReturnIfMounted() {
        val wasInViewer = _uiState.value.destination == AppDestination.VIEWER
        memoryManager.clearMemoryManual()
        _uiState.update {
            it.copy(
                activeSlot = null,
                camera = ViewportCameraState.DEFAULT,
                destination = if (wasInViewer) AppDestination.LIBRARY else it.destination,
                statusMessage = "Memory cleared — scene disposed (0 loaded).",
            )
        }
    }

    fun resetCamera() {
        _uiState.update {
            it.copy(
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Camera reset.",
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
            val nextZoom = (state.camera.zoomScale * zoomFactor).coerceIn(0.6f, 2.2f)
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

    override fun onCleared() {
        memoryManager.disposeActiveScene(reason = "ViewModel cleared")
        super.onCleared()
    }
}
