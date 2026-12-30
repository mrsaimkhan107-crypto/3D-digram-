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
import com.example.ui.components.AngiospermOvuleBuilder
import com.example.ui.components.EmbryoSacBuilder
import com.example.ui.components.EmbryoSacPartId
import com.example.ui.components.FemaleReproBuilder
import com.example.ui.components.FemaleReproPartId
import com.example.ui.components.FlowerAnatomyBuilder
import com.example.ui.components.FlowerPartId
import com.example.ui.components.HumanOvaryBuilder
import com.example.ui.components.HumanSpermBuilder
import com.example.ui.components.MaleReproBuilder
import com.example.ui.components.MaleReproPartId
import com.example.ui.components.MenstrualBandId
import com.example.ui.components.MenstrualCycleBuilder
import com.example.ui.components.MenstrualCycleEngine
import com.example.ui.components.OogenesisBuilder
import com.example.ui.components.OogenesisPartId
import com.example.ui.components.OvaryPartId
import com.example.ui.components.OvulePartId
import com.example.ui.components.SeminiferousTubuleBuilder
import com.example.ui.components.SpermPartId
import com.example.ui.components.SpermatogenesisBuilder
import com.example.ui.components.SpermatoPartId
import com.example.ui.components.TubulePartId
import java.io.File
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

    private val plantSlot = ModelSlot(
        id = "bio3d-flower-01",
        name = "Angiosperm Flower",
        category = ModelCategory.BOTANY,
        description = "Placeholder",
        modelPath = "assets/models/flower_anatomy.glb",
        loadState = ModelLoadState.READY_PLACEHOLDER,
        loaded = false,
        glyph = "flower",
        polyBudget = "Low-Poly",
        estRamMb = 3.4,
        estimatedSize = "3.4 MB",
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

        val handle = manager.mountPlaceholderScene(plantSlot)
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

        manager.mountPlaceholderScene(plantSlot)
        val buffer = GlbBufferResource(
            label = "flower.glb",
            sourcePath = plantSlot.modelPath,
            byteSize = glbBytes.size,
            gltfVersion = header.version,
            isValidGlbHeader = header.isValidMagic,
            backingBytes = glbBytes,
        )
        manager.attachGlbPayload(plantSlot.id, buffer, "Bundled Asset")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(16, manager.snapshot.value.activeLoadedBytes)
        assertFalse(buffer.isReleased)

        manager.disposeActiveScene(reason = "Dispose Model button")
        assertTrue(buffer.isReleased)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertEquals(0, manager.snapshot.value.activeLoadedBytes)

        val staleBuffer = GlbBufferResource(
            label = "stale.glb",
            sourcePath = plantSlot.modelPath,
            byteSize = glbBytes.size,
            gltfVersion = 2,
            isValidGlbHeader = true,
            backingBytes = glbBytes.copyOf(),
        )
        manager.attachGlbPayload(plantSlot.id, staleBuffer, "Local File")
        assertTrue(staleBuffer.isReleased)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
    }

    @Test
    fun flowerAnatomy_livesInBotanyAndDisposesCleanly() {
        val flowerJson = """
            {
              "models": [
                {
                  "id": "bio3d-flower-01",
                  "name": "Angiosperm Flower",
                  "category": "Botany",
                  "description": "Reproductive structure showing Petals, Sepals, Stamen, Pistil/Carpel, Receptacle & Pedicel.",
                  "estimatedSize": "3.4 MB",
                  "isReady": true,
                  "modelSource": "assets/models/flower_anatomy.glb"
                }
              ]
            }
        """.trimIndent()

        val parsed = ModelRegistryRepository.parseRegistryJson(flowerJson)
        assertEquals(
            listOf(ModelCategory.PHYSICS, ModelCategory.CHEMISTRY, ModelCategory.BOTANY, ModelCategory.ZOOLOGY),
            parsed.categories,
        )
        val flower = parsed.models.single()
        assertEquals(ModelCategory.BOTANY, flower.category)
        assertTrue(flower.isReady)

        val scene = FlowerAnatomyBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(FlowerPartId.entries.size, scene.pins.size)

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(18f, 200f, 256f) },
            clockFormatter = { "12:10:00" },
        )
        manager.mountPlaceholderScene(flower)
        manager.attachSceneResources(flower.id, geos, mats, texs, "Botany Cutaway")
        assertEquals(1, manager.snapshot.value.loadedModelCount)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun embryoSac_livesInBotanyWithAll8LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val botanyModels = bundled.models.filter { it.category == ModelCategory.BOTANY }
        assertEquals(3, botanyModels.size)
        assertEquals(
            setOf("bio3d-flower-01", "bio3d-embryo-sac", "bio3d-angiosperm-ovule"),
            botanyModels.map { it.id }.toSet(),
        )

        val sac = botanyModels.first { it.id == "bio3d-embryo-sac" }
        assertEquals("Mature Embryo Sac", sac.name)
        assertEquals("3.2 MB", sac.estimatedSize)
        assertEquals("assets/models/embryo_sac.glb", sac.modelSource)
        assertEquals("embryo_sac", sac.glyph)
        assertTrue(sac.isReady)

        val scene = EmbryoSacBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(8, scene.pins.size)
        assertEquals(EmbryoSacPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(15.2f, 200f, 256f) },
            clockFormatter = { "12:30:00" },
        )
        manager.mountPlaceholderScene(sac)
        manager.attachSceneResources(sac.id, geos, mats, texs, "Botany Glossy Cutaway")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(8, manager.snapshot.value.activeGeometries)
        assertEquals(6, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun angiospermOvule_livesInBotanyWithAll9LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val botanyModels = bundled.models.filter { it.category == ModelCategory.BOTANY }
        assertEquals(3, botanyModels.size)

        val ovule = botanyModels.first { it.id == "bio3d-angiosperm-ovule" }
        assertEquals("Typical Angiosperm Ovule", ovule.name)
        assertEquals("3.5 MB", ovule.estimatedSize)
        assertEquals("assets/models/angiosperm_ovule.glb", ovule.modelSource)
        assertEquals("angiosperm_ovule", ovule.glyph)
        assertTrue(ovule.isReady)

        val scene = AngiospermOvuleBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(9, scene.pins.size)
        assertEquals(OvulePartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(15.6f, 200f, 256f) },
            clockFormatter = { "12:45:00" },
        )
        manager.mountPlaceholderScene(ovule)
        manager.attachSceneResources(ovule.id, geos, mats, texs, "Botany Anatropous Ovule Cutaway")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(6, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun maleRepro_livesInZoologyWithAllNcertPinsAndDisposesCleanly() {
        val json = """
            {
              "models": [
                {
                  "id": "bio3d-male-repro",
                  "name": "Male Reproductive System",
                  "category": "Zoology",
                  "description": "Human male reproductive anatomy (Class 12 Human Physiology).",
                  "estimatedSize": "4.1 MB",
                  "isReady": true,
                  "modelSource": "assets/models/male_reproductive_system.glb"
                }
              ]
            }
        """.trimIndent()

        val parsed = ModelRegistryRepository.parseRegistryJson(json)
        val repro = parsed.models.single()
        assertEquals("bio3d-male-repro", repro.id)
        assertEquals(ModelCategory.ZOOLOGY, repro.category)
        assertEquals("4.1 MB", repro.estimatedSize)
        assertEquals("assets/models/male_reproductive_system.glb", repro.modelSource)
        assertTrue(repro.isReady)

        val scene = MaleReproBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(9, scene.pins.size)
        assertEquals(MaleReproPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(16.4f, 200f, 256f) },
            clockFormatter = { "12:15:00" },
        )
        manager.mountPlaceholderScene(repro)
        manager.attachSceneResources(repro.id, geos, mats, texs, "Zoology Sagittal")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(7, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun femaleRepro_livesInZoologyWithAllNcertPinsAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        assertTrue("Expected bundled model_registry.json", assetFile.exists())
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)
        assertEquals(
            setOf(
                "bio3d-male-repro",
                "bio3d-female-repro",
                "bio3d-menstrual-cycle",
                "bio3d-human-sperm",
                "bio3d-seminiferous-tubule",
                "bio3d-human-ovary",
                "bio3d-spermatogenesis",
                "bio3d-oogenesis",
            ),
            zoologyModels.map { it.id }.toSet(),
        )

        val female = zoologyModels.first { it.id == "bio3d-female-repro" }
        assertEquals("Female Reproductive System", female.name)
        assertEquals("4.3 MB", female.estimatedSize)
        assertEquals("assets/models/female_reproductive_system.glb", female.modelSource)
        assertEquals("female_repro", female.glyph)
        assertTrue(female.isReady)

        val scene = FemaleReproBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(9, scene.pins.size)
        assertEquals(FemaleReproPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(17.1f, 200f, 256f) },
            clockFormatter = { "12:20:00" },
        )
        manager.mountPlaceholderScene(female)
        manager.attachSceneResources(female.id, geos, mats, texs, "Zoology Coronal")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(8, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun humanSperm_livesInZoologyWithAll8LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)

        val sperm = zoologyModels.first { it.id == "bio3d-human-sperm" }
        assertEquals("Human Sperm Structure", sperm.name)
        assertEquals("3.1 MB", sperm.estimatedSize)
        assertEquals("assets/models/human_sperm.glb", sperm.modelSource)
        assertEquals("human_sperm", sperm.glyph)
        assertTrue(sperm.isReady)

        val scene = HumanSpermBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertEquals(8, scene.pins.size)
        assertEquals(SpermPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(15.8f, 200f, 256f) },
            clockFormatter = { "12:55:00" },
        )
        manager.mountPlaceholderScene(sperm)
        manager.attachSceneResources(sperm.id, geos, mats, texs, "Zoology Human Sperm Cutaway")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(8, manager.snapshot.value.activeGeometries)
        assertEquals(6, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun seminiferousTubule_livesInZoologyWithAll9LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)

        val tubule = zoologyModels.first { it.id == "bio3d-seminiferous-tubule" }
        assertEquals("Section of Seminiferous Tubule", tubule.name)
        assertEquals("3.6 MB", tubule.estimatedSize)
        assertEquals("assets/models/seminiferous_tubule.glb", tubule.modelSource)
        assertEquals("seminiferous_tubule", tubule.glyph)
        assertTrue(tubule.isReady)

        val scene = SeminiferousTubuleBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertTrue(scene.cells.isNotEmpty())
        assertTrue(scene.spermItems.isNotEmpty())
        assertEquals(9, scene.pins.size)
        assertEquals(TubulePartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(16.0f, 200f, 256f) },
            clockFormatter = { "13:10:00" },
        )
        manager.mountPlaceholderScene(tubule)
        manager.attachSceneResources(tubule.id, geos, mats, texs, "Zoology T.S. Seminiferous Tubule")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(7, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.cells.isEmpty())
        assertTrue(scene.spermItems.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun humanOvary_livesInZoologyWithAll9LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)

        val ovary = zoologyModels.first { it.id == "bio3d-human-ovary" }
        assertEquals("Section View of Human Ovary", ovary.name)
        assertEquals("3.7 MB", ovary.estimatedSize)
        assertEquals("assets/models/human_ovary.glb", ovary.modelSource)
        assertEquals("human_ovary", ovary.glyph)
        assertTrue(ovary.isReady)

        val scene = HumanOvaryBuilder.build()
        assertTrue(scene.faces.isNotEmpty())
        assertTrue(scene.vessels.isNotEmpty())
        assertTrue(scene.follicles.isNotEmpty())
        assertTrue(scene.lobes.isNotEmpty())
        assertEquals(9, scene.pins.size)
        assertEquals(OvaryPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(16.2f, 200f, 256f) },
            clockFormatter = { "13:20:00" },
        )
        manager.mountPlaceholderScene(ovary)
        manager.attachSceneResources(ovary.id, geos, mats, texs, "Zoology Human Ovary Section")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(7, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.faces.isEmpty())
        assertTrue(scene.vessels.isEmpty())
        assertTrue(scene.follicles.isEmpty())
        assertTrue(scene.lobes.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun spermatogenesis_livesInZoologyWithAll9StagesAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)

        val spermato = zoologyModels.first { it.id == "bio3d-spermatogenesis" }
        assertEquals("Spermatogenesis", spermato.name)
        assertEquals("3.3 MB", spermato.estimatedSize)
        assertEquals("assets/models/spermatogenesis.glb", spermato.modelSource)
        assertEquals("spermatogenesis", spermato.glyph)
        assertTrue(spermato.isReady)

        val scene = SpermatogenesisBuilder.build()
        assertTrue(scene.cells.isNotEmpty())
        assertTrue(scene.arrows.isNotEmpty())
        assertEquals(4, scene.sperms.size)
        assertEquals(4, scene.brackets.size)
        assertEquals(9, scene.pins.size)
        assertEquals(SpermatoPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(15.9f, 200f, 256f) },
            clockFormatter = { "13:30:00" },
        )
        manager.mountPlaceholderScene(spermato)
        manager.attachSceneResources(spermato.id, geos, mats, texs, "Zoology Spermatogenesis Lineage")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(9, manager.snapshot.value.activeGeometries)
        assertEquals(5, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.cells.isEmpty())
        assertTrue(scene.arrows.isEmpty())
        assertTrue(scene.sperms.isEmpty())
        assertTrue(scene.brackets.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun oogenesis_livesInZoologyWithAll8LandmarksAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val zoologyModels = bundled.models.filter { it.category == ModelCategory.ZOOLOGY }
        assertEquals(8, zoologyModels.size)

        val oogenesis = zoologyModels.first { it.id == "bio3d-oogenesis" }
        assertEquals("Oogenesis", oogenesis.name)
        assertEquals("3.4 MB", oogenesis.estimatedSize)
        assertEquals("assets/models/oogenesis.glb", oogenesis.modelSource)
        assertEquals("oogenesis", oogenesis.glyph)
        assertTrue(oogenesis.isReady)

        val scene = OogenesisBuilder.build()
        assertTrue(scene.cells.isNotEmpty())
        assertTrue(scene.arrows.isNotEmpty())
        assertEquals(3, scene.brackets.size)
        assertTrue(scene.arrows.any { it.isDashed })
        assertEquals(8, scene.pins.size)
        assertEquals(OogenesisPartId.entries.toSet(), scene.pins.map { it.partId }.toSet())

        val (geos, mats, texs) = scene.createDisposableResources()
        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(16.0f, 200f, 256f) },
            clockFormatter = { "13:40:00" },
        )
        manager.mountPlaceholderScene(oogenesis)
        manager.attachSceneResources(oogenesis.id, geos, mats, texs, "Zoology Oogenesis Lineage")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(8, manager.snapshot.value.activeGeometries)
        assertEquals(5, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertTrue(scene.cells.isEmpty())
        assertTrue(scene.arrows.isEmpty())
        assertTrue(scene.brackets.isEmpty())
        assertTrue(scene.pins.isEmpty())
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun menstrualCycle_livesInZoologyWithSyncedCurvesAndDisposesCleanly() {
        val assetFile = File("src/main/assets/model_registry.json")
        val bundled = ModelRegistryRepository.parseRegistryJson(assetFile.readText())
        val cycle = bundled.models.first { it.id == "bio3d-menstrual-cycle" }
        assertEquals(ModelCategory.ZOOLOGY, cycle.category)
        assertEquals("4.0 MB", cycle.estimatedSize)
        assertEquals("assets/models/menstrual_cycle.glb", cycle.modelSource)
        assertEquals("menstrual_cycle", cycle.glyph)
        assertTrue(cycle.isReady)

        // Verify key Class 12 physiological curve peaks
        assertTrue("LH must surge sharply on Day 14", MenstrualCycleEngine.lhLevel(14f) > MenstrualCycleEngine.lhLevel(8f) + 0.5f)
        assertTrue("FSH must peak on Day 14 lower than LH", MenstrualCycleEngine.fshLevel(14f) < MenstrualCycleEngine.lhLevel(14f))
        assertTrue("Progesterone must plateau high on Day 21", MenstrualCycleEngine.progesteroneLevel(21f) > 0.7f)
        assertTrue("Progesterone must drop sharply by Day 28", MenstrualCycleEngine.progesteroneLevel(28f) < 0.3f)
        assertTrue(MenstrualCycleEngine.ncertNoteFor(14, null).contains("LH Surge", ignoreCase = true))
        assertTrue(MenstrualCycleEngine.ncertNoteFor(20, MenstrualBandId.OVARIAN_HORMONES).contains("Progesterone", ignoreCase = true))

        val scene = MenstrualCycleBuilder.build()
        assertTrue(scene.sampleCount > 50)
        val (geos, mats, texs) = scene.createDisposableResources()

        val manager = MemoryManager(
            runtimeHeapReader = { RuntimeHeapStats(16.8f, 200f, 256f) },
            clockFormatter = { "12:25:00" },
        )
        manager.mountPlaceholderScene(cycle)
        manager.attachSceneResources(cycle.id, geos, mats, texs, "Menstrual Cycle 28-Day")
        assertEquals(1, manager.snapshot.value.loadedModelCount)
        assertEquals(4, manager.snapshot.value.activeGeometries)
        assertEquals(6, manager.snapshot.value.activeMaterials)
        assertEquals(2, manager.snapshot.value.activeTextures)

        manager.disposeActiveScene(reason = "Dispose Model button", requestGcHint = false)
        assertTrue(scene.isDisposed)
        assertEquals(0, scene.sampleCount)
        assertEquals(0, manager.snapshot.value.loadedModelCount)
        assertFalse(manager.snapshot.value.renderLoopActive)
    }

    @Test
    fun registry_addReplaceRemoveIntoEmptyPhysicsFolder() {
        val sampleJson = """
            {
              "schemaVersion": 4,
              "registryId": "test",
              "ramTargetGb": 4,
              "autoPreload": false,
              "categories": ["Physics", "Chemistry", "Botany", "Zoology"],
              "models": []
            }
        """.trimIndent()

        val base = ModelRegistryRepository.parseRegistryJson(sampleJson)
        val physicsSlot = ModelSlot(
            id = "phys_pendulum_01",
            name = "Simple Pendulum",
            category = ModelCategory.PHYSICS,
            modelPath = "models/pendulum.glb",
        )
        val afterAdd = base.upsertSlot(physicsSlot)
        assertEquals(1, afterAdd.models.size)

        val synced = afterAdd.withLoadedModelId("phys_pendulum_01")
        assertEquals(1, synced.models.count { it.loaded })

        val serialized = ModelRegistryRepository.serializeRegistryJson(synced)
        val reparsed = ModelRegistryRepository.parseRegistryJson(serialized)
        assertEquals(ModelCategory.PHYSICS, reparsed.models.single().category)

        val afterRemove = reparsed.removeSlot("phys_pendulum_01")
        assertTrue(afterRemove.models.isEmpty())
    }
}
