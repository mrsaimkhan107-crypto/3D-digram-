package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * The 4 core subject folders displayed at the top of Bio3D Vault.
 */
enum class ModelCategory(val label: String) {
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    BOTANY("Botany"),
    ZOOLOGY("Zoology");

    companion object {
        fun fromRaw(raw: String): ModelCategory {
            val clean = raw.trim().lowercase(Locale.US)
            return when (clean) {
                "physics" -> PHYSICS
                "chemistry" -> CHEMISTRY
                "botany", "plant anatomy", "plants" -> BOTANY
                "zoology", "human anatomy", "human physiology", "organs", "systems" -> ZOOLOGY
                "cells" -> BOTANY
                else -> ZOOLOGY
            }
        }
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
            when (raw.trim().uppercase(Locale.US)) {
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
            if (estRamMb > 0.0) String.format(Locale.US, "%.1f MB", estRamMb) else "—"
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
 * Always exposes the 4 core folders (Physics, Chemistry, Botany, Zoology),
 * migrates older saved schemas cleanly so `bio3d-flower-01` lives in Botany
 * and `bio3d-male-repro` lives in Zoology, and always boots with `loaded = false`.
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

        if (saved.schemaVersion < bundled.schemaVersion) {
            // Preserve custom user slots while resetting bundled folder structure to v12.
            val customOnly = saved.models.filter { existing ->
                existing.id !in LEGACY_SEED_IDS && bundled.models.none { it.id == existing.id }
            }
            val merged = bundled.copy(
                categories = ModelCategory.entries.toList(),
                models = bundled.models + customOnly,
            )
            persisted.writeText(serializeRegistryJson(merged))
            merged
        } else {
            saved.copy(categories = ModelCategory.entries.toList())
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
        private val LEGACY_SEED_IDS = setOf(
            "cell_plant_01",
            "cell_animal_02",
            "cell_neuron_03",
            "organ_heart_01",
            "organ_brain_02",
            "organ_lungs_03",
            "sys_circulatory_01",
            "sys_skeletal_02",
        )

        fun parseRegistryJson(rawJson: String): RegistryConfig {
            val root = JSONObject(rawJson)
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

                        val category = ModelCategory.fromRaw(obj.optString("category"))
                        val glyph = obj.optString("glyph", "").trim()
                            .ifEmpty { defaultGlyphFor(id, category) }

                        add(
                            ModelSlot(
                                id = id,
                                name = name,
                                category = category,
                                description = obj.optString("description").trim(),
                                modelPath = rawPath,
                                loadState = rawLoadState,
                                loaded = obj.optBoolean("loaded", false),
                                glyph = glyph,
                                polyBudget = obj.optString("polyBudget", "Low-Poly").trim(),
                                estRamMb = estRam,
                                estimatedSize = estSizeStr,
                            )
                        )
                    }
                }
            }

            return RegistryConfig(
                schemaVersion = root.optInt("schemaVersion", 13),
                registryId = root.optString("registryId", "bio3d_vault_base"),
                ramTargetGb = root.optInt("ramTargetGb", 4),
                autoPreload = root.optBoolean("autoPreload", false),
                categories = ModelCategory.entries.toList(),
                models = models,
            )
        }

        fun serializeRegistryJson(config: RegistryConfig): String {
            val root = JSONObject().apply {
                put("schemaVersion", config.schemaVersion)
                put("registryId", config.registryId)
                put("ramTargetGb", config.ramTargetGb)
                put("autoPreload", false)
                put("categories", JSONArray(ModelCategory.entries.map { it.label }))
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
            defaultGlyphFor("", ModelCategory.fromRaw(rawCategory))

        fun defaultGlyphFor(id: String, category: ModelCategory): String =
            when {
                id == "bio3d-oogenesis" -> "oogenesis"
                id == "bio3d-spermatogenesis" -> "spermatogenesis"
                id == "bio3d-human-ovary" -> "human_ovary"
                id == "bio3d-seminiferous-tubule" -> "seminiferous_tubule"
                id == "bio3d-human-sperm" -> "human_sperm"
                id == "bio3d-angiosperm-ovule" -> "angiosperm_ovule"
                id == "bio3d-embryo-sac" -> "embryo_sac"
                id == "bio3d-menstrual-cycle" -> "menstrual_cycle"
                id == "bio3d-female-repro" -> "female_repro"
                id == "bio3d-male-repro" -> "male_repro"
                id == "bio3d-flower-01" -> "flower"
                category == ModelCategory.PHYSICS -> "physics"
                category == ModelCategory.CHEMISTRY -> "chemistry"
                category == ModelCategory.BOTANY -> "flower"
                category == ModelCategory.ZOOLOGY -> "male_repro"
                else -> "default"
            }

        private fun parseSizeMb(raw: String): Double {
            val num = Regex("([0-9]+(?:\\.[0-9]+)?)").find(raw)?.groupValues?.getOrNull(1)
            return num?.toDoubleOrNull() ?: 0.0
        }
    }
}
