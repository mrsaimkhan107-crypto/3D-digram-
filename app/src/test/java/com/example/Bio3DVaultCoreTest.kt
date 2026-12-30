package com.example

import com.example.core.DisposableResource
import com.example.core.GlbBufferResource
import com.example.core.GlbSlotLoader
import com.example.core.MemoryManager
import com.example.core.ModelCategory
import com.example.core.ModelLoadState
import com.example.core.ModelRegistryRepository
import com.example.core.ModelSlot
import com.example.core.RuntimeHeapStats
import com.example.ui.components.FlowerAnatomyBuilder
import com.example.ui.components.FlowerPartId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
class Bio3DVaultCoreTest {

    private val plantCell = ModelSlot(
        id = "cell_plant_01",
        name = "Plant Cell",
        category = ModelCategory.CELLS,
        description = "Placeholder",
        modelPath = "models/plant_cell.glb",
        loadState = ModelLoadState.READY_PLACEHOLDER,
        loaded = false,
        glyph = "plant_cell",
        polyBudget = "Low-Poly",
        estRamMb = 0.0,
    )

    private val animalCell = plantCell.copy(
        id = "cell_animal_02",
        name = "Animal Cell",
        modelPath = "",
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
    fun memoryManager_glbBufferDisposedOnUnloadAndStaleAttach() {
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(14f, 198f, 256f) },
            clockFormatter = { "12:05:00" },
        )
        val glbBytes = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x46546C67)
            .putInt(2)
            .putInt(16)
            .putInt(0)
            .array()
        val header = GlbSlotLoader.inspectGlbHeader(glbBytes)
        assertTrue(header.isValidMagic)
        assertEquals(2, header.version)

        manager.mountPlaceholderScene(plantCell)
        val buffer = GlbBufferResource(
            label = "cell_plant_01.glb",
            sourcePath = plantCell.modelPath,
            byteSize = glbBytes.size,
            gltfVersion = header.version,
            isValidGlbHeader = header.isValidMagic,
            backingBytes = glbBytes,
        )
        manager.attachGlbPayload(plantCell.id, buffer, "Bundled Asset")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(16, manager.snapshot.value.activeLoadedBytes)
        assertFalse(buffer.isReleased)

        manager.disposeActiveScene(reason = "Dispose / Unload button")
        assertTrue(buffer.isReleased)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertEquals(0, manager.snapshot.value.activeLoadedBytes)

        val staleBuffer = GlbBufferResource(
            label = "stale.glb",
            sourcePath = plantCell.modelPath,
            byteSize = glbBytes.size,
            gltfVersion = 2,
            isValidGlbHeader = true,
            backingBytes = glbBytes.copyOf(),
        )
        manager.attachGlbPayload(plantCell.id, staleBuffer, "Local File")
        assertTrue(staleBuffer.isReleased)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
    }

    @Test
    fun flowerAnatomy_parsesUserSchemaAndDisposesCleanly() {
        val flowerJson = """
            {
              "models": [
                {
                  "id": "bio3d-flower-01",
                  "name": "Angiosperm Flower",
                  "category": "Plant Anatomy",
                  "description": "Reproductive structure showing Petals, Sepals, Stamen, Pistil/Carpel, Receptacle & Pedicel.",
                  "estimatedSize": "3.4 MB",
                  "isReady": true,
                  "modelSource": "assets/models/flower_anatomy.glb"
                }
              ]
            }
        """.trimIndent()

        val parsed = ModelRegistryRepository.parseRegistryJson(flowerJson)
        val flower = parsed.models.single()
        assertEquals("bio3d-flower-01", flower.id)
        assertEquals(ModelCategory.PLANT_ANATOMY, flower.category)
        assertEquals("3.4 MB", flower.estimatedSize)
        assertEquals(3.4, flower.estRamMb, 0.01)
        assertTrue(flower.isReady)
        assertEquals("assets/models/flower_anatomy.glb", flower.modelSource)

        val scene = FlowerAnatomyBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(FlowerPartId.entries.size, scene.pins.size)

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(18f, 200f, 256f) },
            clockFormatter = { "12:10:00" },
        )
        manager.mountPlaceholderScene(flower)
        manager.attachSceneResources(flower.id, geos, mats, texs, "Cutaway")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(6, manager.snapshot.value.activeGeometries)
        assertEquals(5, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun registry_addReplaceRemoveAndLoadedSyncRoundTrip() {
        val sampleJson = """
            {
              "schemaVersion": 3,
              "registryId": "test",
              "ramTargetGb": 4,
              "autoPreload": false,
              "categories": ["Plant Anatomy", "Cells", "Organs", "Systems"],
              "models": [
                {
                  "id": "cell_plant_01",
                  "name": "Plant Cell",
                  "category": "Cells",
                  "description": "Empty placeholder",
                  "modelPath": "models/plant_cell.glb",
                  "loadState": "READY_PLACEHOLDER",
                  "loaded": false,
                  "glyph": "plant_cell",
                  "polyBudget": "Low-Poly",
                  "estRamMb": 0.0
                }
              ]
            }
        """.trimIndent()

        val base = ModelRegistryRepository.parseRegistryJson(sampleJson)
        assertEquals("models/plant_cell.glb", base.models.single().modelPath)
        assertFalse(base.models.single().loaded)

        val custom = animalCell.copy(
            id = "custom_01",
            name = "Custom Organ",
            category = ModelCategory.ORGANS,
            modelPath = "content://docs/organ.glb",
            loadState = ModelLoadState.READY_PLACEHOLDER,
        )
        val afterAdd = base.upsertSlot(custom)
        assertEquals(2, afterAdd.models.size)

        val synced = afterAdd.withLoadedModelId("custom_01")
        assertEquals(1, synced.models.count { it.loaded })
        assertTrue(synced.models.first { it.id == "custom_01" }.loaded)

        val replacement = custom.copy(id = "custom_02", name = "Replaced Organ", modelPath = "models/organ_v2.glb")
        val afterReplace = synced.replaceSlot("custom_01", replacement)
        assertEquals(2, afterReplace.models.size)
        assertTrue(afterReplace.models.any { it.id == "custom_02" && it.modelPath == "models/organ_v2.glb" })

        val serialized = ModelRegistryRepository.serializeRegistryJson(afterReplace)
        val reparsed = ModelRegistryRepository.parseRegistryJson(serialized)
        assertEquals("models/organ_v2.glb", reparsed.models.first { it.id == "custom_02" }.modelPath)

        val afterRemove = reparsed.removeSlot("custom_02")
        assertEquals(1, afterRemove.models.size)
        assertEquals("cell_plant_01", afterRemove.models.single().id)
    }
}
