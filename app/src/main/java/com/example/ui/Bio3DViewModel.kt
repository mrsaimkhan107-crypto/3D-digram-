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
import com.example.ui.components.AngiospermOvuleBuilder
import com.example.ui.components.AngiospermOvuleSceneData
import com.example.ui.components.EmbryoSacBuilder
import com.example.ui.components.EmbryoSacPartId
import com.example.ui.components.EmbryoSacSceneData
import com.example.ui.components.FemaleReproBuilder
import com.example.ui.components.FemaleReproPartId
import com.example.ui.components.FemaleReproSceneData
import com.example.ui.components.FlowerAnatomyBuilder
import com.example.ui.components.FlowerPartId
import com.example.ui.components.FlowerSceneData
import com.example.ui.components.HumanOvaryBuilder
import com.example.ui.components.HumanOvarySceneData
import com.example.ui.components.HumanSpermBuilder
import com.example.ui.components.HumanSpermSceneData
import com.example.ui.components.MaleReproBuilder
import com.example.ui.components.MaleReproPartId
import com.example.ui.components.MaleReproSceneData
import com.example.ui.components.MenstrualBandId
import com.example.ui.components.MenstrualCycleBuilder
import com.example.ui.components.MenstrualCycleSceneData
import com.example.ui.components.OogenesisBuilder
import com.example.ui.components.OogenesisPartId
import com.example.ui.components.OogenesisSceneData
import com.example.ui.components.OvaryPartId
import com.example.ui.components.OvulePartId
import com.example.ui.components.SeminiferousTubuleBuilder
import com.example.ui.components.SeminiferousTubuleSceneData
import com.example.ui.components.SpermPartId
import com.example.ui.components.SpermatogenesisBuilder
import com.example.ui.components.SpermatogenesisSceneData
import com.example.ui.components.SpermatoPartId
import com.example.ui.components.TubulePartId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

const val FLOWER_MODEL_ID = "bio3d-flower-01"
const val EMBRYO_SAC_MODEL_ID = "bio3d-embryo-sac"
const val OVULE_MODEL_ID = "bio3d-angiosperm-ovule"
const val MALE_REPRO_MODEL_ID = "bio3d-male-repro"
const val FEMALE_REPRO_MODEL_ID = "bio3d-female-repro"
const val MENSTRUAL_CYCLE_MODEL_ID = "bio3d-menstrual-cycle"
const val HUMAN_SPERM_MODEL_ID = "bio3d-human-sperm"
const val SEMINIFEROUS_TUBULE_MODEL_ID = "bio3d-seminiferous-tubule"
const val HUMAN_OVARY_MODEL_ID = "bio3d-human-ovary"
const val SPERMATOGENESIS_MODEL_ID = "bio3d-spermatogenesis"
const val OOGENESIS_MODEL_ID = "bio3d-oogenesis"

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
    val category: ModelCategory = ModelCategory.ZOOLOGY,
    val modelPath: String = "",
    val description: String = "",
    val error: String? = null,
) {
    val isReplacing: Boolean get() = targetSlotId != null
}

