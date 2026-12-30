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
 * Class 12 NCERT Section of Seminiferous Tubule (T.S.) landmarks with 1-line definitions.
 */
enum class TubulePartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    INTERSTITIAL_SPACE(
        title = "Interstitial Space",
        shortLabel = "Leydig Cells - Androgens",
        ncertDescription = "Synthesize and secrete testicular hormones called androgens.",
        wireColor = Color(0xFFF5B841),
    ),
    BASEMENT_MEMBRANE(
        title = "Basement Membrane",
        shortLabel = "Tunica propria",
        ncertDescription = "Outer boundary enclosing the seminiferous tubule.",
        wireColor = Color(0xFFD5A9A2),
    ),
    SPERMATOGONIA(
        title = "Spermatogonia (2n)",
        shortLabel = "Male germ cells",
        ncertDescription = "Male germ cells multiplying by mitosis to produce primary spermatocytes.",
        wireColor = Color(0xFFA799DC),
    ),
    PRIMARY_SPERMATOCYTE(
        title = "Primary Spermatocyte (2n)",
        shortLabel = "Meiosis I cells",
        ncertDescription = "Undergoes first meiotic division to form two haploid secondary spermatocytes.",
        wireColor = Color(0xFFB38FE8),
    ),
    SECONDARY_SPERMATOCYTE(
        title = "Secondary Spermatocyte (n)",
        shortLabel = "Meiosis II cells",
        ncertDescription = "Undergoes second meiotic division to form four equal haploid spermatids.",
        wireColor = Color(0xFFC5B4EE),
    ),
    SPERMATID(
        title = "Spermatid (n)",
        shortLabel = "Spermiogenesis",
        ncertDescription = "Transformed into spermatozoa (sperms) by the process of spermiogenesis.",
        wireColor = Color(0xFF9AD4EA),
    ),
    SERTOLI_CELL(
        title = "Sertoli Cell",
        shortLabel = "Provides nutrition",
        ncertDescription = "Provides nutrition to the developing male germ cells.",
        wireColor = Color(0xFF66D19E),
    ),
    SPERMATOZOA(
        title = "Spermatozoa",
        shortLabel = "Released into lumen",
        ncertDescription = "Mature male gametes released into the lumen (spermiation).",
        wireColor = Color(0xFF6BE3F0),
    ),
    LUMEN(
        title = "Lumen",
        shortLabel = "Central cavity",
        ncertDescription = "Central cavity holding released mature sperm.",
        wireColor = Color(0xFF5DC4D9),
    ),
}

data class TubuleFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: TubulePartId,
    val explodeOffset: Vec3,
    val alphaOverride: Float = 0.90f,
    val isGlassShell: Boolean = false,
)

data class TubuleCellNode(
    val center: Vec3,
    val radius: Float,
    val bodyColor: Color,
    val nucleusColor: Color,
    val partId: TubulePartId,
    val explodeOffset: Vec3,
)

data class TubuleSpermItem(
    val head: Vec3,
    val angleRad: Float,
    val tailLength: Float,
    val explodeOffset: Vec3,
)

data class TubuleCapillary(
    val points: List<Vec3>,
    val explodeOffset: Vec3,
)

