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
 * Class 12 NCERT Typical Anatropous Ovule (Megasporangium) landmarks with 1-line definitions.
 */
enum class OvulePartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    CHALAZAL_POLE(
        title = "Chalazal Pole",
        shortLabel = "Basal part",
        ncertDescription = "Basal part of the ovule lying directly opposite to the micropylar end.",
        wireColor = Color(0xFF9EC9DE),
    ),
    HILUM(
        title = "Hilum",
        shortLabel = "Junction with funicle",
        ncertDescription = "Junction point where the body of the ovule fuses with the funicle.",
        wireColor = Color(0xFF8FB4C7),
    ),
    FUNICLE(
        title = "Funicle",
        shortLabel = "Stalk",
        ncertDescription = "Curved stalk that attaches the ovule body to the placenta.",
        wireColor = Color(0xFF7FA6BC),
    ),
    OUTER_INTEGUMENT(
        title = "Outer Integument",
        shortLabel = "Outer protective envelope",
        ncertDescription = "Outer translucent protective covering encircling the ovule except at the micropyle.",
        wireColor = Color(0xFF87C4DE),
    ),
    INNER_INTEGUMENT(
        title = "Inner Integument",
        shortLabel = "Inner protective envelope",
        ncertDescription = "Inner protective layer tightly enclosing the nucellus up to the micropylar tip.",
        wireColor = Color(0xFF56C2AD),
    ),
    NUCELLUS(
        title = "Nucellus",
        shortLabel = "Nutritive tissue",
        ncertDescription = "Central mass of cells with abundant reserve food materials enclosing the embryo sac.",
        wireColor = Color(0xFFF5B841),
    ),
    EMBRYO_SAC(
        title = "Embryo Sac",
        shortLabel = "Female gametophyte",
        ncertDescription = "Female gametophyte located inside the nucellus formed from a megaspore.",
        wireColor = Color(0xFFF5EBD0),
    ),
    MICROPYLE(
        title = "Micropyle",
        shortLabel = "Small opening",
        ncertDescription = "Small opening left by the integuments next to the funicle for pollen tube entry.",
        wireColor = Color(0xFF6AD9C5),
    ),
    MICROPYLAR_POLE(
        title = "Micropylar Pole",
        shortLabel = "Entry pole",
        ncertDescription = "Anterior tip of the inverted ovule where the micropyle and egg apparatus lie.",
        wireColor = Color(0xFF9AC9DE),
    ),
}

data class OvuleFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: OvulePartId,
    val explodeOffset: Vec3,
    val alphaOverride: Float = 0.90f,
    val isGlassShell: Boolean = false,
    val isGlowingCore: Boolean = false,
)