data class Bio3DUiState(
    val destination: AppDestination = AppDestination.LIBRARY,
    val registryState: RegistryLoadState = RegistryLoadState.Loading,
    val selectedCategory: ModelCategory = ModelCategory.ZOOLOGY,
    val searchQuery: String = "",
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.GRID,
    val activeSlot: ModelSlot? = null,
    val activeFlowerScene: FlowerSceneData? = null,
    val activeEmbryoSacScene: EmbryoSacSceneData? = null,
    val activeOvuleScene: AngiospermOvuleSceneData? = null,
    val activeMaleReproScene: MaleReproSceneData? = null,
    val activeFemaleReproScene: FemaleReproSceneData? = null,
    val activeMenstrualScene: MenstrualCycleSceneData? = null,
    val activeHumanSpermScene: HumanSpermSceneData? = null,
    val activeTubuleScene: SeminiferousTubuleSceneData? = null,
    val activeOvaryScene: HumanOvarySceneData? = null,
    val activeSpermatoScene: SpermatogenesisSceneData? = null,
    val activeOogenesisScene: OogenesisSceneData? = null,
    val menstrualDay: Float = 14f,
    val isMenstrualPlaying: Boolean = false,
    val selectedMenstrualBand: MenstrualBandId? = null,
    val explodeFraction: Float = 0f,
    val wireframeMode: Boolean = false,
    val selectedFlowerPart: FlowerPartId? = null,
    val selectedEmbryoSacPart: EmbryoSacPartId? = null,
    val selectedOvulePart: OvulePartId? = null,
    val selectedMaleReproPart: MaleReproPartId? = null,
    val selectedFemaleReproPart: FemaleReproPartId? = null,
    val selectedHumanSpermPart: SpermPartId? = null,
    val selectedTubulePart: TubulePartId? = null,
    val selectedOvaryPart: OvaryPartId? = null,
    val selectedSpermatoPart: SpermatoPartId? = null,
    val selectedOogenesisPart: OogenesisPartId? = null,
    val isSlotLoading: Boolean = false,
    val viewerLoadMessage: String? = null,
    val viewerGlbVerified: Boolean = false,
    val camera: ViewportCameraState = ViewportCameraState.DEFAULT,
    val infoDrawerExpanded: Boolean = true,
    val sessionNotes: Map<String, String> = emptyMap(),
    val slotEditor: SlotEditorState? = null,
    val statusMessage: String? = null,
) {
    val allModels: List<ModelSlot>
        get() = (registryState as? RegistryLoadState.Ready)?.config?.models.orEmpty()

    val filteredModels: List<ModelSlot>
        get() {
            val query = searchQuery.trim().lowercase(Locale.US)
            return allModels.filter { slot ->
                val matchesCat = slot.category == selectedCategory
                val matchesQuery = query.isEmpty() ||
                    slot.name.lowercase(Locale.US).contains(query) ||
                    slot.id.lowercase(Locale.US).contains(query) ||
                    slot.modelPath.lowercase(Locale.US).contains(query)
                matchesCat && matchesQuery
            }
        }

    val activeSlotNote: String
        get() = activeSlot?.let { sessionNotes[it.id] }.orEmpty()

    val hasInteractive3DScene: Boolean
        get() = activeFlowerScene != null || activeEmbryoSacScene != null || activeOvuleScene != null ||
            activeMaleReproScene != null || activeFemaleReproScene != null ||
            activeMenstrualScene != null || activeHumanSpermScene != null ||
            activeTubuleScene != null || activeOvaryScene != null ||
            activeSpermatoScene != null || activeOogenesisScene != null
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
    private var menstrualPlayJob: Job? = null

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

    fun selectCategory(category: ModelCategory) {
        if (_uiState.value.destination == AppDestination.VIEWER) {
            disposeAndReturnToLibrary(reason = "Switched folder to ${category.label}")
        }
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

        if (current == AppDestination.VIEWER && destination != AppDestination.VIEWER) {
            disposeActiveAndSync(reason = "Navigated to ${destination.name}")
            _uiState.update {
                it.copy(
                    destination = destination,
                    activeSlot = null,
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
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
     * Any previously active scene is explicitly disposed BEFORE mounting the new handle.
     */
    fun openSlot(slot: ModelSlot) {
        if (!slot.isReady) {
            _uiState.update {
                it.copy(statusMessage = "${slot.name}: Coming Soon — zero assets loaded.")
            }
            return
        }

        disposeActiveScenesInMemory(reason = "Switching to ${slot.name}")

        if (slot.id == OOGENESIS_MODEL_ID) {
            val oogenesisScene = OogenesisBuilder.build()
            val (geos, mats, texs) = oogenesisScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology oogenesis cellular lineage • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Oogenesis lineage (${oogenesisScene.cells.size} cells • ${oogenesisScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = oogenesisScene,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == SPERMATOGENESIS_MODEL_ID) {
            val spermatoScene = SpermatogenesisBuilder.build()
            val (geos, mats, texs) = spermatoScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology spermatogenesis cellular lineage • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Spermatogenesis lineage (${spermatoScene.cells.size} cells • ${spermatoScene.sperms.size} sperms • ${spermatoScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = spermatoScene,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == HUMAN_OVARY_MODEL_ID) {
            val ovaryScene = HumanOvaryBuilder.build()
            val (geos, mats, texs) = ovaryScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology section view of human ovary • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Human ovary section (${ovaryScene.follicles.size} follicles • ${ovaryScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = ovaryScene,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == SEMINIFEROUS_TUBULE_MODEL_ID) {
            val tubuleScene = SeminiferousTubuleBuilder.build()
            val (geos, mats, texs) = tubuleScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology T.S. seminiferous tubule cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Seminiferous tubule cutaway (${tubuleScene.cells.size} cells • ${tubuleScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = tubuleScene,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == HUMAN_SPERM_MODEL_ID) {
            val spermScene = HumanSpermBuilder.build()
            val (geos, mats, texs) = spermScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology spermatozoan cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Human sperm cutaway (${spermScene.faces.size} faces • ${spermScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = spermScene,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == OVULE_MODEL_ID) {
            val ovuleScene = AngiospermOvuleBuilder.build()
            val (geos, mats, texs) = ovuleScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Botany inverted (anatropous) ovule cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Typical angiosperm ovule cutaway (${ovuleScene.faces.size} faces • ${ovuleScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = ovuleScene,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == EMBRYO_SAC_MODEL_ID) {
            val embryoScene = EmbryoSacBuilder.build()
            val (geos, mats, texs) = embryoScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Botany 7-celled, 8-nucleate cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Mature embryo sac cutaway (${embryoScene.faces.size} faces • ${embryoScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = embryoScene,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == MENSTRUAL_CYCLE_MODEL_ID) {
            val cycleScene = MenstrualCycleBuilder.build()
            val (geos, mats, texs) = cycleScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology 28-day synced timeline • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Menstrual cycle synced model (${cycleScene.sampleCount} samples • 4 bands)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = cycleScene,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    menstrualDay = 14f,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == FEMALE_REPRO_MODEL_ID) {
            val femaleScene = FemaleReproBuilder.build()
            val (geos, mats, texs) = femaleScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology coronal cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Female reproductive cutaway (${femaleScene.faces.size} faces • ${femaleScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = femaleScene,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == MALE_REPRO_MODEL_ID) {
            val reproScene = MaleReproBuilder.build()
            val (geos, mats, texs) = reproScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Zoology sagittal cutaway • Class 12 NCERT (${slot.sizeBadge})",
            )
            memoryManager.attachSceneResources(
                modelId = slot.id,
                geometries = geos,
                materials = mats,
                textures = texs,
                detail = "Male reproductive cutaway (${reproScene.faces.size} faces • ${reproScene.pins.size} pins)",
                estimatedBytes = 0,
            )
            syncRegistryLoadedState(slot.id)
            _uiState.update {
                it.copy(
                    activeSlot = slot.copy(loaded = true),
                    activeFlowerScene = null,
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = reproScene,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
                    destination = AppDestination.VIEWER,
                    isSlotLoading = false,
                    viewerLoadMessage = null,
                    viewerGlbVerified = true,
                    camera = ViewportCameraState.DEFAULT,
                    infoDrawerExpanded = true,
                    statusMessage = null,
                )
            }
            return
        }

        if (slot.id == FLOWER_MODEL_ID) {
            val flowerScene = FlowerAnatomyBuilder.build()
            val (geos, mats, texs) = flowerScene.createDisposableResources()
            memoryManager.mountPlaceholderScene(
                slot = slot,
                loadDetail = "Botany interactive cutaway • Low-Poly (${slot.sizeBadge})",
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
                    activeEmbryoSacScene = null,
                    activeOvuleScene = null,
                    activeMaleReproScene = null,
                    activeFemaleReproScene = null,
                    activeMenstrualScene = null,
                    activeHumanSpermScene = null,
                    activeTubuleScene = null,
                    activeOvaryScene = null,
                    activeSpermatoScene = null,
                    activeOogenesisScene = null,
                    isMenstrualPlaying = false,
                    selectedMenstrualBand = null,
                    selectedCategory = slot.category,
                    explodeFraction = 0f,
                    wireframeMode = false,
                    selectedFlowerPart = null,
                    selectedEmbryoSacPart = null,
                    selectedOvulePart = null,
                    selectedMaleReproPart = null,
                    selectedFemaleReproPart = null,
                    selectedHumanSpermPart = null,
                    selectedTubulePart = null,
                    selectedOvaryPart = null,
                    selectedSpermatoPart = null,
                    selectedOogenesisPart = null,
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

        // Standard single-slot user .glb / placeholder path
        memoryManager.mountPlaceholderScene(
            slot = slot,
            loadDetail = if (slot.hasModelPath) "Loading ${slot.modelPath}…" else "Empty placeholder stage",
        )
        syncRegistryLoadedState(slot.id)

        _uiState.update {
            it.copy(
                activeSlot = slot.copy(loaded = true),
                activeFlowerScene = null,
                activeEmbryoSacScene = null,
                activeOvuleScene = null,
                activeMaleReproScene = null,
                activeFemaleReproScene = null,
                activeMenstrualScene = null,
                activeHumanSpermScene = null,
                activeTubuleScene = null,
                activeOvaryScene = null,
                isMenstrualPlaying = false,
                selectedMenstrualBand = null,
                selectedCategory = slot.category,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                selectedEmbryoSacPart = null,
                selectedOvulePart = null,
                selectedMaleReproPart = null,
                selectedFemaleReproPart = null,
                selectedHumanSpermPart = null,
                selectedTubulePart = null,
                selectedOvaryPart = null,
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
     * Explicit Dispose Model action: disposes all geometries/materials/textures, stops the
     * render loop, clears scene handles, and returns memory load strictly to 0/1.
     */
    fun disposeAndReturnToLibrary(reason: String = "Dispose Model button") {
        disposeActiveAndSync(reason = reason, requestGcHint = true)
        _uiState.update {
            it.copy(
                destination = AppDestination.LIBRARY,
                activeSlot = null,
                activeFlowerScene = null,
                activeEmbryoSacScene = null,
                activeOvuleScene = null,
                activeMaleReproScene = null,
                activeFemaleReproScene = null,
                activeMenstrualScene = null,
                activeHumanSpermScene = null,
                activeTubuleScene = null,
                activeOvaryScene = null,
                activeSpermatoScene = null,
                activeOogenesisScene = null,
                isMenstrualPlaying = false,
                selectedMenstrualBand = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                selectedEmbryoSacPart = null,
                selectedOvulePart = null,
                selectedMaleReproPart = null,
                selectedFemaleReproPart = null,
                selectedHumanSpermPart = null,
                selectedTubulePart = null,
                selectedOvaryPart = null,
                selectedSpermatoPart = null,
                selectedOogenesisPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Model disposed — 0/1 loaded, memory freed.",
            )
        }
    }

    fun exitViewerToLibrary() {
        disposeAndReturnToLibrary(reason = "Back navigation")
    }

    fun clearMemory() {
        disposeActiveAndSync(reason = "Manual Clear Memory", requestGcHint = true)
        _uiState.update { state ->
            state.copy(
                activeSlot = null,
                activeFlowerScene = null,
                activeEmbryoSacScene = null,
                activeOvuleScene = null,
                activeMaleReproScene = null,
                activeFemaleReproScene = null,
                activeMenstrualScene = null,
                activeHumanSpermScene = null,
                activeTubuleScene = null,
                activeOvaryScene = null,
                activeSpermatoScene = null,
                activeOogenesisScene = null,
                isMenstrualPlaying = false,
                selectedMenstrualBand = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                selectedEmbryoSacPart = null,
                selectedOvulePart = null,
                selectedMaleReproPart = null,
                selectedFemaleReproPart = null,
                selectedHumanSpermPart = null,
                selectedTubulePart = null,
                selectedOvaryPart = null,
                selectedSpermatoPart = null,
                selectedOogenesisPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                statusMessage = "Memory cleared — 0/1 active scenes.",
            )
        }
    }

    fun clearMemoryAndReturnIfMounted() {
        val wasInViewer = _uiState.value.destination == AppDestination.VIEWER
        disposeActiveAndSync(reason = "Manual Clear Memory", requestGcHint = true)
        _uiState.update {
            it.copy(
                activeSlot = null,
                activeFlowerScene = null,
                activeEmbryoSacScene = null,
                activeOvuleScene = null,
                activeMaleReproScene = null,
                activeFemaleReproScene = null,
                activeMenstrualScene = null,
                activeHumanSpermScene = null,
                activeTubuleScene = null,
                activeOvaryScene = null,
                activeSpermatoScene = null,
                activeOogenesisScene = null,
                isMenstrualPlaying = false,
                selectedMenstrualBand = null,
                explodeFraction = 0f,
                wireframeMode = false,
                selectedFlowerPart = null,
                selectedEmbryoSacPart = null,
                selectedOvulePart = null,
                selectedMaleReproPart = null,
                selectedFemaleReproPart = null,
                selectedHumanSpermPart = null,
                selectedTubulePart = null,
                selectedOvaryPart = null,
                selectedSpermatoPart = null,
                selectedOogenesisPart = null,
                isSlotLoading = false,
                viewerLoadMessage = null,
                viewerGlbVerified = false,
                camera = ViewportCameraState.DEFAULT,
                destination = if (wasInViewer) AppDestination.LIBRARY else it.destination,
                statusMessage = "Memory cleared — scene disposed (0/1 loaded).",
            )
        }
    }

    // --- 3D Interactive Controls ---

    fun setExplodeFraction(value: Float) {
        _uiState.update { it.copy(explodeFraction = value.coerceIn(0f, 1f)) }
    }

    fun toggleWireframe() {
        _uiState.update { it.copy(wireframeMode = !it.wireframeMode) }
    }

    fun selectFlowerPart(part: FlowerPartId?) {
        _uiState.update {
            it.copy(
                selectedFlowerPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectEmbryoSacPart(part: EmbryoSacPartId?) {
        _uiState.update {
            it.copy(
                selectedEmbryoSacPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectOvulePart(part: OvulePartId?) {
        _uiState.update {
            it.copy(
                selectedOvulePart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectHumanSpermPart(part: SpermPartId?) {
        _uiState.update {
            it.copy(
                selectedHumanSpermPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectTubulePart(part: TubulePartId?) {
        _uiState.update {
            it.copy(
                selectedTubulePart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectOvaryPart(part: OvaryPartId?) {
        _uiState.update {
            it.copy(
                selectedOvaryPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectSpermatoPart(part: SpermatoPartId?) {
        _uiState.update {
            it.copy(
                selectedSpermatoPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectOogenesisPart(part: OogenesisPartId?) {
        _uiState.update {
            it.copy(
                selectedOogenesisPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectMaleReproPart(part: MaleReproPartId?) {
        _uiState.update {
            it.copy(
                selectedMaleReproPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun selectFemaleReproPart(part: FemaleReproPartId?) {
        _uiState.update {
            it.copy(
                selectedFemaleReproPart = part,
                infoDrawerExpanded = if (part != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun setMenstrualDay(day: Float) {
        _uiState.update { it.copy(menstrualDay = day.coerceIn(1f, 28f)) }
    }

    fun selectMenstrualBand(band: MenstrualBandId?) {
        _uiState.update {
            it.copy(
                selectedMenstrualBand = band,
                infoDrawerExpanded = if (band != null) true else it.infoDrawerExpanded,
            )
        }
    }

    fun toggleMenstrualPlayback() {
        val current = _uiState.value
        if (current.activeMenstrualScene == null) return
        if (current.isMenstrualPlaying) {
            stopMenstrualPlayback()
        } else {
            _uiState.update { it.copy(isMenstrualPlaying = true) }
            menstrualPlayJob?.cancel()
            menstrualPlayJob = viewModelScope.launch {
                while (isActive && _uiState.value.destination == AppDestination.VIEWER && _uiState.value.activeMenstrualScene != null) {
                    delay(80L)
                    _uiState.update { state ->
                        val nextDay = state.menstrualDay + 0.16f
                        state.copy(menstrualDay = if (nextDay > 28f) 1f else nextDay)
                    }
                }
                _uiState.update { it.copy(isMenstrualPlaying = false) }
            }
        }
    }

    private fun stopMenstrualPlayback() {
        menstrualPlayJob?.cancel()
        menstrualPlayJob = null
        _uiState.update { if (it.isMenstrualPlaying) it.copy(isMenstrualPlaying = false) else it }
    }

    // --- User-defined slot Add / Replace / Remove ---

    fun openAddSlotDialog() {
        val activeCat = _uiState.value.selectedCategory
        _uiState.update {
            it.copy(
                slotEditor = SlotEditorState(
                    targetSlotId = null,
                    id = "${activeCat.name.lowercase(Locale.US)}_slot_01",
                    name = "",
                    category = activeCat,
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
            glyph = ModelRegistryRepository.defaultGlyphFor(cleanId, editor.category),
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
                    selectedCategory = newSlot.category,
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
                    activeEmbryoSacScene = if (removedActive) null else state.activeEmbryoSacScene,
                    activeOvuleScene = if (removedActive) null else state.activeOvuleScene,
                    activeMaleReproScene = if (removedActive) null else state.activeMaleReproScene,
                    activeFemaleReproScene = if (removedActive) null else state.activeFemaleReproScene,
                    activeMenstrualScene = if (removedActive) null else state.activeMenstrualScene,
                    activeHumanSpermScene = if (removedActive) null else state.activeHumanSpermScene,
                    activeTubuleScene = if (removedActive) null else state.activeTubuleScene,
                    activeOvaryScene = if (removedActive) null else state.activeOvaryScene,
                    activeSpermatoScene = if (removedActive) null else state.activeSpermatoScene,
                    activeOogenesisScene = if (removedActive) null else state.activeOogenesisScene,
                    isMenstrualPlaying = if (removedActive) false else state.isMenstrualPlaying,
                    destination = if (removedActive) AppDestination.LIBRARY else state.destination,
                    slotEditor = null,
                    statusMessage = "Removed slot: ${slot.name}",
                )
            }
        }
    }

    fun resetCamera() {
        stopMenstrualPlayback()
        val hasScene = _uiState.value.hasInteractive3DScene
        val isMenstrual = _uiState.value.activeMenstrualScene != null
        _uiState.update {
            it.copy(
                camera = if (hasScene) ViewportCameraState.DEFAULT else ViewportCameraState.PLACEHOLDER_DEFAULT,
                explodeFraction = if (hasScene) 0f else it.explodeFraction,
                menstrualDay = if (isMenstrual) 14f else it.menstrualDay,
                selectedMenstrualBand = if (isMenstrual) null else it.selectedMenstrualBand,
                selectedFlowerPart = null,
                selectedEmbryoSacPart = null,
                selectedOvulePart = null,
                selectedMaleReproPart = null,
                selectedFemaleReproPart = null,
                selectedHumanSpermPart = null,
                selectedTubulePart = null,
                selectedOvaryPart = null,
                selectedSpermatoPart = null,
                selectedOogenesisPart = null,
                statusMessage = if (isMenstrual) "Reset to Day 14 (Ovulation)." else "View reset.",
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
        stopMenstrualPlayback()
        memoryManager.pauseRenderLoop(reason = "App paused")
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun disposeActiveScenesInMemory(reason: String) {
        activeLoadJob?.cancel()
        activeLoadJob = null
        stopMenstrualPlayback()
        _uiState.value.activeFlowerScene?.disposeAll()
        _uiState.value.activeEmbryoSacScene?.disposeAll()
        _uiState.value.activeOvuleScene?.disposeAll()
        _uiState.value.activeMaleReproScene?.disposeAll()
        _uiState.value.activeFemaleReproScene?.disposeAll()
        _uiState.value.activeMenstrualScene?.disposeAll()
        _uiState.value.activeHumanSpermScene?.disposeAll()
        _uiState.value.activeTubuleScene?.disposeAll()
        _uiState.value.activeOvaryScene?.disposeAll()
        _uiState.value.activeSpermatoScene?.disposeAll()
        _uiState.value.activeOogenesisScene?.disposeAll()
        memoryManager.disposeActiveScene(reason = reason, requestGcHint = false)
    }

    private fun disposeActiveAndSync(reason: String, requestGcHint: Boolean = false) {
        activeLoadJob?.cancel()
        activeLoadJob = null
        stopMenstrualPlayback()
        _uiState.value.activeFlowerScene?.disposeAll()
        _uiState.value.activeEmbryoSacScene?.disposeAll()
        _uiState.value.activeOvuleScene?.disposeAll()
        _uiState.value.activeMaleReproScene?.disposeAll()
        _uiState.value.activeFemaleReproScene?.disposeAll()
        _uiState.value.activeMenstrualScene?.disposeAll()
        _uiState.value.activeHumanSpermScene?.disposeAll()
        _uiState.value.activeTubuleScene?.disposeAll()
        _uiState.value.activeOvaryScene?.disposeAll()
        _uiState.value.activeSpermatoScene?.disposeAll()
        _uiState.value.activeOogenesisScene?.disposeAll()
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
        menstrualPlayJob?.cancel()
        _uiState.value.activeFlowerScene?.disposeAll()
        _uiState.value.activeEmbryoSacScene?.disposeAll()
        _uiState.value.activeOvuleScene?.disposeAll()
        _uiState.value.activeMaleReproScene?.disposeAll()
        _uiState.value.activeFemaleReproScene?.disposeAll()
        _uiState.value.activeMenstrualScene?.disposeAll()
        _uiState.value.activeHumanSpermScene?.disposeAll()
        _uiState.value.activeTubuleScene?.disposeAll()
        _uiState.value.activeOvaryScene?.disposeAll()
        _uiState.value.activeSpermatoScene?.disposeAll()
        _uiState.value.activeOogenesisScene?.disposeAll()
        memoryManager.disposeActiveScene(reason = "ViewModel cleared", requestGcHint = false)
        super.onCleared()
    }
}
