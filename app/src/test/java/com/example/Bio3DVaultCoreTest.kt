package com.example

import com.example.core.DisposableResource
import com.example.core.MemoryManager
import com.example.core.ModelCategory
import com.example.core.ModelLoadState
import com.example.core.ModelRegistryRepository
import com.example.core.ModelSlot
import com.example.core.RuntimeHeapStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Bio3DVaultCoreTest {

    private val plantCell = ModelSlot(
        id = "cell_plant_01",
        name = "Plant Cell",
        category = ModelCategory.CELLS,
        description = "Placeholder",
        loadState = ModelLoadState.READY_PLACEHOLDER,
        glyph = "plant_cell",
        polyBudget = "Low-Poly",
        estRamMb = 0.0,
    )

    private val animalCell = plantCell.copy(
        id = "cell_animal_02",
        name = "Animal Cell",
        loadState = ModelLoadState.COMING_SOON,
    )

    @Test
    fun memoryManager_startsIdleWithZeroLoaded() {
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(12f, 200f, 256f) },
            clockFormatter = { "12:00:00" },
        )
        val snap = manager.snapshot.value
        assertEquals(0, snap.loadedModelCount)
        assertFalse(snap.renderLoopActive)
        assertNull(snap.activeModelId)
    }

    @Test
    fun memoryManager_mountAndDisposeClearsAllResourcesAndStopsLoop() {
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(14f, 198f, 256f) },
            clockFormatter = { "12:01:00" },
        )
        var disposedFlags = 0
        val fakeResource = { name: String ->
            object : DisposableResource {
                override val label = name
                override fun dispose() {
                    disposedFlags++
                }
            }
        }

        val handle = manager.mountPlaceholderScene(plantCell)
        handle.geometries.add(fakeResource("geo"))
        handle.materials.add(fakeResource("mat"))
        handle.textures.add(fakeResource("tex"))

        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertTrue(handle.renderLoopActive)

        manager.disposeActiveScene(reason = "Unit test exit")

        assertEquals(3, disposedFlags)
        assertTrue(handle.isDisposed)
        assertFalse(handle.renderLoopActive)
        assertEquals(0, handle.geometries.size)
        assertEquals(0, handle.materials.size)
        assertEquals(0, handle.textures.size)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun memoryManager_switchingModelDisposesPreviousFirst() {
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(14f, 198f, 256f) },
            clockFormatter = { "12:02:00" },
        )

        val first = manager.mountPlaceholderScene(plantCell)
        val second = manager.mountPlaceholderScene(animalCell)

        assertTrue(first.isDisposed)
        assertFalse(first.renderLoopActive)
        assertFalse(second.isDisposed)
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(animalCell.id, manager.snapshot.value.activeModelId)
    }

    @Test
    fun registryParser_readsSingleJsonSchema() {
        val sampleJson = """
            {
              "schemaVersion": 1,
              "registryId": "test",
              "ramTargetGb": 4,
              "autoPreload": false,
              "categories": ["Cells", "Organs", "Systems"],
              "models": [
                {
                  "id": "cell_plant_01",
                  "name": "Plant Cell",
                  "category": "Cells",
                  "description": "Empty placeholder",
                  "loadState": "READY_PLACEHOLDER",
                  "glyph": "plant_cell",
                  "polyBudget": "Low-Poly",
                  "estRamMb": 0.0
                },
                {
                  "id": "organ_heart_01",
                  "name": "Human Heart",
                  "category": "Organs",
                  "description": "Reserved",
                  "loadState": "COMING_SOON",
                  "glyph": "heart",
                  "polyBudget": "Low-Poly",
                  "estRamMb": 0.0
                }
              ]
            }
        """.trimIndent()

        val config = ModelRegistryRepository.parseRegistryJson(sampleJson)
        assertFalse(config.autoPreload)
        assertEquals(4, config.ramTargetGb)
        assertEquals(2, config.models.size)
        assertTrue(config.models[0].isReady)
        assertFalse(config.models[1].isReady)
        assertEquals(ModelCategory.ORGANS, config.models[1].category)
    }
}
