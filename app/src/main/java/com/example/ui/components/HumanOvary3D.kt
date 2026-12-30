package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.DisposableResource
import com.example.ui.ViewportCameraState
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Class 12 NCERT Section View of Human Ovary landmarks with 1-line definitions.
 */
enum class OvaryPartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    BLOOD_VESSELS(
        title = "Blood Vessels",
        shortLabel = "Arterial & venous supply",
        ncertDescription = "Supply oxygen and nutrients through the inner medulla.",
        wireColor = Color(0xFFE05A5A),
    ),
    OVARIAN_STROMA(
        title = "Ovarian Stroma",
        shortLabel = "Cortex & Medulla",
        ncertDescription = "Tissue matrix divided into peripheral cortex and inner medulla.",
        wireColor = Color(0xFFE8B9A8),
    ),
    PRIMARY_FOLLICLE(
        title = "Primary Follicle",
        shortLabel = "Single granulosa layer",
        ncertDescription = "Primary oocyte surrounded by a single layer of granulosa cells.",
        wireColor = Color(0xFFEFA5B2),
    ),
    SECONDARY_FOLLICLE(
        title = "Secondary Follicle",
        shortLabel = "Multi-layer granulosa",
        ncertDescription = "Surrounded by more layers of granulosa cells and a new theca.",
        wireColor = Color(0xFFE996A8),
    ),
    TERTIARY_FOLLICLE(
        title = "Tertiary Follicle",
        shortLabel = "Antrum",
        ncertDescription = "Contains a characteristic fluid-filled cavity called antrum.",
        wireColor = Color(0xFF9AC9DE),
    ),
    GRAAFIAN_FOLLICLE(
        title = "Graafian Follicle",
        shortLabel = "Mature",
        ncertDescription = "Fully mature follicle ready to rupture during ovulation.",
        wireColor = Color(0xFF83C0DA),
    ),
    OVUM_OVULATION(
        title = "Ovum / Secondary Oocyte",
        shortLabel = "Ovulation",
        ncertDescription = "Released from the ruptured Graafian follicle due to LH surge.",
        wireColor = Color(0xFFF6C2B0),
    ),
    CORPUS_LUTEUM(
        title = "Corpus Luteum",
        shortLabel = "Secretes progesterone",
        ncertDescription = "Secretes large amounts of progesterone essential for maintaining endometrium.",
        wireColor = Color(0xFFF5BA4A),
    ),
    CORPUS_ALBICANS(
        title = "Corpus Albicans",
        shortLabel = "Degenerating scar",
        ncertDescription = "Degenerated form of corpus luteum if fertilization does not occur.",
        wireColor = Color(0xFFECE3CF),
    ),
}

data class OvaryFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: OvaryPartId,
    val explodeOffset: Vec3,
    val alphaOverride: Float = 0.90f,
    val isGlassShell: Boolean = false,
)

data class OvaryVessel(
    val points: List<Vec3>,
    val color: Color,
    val widthDp: Float,
    val explodeOffset: Vec3,
)

data class OvaryFollicleVisual(
    val center: Vec3,
    val outerRadius: Float,
    val antrumOffset: Offset?, // non-null for Tertiary & Graafian follicles
    val antrumRadius: Float,
    val oocyteOffset: Offset,
    val oocyteRadius: Float,
    val granulosaLayers: Int,
    val partId: OvaryPartId,
    val explodeOffset: Vec3,
)

data class OvaryLobe(
    val center: Vec3,
    val radius: Float,
    val bodyColor: Color,
    val partId: OvaryPartId,
    val explodeOffset: Vec3,
)

