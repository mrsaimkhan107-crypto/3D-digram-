package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Organized biology slot categories matching the single offline JSON registry.
 */
enum class ModelCategory(val label: String) {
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
 * Single registered model slot entry loaded from assets/model_registry.json.
 */
data class ModelSlot(
    val id: String,
    val name: String,
    val category: ModelCategory,
    val description: String,
    val loadState: ModelLoadState,
    val glyph: String,
    val polyBudget: String,
    val estRamMb: Double,
) {
    val isReady: Boolean get() = loadState == ModelLoadState.READY_PLACEHOLDER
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
)

/**
 * Lightweight, dependency-free offline JSON registry loader.
 */
class ModelRegistryRepository(
    private val context: Context? = null,
    private val assetFileName: String = "model_registry.json",
) {
    suspend fun loadRegistry(): RegistryConfig = withContext(Dispatchers.IO) {
        val rawJson = requireNotNull(context) {
            "Context is required to read assets/$assetFileName"
        }.assets.open(assetFileName).bufferedReader().use { it.readText() }
        parseRegistryJson(rawJson)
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
                        add(
                            ModelSlot(
                                id = id,
                                name = name,
                                category = ModelCategory.fromRaw(obj.optString("category")),
                                description = obj.optString("description").trim(),
                                loadState = ModelLoadState.fromRaw(obj.optString("loadState")),
                                glyph = obj.optString("glyph", "default").trim(),
                                polyBudget = obj.optString("polyBudget", "Low-Poly").trim(),
                                estRamMb = obj.optDouble("estRamMb", 0.0),
                            )
                        )
                    }
                }
            }

            return RegistryConfig(
                schemaVersion = root.optInt("schemaVersion", 1),
                registryId = root.optString("registryId", "bio3d_vault_base"),
                ramTargetGb = root.optInt("ramTargetGb", 4),
                autoPreload = root.optBoolean("autoPreload", false),
                categories = categories.distinct(),
                models = models,
            )
        }
    }
}
