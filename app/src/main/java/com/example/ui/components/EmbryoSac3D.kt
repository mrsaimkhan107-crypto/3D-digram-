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

/**
 * Class 12 NCERT Mature Embryo Sac (7-celled, 8-nucleate) landmarks with exact descriptions.
 */
enum class EmbryoSacPartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    CHALAZAL_END(
        title = "Chalazal End (Top)",
        shortLabel = "Top pole",
        ncertDescription = "Opposite end to micropyle where antipodals lie.",
        wireColor = Color(0xFF9AC9C6),
    ),
    ANTIPODALS(
        title = "Antipodals (3 Cells)",
        shortLabel = "3 haploid cells",
        ncertDescription = "Three haploid cells at the chalazal end.",
        wireColor = Color(0xFF69D49C),
    ),
    CENTRAL_CELL(
        title = "Central Cell",
        shortLabel = "Largest cell",
        ncertDescription = "Largest cell of the embryo sac containing two polar nuclei.",
        wireColor = Color(0xFF9CC2D1),
    ),
    POLAR_NUCLEI(
        title = "Polar Nuclei (2 Nuclei)",
        shortLabel = "2 glowing nuclei",
        ncertDescription = "Fuse with one male gamete during triple fusion to form PEN (3n).",
        wireColor = Color(0xFFF5C14C),
    ),
    EGG_CELL(
        title = "Egg Cell (Female Gamete)",
        shortLabel = "Female gamete (n)",
        ncertDescription = "Fuses with one male gamete (syngamy) to form diploid zygote (2n).",
        wireColor = Color(0xFFEF6AA4),
    ),
    SYNERGIDS(
        title = "Synergids (2 Cells)",
        shortLabel = "2 cells flanking egg",
        ncertDescription = "Two cells flanking the egg cell that support fertilization.",
        wireColor = Color(0xFF50CBE0),
    ),
    FILIFORM_APPARATUS(
        title = "Filiform Apparatus",
        shortLabel = "Guides pollen tube",
        ncertDescription = "Cellular thickenings at micropylar tip of synergids that guide pollen tube entry.",
        wireColor = Color(0xFF7DE8F5),
    ),
    MICROPYLAR_END(
        title = "Micropylar End (Bottom)",
        shortLabel = "Bottom • Entry point",
        ncertDescription = "Entry point for the pollen tube containing the egg apparatus.",
        wireColor = Color(0xFF8FB4C7),
    ),
}

data class EmbryoSacFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: EmbryoSacPartId,
    val explodeOffset: Vec3,
    val alphaOverride: Float = 0.92f,
    val isGlassShell: Boolean = false,
    val isGlowingCore: Boolean = false,
)

