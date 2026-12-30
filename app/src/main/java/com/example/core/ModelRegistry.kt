package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Organized biology slot categories matching the single offline JSON registry.
 */
enum class ModelCategory(val label: String) {
    PLANT_ANATOMY("Plant Anatomy"),
    CELLS("Cells"),
    ORGANS("Organs"),
    SYSTEMS("Systems");

    companion object {
        fun fromRaw(raw: String): ModelCategory =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: CELLS
    }
}

/**
 * Slot readiness state managed by the offline registry.
 * Strictly zero auto-preloading: even READY_PLACEHOLDER stays unloaded until opened.
 */
enum class ModelLoadState {
    READY_PLACEHOLDER,
    COMING_SOON;

    companion object {
        fun fromRaw(raw: String): ModelLoadState =
            when (raw.trim().uppercase()) {
                "READY_PLACEHOLDER", "READY" -> READY_PLACEHOLDER
                else -> COMING_SOON
            }
    }
}

/**
 * Single registered model slot entry persisted in model_registry.json.
 * Supports both `modelPath`/`loadState` and `modelSource`/`isReady`/`estimatedSize`.
 */
data class ModelSlot(
    val id: String,
    val name: String,
    val category: ModelCategory,
    val description: String = "",
    val modelPath: String = "",
    val loadState: ModelLoadState = ModelLoadState.READY_PLACEHOLDER,
    val loaded: Boolean = false,
    val glyph: String = "default",
    val polyBudget: String = "Low-Poly",
    val estRamMb: Double = 0.0,
    val estimatedSize: String = "",
) {
    val isReady: Boolean get() = loadState == ModelLoadState.READY_PLACEHOLDER
    val hasModelPath: Boolean get() = modelPath.isNotBlank()
    val modelSource: String get() = modelPath
    val sizeBadge: String
        get() = estimatedSize.ifBlank {
            if (estRamMb > 0.0) String.format(java.util.Locale.US, "%.1f MB", estRamMb) else "—"
        }
}

/**
 * Parsed offline registry configuration snapshot.
 */
data class RegistryConfig(
    val schemaVersion: Int,
    val registryId: String,
    val ramTargetGb: Int,
    val autoPreload: Boolean,
    val categories: List<ModelCategory>,
    val models: List<ModelSlot>,
) {
    fun upsertSlot(slot: ModelSlot): RegistryConfig {
        val index = models.indexOfFirst { it.id == slot.id }
        val updated = if (index >= 0) {
            models.toMutableList().apply { set(index, slot) }
        } else {
            models + slot
        }
        return copy(models = updated)
    }

    fun replaceSlot(targetId: String, replacement: ModelSlot): RegistryConfig {
        val index = models.indexOfFirst { it.id == targetId }
        val updated = if (index >= 0) {
            models.toMutableList().apply {
                set(index, replacement)
            }.filterIndexed { i, item -> i == index || item.id != replacement.id }
        } else {
            models.filterNot { it.id == replacement.id } + replacement
        }
        return copy(models = updated)
    }

    fun removeSlot(slotId: String): RegistryConfig =
        copy(models = models.filterNot { it.id == slotId })

    fun withLoadedModelId(activeModelId: String?): RegistryConfig =
        copy(
            models = models.map { slot ->
                val shouldBeLoaded = activeModelId != null && slot.id == activeModelId
                if (slot.loaded == shouldBeLoaded) slot else slot.copy(loaded = shouldBeLoaded)
            }
        )
}

/**
 * Lightweight, dependency-free offline JSON registry repository.
 *
 * Seeds from `assets/model_registry.json`, migrates missing bundled entries (such as
 * newly added `bio3d-flower-01`) into `filesDir/model_registry.json` without losing
 * user edits, and always boots with `loaded = false`.
 */