data class OvaryPinAnchor(
    val partId: OvaryPartId,
    val anchor: Vec3,
    val explodeOffset: Vec3,
    val labelSide: Int, // -1 left, +1 right
    val calloutSlotY: Float,
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-human-ovary`.
 */
class HumanOvarySceneData(
    faces: List<OvaryFace>,
    vessels: List<OvaryVessel>,
    follicles: List<OvaryFollicleVisual>,
    lobes: List<OvaryLobe>,
    coronaPoints: List<Vec3>,
    pins: List<OvaryPinAnchor>,
) {
    private var _faces: MutableList<OvaryFace>? = faces.toMutableList()
    private var _vessels: MutableList<OvaryVessel>? = vessels.toMutableList()
    private var _follicles: MutableList<OvaryFollicleVisual>? = follicles.toMutableList()
    private var _lobes: MutableList<OvaryLobe>? = lobes.toMutableList()
    private var _corona: MutableList<Vec3>? = coronaPoints.toMutableList()
    private var _pins: MutableList<OvaryPinAnchor>? = pins.toMutableList()

    val faces: List<OvaryFace> get() = _faces.orEmpty()
    val vessels: List<OvaryVessel> get() = _vessels.orEmpty()
    val follicles: List<OvaryFollicleVisual> get() = _follicles.orEmpty()
    val lobes: List<OvaryLobe> get() = _lobes.orEmpty()
    val coronaPoints: List<Vec3> get() = _corona.orEmpty()
    val pins: List<OvaryPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = OvaryPartId.entries.map { part ->
            OvaryDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            OvaryDisposable("mat_ovarian_capsule_stroma") { disposeAll() },
            OvaryDisposable("mat_medulla_blood_vessels") { disposeAll() },
            OvaryDisposable("mat_primary_secondary_follicle") { disposeAll() },
            OvaryDisposable("mat_tertiary_graafian_antrum") { disposeAll() },
            OvaryDisposable("mat_ovum_corona_radiata") { disposeAll() },
            OvaryDisposable("mat_corpus_luteum_amber") { disposeAll() },
            OvaryDisposable("mat_corpus_albicans_ivory") { disposeAll() },
        )
        val textures = listOf(
            OvaryDisposable("tex_ovary_stroma_cutaway") { disposeAll() },
            OvaryDisposable("tex_follicular_antrum_gloss") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _faces?.clear()
        _vessels?.clear()
        _follicles?.clear()
        _lobes?.clear()
        _corona?.clear()
        _pins?.clear()
        _faces = null
        _vessels = null
        _follicles = null
        _lobes = null
        _corona = null
        _pins = null
        isDisposed = true
    }
}

private class OvaryDisposable(
    override val label: String,
    private val onDispose: () -> Unit,
) : DisposableResource {
    private var disposed = false
    override fun dispose() {
        if (disposed) return
        disposed = true
        onDispose()
    }
}

/**
 * Pure-Kotlin procedural 3D builder for the glossy translucent cross-section of a Human Ovary.
 */
object HumanOvaryBuilder {

    fun build(): HumanOvarySceneData {
        val faces = mutableListOf<OvaryFace>()
        val vessels = mutableListOf<OvaryVessel>()
        val follicles = mutableListOf<OvaryFollicleVisual>()
        val lobes = mutableListOf<OvaryLobe>()
        val corona = mutableListOf<Vec3>()

        // 1. Outer ovarian capsule, hilum ligament stalk, & layered stroma cutaway
        buildOvaryCapsuleAndStroma(faces)

        // 2. Red arterial & blue venous branching trunks entering via the hilum into medulla
        buildBloodVessels(vessels)

        // 3. Clockwise follicular development sequence around the peripheral cortex
        buildFollicles(follicles)

        // 4. Ruptured Graafian follicle crater + releasing Ovum / Secondary Oocyte with corona radiata
        buildOvulationRupture(faces, follicles, corona)

        // 5. Glowing amber-gold Corpus Luteum rosette & pale ivory Corpus Albicans scar
        buildCorpusStructures(lobes)

        // 9 non-overlapping floating pin anchors matching the reference screenshot
        val pins = listOf(
            OvaryPinAnchor(
                partId = OvaryPartId.BLOOD_VESSELS,
                anchor = Vec3(-0.46f, 0.24f, 0.12f),
                explodeOffset = Vec3(-0.08f, 0.08f, 0.10f),
                labelSide = -1,
                calloutSlotY = -0.80f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.OVARIAN_STROMA,
                anchor = Vec3(-0.68f, -0.02f, 0.06f),
                explodeOffset = Vec3(-0.18f, 0.02f, -0.10f),
                labelSide = -1,
                calloutSlotY = -0.14f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.CORPUS_ALBICANS,
                anchor = Vec3(-0.64f, -0.30f, 0.14f),
                explodeOffset = Vec3(-0.20f, -0.06f, 0.26f),
                labelSide = -1,
                calloutSlotY = 0.34f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.CORPUS_LUTEUM,
                anchor = Vec3(-0.24f, -0.44f, 0.16f),
                explodeOffset = Vec3(-0.14f, -0.14f, 0.38f),
                labelSide = -1,
                calloutSlotY = 0.78f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.PRIMARY_FOLLICLE,
                anchor = Vec3(-0.06f, 0.56f, 0.14f),
                explodeOffset = Vec3(0.02f, 0.18f, 0.22f),
                labelSide = 1,
                calloutSlotY = -0.84f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.SECONDARY_FOLLICLE,
                anchor = Vec3(0.28f, 0.50f, 0.14f),
                explodeOffset = Vec3(0.12f, 0.16f, 0.28f),
                labelSide = 1,
                calloutSlotY = -0.50f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.TERTIARY_FOLLICLE,
                anchor = Vec3(0.68f, 0.28f, 0.14f),
                explodeOffset = Vec3(0.24f, 0.10f, 0.34f),
                labelSide = 1,
                calloutSlotY = -0.14f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.GRAAFIAN_FOLLICLE,
                anchor = Vec3(0.84f, -0.12f, 0.14f),
                explodeOffset = Vec3(0.30f, -0.02f, 0.40f),
                labelSide = 1,
                calloutSlotY = 0.28f,
            ),
            OvaryPinAnchor(
                partId = OvaryPartId.OVUM_OVULATION,
                anchor = Vec3(0.62f, -0.78f, 0.18f),
                explodeOffset = Vec3(0.32f, -0.26f, 0.48f),
                labelSide = 1,
                calloutSlotY = 0.78f,
            ),
        )

        return HumanOvarySceneData(faces, vessels, follicles, lobes, corona, pins)
    }

    private fun buildOvaryCapsuleAndStroma(out: MutableList<OvaryFace>) {
        // Organic almond-kidney contour matching the cutaway orientation (hilum on upper-left)
        val contour = listOf(
            Offset(-0.92f, 0.46f),
            Offset(-0.62f, 0.56f),
            Offset(-0.24f, 0.72f),
            Offset(0.18f, 0.76f),
            Offset(0.56f, 0.64f),
            Offset(0.88f, 0.42f),
            Offset(1.06f, 0.08f),
            Offset(1.06f, -0.28f),
            Offset(0.86f, -0.54f),
            Offset(0.58f, -0.52f), // rupture notch right
            Offset(0.36f, -0.58f), // rupture notch left
            Offset(0.08f, -0.72f),
            Offset(-0.34f, -0.74f),
            Offset(-0.74f, -0.52f),
            Offset(-0.94f, -0.16f),
            Offset(-1.00f, 0.18f),
        )
        val capExplode = Vec3(-0.08f, 0.04f, -0.34f)
        val stromaExplode = Vec3(-0.04f, 0.0f, -0.12f)
        val center = Offset(-0.02f, 0.02f)

        // Hilum / Ovarian ligament tube entering from upper-left
        val stalkPts = listOf(
            Vec3(-1.38f, 0.76f, -0.10f),
            Vec3(-1.14f, 0.58f, -0.06f),
            Vec3(-0.90f, 0.36f, -0.02f),
        )
        for (i in 0 until stalkPts.size - 1) {
            val a = stalkPts[i]; val b = stalkPts[i + 1]
            out.add(
                OvaryFace(
                    vertices = listOf(
                        Vec3(a.x - 0.08f, a.y + 0.12f, a.z),
                        Vec3(a.x + 0.06f, a.y - 0.16f, a.z),
                        Vec3(b.x + 0.06f, b.y - 0.16f, b.z),
                        Vec3(b.x - 0.08f, b.y + 0.12f, b.z),
                    ),
                    baseColor = Color(0xFFD1A49B),
                    partId = OvaryPartId.OVARIAN_STROMA,
                    explodeOffset = capExplode,
                    alphaOverride = 0.78f,
                    isGlassShell = false,
                )
            )
        }

        // Outer beveled 3D rim skirt giving the cutaway thickness
        for (i in contour.indices) {
            val p0 = contour[i]
            val p1 = contour[(i + 1) % contour.size]
            val backScale = 0.94f
            out.add(
                OvaryFace(
                    vertices = listOf(
                        Vec3(p0.x, p0.y, 0.0f),
                        Vec3(p1.x, p1.y, 0.0f),
                        Vec3(p1.x * backScale, p1.y * backScale, -0.34f),
                        Vec3(p0.x * backScale, p0.y * backScale, -0.34f),
                    ),
                    baseColor = Color(0xFFB57C75),
                    partId = OvaryPartId.OVARIAN_STROMA,
                    explodeOffset = capExplode,
                    alphaOverride = 0.88f,
                    isGlassShell = false,
                )
            )
        }

        // Peripheral Cortex wedge fans (warm peach-ivory outer stroma)
        for (i in contour.indices) {
            val p0 = contour[i]
            val p1 = contour[(i + 1) % contour.size]
            val m0 = Offset(center.x + (p0.x - center.x) * 0.56f, center.y + (p0.y - center.y) * 0.56f)
            val m1 = Offset(center.x + (p1.x - center.x) * 0.56f, center.y + (p1.y - center.y) * 0.56f)
            val tint = if (i % 2 == 0) Color(0xFFE9C3B2) else Color(0xFFE3B7A4)
            out.add(
                OvaryFace(
                    vertices = listOf(
                        Vec3(m0.x, m0.y, 0.01f),
                        Vec3(p0.x, p0.y, 0.01f),
                        Vec3(p1.x, p1.y, 0.01f),
                        Vec3(m1.x, m1.y, 0.01f),
                    ),
                    baseColor = tint,
                    partId = OvaryPartId.OVARIAN_STROMA,
                    explodeOffset = stromaExplode,
                    alphaOverride = 0.94f,
                    isGlassShell = false,
                )
            )
            // Inner Medulla wedge fans (slightly deeper rose-tan central matrix)
            out.add(
                OvaryFace(
                    vertices = listOf(
                        Vec3(center.x, center.y, 0.00f),
                        Vec3(m0.x, m0.y, 0.00f),
                        Vec3(m1.x, m1.y, 0.00f),
                    ),
                    baseColor = Color(0xFFD5A699),
                    partId = OvaryPartId.OVARIAN_STROMA,
                    explodeOffset = stromaExplode,
                    alphaOverride = 0.95f,
                    isGlassShell = false,
                )
            )
        }
    }

    private fun buildBloodVessels(vessels: MutableList<OvaryVessel>) {
        val ex = Vec3(-0.04f, 0.04f, 0.06f)
        val artery = Color(0xFFD64245)
        val vein = Color(0xFF4277B8)
        // Main arterial trunk + branches
        vessels.add(OvaryVessel(listOf(Vec3(-1.12f, 0.52f, 0.04f), Vec3(-0.62f, 0.28f, 0.04f), Vec3(-0.18f, 0.20f, 0.04f), Vec3(0.24f, 0.06f, 0.04f), Vec3(0.56f, -0.02f, 0.04f)), artery, 4.0f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(-0.42f, 0.24f, 0.04f), Vec3(-0.14f, 0.36f, 0.04f), Vec3(0.10f, 0.42f, 0.04f)), artery, 2.2f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(-0.12f, 0.18f, 0.04f), Vec3(0.08f, -0.04f, 0.04f), Vec3(0.20f, -0.24f, 0.04f)), artery, 2.1f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(0.20f, 0.08f, 0.04f), Vec3(0.42f, 0.22f, 0.04f)), artery, 1.8f, ex))
        // Main venous trunk + branches
        vessels.add(OvaryVessel(listOf(Vec3(-1.18f, 0.44f, 0.04f), Vec3(-0.66f, 0.16f, 0.04f), Vec3(-0.22f, 0.08f, 0.04f), Vec3(0.18f, -0.08f, 0.04f), Vec3(0.50f, -0.14f, 0.04f)), vein, 4.0f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(-0.52f, 0.12f, 0.04f), Vec3(-0.40f, -0.12f, 0.04f), Vec3(-0.32f, -0.24f, 0.04f)), vein, 2.2f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(-0.08f, 0.04f, 0.04f), Vec3(0.04f, -0.20f, 0.04f)), vein, 2.0f, ex))
        vessels.add(OvaryVessel(listOf(Vec3(0.18f, -0.06f, 0.04f), Vec3(0.44f, -0.04f, 0.04f)), vein, 1.8f, ex))
    }

    private fun buildFollicles(follicles: MutableList<OvaryFollicleVisual>) {
        // Two tiny primordial follicles tucked near upper-left cortex
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(-0.54f, 0.46f, 0.05f),
                outerRadius = 0.075f,
                antrumOffset = null,
                antrumRadius = 0f,
                oocyteOffset = Offset.Zero,
                oocyteRadius = 0.032f,
                granulosaLayers = 1,
                partId = OvaryPartId.PRIMARY_FOLLICLE,
                explodeOffset = Vec3(-0.06f, 0.14f, 0.18f),
            )
        )
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(-0.32f, 0.50f, 0.05f),
                outerRadius = 0.085f,
                antrumOffset = null,
                antrumRadius = 0f,
                oocyteOffset = Offset.Zero,
                oocyteRadius = 0.036f,
                granulosaLayers = 1,
                partId = OvaryPartId.PRIMARY_FOLLICLE,
                explodeOffset = Vec3(-0.02f, 0.16f, 0.20f),
            )
        )

        // Primary Follicle
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(-0.06f, 0.56f, 0.06f),
                outerRadius = 0.115f,
                antrumOffset = null,
                antrumRadius = 0f,
                oocyteOffset = Offset.Zero,
                oocyteRadius = 0.048f,
                granulosaLayers = 1,
                partId = OvaryPartId.PRIMARY_FOLLICLE,
                explodeOffset = Vec3(0.02f, 0.18f, 0.22f),
            )
        )

        // Secondary Follicle (larger, multi-layered granulosa + theca)
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(0.28f, 0.48f, 0.07f),
                outerRadius = 0.175f,
                antrumOffset = null,
                antrumRadius = 0f,
                oocyteOffset = Offset.Zero,
                oocyteRadius = 0.056f,
                granulosaLayers = 3,
                partId = OvaryPartId.SECONDARY_FOLLICLE,
                explodeOffset = Vec3(0.12f, 0.16f, 0.28f),
            )
        )

        // Tertiary Follicle (characteristic fluid-filled Antrum cavity)
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(0.64f, 0.26f, 0.08f),
                outerRadius = 0.225f,
                antrumOffset = Offset(0.055f, 0.0f),
                antrumRadius = 0.115f,
                oocyteOffset = Offset(-0.075f, 0.0f),
                oocyteRadius = 0.052f,
                granulosaLayers = 2,
                partId = OvaryPartId.TERTIARY_FOLLICLE,
                explodeOffset = Vec3(0.24f, 0.10f, 0.34f),
            )
        )

        // Mature Graafian Follicle bulging toward the right surface
        follicles.add(
            OvaryFollicleVisual(
                center = Vec3(0.76f, -0.14f, 0.09f),
                outerRadius = 0.255f,
                antrumOffset = Offset(0.068f, -0.01f),
                antrumRadius = 0.148f,
                oocyteOffset = Offset(-0.095f, 0.01f),
                oocyteRadius = 0.058f,
                granulosaLayers = 2,
                partId = OvaryPartId.GRAAFIAN_FOLLICLE,
                explodeOffset = Vec3(0.30f, -0.02f, 0.40f),
            )
        )
    }

    private fun buildOvulationRupture(
        out: MutableList<OvaryFace>,
        follicles: MutableList<OvaryFollicleVisual>,
        corona: MutableList<Vec3>,
    ) {
        val ovEx = Vec3(0.32f, -0.26f, 0.48f)
        // Recessed rupture crater inside lower-right ovary wall
        val craterPts = listOf(
            Vec3(0.20f, -0.34f, 0.05f),
            Vec3(0.34f, -0.24f, 0.05f),
            Vec3(0.50f, -0.34f, 0.05f),
            Vec3(0.54f, -0.52f, 0.06f),
            Vec3(0.34f, -0.58f, 0.06f),
            Vec3(0.18f, -0.50f, 0.05f),
        )
        out.add(
            OvaryFace(
                vertices = craterPts,
                baseColor = Color(0xFF9C5E5C),
                partId = OvaryPartId.OVUM_OVULATION,
                explodeOffset = Vec3(0.14f, -0.10f, 0.18f),
                alphaOverride = 0.90f,
                isGlassShell = false,
            )
        )
        // Releasing glossy follicular fluid splash bridge
        out.add(
            OvaryFace(
                vertices = listOf(
                    Vec3(0.34f, -0.44f, 0.08f),
                    Vec3(0.48f, -0.46f, 0.08f),
                    Vec3(0.64f, -0.68f, 0.10f),
                    Vec3(0.52f, -0.74f, 0.10f),
                ),
                baseColor = Color(0xFFE3ECF2),
                partId = OvaryPartId.OVUM_OVULATION,
                explodeOffset = ovEx,
                alphaOverride = 0.56f,
                isGlassShell = true,
            )
        )
        // Released Secondary Oocyte / Ovum outside the ovary
        val ovumCenter = Vec3(0.62f, -0.78f, 0.11f)
        follicles.add(
            OvaryFollicleVisual(
                center = ovumCenter,
                outerRadius = 0.135f,
                antrumOffset = null,
                antrumRadius = 0f,
                oocyteOffset = Offset.Zero,
                oocyteRadius = 0.072f,
                granulosaLayers = 1,
                partId = OvaryPartId.OVUM_OVULATION,
                explodeOffset = ovEx,
            )
        )
        // Ring of delicate corona radiata cells hugging the released ovum
        for (i in 0 until 14) {
            val a = i * (2f * PI.toFloat() / 14f)
            corona.add(
                Vec3(
                    x = ovumCenter.x + cos(a) * 0.148f,
                    y = ovumCenter.y + sin(a) * 0.148f,
                    z = ovumCenter.z + 0.02f,
                )
            )
        }
    }

    private fun buildCorpusStructures(lobes: MutableList<OvaryLobe>) {
        // Corpus Luteum: glowing amber-gold lobed rosette in lower-left cortex
        val clCenter = Vec3(-0.24f, -0.44f, 0.09f)
        val clEx = Vec3(-0.14f, -0.14f, 0.38f)
        for (i in 0 until 9) {
            val a = i * (2f * PI.toFloat() / 9f)
            lobes.add(
                OvaryLobe(
                    center = Vec3(
                        x = clCenter.x + cos(a) * 0.145f,
                        y = clCenter.y + sin(a) * 0.145f,
                        z = clCenter.z,
                    ),
                    radius = if (i % 2 == 0) 0.102f else 0.092f,
                    bodyColor = if (i % 2 == 0) Color(0xFFF6C04D) else Color(0xFFE5A234),
                    partId = OvaryPartId.CORPUS_LUTEUM,
                    explodeOffset = clEx,
                )
            )
        }
        // Central luteal core recessed slightly
        lobes.add(
            OvaryLobe(
                center = Vec3(clCenter.x, clCenter.y, clCenter.z - 0.01f),
                radius = 0.072f,
                bodyColor = Color(0xFFB5721C),
                partId = OvaryPartId.CORPUS_LUTEUM,
                explodeOffset = clEx,
            )
        )

        // Corpus Albicans: pale ivory fibrous scar remnant
        val caCenter = Vec3(-0.64f, -0.30f, 0.08f)
        val caEx = Vec3(-0.20f, -0.06f, 0.26f)
        val caOffsets = listOf(
            Offset(0f, 0.08f), Offset(-0.07f, 0.02f), Offset(0.07f, 0.01f),
            Offset(-0.04f, -0.07f), Offset(0.06f, -0.07f), Offset(0f, 0f),
        )
        caOffsets.forEachIndexed { i, off ->
            lobes.add(
                OvaryLobe(
                    center = Vec3(caCenter.x + off.x, caCenter.y + off.y, caCenter.z),
                    radius = if (i == 5) 0.076f else 0.060f,
                    bodyColor = if (i % 2 == 0) Color(0xFFEEE5D0) else Color(0xFFD5CCB5),
                    partId = OvaryPartId.CORPUS_ALBICANS,
                    explodeOffset = caEx,
                )
            )
        }
    }
}

private data class ProjectedOvaryFace(
    val points: List<Offset>,
    val depth: Float,
    val fill: Color,
    val strokeColor: Color,
    val isGlass: Boolean,
)

/**
 * Interactive glossy translucent 3D viewport for the Section View of Human Ovary (`bio3d-human-ovary`).
 */
@Composable
fun HumanOvary3DViewport(
    sceneData: HumanOvarySceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: OvaryPartId?,
    onSelectPart: (OvaryPartId?) -> Unit,
    onOrbitCamera: (Float, Float) -> Unit,
    onZoomCamera: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(sceneData) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan != Offset.Zero) {
                        onOrbitCamera(pan.x * 0.4f, -pan.y * 0.3f)
                    }
                    if (zoom != 1f) {
                        onZoomCamera(zoom)
                    }
                }
            }
            .pointerInput(sceneData) {
                detectTapGestures { onSelectPart(null) }
            }
            .testTag("ovary_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val compact = maxWidth < 700.dp

        val cx = widthPx * 0.49f
        val cy = heightPx * (if (compact) 0.45f else 0.47f)
        val unit = (minOf(widthPx, heightPx) * (if (compact) 0.25f else 0.31f)) * camera.zoomScale

        val yawRad = Math.toRadians(camera.yawDegrees.toDouble())
        val pitchRad = Math.toRadians(camera.pitchDegrees.toDouble())
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()

        fun rotateVec(v: Vec3): Vec3 {
            val rx = v.x * cosY - v.z * sinY
            val rz = v.x * sinY + v.z * cosY
            val ry = v.y * cosP - rz * sinP
            val depth = rz * cosP + v.y * sinP
            return Vec3(rx, ry, depth)
        }

        fun project(v: Vec3): Offset {
            val r = rotateVec(v)
            val perspective = 5.4f / (5.4f + r.z * 0.36f)
            return Offset(cx + r.x * unit * perspective, cy - r.y * unit * perspective)
        }

        fun applyExplode(v: Vec3, ex: Vec3): Vec3 = Vec3(
            v.x + ex.x * explodeFraction,
            v.y + ex.y * explodeFraction,
            v.z + ex.z * explodeFraction,
        )

        val lightX = -0.35f; val lightY = 0.65f; val lightZ = 0.68f
        val lightLen = sqrt(lightX * lightX + lightY * lightY + lightZ * lightZ)

        val projectedFaces = sceneData.faces.mapNotNull { face ->
            if (face.vertices.size < 3) return@mapNotNull null
            val worldVerts = face.vertices.map { applyExplode(it, face.explodeOffset) }
            val rotVerts = worldVerts.map(::rotateVec)
            val avgDepth = rotVerts.sumOf { it.z.toDouble() }.toFloat() / rotVerts.size

            val a = rotVerts[0]; val b = rotVerts[1]; val c = rotVerts[2]
            val ux = b.x - a.x; val uy = b.y - a.y; val uz = b.z - a.z
            val vx = c.x - a.x; val vy = c.y - a.y; val vz = c.z - a.z
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            val ndotl = abs((nx * lightX + ny * lightY + nz * lightZ) / (nLen * lightLen))

            val isSelected = selectedPart == face.partId
            val dimmed = selectedPart != null && !isSelected
            val shade = (0.64f + ndotl * 0.42f).coerceIn(0.45f, 1.15f)
            val boost = if (isSelected) 0.14f else 0f

            val fill = Color(
                red = (face.baseColor.red * shade + boost).coerceIn(0f, 1f),
                green = (face.baseColor.green * shade + boost).coerceIn(0f, 1f),
                blue = (face.baseColor.blue * shade + boost).coerceIn(0f, 1f),
                alpha = if (dimmed) face.alphaOverride * 0.40f else face.alphaOverride,
            )

            val strokeColor = if (wireframeMode) {
                face.partId.wireColor.copy(alpha = if (dimmed) 0.35f else 0.92f)
            } else if (isSelected) {
                BioCyan.copy(alpha = 0.85f)
            } else if (face.isGlassShell) {
                Color.White.copy(alpha = 0.25f)
            } else {
                Color(0xFF8C534E).copy(alpha = if (dimmed) 0.10f else 0.28f)
            }

            ProjectedOvaryFace(
                points = worldVerts.map(::project),
                depth = avgDepth,
                fill = fill,
                strokeColor = strokeColor,
                isGlass = face.isGlassShell,
            )
        }.sortedByDescending { it.depth }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Atmospheric obsidian radial backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(BioTeal.copy(alpha = 0.08f), ObsidianVoid),
                    center = Offset(cx, cy),
                    radius = maxOf(size.width, size.height) * 0.62f,
                )
            )

            // Orbital perspective floor grid beneath the ovary
            drawOvaryFloorGrid(cx, cy + unit * 1.16f, unit * 2.0f)

            // Render cutaway stroma & capsule faces
            val path = Path()
            projectedFaces.forEach { pf ->
                path.reset()
                path.moveTo(pf.points[0].x, pf.points[0].y)
                for (i in 1 until pf.points.size) {
                    path.lineTo(pf.points[i].x, pf.points[i].y)
                }
                path.close()
                if (!wireframeMode) {
                    drawPath(path = path, color = pf.fill, style = Fill)
                    drawPath(path = path, color = pf.strokeColor, style = Stroke(width = 0.75.dp.toPx()))
                } else {
                    drawPath(path = path, color = pf.strokeColor, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
                }
            }

            // Render red arterial & blue venous vessels inside the medulla
            val vPath = Path()
            sceneData.vessels.forEach { vessel ->
                if (vessel.points.size < 2) return@forEach
                val dimmed = selectedPart != null && selectedPart != OvaryPartId.BLOOD_VESSELS
                vPath.reset()
                val start = project(applyExplode(vessel.points[0], vessel.explodeOffset))
                vPath.moveTo(start.x, start.y)
                for (i in 1 until vessel.points.size) {
                    val p = project(applyExplode(vessel.points[i], vessel.explodeOffset))
                    vPath.lineTo(p.x, p.y)
                }
                drawPath(
                    vPath,
                    vessel.color.copy(alpha = if (dimmed) 0.30f else 0.94f),
                    style = Stroke(width = vessel.widthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Render Corpus Luteum & Corpus Albicans lobes
            sceneData.lobes.forEach { lobe ->
                val p = project(applyExplode(lobe.center, lobe.explodeOffset))
                val rPx = lobe.radius * unit
                val isSelected = selectedPart == lobe.partId
                val dimmed = selectedPart != null && !isSelected
                val alpha = if (dimmed) 0.32f else 0.96f
                if (wireframeMode) {
                    drawCircle(lobe.partId.wireColor.copy(alpha = alpha), radius = rPx, center = p, style = Stroke(width = 1.2.dp.toPx()))
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = alpha * 0.42f),
                                lobe.bodyColor.copy(alpha = alpha),
                                lobe.bodyColor.copy(
                                    red = lobe.bodyColor.red * 0.72f,
                                    green = lobe.bodyColor.green * 0.72f,
                                    blue = lobe.bodyColor.blue * 0.72f,
                                    alpha = alpha,
                                ),
                            ),
                            center = Offset(p.x - rPx * 0.25f, p.y - rPx * 0.25f),
                            radius = rPx * 1.25f,
                        ),
                        radius = rPx,
                        center = p,
                    )
                    if (isSelected) {
                        drawCircle(BioCyan, radius = rPx + 1.5.dp.toPx(), center = p, style = Stroke(width = 1.8.dp.toPx()))
                    }
                }
            }

            // Render developing follicles clockwise around cortex
            sceneData.follicles.forEach { fol ->
                val cScreen = project(applyExplode(fol.center, fol.explodeOffset))
                val rPx = fol.outerRadius * unit
                val isSelected = selectedPart == fol.partId
                val dimmed = selectedPart != null && !isSelected
                val alpha = if (dimmed) 0.34f else 0.96f

                if (wireframeMode) {
                    drawCircle(fol.partId.wireColor.copy(alpha = alpha), radius = rPx, center = cScreen, style = Stroke(width = 1.3.dp.toPx()))
                    fol.antrumOffset?.let { off ->
                        drawCircle(
                            Color(0xFF9AC9DE).copy(alpha = alpha),
                            radius = fol.antrumRadius * unit,
                            center = Offset(cScreen.x + off.x * unit, cScreen.y - off.y * unit),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                } else {
                    // Outer theca & granulosa ring
                    drawCircle(color = Color(0xFFD1878A).copy(alpha = alpha), radius = rPx, center = cScreen)
                    for (layer in 0 until fol.granulosaLayers) {
                        val lr = rPx * (0.90f - layer * 0.14f)
                        drawCircle(
                            color = if (layer % 2 == 0) Color(0xFFF0C6C4).copy(alpha = alpha) else Color(0xFFE0A4A6).copy(alpha = alpha),
                            radius = lr,
                            center = cScreen,
                        )
                    }
                    // Fluid-filled translucent ice-blue Antrum cavity for Tertiary & Graafian follicles
                    fol.antrumOffset?.let { off ->
                        val aCenter = Offset(cScreen.x + off.x * unit, cScreen.y - off.y * unit)
                        val aRad = fol.antrumRadius * unit
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFD6ECF5).copy(alpha = alpha * 0.9f), Color(0xFF7FA3B5).copy(alpha = alpha * 0.85f)),
                                center = Offset(aCenter.x - aRad * 0.25f, aCenter.y - aRad * 0.25f),
                                radius = aRad * 1.3f,
                            ),
                            radius = aRad,
                            center = aCenter,
                        )
                    }
                    // Primary/Secondary oocyte inside follicle or released Ovum
                    val ooCenter = Offset(cScreen.x + fol.oocyteOffset.x * unit, cScreen.y - fol.oocyteOffset.y * unit)
                    val ooRad = fol.oocyteRadius * unit
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF4EA).copy(alpha = alpha), Color(0xFFF0A99B).copy(alpha = alpha)),
                            center = Offset(ooCenter.x - ooRad * 0.2f, ooCenter.y - ooRad * 0.2f),
                            radius = ooRad * 1.2f,
                        ),
                        radius = ooRad,
                        center = ooCenter,
                    )
                    drawCircle(color = Color(0xFFC47A78).copy(alpha = alpha * 0.7f), radius = ooRad * 0.42f, center = ooCenter)
                    if (isSelected) {
                        drawCircle(BioCyan, radius = rPx + 2.dp.toPx(), center = cScreen, style = Stroke(width = 2.dp.toPx()))
                    }
                }
            }

            // Corona radiata crown around released ovum
            val ovEx = Vec3(0.32f, -0.26f, 0.48f)
            val ovDimmed = selectedPart != null && selectedPart != OvaryPartId.OVUM_OVULATION
            sceneData.coronaPoints.forEach { pt ->
                val p = project(applyExplode(pt, ovEx))
                drawCircle(
                    color = Color(0xFFF2AFA2).copy(alpha = if (ovDimmed) 0.30f else 0.90f),
                    radius = 2.8.dp.toPx(),
                    center = p,
                )
            }

            // Leader lines connecting each callout box to its anatomical anchor
            val calloutBaseOffsetX = unit * (if (compact) 1.48f else 1.88f)
            sceneData.pins.forEach { pin ->
                val anchorScreen = project(applyExplode(pin.anchor, pin.explodeOffset))
                val isSelected = selectedPart == pin.partId
                val lineColor = if (isSelected) BioCyan else BioTeal.copy(alpha = 0.78f)
                val cardEdgeX = cx + pin.labelSide * (calloutBaseOffsetX - unit * 0.24f)
                val cardY = cy + pin.calloutSlotY * unit * (if (compact) 1.22f else 1.12f)
                val elbowX = anchorScreen.x + pin.labelSide * unit * 0.18f

                drawLine(lineColor, anchorScreen, Offset(elbowX, cardY), strokeWidth = (if (isSelected) 2.2.dp else 1.3.dp).toPx(), cap = StrokeCap.Round)
                drawLine(lineColor, Offset(elbowX, cardY), Offset(cardEdgeX, cardY), strokeWidth = (if (isSelected) 2.2.dp else 1.3.dp).toPx(), cap = StrokeCap.Round)
                drawCircle(color = ObsidianVoid, radius = 4.5.dp.toPx(), center = anchorScreen)
                drawCircle(color = lineColor, radius = 3.dp.toPx(), center = anchorScreen)
            }
        }

        // Interactive 48.dp touch target pin dots and non-overlapping floating callout cards
        val calloutBaseOffsetX = unit * (if (compact) 1.48f else 1.88f)
        sceneData.pins.forEach { pin ->
            val anchorScreen = project(applyExplode(pin.anchor, pin.explodeOffset))
            val isSelected = selectedPart == pin.partId
            val halfHitPx = with(density) { 24.dp.toPx() }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (anchorScreen.x - halfHitPx).roundToInt(),
                            (anchorScreen.y - halfHitPx).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("ovary_pin_${pin.partId.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 12.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioCyan else pin.partId.wireColor)
                        .border(1.5.dp, ObsidianVoid, CircleShape)
                )
            }

            val cardWidthPx = with(density) { (if (compact) 132.dp else 178.dp).toPx() }
            val cardHeightPx = with(density) { 46.dp.toPx() }
            val rawX = if (pin.labelSide < 0) {
                cx - calloutBaseOffsetX - cardWidthPx * 0.72f
            } else {
                cx + calloutBaseOffsetX - cardWidthPx * 0.28f
            }
            val cardX = rawX.coerceIn(with(density) { 8.dp.toPx() }, widthPx - cardWidthPx - with(density) { 8.dp.toPx() })
            val cardY = (cy + pin.calloutSlotY * unit * (if (compact) 1.22f else 1.12f) - cardHeightPx * 0.5f)
                .coerceIn(with(density) { 96.dp.toPx() }, heightPx - cardHeightPx - with(density) { 82.dp.toPx() })

            Surface(
                modifier = Modifier
                    .offset { IntOffset(cardX.roundToInt(), cardY.roundToInt()) }
                    .widthIn(max = if (compact) 136.dp else 186.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("ovary_callout_${pin.partId.name.lowercase()}"),
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) BioTealContainer.copy(alpha = 0.94f) else ObsidianSurface.copy(alpha = 0.88f),
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) BioCyan else ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                    Text(
                        text = pin.partId.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) BioCyan else IceWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        text = "(${pin.partId.shortLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateLight.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawOvaryFloorGrid(cx: Float, cy: Float, radiusX: Float) {
    val radiusY = radiusX * 0.24f
    val ringColor = BioCyan.copy(alpha = 0.22f)
    for (ring in 1..4) {
        val f = ring / 4f
        drawOval(
            color = ringColor.copy(alpha = 0.14f + (1f - f) * 0.14f),
            topLeft = Offset(cx - radiusX * f, cy - radiusY * f),
            size = Size(radiusX * 2f * f, radiusY * 2f * f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
    for (s in 0 until 12) {
        val angle = s * (PI.toFloat() / 6f)
        val end = Offset(cx + cos(angle) * radiusX, cy + sin(angle) * radiusY)
        drawLine(
            color = ringColor.copy(alpha = 0.18f),
            start = Offset(cx, cy),
            end = end,
            strokeWidth = 1.dp.toPx(),
        )
    }
}