data class EmbryoSacPinAnchor(
    val partId: EmbryoSacPartId,
    val position: Vec3,
    val explodeOffset: Vec3,
    val labelOffsetDp: Offset,
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-embryo-sac`.
 */
class EmbryoSacSceneData(
    faces: List<EmbryoSacFace>,
    pins: List<EmbryoSacPinAnchor>,
) {
    private var _faces: MutableList<EmbryoSacFace>? = faces.toMutableList()
    private var _pins: MutableList<EmbryoSacPinAnchor>? = pins.toMutableList()

    val faces: List<EmbryoSacFace> get() = _faces.orEmpty()
    val pins: List<EmbryoSacPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = EmbryoSacPartId.entries.map { part ->
            EmbryoSacDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            EmbryoSacDisposable("mat_outer_sac_membrane") { disposeAll() },
            EmbryoSacDisposable("mat_antipodal_mint") { disposeAll() },
            EmbryoSacDisposable("mat_central_cell_glass") { disposeAll() },
            EmbryoSacDisposable("mat_polar_amber_glow") { disposeAll() },
            EmbryoSacDisposable("mat_egg_magenta_glow") { disposeAll() },
            EmbryoSacDisposable("mat_synergid_filiform_cyan") { disposeAll() },
        )
        val textures = listOf(
            EmbryoSacDisposable("tex_translucent_gloss_shell") { disposeAll() },
            EmbryoSacDisposable("tex_nuclear_halo_map") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _faces?.clear()
        _pins?.clear()
        _faces = null
        _pins = null
        isDisposed = true
    }
}

private class EmbryoSacDisposable(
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
 * Builds the procedural glossy, translucent 3D cutaway of a Mature Embryo Sac
 * (7-celled, 8-nucleate). Chalazal End = +Y, Micropylar End = -Y.
 */
object EmbryoSacBuilder {

    fun build(): EmbryoSacSceneData {
        val faces = mutableListOf<EmbryoSacFace>()

        // 1. Outer translucent Embryo Sac Membrane cutaway (rear hemisphere + rim)
        buildOuterMembrane(faces)

        // 2. Chalazal End (Top): 3 distinct mint-green Antipodal cells, each with 1 haploid nucleus
        buildAntipodals(faces)

        // 3. Central Cell (Middle): Large translucent glossy chamber + 2 glowing amber-gold Polar Nuclei
        buildCentralCellAndPolarNuclei(faces)

        // 4. Micropylar End (Bottom): 1 magenta-pink Egg Cell + 2 cyan Synergids + Filiform Apparatus
        buildEggApparatus(faces)

        // 8 Non-overlapping interactive floating pin tags arranged neatly left (4) & right (4)
        val pins = listOf(
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.CHALAZAL_END,
                position = Vec3(-0.42f, 1.18f, 0.14f),
                explodeOffset = Vec3(0f, 0.42f, -0.45f),
                labelOffsetDp = Offset(-136f, -20f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.ANTIPODALS,
                position = Vec3(0.36f, 0.86f, 0.22f),
                explodeOffset = Vec3(0f, 0.62f, 0.14f),
                labelOffsetDp = Offset(148f, -32f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.CENTRAL_CELL,
                position = Vec3(-0.58f, 0.24f, 0.26f),
                explodeOffset = Vec3(-0.08f, 0.04f, 0.08f),
                labelOffsetDp = Offset(-144f, -12f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.POLAR_NUCLEI,
                position = Vec3(0.20f, 0.12f, 0.28f),
                explodeOffset = Vec3(0f, 0.06f, 0.44f),
                labelOffsetDp = Offset(164f, -18f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.EGG_CELL,
                position = Vec3(-0.04f, -0.74f, 0.28f),
                explodeOffset = Vec3(0f, -0.44f, 0.36f),
                labelOffsetDp = Offset(-168f, -18f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.SYNERGIDS,
                position = Vec3(0.42f, -0.82f, 0.20f),
                explodeOffset = Vec3(0.34f, -0.52f, 0.18f),
                labelOffsetDp = Offset(152f, 0f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.FILIFORM_APPARATUS,
                position = Vec3(-0.28f, -1.16f, 0.18f),
                explodeOffset = Vec3(-0.34f, -0.82f, 0.22f),
                labelOffsetDp = Offset(-146f, 22f),
            ),
            EmbryoSacPinAnchor(
                partId = EmbryoSacPartId.MICROPYLAR_END,
                position = Vec3(0.24f, -1.26f, 0.12f),
                explodeOffset = Vec3(0f, -0.74f, -0.20f),
                labelOffsetDp = Offset(154f, 28f),
            ),
        )

        return EmbryoSacSceneData(faces = faces, pins = pins)
    }

    private fun buildOuterMembrane(out: MutableList<EmbryoSacFace>) {
        val explode = Vec3(0f, 0f, -0.58f)
        // Smooth pear/ovoid capsule narrower at micropylar end (-Y)
        val slices = listOf(
            Triple(-1.38f, 0.20f, 0.16f),
            Triple(-1.26f, 0.42f, 0.32f),
            Triple(-1.00f, 0.62f, 0.46f),
            Triple(-0.62f, 0.72f, 0.54f),
            Triple(-0.18f, 0.80f, 0.58f),
            Triple(0.28f, 0.84f, 0.58f),
            Triple(0.72f, 0.76f, 0.52f),
            Triple(1.06f, 0.56f, 0.40f),
            Triple(1.26f, 0.30f, 0.24f),
            Triple(1.34f, 0.10f, 0.10f),
        )
        val lonSteps = 14
        for (i in 0 until slices.lastIndex) {
            val (y0, rx0, rz0) = slices[i]
            val (y1, rx1, rz1) = slices[i + 1]
            val part = when {
                y0 >= 0.72f -> EmbryoSacPartId.CHALAZAL_END
                y1 <= -1.00f -> EmbryoSacPartId.MICROPYLAR_END
                else -> EmbryoSacPartId.CENTRAL_CELL
            }
            for (j in 0 until lonSteps) {
                // Rear hemisphere stays closed for translucent cutaway look
                val a0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val a1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += EmbryoSacFace(
                    vertices = listOf(
                        Vec3(cos(a0) * rx0, y0, sin(a0) * rz0),
                        Vec3(cos(a1) * rx0, y0, sin(a1) * rz0),
                        Vec3(cos(a1) * rx1, y1, sin(a1) * rz1),
                        Vec3(cos(a0) * rx1, y1, sin(a0) * rz1),
                    ),
                    baseColor = Color(0xFF88B4C4),
                    partId = part,
                    explodeOffset = explode,
                    alphaOverride = 0.24f,
                    isGlassShell = true,
                )
            }
        }
        // Subtle glossy cutaway rim ring along XY plane
        val rimSegs = 28
        for (s in 0 until rimSegs) {
            val a0 = (s.toFloat() / rimSegs) * 2f * PI.toFloat()
            val a1 = ((s + 1).toFloat() / rimSegs) * 2f * PI.toFloat()
            fun rimPt(a: Float, scale: Float): Vec3 {
                val y = sin(a) * 1.32f
                val taper = if (y < 0f) 1f + y * 0.14f else 1f - y * 0.04f
                return Vec3(cos(a) * 0.80f * taper * scale, y * scale, 0.0f)
            }
            val p0 = rimPt(a0, 1.0f)
            val p1 = rimPt(a1, 1.0f)
            val q0 = rimPt(a0, 0.92f)
            val q1 = rimPt(a1, 0.92f)
            val part = when {
                p0.y > 0.72f -> EmbryoSacPartId.CHALAZAL_END
                p0.y < -0.95f -> EmbryoSacPartId.MICROPYLAR_END
                else -> EmbryoSacPartId.CENTRAL_CELL
            }
            out += EmbryoSacFace(
                vertices = listOf(p0, p1, q1, q0),
                baseColor = Color(0xFFB6D8E4),
                partId = part,
                explodeOffset = explode,
                alphaOverride = 0.42f,
                isGlassShell = true,
            )
        }
    }

    private fun buildAntipodals(out: MutableList<EmbryoSacFace>) {
        val explode = Vec3(0f, 0.62f, 0.14f)
        val specs = listOf(
            Triple(Vec3(-0.34f, 0.86f, 0.02f), 0.21f, 0.23f),
            Triple(Vec3(0.0f, 0.99f, 0.05f), 0.22f, 0.25f),
            Triple(Vec3(0.34f, 0.86f, 0.02f), 0.21f, 0.23f),
        )
        specs.forEachIndexed { idx, (pos, rx, ry) ->
            // Outer glossy mint-green cytoplasm
            addOvoid(
                out = out,
                center = pos,
                rx = rx,
                ry = ry,
                rz = 0.19f,
                color = Color(0xFF72D69E),
                partId = EmbryoSacPartId.ANTIPODALS,
                explode = explode,
                tiltZ = when (idx) {
                    0 -> 0.26f
                    2 -> -0.26f
                    else -> 0f
                },
                alpha = 0.78f,
            )
            // Inner glowing haploid nucleus
            addOvoid(
                out = out,
                center = pos + Vec3(0f, -0.02f, 0.07f),
                rx = 0.088f,
                ry = 0.092f,
                rz = 0.085f,
                color = Color(0xFF39A86D),
                partId = EmbryoSacPartId.ANTIPODALS,
                explode = explode,
                alpha = 0.96f,
                isGlowingCore = true,
                latSteps = 4,
                lonSteps = 7,
            )
        }
    }

    private fun buildCentralCellAndPolarNuclei(out: MutableList<EmbryoSacFace>) {
        // Large translucent central vacuole/cell glass chamber
        addOvoid(
            out = out,
            center = Vec3(0f, 0.10f, -0.06f),
            rx = 0.62f,
            ry = 0.56f,
            rz = 0.36f,
            color = Color(0xFF9AC2D1),
            partId = EmbryoSacPartId.CENTRAL_CELL,
            explode = Vec3(-0.08f, 0.04f, 0.08f),
            alpha = 0.26f,
            isGlassShell = true,
            latSteps = 6,
            lonSteps = 10,
        )

        // Two glowing amber-gold Polar Nuclei side-by-side
        val polarExplode = Vec3(0f, 0.06f, 0.44f)
        val polarPositions = listOf(
            Vec3(-0.18f, 0.05f, 0.12f),
            Vec3(0.18f, 0.14f, 0.14f),
        )
        polarPositions.forEach { pos ->
            // Outer warm halo shell
            addOvoid(
                out = out,
                center = pos,
                rx = 0.155f,
                ry = 0.155f,
                rz = 0.14f,
                color = Color(0xFFF5B841),
                partId = EmbryoSacPartId.POLAR_NUCLEI,
                explode = polarExplode,
                alpha = 0.56f,
                isGlowingCore = true,
                latSteps = 4,
                lonSteps = 8,
            )
            // Bright amber-gold nuclear core
            addOvoid(
                out = out,
                center = pos + Vec3(0f, 0f, 0.03f),
                rx = 0.088f,
                ry = 0.088f,
                rz = 0.08f,
                color = Color(0xFFFFDE82),
                partId = EmbryoSacPartId.POLAR_NUCLEI,
                explode = polarExplode,
                alpha = 0.98f,
                isGlowingCore = true,
                latSteps = 4,
                lonSteps = 7,
            )
        }
    }

    private fun buildEggApparatus(out: MutableList<EmbryoSacFace>) {
        // 1. Central glowing Magenta-Pink Egg Cell (Female Gamete)
        val eggExplode = Vec3(0f, -0.44f, 0.36f)
        val eggPos = Vec3(0f, -0.74f, 0.09f)
        addOvoid(
            out = out,
            center = eggPos,
            rx = 0.22f,
            ry = 0.28f,
            rz = 0.20f,
            color = Color(0xFFEA5B9B),
            partId = EmbryoSacPartId.EGG_CELL,
            explode = eggExplode,
            alpha = 0.78f,
            isGlowingCore = true,
        )
        // Egg cell haploid nucleus
        addOvoid(
            out = out,
            center = eggPos + Vec3(0f, -0.02f, 0.07f),
            rx = 0.095f,
            ry = 0.095f,
            rz = 0.085f,
            color = Color(0xFFFFB2D3),
            partId = EmbryoSacPartId.EGG_CELL,
            explode = eggExplode,
            alpha = 0.98f,
            isGlowingCore = true,
            latSteps = 4,
            lonSteps = 7,
        )

        // 2. Two glowing Cyan Synergids flanking left & right + Filiform Apparatus tips
        for (side in listOf(-1f, 1f)) {
            val synExplode = Vec3(side * 0.34f, -0.52f, 0.18f)
            val synPos = Vec3(side * 0.36f, -0.84f, 0.02f)
            addOvoid(
                out = out,
                center = synPos,
                rx = 0.18f,
                ry = 0.30f,
                rz = 0.17f,
                color = Color(0xFF47C5DA),
                partId = EmbryoSacPartId.SYNERGIDS,
                explode = synExplode,
                tiltZ = side * 0.34f,
                alpha = 0.72f,
            )
            // Synergid nucleus
            addOvoid(
                out = out,
                center = synPos + Vec3(-side * 0.02f, 0.05f, 0.07f),
                rx = 0.078f,
                ry = 0.082f,
                rz = 0.075f,
                color = Color(0xFFA0F0FA),
                partId = EmbryoSacPartId.SYNERGIDS,
                explode = synExplode,
                alpha = 0.96f,
                isGlowingCore = true,
                latSteps = 4,
                lonSteps = 7,
            )

            // 3. Filiform Apparatus finger-like thickenings at micropylar tip of each synergid
            val filiExplode = Vec3(side * 0.34f, -0.82f, 0.22f)
            for (f in 0..3) {
                val fx = side * (0.20f + f * 0.055f)
                val base = Vec3(fx, -1.04f, 0.05f)
                val tip = Vec3(fx - side * 0.07f, -1.24f + f * 0.02f, 0.08f)
                buildFiliformFinger(out, base, tip, filiExplode)
            }
        }
    }

    private fun buildFiliformFinger(
        out: MutableList<EmbryoSacFace>,
        base: Vec3,
        tip: Vec3,
        explode: Vec3,
    ) {
        val dir = (tip - base).normalized()
        val sideVec = dir.cross(Vec3(0f, 0f, 1f)).normalized() * 0.018f
        val depthVec = Vec3(0f, 0f, 0.018f)
        out += EmbryoSacFace(
            vertices = listOf(base - sideVec, base + sideVec, tip + sideVec * 0.4f, tip - sideVec * 0.4f),
            baseColor = Color(0xFF91EFFA),
            partId = EmbryoSacPartId.FILIFORM_APPARATUS,
            explodeOffset = explode,
            alphaOverride = 0.92f,
            isGlowingCore = true,
        )
        out += EmbryoSacFace(
            vertices = listOf(base - depthVec, base + depthVec, tip + depthVec * 0.4f, tip - depthVec * 0.4f),
            baseColor = Color(0xFF60D9EC),
            partId = EmbryoSacPartId.FILIFORM_APPARATUS,
            explodeOffset = explode,
            alphaOverride = 0.92f,
            isGlowingCore = true,
        )
    }

    private fun addOvoid(
        out: MutableList<EmbryoSacFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        partId: EmbryoSacPartId,
        explode: Vec3,
        tiltZ: Float = 0f,
        alpha: Float = 0.90f,
        isGlassShell: Boolean = false,
        isGlowingCore: Boolean = false,
        latSteps: Int = 5,
        lonSteps: Int = 9,
    ) {
        val cosT = cos(tiltZ)
        val sinT = sin(tiltZ)

        fun pt(lat: Float, lon: Float): Vec3 {
            val lx = cos(lat) * cos(lon) * rx
            val ly = sin(lat) * ry
            val lz = cos(lat) * sin(lon) * rz
            return Vec3(
                x = center.x + lx * cosT - ly * sinT,
                y = center.y + lx * sinT + ly * cosT,
                z = center.z + lz,
            )
        }

        for (i in 0 until latSteps) {
            val lat0 = -PI.toFloat() / 2f + (i.toFloat() / latSteps) * PI.toFloat()
            val lat1 = -PI.toFloat() / 2f + ((i + 1).toFloat() / latSteps) * PI.toFloat()
            for (j in 0 until lonSteps) {
                val lon0 = (j.toFloat() / lonSteps) * 2f * PI.toFloat()
                val lon1 = ((j + 1).toFloat() / lonSteps) * 2f * PI.toFloat()
                out += EmbryoSacFace(
                    vertices = listOf(pt(lat0, lon0), pt(lat0, lon1), pt(lat1, lon1), pt(lat1, lon0)),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                    alphaOverride = alpha,
                    isGlassShell = isGlassShell,
                    isGlowingCore = isGlowingCore,
                )
            }
        }
    }
}

private data class ProjectedEmbryoFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
)

/**
 * Interactive glossy translucent 3D viewport for the Mature Embryo Sac (`bio3d-embryo-sac`).
 */
@Composable
fun EmbryoSac3DViewport(
    sceneData: EmbryoSacSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: EmbryoSacPartId?,
    onSelectPart: (EmbryoSacPartId?) -> Unit,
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
            .pointerInput(Unit) {
                detectTapGestures { onSelectPart(null) }
            }
            .testTag("embryo_sac_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cx = widthPx / 2f
        val cy = heightPx * 0.48f
        val unit = (minOf(widthPx, heightPx) * 0.25f) * camera.zoomScale

        val yaw = Math.toRadians(camera.yawDegrees.toDouble())
        val pitch = Math.toRadians(camera.pitchDegrees.toDouble())
        val cosY = cos(yaw).toFloat()
        val sinY = sin(yaw).toFloat()
        val cosP = cos(pitch).toFloat()
        val sinP = sin(pitch).toFloat()

        fun rotateVec(v: Vec3): Vec3 {
            val rx = v.x * cosY - v.z * sinY
            val rz = v.x * sinY + v.z * cosY
            val ry = v.y * cosP - rz * sinP
            val depth = rz * cosP + v.y * sinP
            return Vec3(rx, ry, depth)
        }

        fun project(v: Vec3): Offset {
            val r = rotateVec(v)
            val perspective = 7.4f / (7.4f + r.z * 0.65f)
            return Offset(
                x = cx + r.x * unit * perspective,
                y = cy - r.y * unit * perspective,
            )
        }

        val lightDir = Vec3(0.38f, 0.72f, 0.85f).normalized()
        val explodedPins = sceneData.pins.map { pin ->
            val world = pin.position + pin.explodeOffset * explodeFraction
            pin to project(world)
        }

        val compactMode = maxWidth < 640.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14212C), ObsidianVoid),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.76f,
                )
            )

            // Reference orbital floor grid matching dark-obsidian vault style
            drawEmbryoSacFloorGrid(radius = 2.4f, y = -1.56f - explodeFraction * 0.72f, project = ::project)

            val projected = ArrayList<ProjectedEmbryoFace>(sceneData.faces.size)
            for (face in sceneData.faces) {
                val shift = face.explodeOffset * explodeFraction
                val worldVerts = face.vertices.map { it + shift }
                val rotVerts = worldVerts.map { rotateVec(it) }
                val avgDepth = rotVerts.map { it.z }.average().toFloat()

                val e1 = worldVerts[1] - worldVerts[0]
                val e2 = worldVerts[2] - worldVerts[0]
                val normal = rotateVec(e1.cross(e2).normalized())
                val diffuse = abs(normal.dot(lightDir)).coerceIn(0f, 1f)
                val shade = if (face.isGlowingCore) 0.82f + 0.34f * diffuse else 0.56f + 0.54f * diffuse

                val isSelected = selectedPart != null && face.partId == selectedPart
                val dimOthers = selectedPart != null && face.partId != selectedPart
                val base = face.baseColor

                val fillColor = when {
                    wireframeMode -> base.copy(alpha = if (isSelected) 0.22f else 0.05f)
                    else -> Color(
                        red = (base.red * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        green = (base.green * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        blue = (base.blue * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        alpha = when {
                            dimOthers -> face.alphaOverride * 0.35f
                            isSelected -> (face.alphaOverride + 0.12f).coerceAtMost(0.98f)
                            else -> face.alphaOverride
                        },
                    )
                }

                val strokeColor = when {
                    wireframeMode -> face.partId.wireColor.copy(alpha = if (dimOthers) 0.28f else 0.90f)
                    isSelected -> BioTeal.copy(alpha = 0.95f)
                    face.isGlassShell -> base.copy(alpha = 0.34f)
                    else -> base.copy(alpha = 0.26f)
                }

                projected += ProjectedEmbryoFace(worldVerts.map(::project), avgDepth, fillColor, strokeColor)
            }

            projected.sortByDescending { it.depth }
            val strokeStyle = Stroke(
                width = if (wireframeMode) 1.1.dp.toPx() else 0.55.dp.toPx(),
                join = StrokeJoin.Round,
            )
            for (pf in projected) {
                val path = Path().apply {
                    moveTo(pf.points[0].x, pf.points[0].y)
                    for (i in 1 until pf.points.size) lineTo(pf.points[i].x, pf.points[i].y)
                    close()
                }
                drawPath(path = path, color = pf.fillColor, style = Fill)
                drawPath(path = path, color = pf.strokeColor, style = strokeStyle)
            }

            // Crisp cyan leader lines connecting pins to non-overlapping callout cards
            if (!compactMode) {
                explodedPins.forEach { (pin, anchorPt) ->
                    val tx = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                        .coerceIn(with(density) { 108.dp.toPx() }, widthPx - with(density) { 108.dp.toPx() })
                    val ty = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                        .coerceIn(with(density) { 98.dp.toPx() }, heightPx - with(density) { 122.dp.toPx() })
                    val active = selectedPart == pin.partId
                    drawLine(
                        color = if (active) BioTeal else BioCyan.copy(alpha = 0.72f),
                        start = anchorPt,
                        end = Offset(tx, ty),
                        strokeWidth = if (active) 1.9.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Interactive 3D tap-to-inspect pins for ALL 8 landmarks (48.dp touch target)
        explodedPins.forEach { (pin, anchorPt) ->
            val isSelected = selectedPart == pin.partId
            val pinSizePx = with(density) { 48.dp.toPx() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (anchorPt.x - pinSizePx / 2f).roundToInt(),
                            (anchorPt.y - pinSizePx / 2f).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("embryo_sac_pin_${pin.partId.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 16.dp else 10.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioTeal else IceWhite.copy(alpha = 0.94f))
                        .border(
                            width = 2.dp,
                            color = if (isSelected) ObsidianVoid else pin.partId.wireColor,
                            shape = CircleShape,
                        )
                )
            }

            if (!compactMode) {
                val tx = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                    .coerceIn(with(density) { 108.dp.toPx() }, widthPx - with(density) { 108.dp.toPx() })
                val ty = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                    .coerceIn(with(density) { 98.dp.toPx() }, heightPx - with(density) { 122.dp.toPx() })

                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (tx - with(density) { 78.dp.toPx() }).roundToInt(),
                                (ty - with(density) { 21.dp.toPx() }).roundToInt(),
                            )
                        }
                        .widthIn(min = 128.dp, max = 186.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) {
                            onSelectPart(if (isSelected) null else pin.partId)
                        }
                        .testTag("embryo_sac_callout_${pin.partId.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) BioTealContainer.copy(alpha = 0.95f) else ObsidianSurface.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) BioTeal else ObsidianOutline,
                    ),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(
                            text = pin.partId.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) BioTeal else IceWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            text = pin.partId.shortLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateLight.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawEmbryoSacFloorGrid(
    radius: Float,
    y: Float,
    project: (Vec3) -> Offset,
) {
    val gridColor = BioCyan.copy(alpha = 0.14f)
    val rimColor = BioTeal.copy(alpha = 0.24f)
    val segs = 32
    val rimPts = (0..segs).map { i ->
        val a = (i.toFloat() / segs) * 2f * PI.toFloat()
        project(Vec3(cos(a) * radius, y, sin(a) * radius))
    }
    for (i in 0 until segs) {
        drawLine(rimColor, rimPts[i], rimPts[i + 1], strokeWidth = 1.dp.toPx())
    }
    listOf(0.36f, 0.68f).forEach { f ->
        val rr = radius * f
        val ring = (0..segs).map { i ->
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            project(Vec3(cos(a) * rr, y, sin(a) * rr))
        }
        for (i in 0 until segs) {
            drawLine(gridColor, ring[i], ring[i + 1], strokeWidth = 0.8.dp.toPx())
        }
    }
    for (s in 0 until 8) {
        val a = (s.toFloat() / 8f) * 2f * PI.toFloat()
        drawLine(
            gridColor,
            project(Vec3(0f, y, 0f)),
            project(Vec3(cos(a) * radius, y, sin(a) * radius)),
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}