data class TubulePinAnchor(
    val partId: TubulePartId,
    val anchor: Vec3,
    val explodeOffset: Vec3,
    val labelSide: Int, // -1 left, +1 right
    val calloutSlotY: Float,
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-seminiferous-tubule`.
 */
class SeminiferousTubuleSceneData(
    faces: List<TubuleFace>,
    cells: List<TubuleCellNode>,
    spermItems: List<TubuleSpermItem>,
    capillaries: List<TubuleCapillary>,
    pins: List<TubulePinAnchor>,
) {
    private var _faces: MutableList<TubuleFace>? = faces.toMutableList()
    private var _cells: MutableList<TubuleCellNode>? = cells.toMutableList()
    private var _spermItems: MutableList<TubuleSpermItem>? = spermItems.toMutableList()
    private var _capillaries: MutableList<TubuleCapillary>? = capillaries.toMutableList()
    private var _pins: MutableList<TubulePinAnchor>? = pins.toMutableList()

    val faces: List<TubuleFace> get() = _faces.orEmpty()
    val cells: List<TubuleCellNode> get() = _cells.orEmpty()
    val spermItems: List<TubuleSpermItem> get() = _spermItems.orEmpty()
    val capillaries: List<TubuleCapillary> get() = _capillaries.orEmpty()
    val pins: List<TubulePinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = TubulePartId.entries.map { part ->
            TubuleDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            TubuleDisposable("mat_interstitial_leydig_amber") { disposeAll() },
            TubuleDisposable("mat_basement_membrane_ring") { disposeAll() },
            TubuleDisposable("mat_sertoli_teal_pyramid") { disposeAll() },
            TubuleDisposable("mat_spermatogonia_diploid") { disposeAll() },
            TubuleDisposable("mat_spermatocyte_meiotic") { disposeAll() },
            TubuleDisposable("mat_spermatid_haploid") { disposeAll() },
            TubuleDisposable("mat_spermatozoa_cyan_lumen") { disposeAll() },
        )
        val textures = listOf(
            TubuleDisposable("tex_tubule_glass_cylinder") { disposeAll() },
            TubuleDisposable("tex_germinal_epithelium_map") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _faces?.clear()
        _cells?.clear()
        _spermItems?.clear()
        _capillaries?.clear()
        _pins?.clear()
        _faces = null
        _cells = null
        _spermItems = null
        _capillaries = null
        _pins = null
        isDisposed = true
    }
}

private class TubuleDisposable(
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
 * Pure-Kotlin procedural 3D builder for the glossy translucent transverse section (T.S.)
 * of a human Seminiferous Tubule (`bio3d-seminiferous-tubule`).
 */
object SeminiferousTubuleBuilder {

    private const val OUTER_SHELL_R = 1.04f
    private const val INTERSTITIAL_R = 0.91f
    private const val BASEMENT_R = 0.80f
    private const val SPERMATOGONIA_R = 0.70f
    private const val PRIMARY_SPERM_R = 0.56f
    private const val SECONDARY_SPERM_R = 0.44f
    private const val SPERMATID_R = 0.34f
    private const val LUMEN_R = 0.25f

    private val SERTOLI_ANGLES_DEG = listOf(18f, 78f, 146f, 200f, 250f, 316f)

    fun build(): SeminiferousTubuleSceneData {
        val faces = mutableListOf<TubuleFace>()
        val cells = mutableListOf<TubuleCellNode>()
        val spermItems = mutableListOf<TubuleSpermItem>()
        val capillaries = mutableListOf<TubuleCapillary>()

        // 1. Glossy translucent outer cylindrical tubule sleeve (depth from z = 0 to -1.10)
        buildOuterTubuleCylinder(faces)

        // 2. Basement Membrane (Tunica Propria) crisp circular ring at front cut plane
        buildRingBand(
            rInner = BASEMENT_R - 0.032f,
            rOuter = BASEMENT_R + 0.020f,
            zFront = 0.02f,
            zBack = -0.20f,
            segments = 42,
            baseColor = Color(0xFFD5AFA9),
            partId = TubulePartId.BASEMENT_MEMBRANE,
            explodeOffset = Vec3(0f, 0f, -0.10f),
            alpha = 0.92f,
            out = faces,
        )

        // 3. Interstitial Space: glowing amber-gold Leydig cells & branching red capillaries
        buildInterstitialSpace(cells, capillaries)

        // 4. Tall pyramid-shaped glowing teal-green Sertoli cells extending from base to lumen
        buildSertoliCells(faces)

        // 5. Concentric spermatogenic germ cell rings avoiding Sertoli cell trunks
        buildGermCellRings(cells)

        // 6. Mature Spermatozoa with cyan-white heads near Sertoli tips & tails entering lumen
        buildSpermatozoa(spermItems)

        // 7. Subtle dark lumen inner cylinder lining to convey deep tubular cavity
        buildRingBand(
            rInner = LUMEN_R - 0.03f,
            rOuter = LUMEN_R,
            zFront = -0.02f,
            zBack = -0.92f,
            segments = 28,
            baseColor = Color(0xFF1A3A4A),
            partId = TubulePartId.LUMEN,
            explodeOffset = Vec3(0f, 0f, -0.35f),
            alpha = 0.72f,
            out = faces,
        )

        // 9 non-overlapping floating pin anchors matching the reference screenshot
        val pins = listOf(
            TubulePinAnchor(
                partId = TubulePartId.INTERSTITIAL_SPACE,
                anchor = polarVec(148f, INTERSTITIAL_R, 0.04f),
                explodeOffset = Vec3(-0.22f, 0.14f, -0.28f),
                labelSide = -1,
                calloutSlotY = -0.78f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.BASEMENT_MEMBRANE,
                anchor = polarVec(172f, BASEMENT_R, 0.04f),
                explodeOffset = Vec3(-0.14f, 0.04f, -0.10f),
                labelSide = -1,
                calloutSlotY = -0.34f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.SPERMATOGONIA,
                anchor = polarVec(208f, SPERMATOGONIA_R, 0.06f),
                explodeOffset = Vec3(-0.08f, -0.04f, 0.12f),
                labelSide = -1,
                calloutSlotY = 0.10f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.PRIMARY_SPERMATOCYTE,
                anchor = polarVec(226f, PRIMARY_SPERM_R, 0.08f),
                explodeOffset = Vec3(-0.06f, -0.06f, 0.28f),
                labelSide = -1,
                calloutSlotY = 0.46f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.SECONDARY_SPERMATOCYTE,
                anchor = polarVec(242f, SECONDARY_SPERM_R, 0.10f),
                explodeOffset = Vec3(-0.04f, -0.08f, 0.44f),
                labelSide = -1,
                calloutSlotY = 0.80f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.SPERMATID,
                anchor = polarVec(52f, SPERMATID_R + 0.05f, 0.12f),
                explodeOffset = Vec3(0.08f, 0.08f, 0.56f),
                labelSide = 1,
                calloutSlotY = -0.78f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.SERTOLI_CELL,
                anchor = polarVec(18f, 0.58f, 0.08f),
                explodeOffset = Vec3(0.16f, 0.04f, 0.22f),
                labelSide = 1,
                calloutSlotY = -0.26f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.SPERMATOZOA,
                anchor = polarVec(-10f, 0.30f, 0.12f),
                explodeOffset = Vec3(0.12f, 0.0f, 0.52f),
                labelSide = 1,
                calloutSlotY = 0.22f,
            ),
            TubulePinAnchor(
                partId = TubulePartId.LUMEN,
                anchor = Vec3(0.05f, -0.06f, 0.02f),
                explodeOffset = Vec3(0f, 0f, -0.20f),
                labelSide = 1,
                calloutSlotY = 0.66f,
            ),
        )

        return SeminiferousTubuleSceneData(faces, cells, spermItems, capillaries, pins)
    }

    private fun polarVec(angleDeg: Float, radius: Float, z: Float): Vec3 {
        val rad = Math.toRadians(angleDeg.toDouble())
        return Vec3(
            x = (cos(rad) * radius).toFloat(),
            y = (sin(rad) * radius).toFloat(),
            z = z,
        )
    }

    private fun isNearSertoli(angleDeg: Float, marginDeg: Float): Boolean {
        val norm = ((angleDeg % 360f) + 360f) % 360f
        return SERTOLI_ANGLES_DEG.any { s ->
            val diff = abs(norm - s)
            minOf(diff, 360f - diff) < marginDeg
        }
    }

    private fun buildOuterTubuleCylinder(out: MutableList<TubuleFace>) {
        val segs = 36
        val zSlices = 5
        val maxDepth = -1.12f
        val explode = Vec3(0f, 0f, -0.45f)
        for (k in 0 until zSlices) {
            val t0 = k.toFloat() / zSlices
            val t1 = (k + 1).toFloat() / zSlices
            val z0 = t0 * maxDepth
            val z1 = t1 * maxDepth
            val r0 = OUTER_SHELL_R * (1f - t0 * 0.05f)
            val r1 = OUTER_SHELL_R * (1f - t1 * 0.05f)
            val xDrift0 = t0 * 0.24f
            val xDrift1 = t1 * 0.24f
            for (i in 0 until segs) {
                val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
                val v0 = Vec3(xDrift0 + cos(a0) * r0, sin(a0) * r0, z0)
                val v1 = Vec3(xDrift0 + cos(a1) * r0, sin(a1) * r0, z0)
                val v2 = Vec3(xDrift1 + cos(a1) * r1, sin(a1) * r1, z1)
                val v3 = Vec3(xDrift1 + cos(a0) * r1, sin(a0) * r1, z1)
                val tint = if (sin(a0) > 0f) Color(0xFF9AD0E2) else Color(0xFF6297B0)
                val alpha = (0.30f - t0 * 0.14f).coerceIn(0.10f, 0.30f)
                out.add(
                    TubuleFace(
                        vertices = listOf(v0, v1, v2, v3),
                        baseColor = tint,
                        partId = TubulePartId.INTERSTITIAL_SPACE,
                        explodeOffset = explode,
                        alphaOverride = alpha,
                        isGlassShell = true,
                    )
                )
            }
        }
    }

    private fun buildRingBand(
        rInner: Float,
        rOuter: Float,
        zFront: Float,
        zBack: Float,
        segments: Int,
        baseColor: Color,
        partId: TubulePartId,
        explodeOffset: Vec3,
        alpha: Float,
        out: MutableList<TubuleFace>,
    ) {
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            // Front face annulus
            out.add(
                TubuleFace(
                    vertices = listOf(
                        Vec3(c0 * rInner, s0 * rInner, zFront),
                        Vec3(c0 * rOuter, s0 * rOuter, zFront),
                        Vec3(c1 * rOuter, s1 * rOuter, zFront),
                        Vec3(c1 * rInner, s1 * rInner, zFront),
                    ),
                    baseColor = baseColor,
                    partId = partId,
                    explodeOffset = explodeOffset,
                    alphaOverride = alpha,
                    isGlassShell = false,
                )
            )
            // Depth wall skirt
            out.add(
                TubuleFace(
                    vertices = listOf(
                        Vec3(c0 * rInner, s0 * rInner, zFront),
                        Vec3(c1 * rInner, s1 * rInner, zFront),
                        Vec3(c1 * rInner, s1 * rInner, zBack),
                        Vec3(c0 * rInner, s0 * rInner, zBack),
                    ),
                    baseColor = baseColor.copy(
                        red = baseColor.red * 0.72f,
                        green = baseColor.green * 0.72f,
                        blue = baseColor.blue * 0.72f,
                    ),
                    partId = partId,
                    explodeOffset = explodeOffset,
                    alphaOverride = (alpha * 0.78f).coerceIn(0.2f, 0.9f),
                    isGlassShell = false,
                )
            )
        }
    }

    private fun buildInterstitialSpace(
        cells: MutableList<TubuleCellNode>,
        capillaries: MutableList<TubuleCapillary>,
    ) {
        val explode = Vec3(0f, 0f, -0.26f)
        // Leydig cell clusters around upper-left, upper-right, lower-right, lower-left interstitial spaces
        val leydigAngles = listOf(
            132f, 141f, 150f, 159f,
            34f, 43f, 52f, 61f,
            290f, 299f, 308f, 317f,
            216f, 224f, 232f,
        )
        leydigAngles.forEachIndexed { idx, deg ->
            val r = INTERSTITIAL_R + (if (idx % 2 == 0) 0.015f else -0.012f)
            cells.add(
                TubuleCellNode(
                    center = polarVec(deg, r, 0.03f),
                    radius = if (idx % 3 == 0) 0.068f else 0.058f,
                    bodyColor = Color(0xFFF3B046),
                    nucleusColor = Color(0xFF9C5E14),
                    partId = TubulePartId.INTERSTITIAL_SPACE,
                    explodeOffset = Vec3(
                        x = cos(Math.toRadians(deg.toDouble())).toFloat() * 0.16f,
                        y = sin(Math.toRadians(deg.toDouble())).toFloat() * 0.16f,
                        z = -0.28f,
                    ),
                )
            )
        }

        // Branching fine blood capillaries tucked between Leydig cell groups
        capillaries.add(
            TubuleCapillary(
                points = listOf(polarVec(82f, 0.94f, 0.03f), polarVec(96f, 0.92f, 0.03f), polarVec(112f, 0.96f, 0.03f)),
                explodeOffset = explode,
            )
        )
        capillaries.add(
            TubuleCapillary(
                points = listOf(polarVec(96f, 0.92f, 0.03f), polarVec(104f, 0.87f, 0.03f)),
                explodeOffset = explode,
            )
        )
        capillaries.add(
            TubuleCapillary(
                points = listOf(polarVec(252f, 0.94f, 0.03f), polarVec(268f, 0.91f, 0.03f), polarVec(282f, 0.95f, 0.03f)),
                explodeOffset = explode,
            )
        )
        capillaries.add(
            TubuleCapillary(
                points = listOf(polarVec(-14f, 0.94f, 0.03f), polarVec(2f, 0.92f, 0.03f), polarVec(18f, 0.95f, 0.03f)),
                explodeOffset = explode,
            )
        )
    }

    private fun buildSertoliCells(out: MutableList<TubuleFace>) {
        val halfBaseDeg = 7.5f
        val halfTipDeg = 4.2f
        SERTOLI_ANGLES_DEG.forEach { angleDeg ->
            val radC = Math.toRadians(angleDeg.toDouble())
            val explode = Vec3(
                x = (cos(radC) * 0.14).toFloat(),
                y = (sin(radC) * 0.14).toFloat(),
                z = 0.20f,
            )
            val bL = polarVec(angleDeg - halfBaseDeg, BASEMENT_R - 0.02f, 0.06f)
            val bR = polarVec(angleDeg + halfBaseDeg, BASEMENT_R - 0.02f, 0.06f)
            val mL = polarVec(angleDeg - 5.0f, 0.54f, 0.08f)
            val mR = polarVec(angleDeg + 5.0f, 0.54f, 0.08f)
            val tL = polarVec(angleDeg - halfTipDeg, LUMEN_R + 0.02f, 0.09f)
            val tC = polarVec(angleDeg, LUMEN_R - 0.03f, 0.10f)
            val tR = polarVec(angleDeg + halfTipDeg, LUMEN_R + 0.02f, 0.09f)

            // Broad outer basal half (rich teal-green)
            out.add(
                TubuleFace(
                    vertices = listOf(bL, bR, mR, mL),
                    baseColor = Color(0xFF5DC493),
                    partId = TubulePartId.SERTOLI_CELL,
                    explodeOffset = explode,
                    alphaOverride = 0.94f,
                    isGlassShell = false,
                )
            )
            // Tapered inner apical half cradling sperm heads
            out.add(
                TubuleFace(
                    vertices = listOf(mL, mR, tR, tC, tL),
                    baseColor = Color(0xFF7BE0AD),
                    partId = TubulePartId.SERTOLI_CELL,
                    explodeOffset = explode,
                    alphaOverride = 0.92f,
                    isGlassShell = false,
                )
            )
            // Side bevel face giving subtle 3D relief
            out.add(
                TubuleFace(
                    vertices = listOf(bL, mL, tL, polarVec(angleDeg - halfTipDeg, LUMEN_R + 0.02f, -0.02f), polarVec(angleDeg - halfBaseDeg, BASEMENT_R - 0.02f, -0.02f)),
                    baseColor = Color(0xFF3E9C72),
                    partId = TubulePartId.SERTOLI_CELL,
                    explodeOffset = explode,
                    alphaOverride = 0.85f,
                    isGlassShell = false,
                )
            )
        }
    }

    private fun buildGermCellRings(cells: MutableList<TubuleCellNode>) {
        // Spermatogonia (2n): rounded diploid cells hugging Basement Membrane
        val spgCount = 26
        for (i in 0 until spgCount) {
            val deg = i * (360f / spgCount) + 6f
            if (isNearSertoli(deg, 10.5f)) continue
            cells.add(
                TubuleCellNode(
                    center = polarVec(deg, SPERMATOGONIA_R, 0.05f),
                    radius = 0.056f,
                    bodyColor = Color(0xFFA799DA),
                    nucleusColor = Color(0xFF55478A),
                    partId = TubulePartId.SPERMATOGONIA,
                    explodeOffset = Vec3(0f, 0f, 0.12f),
                )
            )
        }

        // Primary Spermatocytes (2n): larger violet cells undergoing Meiosis I
        val priCount = 20
        for (i in 0 until priCount) {
            val deg = i * (360f / priCount) + 10f
            if (isNearSertoli(deg, 11.5f)) continue
            cells.add(
                TubuleCellNode(
                    center = polarVec(deg, PRIMARY_SPERM_R, 0.07f),
                    radius = 0.068f,
                    bodyColor = Color(0xFFB48EE6),
                    nucleusColor = Color(0xFF5C388E),
                    partId = TubulePartId.PRIMARY_SPERMATOCYTE,
                    explodeOffset = Vec3(0f, 0f, 0.28f),
                )
            )
        }

        // Secondary Spermatocytes (n): smaller pale lavender haploid cells
        val secCount = 22
        for (i in 0 until secCount) {
            val deg = i * (360f / secCount) + 4f
            if (isNearSertoli(deg, 9.5f)) continue
            cells.add(
                TubuleCellNode(
                    center = polarVec(deg, SECONDARY_SPERM_R, 0.09f),
                    radius = 0.048f,
                    bodyColor = Color(0xFFC5B4EF),
                    nucleusColor = Color(0xFF6B59A3),
                    partId = TubulePartId.SECONDARY_SPERMATOCYTE,
                    explodeOffset = Vec3(0f, 0f, 0.44f),
                )
            )
        }

        // Spermatids (n): tiny bright rounded haploid cells near Sertoli tips
        val spdCount = 24
        for (i in 0 until spdCount) {
            val deg = i * (360f / spdCount) + 12f
            if (isNearSertoli(deg, 7.0f)) continue
            cells.add(
                TubuleCellNode(
                    center = polarVec(deg, SPERMATID_R, 0.11f),
                    radius = 0.032f,
                    bodyColor = Color(0xFF9AD6EC),
                    nucleusColor = Color(0xFF3E6F8C),
                    partId = TubulePartId.SPERMATID,
                    explodeOffset = Vec3(0f, 0f, 0.56f),
                )
            )
        }
    }

    private fun buildSpermatozoa(spermItems: MutableList<TubuleSpermItem>) {
        // Clusters of mature sperm with heads anchored at Sertoli tips & tails waving into Lumen
        val explode = Vec3(0f, 0f, 0.52f)
        SERTOLI_ANGLES_DEG.forEachIndexed { idx, baseDeg ->
            listOf(-6.5f, 0f, 6.5f).forEachIndexed { j, offset ->
                val deg = baseDeg + offset
                val headR = if (j == 1) LUMEN_R + 0.035f else LUMEN_R + 0.06f
                val head = polarVec(deg, headR, 0.11f)
                val inwardRad = Math.toRadians((deg + 180f).toDouble()).toFloat()
                spermItems.add(
                    TubuleSpermItem(
                        head = head,
                        angleRad = inwardRad,
                        tailLength = 0.19f + ((idx + j) % 3) * 0.035f,
                        explodeOffset = explode,
                    )
                )
            }
        }
    }
}

private data class ProjectedTubuleFace(
    val points: List<Offset>,
    val depth: Float,
    val fill: Color,
    val strokeColor: Color,
    val isGlass: Boolean,
)

/**
 * Interactive glossy translucent 3D viewport for the Section of Seminiferous Tubule (T.S.).
 */
@Composable
fun SeminiferousTubule3DViewport(
    sceneData: SeminiferousTubuleSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: TubulePartId?,
    onSelectPart: (TubulePartId?) -> Unit,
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
            .testTag("tubule_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val compact = maxWidth < 700.dp

        val cx = widthPx * 0.50f
        val cy = heightPx * (if (compact) 0.44f else 0.47f)
        val unit = (minOf(widthPx, heightPx) * (if (compact) 0.255f else 0.315f)) * camera.zoomScale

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
            val shade = (0.58f + ndotl * 0.48f).coerceIn(0.42f, 1.18f)
            val boost = if (isSelected) 0.14f else 0f

            val fill = Color(
                red = (face.baseColor.red * shade + boost).coerceIn(0f, 1f),
                green = (face.baseColor.green * shade + boost).coerceIn(0f, 1f),
                blue = (face.baseColor.blue * shade + boost).coerceIn(0f, 1f),
                alpha = if (dimmed) face.alphaOverride * 0.38f else face.alphaOverride,
            )

            val strokeColor = if (wireframeMode) {
                face.partId.wireColor.copy(alpha = if (dimmed) 0.35f else 0.92f)
            } else if (isSelected) {
                BioCyan.copy(alpha = 0.85f)
            } else if (face.isGlassShell) {
                Color.White.copy(alpha = if (dimmed) 0.06f else 0.16f)
            } else {
                Color.White.copy(alpha = if (dimmed) 0.05f else 0.16f)
            }

            ProjectedTubuleFace(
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
                    colors = listOf(BioTeal.copy(alpha = 0.10f), ObsidianVoid),
                    center = Offset(cx, cy),
                    radius = maxOf(size.width, size.height) * 0.62f,
                )
            )

            // Orbital perspective floor grid beneath the tubule cylinder
            drawTubuleFloorGrid(cx, cy + unit * 1.18f, unit * 1.95f)

            // Render back/depth faces first (outer cylinder, basement membrane, Sertoli cells, lumen ring)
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
                    drawPath(
                        path = path,
                        color = pf.strokeColor,
                        style = Stroke(width = if (pf.isGlass) 0.8.dp.toPx() else 0.6.dp.toPx()),
                    )
                } else {
                    drawPath(path = path, color = pf.strokeColor, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
                }
            }

            // Blood capillaries inside the interstitial space
            val capPath = Path()
            sceneData.capillaries.forEach { cap ->
                if (cap.points.size < 2) return@forEach
                val dimmed = selectedPart != null && selectedPart != TubulePartId.INTERSTITIAL_SPACE
                val capColor = Color(0xFFD94A52).copy(alpha = if (dimmed) 0.30f else 0.90f)
                capPath.reset()
                val start = project(applyExplode(cap.points[0], cap.explodeOffset))
                capPath.moveTo(start.x, start.y)
                for (i in 1 until cap.points.size) {
                    val p = project(applyExplode(cap.points[i], cap.explodeOffset))
                    capPath.lineTo(p.x, p.y)
                }
                drawPath(capPath, capColor, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // Render spermatogenic germ cells + Leydig cells as shaded 3D orbs with prominent nuclei
            val sortedCells = sceneData.cells.map { cell ->
                val wp = applyExplode(cell.center, cell.explodeOffset)
                val r = rotateVec(wp)
                Triple(cell, project(wp), r.z)
            }.sortedByDescending { it.third }

            sortedCells.forEach { (cell, screen, _) ->
                val isSelected = selectedPart == cell.partId
                val dimmed = selectedPart != null && !isSelected
                val alpha = if (dimmed) 0.32f else 0.96f
                val radPx = cell.radius * unit

                if (wireframeMode) {
                    drawCircle(cell.partId.wireColor.copy(alpha = alpha), radius = radPx, center = screen, style = Stroke(width = 1.2.dp.toPx()))
                    drawCircle(cell.partId.wireColor.copy(alpha = alpha * 0.65f), radius = radPx * 0.48f, center = screen, style = Stroke(width = 0.8.dp.toPx()))
                } else {
                    // Glossy cell cytoplasm gradient
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = alpha * 0.48f),
                                cell.bodyColor.copy(alpha = alpha),
                                cell.bodyColor.copy(
                                    red = cell.bodyColor.red * 0.65f,
                                    green = cell.bodyColor.green * 0.65f,
                                    blue = cell.bodyColor.blue * 0.65f,
                                    alpha = alpha,
                                ),
                            ),
                            center = Offset(screen.x - radPx * 0.28f, screen.y - radPx * 0.28f),
                            radius = radPx * 1.25f,
                        ),
                        radius = radPx,
                        center = screen,
                    )
                    // Cell nucleus
                    drawCircle(
                        color = cell.nucleusColor.copy(alpha = alpha),
                        radius = radPx * 0.46f,
                        center = Offset(screen.x + radPx * 0.06f, screen.y + radPx * 0.06f),
                    )
                    if (isSelected) {
                        drawCircle(color = BioCyan, radius = radPx + 1.5.dp.toPx(), center = screen, style = Stroke(width = 1.8.dp.toPx()))
                    } else {
                        drawCircle(color = Color.White.copy(alpha = alpha * 0.26f), radius = radPx, center = screen, style = Stroke(width = 0.7.dp.toPx()))
                    }
                }
            }

            // Render mature Spermatozoa heads + waving tails projecting into the Lumen
            val spermDimmed = selectedPart != null && selectedPart != TubulePartId.SPERMATOZOA
            val spermColor = Color(0xFF7BE8F5).copy(alpha = if (spermDimmed) 0.30f else 0.96f)
            val tailColor = Color(0xFFD9F3F8).copy(alpha = if (spermDimmed) 0.20f else 0.78f)
            sceneData.spermItems.forEach { s ->
                val headScreen = project(applyExplode(s.head, s.explodeOffset))
                val midWorld = Vec3(
                    s.head.x + cos(s.angleRad) * s.tailLength * 0.52f + sin(s.angleRad) * 0.025f,
                    s.head.y + sin(s.angleRad) * s.tailLength * 0.52f - cos(s.angleRad) * 0.025f,
                    s.head.z - 0.02f,
                )
                val tipWorld = Vec3(
                    s.head.x + cos(s.angleRad) * s.tailLength,
                    s.head.y + sin(s.angleRad) * s.tailLength,
                    s.head.z - 0.04f,
                )
                val midScreen = project(applyExplode(midWorld, s.explodeOffset))
                val tipScreen = project(applyExplode(tipWorld, s.explodeOffset))
                val tailPath = Path().apply {
                    moveTo(headScreen.x, headScreen.y)
                    quadraticTo(midScreen.x, midScreen.y, tipScreen.x, tipScreen.y)
                }
                drawPath(tailPath, tailColor, style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color = spermColor, radius = 3.2.dp.toPx(), center = headScreen)
            }

            // Leader lines connecting each callout box to its anatomical anchor
            val calloutBaseOffsetX = unit * (if (compact) 1.48f else 1.88f)
            sceneData.pins.forEach { pin ->
                val anchorScreen = project(applyExplode(pin.anchor, pin.explodeOffset))
                val isSelected = selectedPart == pin.partId
                val lineColor = if (isSelected) BioCyan else BioTeal.copy(alpha = 0.78f)
                val cardEdgeX = cx + pin.labelSide * (calloutBaseOffsetX - unit * 0.24f)
                val cardY = cy + pin.calloutSlotY * unit * (if (compact) 1.20f else 1.12f)
                val elbowX = anchorScreen.x + pin.labelSide * unit * 0.22f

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
                    .testTag("tubule_pin_${pin.partId.name.lowercase()}"),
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

            val cardWidthPx = with(density) { (if (compact) 132.dp else 182.dp).toPx() }
            val cardHeightPx = with(density) { 46.dp.toPx() }
            val rawX = if (pin.labelSide < 0) {
                cx - calloutBaseOffsetX - cardWidthPx * 0.72f
            } else {
                cx + calloutBaseOffsetX - cardWidthPx * 0.28f
            }
            val cardX = rawX.coerceIn(with(density) { 8.dp.toPx() }, widthPx - cardWidthPx - with(density) { 8.dp.toPx() })
            val cardY = (cy + pin.calloutSlotY * unit * (if (compact) 1.20f else 1.12f) - cardHeightPx * 0.5f)
                .coerceIn(with(density) { 96.dp.toPx() }, heightPx - cardHeightPx - with(density) { 82.dp.toPx() })

            Surface(
                modifier = Modifier
                    .offset { IntOffset(cardX.roundToInt(), cardY.roundToInt()) }
                    .widthIn(max = if (compact) 136.dp else 190.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("tubule_callout_${pin.partId.name.lowercase()}"),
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

private fun DrawScope.drawTubuleFloorGrid(cx: Float, cy: Float, radiusX: Float) {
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