class ModelRegistryRepository(
    private val context: Context? = null,
    private val assetFileName: String = "model_registry.json",
) {
    private val localFile: File?
        get() = context?.let { File(it.filesDir, assetFileName) }

    suspend fun loadRegistry(): RegistryConfig = withContext(Dispatchers.IO) {
        val ctx = requireNotNull(context) {
            "Context is required to read $assetFileName"
        }
        val bundledRaw = ctx.assets.open(assetFileName).bufferedReader().use { it.readText() }
        val bundled = parseRegistryJson(bundledRaw).withLoadedModelId(null)

        val persisted = File(ctx.filesDir, assetFileName)
        if (!persisted.exists() || persisted.length() == 0L) {
            return@withContext bundled
        }

        val saved = runCatching {
            parseRegistryJson(persisted.readText()).withLoadedModelId(null)
        }.getOrElse { return@withContext bundled }

        // Ensure newly bundled schema slots (e.g., bio3d-flower-01) appear for upgraded installs.
        if (saved.schemaVersion < bundled.schemaVersion) {
            var merged = saved.copy(
                schemaVersion = bundled.schemaVersion,
                categories = (bundled.categories + saved.categories).distinct(),
            )
            bundled.models.forEach { seedSlot ->
                if (merged.models.none { it.id == seedSlot.id }) {
                    merged = merged.copy(models = listOf(seedSlot) + merged.models)
                }
            }
            persisted.writeText(serializeRegistryJson(merged))
            merged
        } else {
            saved
        }
    }

    suspend fun saveRegistry(config: RegistryConfig): Unit = withContext(Dispatchers.IO) {
        val target = localFile ?: return@withContext
        target.writeText(serializeRegistryJson(config.withLoadedModelId(null)))
    }

    suspend fun addSlot(current: RegistryConfig, slot: ModelSlot): RegistryConfig {
        val next = current.upsertSlot(slot.copy(loaded = false))
        saveRegistry(next)
        return next
    }

    suspend fun replaceSlot(
        current: RegistryConfig,
        targetId: String,
        replacement: ModelSlot,
    ): RegistryConfig {
        val next = current.replaceSlot(targetId, replacement.copy(loaded = false))
        saveRegistry(next)
        return next
    }

    suspend fun removeSlot(current: RegistryConfig, slotId: String): RegistryConfig {
        val next = current.removeSlot(slotId)
        saveRegistry(next)
        return next
    }

    companion object {
        fun parseRegistryJson(rawJson: String): RegistryConfig {
            val root = JSONObject(rawJson)
            val categoriesArray = root.optJSONArray("categories")
            val categories = buildList {
                if (categoriesArray != null) {
                    for (i in 0 until categoriesArray.length()) {
                        add(ModelCategory.fromRaw(categoriesArray.optString(i)))
                    }
                }
                if (isEmpty()) {
                    addAll(ModelCategory.entries)
                }
            }

            val modelsArray = root.optJSONArray("models")
            val models = buildList {
                if (modelsArray != null) {
                    for (i in 0 until modelsArray.length()) {
                        val obj = modelsArray.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        val name = obj.optString("name").trim()
                        if (id.isEmpty() || name.isEmpty()) continue

                        val rawPath = obj.optString("modelPath", "").trim()
                            .ifEmpty { obj.optString("modelSource", "").trim() }

                        val rawLoadState = when {
                            obj.has("loadState") -> ModelLoadState.fromRaw(obj.optString("loadState"))
                            obj.optBoolean("isReady", false) -> ModelLoadState.READY_PLACEHOLDER
                            else -> ModelLoadState.COMING_SOON
                        }

                        val estSizeStr = obj.optString("estimatedSize", "").trim()
                        val estRam = obj.optDouble("estRamMb", Double.NaN).let {
                            if (it.isNaN()) parseSizeMb(estSizeStr) else it
                        }

                        add(
                            ModelSlot(
                                id = id,
                                name = name,
                                category = ModelCategory.fromRaw(obj.optString("category")),
                                description = obj.optString("description").trim(),
                                modelPath = rawPath,
                                loadState = rawLoadState,
                                loaded = obj.optBoolean("loaded", false),
                                glyph = obj.optString("glyph", defaultGlyphFor(obj.optString("category"))).trim(),
                                polyBudget = obj.optString("polyBudget", "Low-Poly").trim(),
                                estRamMb = estRam,
                                estimatedSize = estSizeStr,
                            )
                        )
                    }
                }
            }

            return RegistryConfig(
                schemaVersion = root.optInt("schemaVersion", 3),
                registryId = root.optString("registryId", "bio3d_vault_base"),
                ramTargetGb = root.optInt("ramTargetGb", 4),
                autoPreload = root.optBoolean("autoPreload", false),
                categories = categories.distinct(),
                models = models,
            )
        }

        fun serializeRegistryJson(config: RegistryConfig): String {
            val root = JSONObject().apply {
                put("schemaVersion", config.schemaVersion)
                put("registryId", config.registryId)
                put("ramTargetGb", config.ramTargetGb)
                put("autoPreload", false)
                put("categories", JSONArray(config.categories.map { it.label }))
                put("models", JSONArray().apply {
                    config.models.forEach { slot ->
                        put(
                            JSONObject().apply {
                                put("id", slot.id)
                                put("name", slot.name)
                                put("category", slot.category.label)
                                put("description", slot.description)
                                put("estimatedSize", slot.estimatedSize)
                                put("isReady", slot.isReady)
                                put("modelSource", slot.modelSource)
                                put("modelPath", slot.modelPath)
                                put("loadState", slot.loadState.name)
                                put("loaded", slot.loaded)
                                put("glyph", slot.glyph)
                                put("polyBudget", slot.polyBudget)
                                put("estRamMb", slot.estRamMb)
                            }
                        )
                    }
                })
            }
            return root.toString(2)
        }

        fun defaultGlyphFor(rawCategory: String): String =
            when (ModelCategory.fromRaw(rawCategory)) {
                ModelCategory.PLANT_ANATOMY -> "flower"
                ModelCategory.CELLS -> "plant_cell"
                ModelCategory.ORGANS -> "heart"
                ModelCategory.SYSTEMS -> "circulatory"
            }

        private fun parseSizeMb(raw: String): Double {
            val num = Regex("([0-9]+(?:\\.[0-9]+)?)").find(raw)?.groupValues?.getOrNull(1)
            return num?.toDoubleOrNull() ?: 0.0
        }
    }
}