data class OvulePinAnchor(
    val partId: OvulePartId,
    val position: Vec3,
    val explodeOffset: Vec3,
    val labelOffsetDp: Offset,
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-angiosperm-ovule`.
 */
class AngiospermOvuleSceneData(
    faces: List<OvuleFace>,
    pins: List<OvulePinAnchor>,
) {
    private var _faces: MutableList<OvuleFace>? = faces.toMutableList()
    private var _pins: MutableList<OvulePinAnchor>? = pins.toMutableList()

    val faces: List<OvuleFace> get() = _faces.orEmpty()
    val pins: List<OvulePinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = OvulePartId.entries.map { part ->
            OvuleDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            OvuleDisposable("mat_funicle_hilum_glass") { disposeAll() },
            OvuleDisposable("mat_outer_integument_ice") { disposeAll() },
            OvuleDisposable("mat_inner_integument_teal") { disposeAll() },
            OvuleDisposable("mat_nucellus_amber_cells") { disposeAll() },
            OvuleDisposable("mat_embryo_sac_ivory") { disposeAll() },
            OvuleDisposable("mat_micropyle_rim") { disposeAll() },
        )
        val textures = listOf(
            OvuleDisposable("tex_translucent_ovule_shell") { disposeAll() },
            OvuleDisposable("tex_nucellus_cellular_map") { disposeAll() },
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

private class OvuleDisposable(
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
 * Builds the procedural glossy translucent 3D cutaway of a typical inverted (anatropous)
 * angiosperm ovule matching Class 12 NCERT diagrams.
 * Chalazal Pole = +Y, Micropylar Pole = -Y, Funicle runs up the left (-X) side.
 */
object AngiospermOvuleBuilder {

    fun build(): AngiospermOvuleSceneData {
        val faces = mutableListOf<OvuleFace>()

        // 1. Curved Funicle stalk rising up left side and fusing at Hilum
        buildFunicleAndHilum(faces)

        // 2. Outer Integument translucent ice-blue cutaway shell (open at bottom micropyle)
        buildIntegumentShell(
            out = faces,
            rxScale = 1.0f,
            ryMin = -1.06f,
            ryMax = 1.18f,
            baseColor = Color(0xFF7CA7BE),
            rimColor = Color(0xFFB5D6E6),
            partId = OvulePartId.OUTER_INTEGUMENT,
            explode = Vec3(0f, 0f, -0.62f),
            alpha = 0.28f,
            rimAlpha = 0.46f,
            micropyleGapHalf = 0.16f,
        )

        // 3. Inner Integument translucent seafoam-teal cutaway shell nested inside outer
        buildIntegumentShell(
            out = faces,
            rxScale = 0.80f,
            ryMin = -0.98f,
            ryMax = 0.98f,
            baseColor = Color(0xFF56BFA8),
            rimColor = Color(0xFF8BE2CF),
            partId = OvulePartId.INNER_INTEGUMENT,
            explode = Vec3(0f, 0f, -0.26f),
            alpha = 0.34f,
            rimAlpha = 0.56f,
            micropyleGapHalf = 0.11f,
        )

        // 4. Nucellus glowing amber-gold cellular mass surrounding the embryo sac
        buildNucellus(faces)

        // 5. Central translucent glossy cream-ivory Embryo Sac tucked inside nucellus
        buildEmbryoSacCore(faces)

        // 6. Micropyle channel lips framing bottom entry opening
        buildMicropyleLips(faces)

        // 9 Non-overlapping interactive floating pin tags (4 left, 5 right)
        val pins = listOf(
            OvulePinAnchor(
                partId = OvulePartId.CHALAZAL_POLE,
                position = Vec3(0.06f, 1.06f, 0.14f),
                explodeOffset = Vec3(0f, 0.34f, -0.62f),
                labelOffsetDp = Offset(-136f, -34f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.OUTER_INTEGUMENT,
                position = Vec3(0.56f, 0.84f, 0.12f),
                explodeOffset = Vec3(0.18f, 0.18f, -0.62f),
                labelOffsetDp = Offset(132f, -26f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.INNER_INTEGUMENT,
                position = Vec3(0.62f, 0.42f, 0.12f),
                explodeOffset = Vec3(0.12f, 0.08f, -0.26f),
                labelOffsetDp = Offset(152f, -26f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.HILUM,
                position = Vec3(-0.74f, -0.10f, 0.10f),
                explodeOffset = Vec3(-0.46f, -0.10f, -0.12f),
                labelOffsetDp = Offset(-140f, -18f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.NUCELLUS,
                position = Vec3(0.42f, 0.06f, 0.24f),
                explodeOffset = Vec3(0f, 0.02f, 0.18f),
                labelOffsetDp = Offset(164f, 0f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.EMBRYO_SAC,
                position = Vec3(0.08f, -0.02f, 0.32f),
                explodeOffset = Vec3(0f, 0.02f, 0.58f),
                labelOffsetDp = Offset(202f, 52f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.FUNICLE,
                position = Vec3(-0.84f, -0.78f, 0.08f),
                explodeOffset = Vec3(-0.46f, -0.10f, -0.12f),
                labelOffsetDp = Offset(-126f, -10f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.MICROPYLE,
                position = Vec3(-0.08f, -1.04f, 0.14f),
                explodeOffset = Vec3(0f, -0.46f, 0.16f),
                labelOffsetDp = Offset(-168f, 36f),
            ),
            OvulePinAnchor(
                partId = OvulePartId.MICROPYLAR_POLE,
                position = Vec3(0.08f, -1.10f, 0.14f),
                explodeOffset = Vec3(0f, -0.46f, 0.16f),
                labelOffsetDp = Offset(132f, 38f),
            ),
        )

        return AngiospermOvuleSceneData(faces = faces, pins = pins)
    }

    private fun buildFunicleAndHilum(out: MutableList<OvuleFace>) {
        val explode = Vec3(-0.46f, -0.10f, -0.12f)
        // Curved stalk sweeping from placenta (-0.54, -1.62) up the left side to arch toward chalaza
        val stalkPoints = listOf(
            Vec3(-0.52f, -1.62f, -0.04f),
            Vec3(-0.66f, -1.18f, -0.04f),
            Vec3(-0.82f, -0.74f, -0.02f),
            Vec3(-0.88f, -0.26f, -0.02f),
            Vec3(-0.80f, 0.24f, -0.02f),
            Vec3(-0.62f, 0.72f, -0.02f),
            Vec3(-0.34f, 1.04f, -0.02f),
        )
        val radii = listOf(0.14f, 0.13f, 0.135f, 0.155f, 0.155f, 0.13f, 0.10f)
        buildVariableTube(
            out = out,
            points = stalkPoints,
            radii = radii,
            color = Color(0xFF7CA4B8),
            partId = OvulePartId.FUNICLE,
            explode = explode,
            alpha = 0.42f,
            isGlass = true,
        )
        // Hilum fusion cushion where ovule body joins the funicle
        addOvoid(
            out = out,
            center = Vec3(-0.72f, -0.10f, -0.01f),
            rx = 0.20f,
            ry = 0.26f,
            rz = 0.18f,
            color = Color(0xFF8BB7C9),
            partId = OvulePartId.HILUM,
            explode = explode,
            alpha = 0.50f,
            isGlassShell = true,
            latSteps = 4,
            lonSteps = 8,
        )
    }

    private fun buildIntegumentShell(
        out: MutableList<OvuleFace>,
        rxScale: Float,
        ryMin: Float,
        ryMax: Float,
        baseColor: Color,
        rimColor: Color,
        partId: OvulePartId,
        explode: Vec3,
        alpha: Float,
        rimAlpha: Float,
        micropyleGapHalf: Float,
    ) {
        val centerShiftX = 0.08f
        val profile = listOf(
            Triple(ryMin, micropyleGapHalf, 0.12f * rxScale),
            Triple(ryMin + 0.16f, 0.34f * rxScale, 0.28f * rxScale),
            Triple(ryMin + 0.42f, 0.62f * rxScale, 0.44f * rxScale),
            Triple(-0.22f, 0.80f * rxScale, 0.54f * rxScale),
            Triple(0.16f, 0.84f * rxScale, 0.56f * rxScale),
            Triple(0.58f, 0.72f * rxScale, 0.48f * rxScale),
            Triple(ryMax - 0.24f, 0.48f * rxScale, 0.34f * rxScale),
            Triple(ryMax, 0.18f * rxScale, 0.14f * rxScale),
        )
        val lonSteps = 12
        for (i in 0 until profile.lastIndex) {
            val (y0, rx0, rz0) = profile[i]
            val (y1, rx1, rz1) = profile[i + 1]
            val segPart = when {
                partId == OvulePartId.OUTER_INTEGUMENT && y0 >= ryMax - 0.28f -> OvulePartId.CHALAZAL_POLE
                else -> partId
            }
            for (j in 0 until lonSteps) {
                // Rear half closed (PI .. 2*PI) for cutaway open front
                val a0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val a1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += OvuleFace(
                    vertices = listOf(
                        Vec3(centerShiftX + cos(a0) * rx0, y0, sin(a0) * rz0),
                        Vec3(centerShiftX + cos(a1) * rx0, y0, sin(a1) * rz0),
                        Vec3(centerShiftX + cos(a1) * rx1, y1, sin(a1) * rz1),
                        Vec3(centerShiftX + cos(a0) * rx1, y1, sin(a0) * rz1),
                    ),
                    baseColor = baseColor,
                    partId = segPart,
                    explodeOffset = explode,
                    alphaOverride = alpha,
                    isGlassShell = true,
                )
            }
        }
        // Cutaway rim band on left & right walls leaving bottom micropyle open
        for (side in listOf(-1f, 1f)) {
            for (i in 0 until profile.lastIndex) {
                val (y0, rx0, _) = profile[i]
                val (y1, rx1, _) = profile[i + 1]
                val thickness = 0.085f
                out += OvuleFace(
                    vertices = listOf(
                        Vec3(centerShiftX + side * rx0, y0, 0.02f),
                        Vec3(centerShiftX + side * (rx0 - thickness).coerceAtLeast(micropyleGapHalf), y0, 0.03f),
                        Vec3(centerShiftX + side * (rx1 - thickness).coerceAtLeast(micropyleGapHalf), y1, 0.03f),
                        Vec3(centerShiftX + side * rx1, y1, 0.02f),
                    ),
                    baseColor = rimColor,
                    partId = partId,
                    explodeOffset = explode,
                    alphaOverride = rimAlpha,
                    isGlassShell = true,
                )
            }
        }
    }

    private fun buildNucellus(out: MutableList<OvuleFace>) {
        val explode = Vec3(0f, 0.02f, 0.18f)
        val centerShiftX = 0.08f
        // Warm golden core mass
        addOvoid(
            out = out,
            center = Vec3(centerShiftX, 0.0f, -0.06f),
            rx = 0.56f,
            ry = 0.78f,
            rz = 0.34f,
            color = Color(0xFFD99A32),
            partId = OvulePartId.NUCELLUS,
            explode = explode,
            alpha = 0.78f,
            latSteps = 6,
            lonSteps = 10,
        )
        // Cellular amber-gold ring of rounded nutritive cells visible in frontal cutaway
        val ringSpecs = listOf(
            Triple(0.38f, 0.58f, 12),
            Triple(0.50f, 0.72f, 14),
        )
        ringSpecs.forEachIndexed { rIdx, (rx, ry, count) ->
            for (k in 0 until count) {
                val a = (k.toFloat() / count) * 2f * PI.toFloat() + rIdx * 0.22f
                val cx = centerShiftX + cos(a) * rx
                val cy = sin(a) * ry
                val cellColor = if ((k + rIdx) % 2 == 0) Color(0xFFF3B847) else Color(0xFFE09F35)
                addOvoid(
                    out = out,
                    center = Vec3(cx, cy, 0.12f - rIdx * 0.04f),
                    rx = 0.105f,
                    ry = 0.11f,
                    rz = 0.09f,
                    color = cellColor,
                    partId = OvulePartId.NUCELLUS,
                    explode = explode,
                    alpha = 0.90f,
                    isGlowingCore = true,
                    latSteps = 3,
                    lonSteps = 6,
                )
            }
        }
    }

    private fun buildEmbryoSacCore(out: MutableList<OvuleFace>) {
        val explode = Vec3(0f, 0.02f, 0.58f)
        // Translucent glossy cream-ivory female gametophyte tucked inside nucellus
        addOvoid(
            out = out,
            center = Vec3(0.08f, 0.02f, 0.16f),
            rx = 0.28f,
            ry = 0.42f,
            rz = 0.22f,
            color = Color(0xFFF2EAD2),
            partId = OvulePartId.EMBRYO_SAC,
            explode = explode,
            alpha = 0.68f,
            isGlassShell = true,
            isGlowingCore = true,
            latSteps = 6,
            lonSteps = 10,
        )
        // Subtle luminous inner highlight
        addOvoid(
            out = out,
            center = Vec3(0.06f, 0.06f, 0.26f),
            rx = 0.14f,
            ry = 0.24f,
            rz = 0.12f,
            color = Color(0xFFFFFAEB),
            partId = OvulePartId.EMBRYO_SAC,
            explode = explode,
            alpha = 0.52f,
            isGlowingCore = true,
            latSteps = 4,
            lonSteps = 8,
        )
    }

    private fun buildMicropyleLips(out: MutableList<OvuleFace>) {
        val explode = Vec3(0f, -0.46f, 0.16f)
        for (side in listOf(-1f, 1f)) {
            addOvoid(
                out = out,
                center = Vec3(0.08f + side * 0.14f, -1.04f, 0.05f),
                rx = 0.08f,
                ry = 0.12f,
                rz = 0.09f,
                color = Color(0xFF7AD6C6),
                partId = if (side < 0f) OvulePartId.MICROPYLE else OvulePartId.MICROPYLAR_POLE,
                explode = explode,
                alpha = 0.72f,
                isGlassShell = true,
                latSteps = 4,
                lonSteps = 7,
            )
        }
    }

    private fun buildVariableTube(
        out: MutableList<OvuleFace>,
        points: List<Vec3>,
        radii: List<Float>,
        color: Color,
        partId: OvulePartId,
        explode: Vec3,
        alpha: Float,
        isGlass: Boolean,
        segs: Int = 8,
    ) {
        if (points.size < 2 || points.size != radii.size) return
        val rings = points.mapIndexed { idx, p ->
            val r = radii[idx]
            val tangent = when (idx) {
                0 -> (points[1] - p).normalized()
                points.lastIndex -> (p - points[idx - 1]).normalized()
                else -> (points[idx + 1] - points[idx - 1]).normalized()
            }
            val ref = if (abs(tangent.z) < 0.85f) Vec3(0f, 0f, 1f) else Vec3(0f, 1f, 0f)
            val u = tangent.cross(ref).normalized()
            val v = tangent.cross(u).normalized()
            (0 until segs).map { s ->
                val a = (s.toFloat() / segs) * 2f * PI.toFloat()
                p + u * (cos(a) * r) + v * (sin(a) * r)
            }
        }
        for (i in 0 until rings.lastIndex) {
            val r0 = rings[i]
            val r1 = rings[i + 1]
            for (s in 0 until segs) {
                val n = (s + 1) % segs
                out += OvuleFace(
                    vertices = listOf(r0[s], r0[n], r1[n], r1[s]),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                    alphaOverride = alpha,
                    isGlassShell = isGlass,
                )
            }
        }
    }

    private fun addOvoid(
        out: MutableList<OvuleFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        partId: OvulePartId,
        explode: Vec3,
        alpha: Float = 0.90f,
        isGlassShell: Boolean = false,
        isGlowingCore: Boolean = false,
        latSteps: Int = 5,
        lonSteps: Int = 9,
    ) {
        fun pt(lat: Float, lon: Float): Vec3 = Vec3(
            x = center.x + cos(lat) * cos(lon) * rx,
            y = center.y + sin(lat) * ry,
            z = center.z + cos(lat) * sin(lon) * rz,
        )

        for (i in 0 until latSteps) {
            val lat0 = -PI.toFloat() / 2f + (i.toFloat() / latSteps) * PI.toFloat()
            val lat1 = -PI.toFloat() / 2f + ((i + 1).toFloat() / latSteps) * PI.toFloat()
            for (j in 0 until lonSteps) {
                val lon0 = (j.toFloat() / lonSteps) * 2f * PI.toFloat()
                val lon1 = ((j + 1).toFloat() / lonSteps) * 2f * PI.toFloat()
                out += OvuleFace(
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

private data class ProjectedOvuleFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
)

/**
 * Interactive glossy translucent 3D viewport for the Typical Angiosperm Ovule (`bio3d-angiosperm-ovule`).
 */
@Composable
fun AngiospermOvule3DViewport(
    sceneData: AngiospermOvuleSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: OvulePartId?,
    onSelectPart: (OvulePartId?) -> Unit,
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
            .testTag("ovule_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cx = widthPx / 2f
        val cy = heightPx * 0.47f
        val unit = (minOf(widthPx, heightPx) * 0.24f) * camera.zoomScale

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

        val lightDir = Vec3(0.36f, 0.72f, 0.86f).normalized()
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

            // Reference orbital floor grid
            drawOvuleFloorGrid(radius = 2.4f, y = -1.60f - explodeFraction * 0.46f, project = ::project)

            val projected = ArrayList<ProjectedOvuleFace>(sceneData.faces.size)
            for (face in sceneData.faces) {
                val shift = face.explodeOffset * explodeFraction
                val worldVerts = face.vertices.map { it + shift }
                val rotVerts = worldVerts.map { rotateVec(it) }
                val avgDepth = rotVerts.map { it.z }.average().toFloat()

                val e1 = worldVerts[1] - worldVerts[0]
                val e2 = worldVerts[2] - worldVerts[0]
                val normal = rotateVec(e1.cross(e2).normalized())
                val diffuse = abs(normal.dot(lightDir)).coerceIn(0f, 1f)
                val shade = if (face.isGlowingCore) 0.78f + 0.32f * diffuse else 0.56f + 0.52f * diffuse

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
                            dimOthers -> face.alphaOverride * 0.34f
                            isSelected -> (face.alphaOverride + 0.14f).coerceAtMost(0.98f)
                            else -> face.alphaOverride
                        },
                    )
                }

                val strokeColor = when {
                    wireframeMode -> face.partId.wireColor.copy(alpha = if (dimOthers) 0.28f else 0.90f)
                    isSelected -> BioTeal.copy(alpha = 0.95f)
                    face.isGlassShell -> base.copy(alpha = 0.36f)
                    else -> base.copy(alpha = 0.28f)
                }

                projected += ProjectedOvuleFace(worldVerts.map(::project), avgDepth, fillColor, strokeColor)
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

            // Leader lines connecting pins to non-overlapping callout cards on tablet/wide viewports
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

        // Interactive 3D tap-to-inspect pins for ALL 9 landmarks (48.dp touch target)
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
                    .testTag("ovule_pin_${pin.partId.name.lowercase()}"),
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
                        .testTag("ovule_callout_${pin.partId.name.lowercase()}"),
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

private fun DrawScope.drawOvuleFloorGrid(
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
