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
import kotlin.math.sqrt

/**
 * Class 12 NCERT Human Sperm (Spermatozoan) landmarks with 1-line definitions.
 */
enum class SpermPartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    PLASMA_MEMBRANE(
        title = "Plasma Membrane",
        shortLabel = "Outer covering",
        ncertDescription = "Envelops the whole body of the sperm.",
        wireColor = Color(0xFF9AC9DE),
    ),
    ACROSOME(
        title = "Acrosome",
        shortLabel = "Enzymes for fertilization",
        ncertDescription = "Cap-like structure filled with enzymes that help fertilization of the ovum.",
        wireColor = Color(0xFF4FD8E8),
    ),
    NUCLEUS(
        title = "Nucleus",
        shortLabel = "Haploid chromosomal material",
        ncertDescription = "Contains tightly packed haploid chromosomal material (n).",
        wireColor = Color(0xFFA77DF2),
    ),
    HEAD(
        title = "Head",
        shortLabel = "Anterior portion",
        ncertDescription = "Anterior portion holding the acrosome and nucleus.",
        wireColor = Color(0xFF83B8CE),
    ),
    NECK(
        title = "Neck",
        shortLabel = "Connecting piece",
        ncertDescription = "Short region joining head to middle piece.",
        wireColor = Color(0xFFC9A682),
    ),
    MIDDLE_PIECE(
        title = "Middle Piece",
        shortLabel = "ATP energy region",
        ncertDescription = "Possesses numerous mitochondria producing energy (ATP) for tail movement.",
        wireColor = Color(0xFFE6B667),
    ),
    MITOCHONDRIA(
        title = "Mitochondria",
        shortLabel = "Energy source for swimming",
        ncertDescription = "Spiral powerhouse supplying ATP for sperm swimming.",
        wireColor = Color(0xFFF5A93D),
    ),
    TAIL(
        title = "Tail",
        shortLabel = "Facilitates sperm motility",
        ncertDescription = "Facilitates sperm motility essential for fertilization.",
        wireColor = Color(0xFF9BC6D8),
    ),
}

data class SpermFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: SpermPartId,
    val explodeOffset: Vec3,
    val alphaOverride: Float = 0.90f,
    val isGlassShell: Boolean = false,
    val isEmissive: Boolean = false,
)

data class SpermPinAnchor(
    val partId: SpermPartId,
    val anchor: Vec3,
    val explodeOffset: Vec3,
    val labelSide: Int, // -1 left, +1 right
    val calloutSlotY: Float, // normalized Y position [-1..1]
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-human-sperm`.
 */
class HumanSpermSceneData(
    faces: List<SpermFace>,
    pins: List<SpermPinAnchor>,
    bracketPoints: Map<SpermPartId, Pair<Vec3, Vec3>> = emptyMap(),
    chromatinPoints: List<Vec3> = emptyList(),
) {
    private var _faces: MutableList<SpermFace>? = faces.toMutableList()
    private var _pins: MutableList<SpermPinAnchor>? = pins.toMutableList()
    private var _brackets: MutableMap<SpermPartId, Pair<Vec3, Vec3>>? = bracketPoints.toMutableMap()
    private var _chromatin: MutableList<Vec3>? = chromatinPoints.toMutableList()

    val faces: List<SpermFace> get() = _faces.orEmpty()
    val pins: List<SpermPinAnchor> get() = _pins.orEmpty()
    val bracketPoints: Map<SpermPartId, Pair<Vec3, Vec3>> get() = _brackets.orEmpty()
    val chromatinPoints: List<Vec3> get() = _chromatin.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = SpermPartId.entries.map { part ->
            SpermDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            SpermDisposable("mat_plasma_membrane_glass") { disposeAll() },
            SpermDisposable("mat_acrosome_cyan_glow") { disposeAll() },
            SpermDisposable("mat_nucleus_violet_chromatin") { disposeAll() },
            SpermDisposable("mat_neck_centriole_collar") { disposeAll() },
            SpermDisposable("mat_mitochondria_amber_coil") { disposeAll() },
            SpermDisposable("mat_tail_axial_flagellum") { disposeAll() },
        )
        val textures = listOf(
            SpermDisposable("tex_sperm_translucent_shell") { disposeAll() },
            SpermDisposable("tex_chromatin_nebenkern_map") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _faces?.clear()
        _pins?.clear()
        _brackets?.clear()
        _chromatin?.clear()
        _faces = null
        _pins = null
        _brackets = null
        _chromatin = null
        isDisposed = true
    }
}

private class SpermDisposable(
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
 * Pure-Kotlin procedural 3D builder for the glossy translucent Human Sperm (Spermatozoan) cutaway.
 * Oriented diagonally from upper-left head down-right through neck & middle piece,
 * curving into a long tapering S-wave flagellum across the dark-obsidian orbital floor grid.
 */
object HumanSpermBuilder {

    // Main body axis direction tilted ~34° from vertical (head upper-left, middle piece lower-right)
    private const val TILT_RAD = 0.59f // ~33.8 degrees
    private val AX_X = sin(TILT_RAD)   // points down-right (+X)
    private val AX_Y = -cos(TILT_RAD)  // points down-right (-Y)
    private val PERP_X = cos(TILT_RAD) // points up-right (+X)
    private val PERP_Y = sin(TILT_RAD) // points up-right (+Y)

    private const val ORIGIN_X = -0.32f
    private const val ORIGIN_Y = 0.56f

    private fun bodyPoint(s: Float, radial: Float, zOffset: Float = 0f): Vec3 = Vec3(
        x = ORIGIN_X + AX_X * s + PERP_X * radial,
        y = ORIGIN_Y + AX_Y * s + PERP_Y * radial,
        z = zOffset,
    )

    private fun bodyDir(ds: Float, dr: Float, dz: Float = 0f): Vec3 = Vec3(
        x = AX_X * ds + PERP_X * dr,
        y = AX_Y * ds + PERP_Y * dr,
        z = dz,
    )

    fun build(): HumanSpermSceneData {
        val faces = mutableListOf<SpermFace>()
        val chromatin = mutableListOf<Vec3>()

        // 1. Axial filament core running from Neck (s = 0.56) through Middle Piece into Tail tip
        buildAxialFilamentAndTail(faces)

        // 2. Neck (short constricted connecting piece with proximal centriole cylinders)
        buildNeckCentriole(faces)

        // 3. Mitochondria spiral coil (Nebenkern) wrapping around axial filament in Middle Piece
        buildMitochondriaSpiral(faces)

        // 4. Prominent violet-purple ovoid haploid Nucleus inside Head
        buildNucleus(faces, chromatin)

        // 5. Glowing cyan Acrosome cap over anterior tip of Nucleus
        buildAcrosomeCap(faces)

        // 6. Outer glossy translucent Plasma Membrane cutaway enclosing Head, Neck, and Middle Piece
        buildPlasmaMembraneCutaway(faces)

        val brackets = mapOf(
            SpermPartId.HEAD to (
                bodyPoint(-0.26f, -0.58f, 0.04f) to bodyPoint(0.56f, -0.58f, 0.04f)
            ),
            SpermPartId.MIDDLE_PIECE to (
                bodyPoint(0.68f, -0.36f, 0.04f) to bodyPoint(1.50f, -0.36f, 0.04f)
            ),
        )

        // 8 non-overlapping floating pin anchors matching the reference layout
        val pins = listOf(
            SpermPinAnchor(
                partId = SpermPartId.PLASMA_MEMBRANE,
                anchor = bodyPoint(0.06f, -0.38f, 0.08f),
                explodeOffset = Vec3(-0.34f, 0.16f, 0.10f),
                labelSide = -1,
                calloutSlotY = -0.58f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.HEAD,
                anchor = bodyPoint(0.15f, -0.58f, 0.04f),
                explodeOffset = Vec3(-0.18f, 0.10f, 0.04f),
                labelSide = -1,
                calloutSlotY = -0.08f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.MITOCHONDRIA,
                anchor = bodyPoint(1.16f, -0.14f, 0.12f),
                explodeOffset = Vec3(0.32f, -0.10f, 0.16f),
                labelSide = -1,
                calloutSlotY = 0.42f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.ACROSOME,
                anchor = bodyPoint(-0.10f, 0.16f, 0.12f),
                explodeOffset = bodyDir(-0.46f, 0.06f, 0.18f),
                labelSide = 1,
                calloutSlotY = -0.82f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.NUCLEUS,
                anchor = bodyPoint(0.24f, 0.16f, 0.14f),
                explodeOffset = bodyDir(-0.14f, -0.06f, 0.12f),
                labelSide = 1,
                calloutSlotY = -0.46f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.NECK,
                anchor = bodyPoint(0.62f, 0.06f, 0.10f),
                explodeOffset = Vec3(0.06f, 0.02f, 0.08f),
                labelSide = 1,
                calloutSlotY = -0.10f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.MIDDLE_PIECE,
                anchor = bodyPoint(1.08f, 0.16f, 0.12f),
                explodeOffset = Vec3(0.22f, -0.04f, 0.10f),
                labelSide = 1,
                calloutSlotY = 0.24f,
            ),
            SpermPinAnchor(
                partId = SpermPartId.TAIL,
                anchor = Vec3(0.56f, -0.92f, 0.04f),
                explodeOffset = Vec3(0.22f, -0.26f, -0.08f),
                labelSide = 1,
                calloutSlotY = 0.62f,
            ),
        )

        return HumanSpermSceneData(faces, pins, brackets, chromatin)
    }

    private fun buildAxialFilamentAndTail(out: MutableList<SpermFace>) {
        // Inner bright axial filament inside Middle Piece (s = 0.60 .. 1.56)
        val axialExplode = Vec3(0.24f, -0.22f, -0.08f)
        val axialPts = (0..12).map { i ->
            val t = i / 12f
            bodyPoint(0.60f + t * 0.96f, 0f, 0f)
        }
        val axialRadii = (0..12).map { 0.036f }
        buildVariableTube(
            points = axialPts,
            radii = axialRadii,
            sides = 8,
            baseColor = Color(0xFFD5E6F0),
            partId = SpermPartId.MIDDLE_PIECE,
            explodeOffset = axialExplode,
            alpha = 0.94f,
            isGlass = false,
            isEmissive = true,
            out = out,
        )

        // Long tapering S-curve tail flagellum starting from end of middle piece
        val tailStart = bodyPoint(1.50f, 0f, 0f)
        val tailSteps = 26
        val tailPts = mutableListOf<Vec3>()
        val tailRadii = mutableListOf<Float>()
        for (i in 0..tailSteps) {
            val t = i.toFloat() / tailSteps
            // First flows down-right, then gently sweeps down & out to the right into a fine tip
            val p0 = tailStart
            val p1 = Vec3(tailStart.x + 0.24f, tailStart.y - 0.34f, -0.02f)
            val p2 = Vec3(tailStart.x - 0.14f, tailStart.y - 0.72f, 0.03f)
            val p3 = Vec3(tailStart.x + 0.44f, tailStart.y - 0.80f, -0.02f)
            val p4 = Vec3(tailStart.x + 0.82f, tailStart.y - 0.94f, -0.04f)
            val pt = quarticBezier(p0, p1, p2, p3, p4, t)
            tailPts.add(pt)
            tailRadii.add(0.088f * (1f - t * 0.86f) + 0.008f)
        }

        // Translucent outer sheath on Tail
        buildVariableTube(
            points = tailPts,
            radii = tailRadii,
            sides = 9,
            baseColor = Color(0xFF9AC2D6),
            partId = SpermPartId.TAIL,
            explodeOffset = Vec3(0.24f, -0.26f, -0.10f),
            alpha = 0.48f,
            isGlass = true,
            isEmissive = false,
            out = out,
        )
        // Bright inner flagellar axoneme core
        buildVariableTube(
            points = tailPts,
            radii = tailRadii.map { it * 0.42f },
            sides = 7,
            baseColor = Color(0xFFD9EEF8),
            partId = SpermPartId.TAIL,
            explodeOffset = Vec3(0.24f, -0.26f, -0.10f),
            alpha = 0.84f,
            isGlass = false,
            isEmissive = false,
            out = out,
        )
    }

    private fun buildNeckCentriole(out: MutableList<SpermFace>) {
        val neckExplode = Vec3(0.04f, -0.02f, 0.06f)
        // Proximal centriole cylindrical collar (short bronze/taupe connecting piece)
        val p0 = bodyPoint(0.55f, 0f, 0f)
        val p1 = bodyPoint(0.68f, 0f, 0f)
        buildVariableTube(
            points = listOf(p0, p1),
            radii = listOf(0.092f, 0.086f),
            sides = 10,
            baseColor = Color(0xFFB59472),
            partId = SpermPartId.NECK,
            explodeOffset = neckExplode,
            alpha = 0.94f,
            isGlass = false,
            isEmissive = false,
            out = out,
        )
        // 5 fine striated basal rod highlights mimicking centriole triplet ring
        for (i in 0 until 5) {
            val angle = i * (2f * PI.toFloat() / 5f)
            val rad = cos(angle) * 0.068f
            val zOff = sin(angle) * 0.068f
            buildVariableTube(
                points = listOf(bodyPoint(0.53f, rad, zOff), bodyPoint(0.69f, rad, zOff)),
                radii = listOf(0.022f, 0.018f),
                sides = 6,
                baseColor = Color(0xFFE0C29F),
                partId = SpermPartId.NECK,
                explodeOffset = neckExplode,
                alpha = 0.96f,
                isGlass = false,
                isEmissive = false,
                out = out,
            )
        }
    }

    private fun buildMitochondriaSpiral(out: MutableList<SpermFace>) {
        val mitoExplode = Vec3(0.36f, -0.10f, 0.16f)
        val sStart = 0.72f
        val sEnd = 1.44f
        val turns = 5.0f
        val samples = 76
        val helixRadius = 0.118f
        val pts = mutableListOf<Vec3>()
        val radii = mutableListOf<Float>()
        for (i in 0..samples) {
            val t = i.toFloat() / samples
            val s = sStart + (sEnd - sStart) * t
            val theta = t * turns * 2f * PI.toFloat()
            val rad = cos(theta) * helixRadius
            val zOff = sin(theta) * helixRadius
            pts.add(bodyPoint(s, rad, zOff))
            // Slight bead modulation along each mitochondrial coil
            val endFade = sin(t * PI.toFloat()).coerceIn(0.35f, 1f)
            radii.add(0.044f * (0.88f + 0.12f * endFade))
        }
        buildVariableTube(
            points = pts,
            radii = radii,
            sides = 8,
            baseColor = Color(0xFFF5A736),
            partId = SpermPartId.MITOCHONDRIA,
            explodeOffset = mitoExplode,
            alpha = 0.97f,
            isGlass = false,
            isEmissive = true,
            out = out,
        )
    }

    private fun buildNucleus(out: MutableList<SpermFace>, chromatin: MutableList<Vec3>) {
        val nucExplode = bodyDir(-0.14f, -0.04f, 0.12f)
        val centerS = 0.22f
        val latSteps = 10
        val lonSteps = 16
        val semiLong = 0.26f
        val semiRad = 0.225f
        val semiZ = 0.21f

        fun nucPt(lat: Float, lon: Float): Vec3 {
            val sinL = sin(lat)
            val cosL = cos(lat)
            val s = centerS + semiLong * sinL
            val r = semiRad * cosL * cos(lon)
            val z = semiZ * cosL * sin(lon)
            return bodyPoint(s, r, z)
        }

        // Translucent violet-purple nuclear envelope with crisp rim glow
        for (i in 0 until latSteps) {
            val lat0 = (-0.48f + i.toFloat() / latSteps) * PI.toFloat()
            val lat1 = (-0.48f + (i + 1).toFloat() / latSteps) * PI.toFloat()
            for (j in 0 until lonSteps) {
                val lon0 = (j.toFloat() / lonSteps) * 2f * PI.toFloat()
                val lon1 = ((j + 1).toFloat() / lonSteps) * 2f * PI.toFloat()
                val tone = if ((i + j) % 3 == 0) Color(0xFF9F70ED) else Color(0xFF7B4EC9)
                out.add(
                    SpermFace(
                        vertices = listOf(nucPt(lat0, lon0), nucPt(lat1, lon0), nucPt(lat1, lon1), nucPt(lat0, lon1)),
                        baseColor = tone,
                        partId = SpermPartId.NUCLEUS,
                        explodeOffset = nucExplode,
                        alphaOverride = 0.88f,
                        isGlassShell = false,
                        isEmissive = false,
                    )
                )
            }
        }

        // Glowing internal haploid chromatin coils/dots for rich cellular realism
        for (k in 0 until 26) {
            val u = (k + 0.5f) / 26f
            val theta = k * 2.399f // golden angle distribution
            val rScale = 0.35f + 0.48f * sqrt(u)
            val s = centerS + sin(theta * 1.7f) * semiLong * 0.56f * rScale
            val r = cos(theta) * semiRad * 0.62f * rScale
            val z = sin(theta * 0.9f) * semiZ * 0.55f + 0.08f
            chromatin.add(bodyPoint(s, r, z))
        }
    }

    private fun buildAcrosomeCap(out: MutableList<SpermFace>) {
        val acroExplode = bodyDir(-0.48f, 0.04f, 0.16f)
        val latSteps = 8
        val lonSteps = 14
        val capBaseS = -0.02f
        val capHeight = 0.25f

        fun capPt(u: Float, lon: Float): Vec3 {
            // u in [0..1] from inner rim to anterior peak
            val s = capBaseS - capHeight * u
            val rimCurve = sin(u * PI.toFloat() * 0.52f)
            val radScale = cos(u * PI.toFloat() * 0.5f) * 0.235f
            val r = radScale * cos(lon)
            val z = radScale * 0.72f * sin(lon) + (1f - rimCurve) * 0.02f
            return bodyPoint(s, r, z)
        }

        for (i in 0 until latSteps) {
            val u0 = i.toFloat() / latSteps
            val u1 = (i + 1).toFloat() / latSteps
            for (j in 0 until lonSteps) {
                val lon0 = (j.toFloat() / lonSteps) * 2f * PI.toFloat()
                val lon1 = ((j + 1).toFloat() / lonSteps) * 2f * PI.toFloat()
                val shade = if (i > 4) Color(0xFF72ECF5) else Color(0xFF39C4D6)
                out.add(
                    SpermFace(
                        vertices = listOf(capPt(u0, lon0), capPt(u1, lon0), capPt(u1, lon1), capPt(u0, lon1)),
                        baseColor = shade,
                        partId = SpermPartId.ACROSOME,
                        explodeOffset = acroExplode,
                        alphaOverride = 0.80f,
                        isGlassShell = true,
                        isEmissive = true,
                    )
                )
            }
        }
    }

    private fun buildPlasmaMembraneCutaway(out: MutableList<SpermFace>) {
        val memExplode = Vec3(-0.34f, 0.16f, -0.08f)
        // Parametric profile (axial coordinate s -> outer envelope radius)
        val profile = listOf(
            -0.31f to 0.01f,
            -0.28f to 0.17f,
            -0.20f to 0.28f,
            -0.06f to 0.34f,
            0.12f to 0.36f,
            0.30f to 0.33f,
            0.46f to 0.24f,
            0.57f to 0.155f,
            0.69f to 0.18f,
            0.90f to 0.215f,
            1.22f to 0.215f,
            1.44f to 0.19f,
            1.54f to 0.115f,
        )
        val lonSteps = 16
        for (i in 0 until profile.size - 1) {
            val (s0, r0) = profile[i]
            val (s1, r1) = profile[i + 1]
            for (j in 0 until lonSteps) {
                val lon0 = (j.toFloat() / lonSteps) * 2f * PI.toFloat()
                val lon1 = ((j + 1).toFloat() / lonSteps) * 2f * PI.toFloat()
                val midLon = (lon0 + lon1) * 0.5f
                // Subtle front cutaway window on the nucleus & middle-piece front face (+Z)
                val isFrontCut = sin(midLon) > 0.35f && s0 > -0.14f && s1 < 1.46f
                val alpha = if (isFrontCut) 0.14f else 0.34f
                val tone = if (sin(midLon) > 0f) Color(0xFF9CD0E6) else Color(0xFF6BA1BC)
                fun shellPt(s: Float, r: Float, lon: Float): Vec3 =
                    bodyPoint(s, r * cos(lon), r * 0.84f * sin(lon))

                out.add(
                    SpermFace(
                        vertices = listOf(
                            shellPt(s0, r0, lon0),
                            shellPt(s1, r1, lon0),
                            shellPt(s1, r1, lon1),
                            shellPt(s0, r0, lon1),
                        ),
                        baseColor = tone,
                        partId = SpermPartId.PLASMA_MEMBRANE,
                        explodeOffset = memExplode,
                        alphaOverride = alpha,
                        isGlassShell = true,
                        isEmissive = false,
                    )
                )
            }
        }
    }

    private fun buildVariableTube(
        points: List<Vec3>,
        radii: List<Float>,
        sides: Int,
        baseColor: Color,
        partId: SpermPartId,
        explodeOffset: Vec3,
        alpha: Float,
        isGlass: Boolean,
        isEmissive: Boolean,
        out: MutableList<SpermFace>,
    ) {
        if (points.size < 2) return
        val rings = points.indices.map { i ->
            val p = points[i]
            val r = radii[i]
            val prev = points[(i - 1).coerceAtLeast(0)]
            val next = points[(i + 1).coerceAtMost(points.lastIndex)]
            val tx = next.x - prev.x
            val ty = next.y - prev.y
            val tz = next.z - prev.z
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.0001f)
            val ux = tx / tLen
            val uy = ty / tLen
            val uz = tz / tLen
            // Orthonormal basis perpendicular to tangent
            var bx = -uy
            var by = ux
            var bz = 0f
            val bLen = sqrt(bx * bx + by * by + bz * bz)
            if (bLen < 0.01f) {
                bx = 1f; by = 0f; bz = 0f
            } else {
                bx /= bLen; by /= bLen; bz /= bLen
            }
            val cx = uy * bz - uz * by
            val cy = uz * bx - ux * bz
            val cz = ux * by - uy * bx

            (0 until sides).map { s ->
                val a = s * (2f * PI.toFloat() / sides)
                val ca = cos(a) * r
                val sa = sin(a) * r
                Vec3(
                    x = p.x + bx * ca + cx * sa,
                    y = p.y + by * ca + cy * sa,
                    z = p.z + bz * ca + cz * sa,
                )
            }
        }

        for (i in 0 until rings.size - 1) {
            val r0 = rings[i]
            val r1 = rings[i + 1]
            for (s in 0 until sides) {
                val n = (s + 1) % sides
                out.add(
                    SpermFace(
                        vertices = listOf(r0[s], r1[s], r1[n], r0[n]),
                        baseColor = baseColor,
                        partId = partId,
                        explodeOffset = explodeOffset,
                        alphaOverride = alpha,
                        isGlassShell = isGlass,
                        isEmissive = isEmissive,
                    )
                )
            }
        }
    }

    private fun quarticBezier(p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3, p4: Vec3, t: Float): Vec3 {
        val u = 1f - t
        val b0 = u * u * u * u
        val b1 = 4f * u * u * u * t
        val b2 = 6f * u * u * t * t
        val b3 = 4f * u * t * t * t
        val b4 = t * t * t * t
        return Vec3(
            x = b0 * p0.x + b1 * p1.x + b2 * p2.x + b3 * p3.x + b4 * p4.x,
            y = b0 * p0.y + b1 * p1.y + b2 * p2.y + b3 * p3.y + b4 * p4.y,
            z = b0 * p0.z + b1 * p1.z + b2 * p2.z + b3 * p3.z + b4 * p4.z,
        )
    }
}

private data class ProjectedSpermFace(
    val points: List<Offset>,
    val depth: Float,
    val fill: Color,
    val strokeColor: Color,
    val isGlass: Boolean,
)

/**
 * Interactive glossy translucent 3D viewport for the Human Sperm Structure (`bio3d-human-sperm`).
 */
@Composable
fun HumanSperm3DViewport(
    sceneData: HumanSpermSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: SpermPartId?,
    onSelectPart: (SpermPartId?) -> Unit,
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
            .testTag("sperm_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val compact = maxWidth < 700.dp

        val cx = widthPx * 0.49f
        val cy = heightPx * (if (compact) 0.44f else 0.47f)
        val unit = (minOf(widthPx, heightPx) * (if (compact) 0.25f else 0.295f)) * camera.zoomScale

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
            val perspective = 5.4f / (5.4f + r.z * 0.38f)
            return Offset(cx + r.x * unit * perspective, cy - r.y * unit * perspective)
        }

        fun applyExplode(v: Vec3, ex: Vec3): Vec3 = Vec3(
            v.x + ex.x * explodeFraction,
            v.y + ex.y * explodeFraction,
            v.z + ex.z * explodeFraction,
        )

        val lightX = -0.35f
        val lightY = 0.65f
        val lightZ = 0.68f
        val lightLen = sqrt(lightX * lightX + lightY * lightY + lightZ * lightZ)

        val projectedFaces = sceneData.faces.mapNotNull { face ->
            if (face.vertices.size < 3) return@mapNotNull null
            val worldVerts = face.vertices.map { applyExplode(it, face.explodeOffset) }
            val rotVerts = worldVerts.map(::rotateVec)
            val avgDepth = rotVerts.sumOf { it.z.toDouble() }.toFloat() / rotVerts.size

            val a = rotVerts[0]
            val b = rotVerts[1]
            val c = rotVerts[2]
            val ux = b.x - a.x; val uy = b.y - a.y; val uz = b.z - a.z
            val vx = c.x - a.x; val vy = c.y - a.y; val vz = c.z - a.z
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            val ndotl = abs((nx * lightX + ny * lightY + nz * lightZ) / (nLen * lightLen))

            val isSelected = selectedPart == face.partId
            val dimmed = selectedPart != null && !isSelected
            val boost = if (face.isEmissive) 0.38f else 0.0f
            val shade = (0.48f + ndotl * 0.56f + boost).coerceIn(0.32f, 1.25f)
            val highlight = if (isSelected) 0.14f else 0f

            val fill = Color(
                red = (face.baseColor.red * shade + highlight).coerceIn(0f, 1f),
                green = (face.baseColor.green * shade + highlight).coerceIn(0f, 1f),
                blue = (face.baseColor.blue * shade + highlight).coerceIn(0f, 1f),
                alpha = if (dimmed) face.alphaOverride * 0.42f else face.alphaOverride,
            )

            val strokeColor = if (wireframeMode) {
                face.partId.wireColor.copy(alpha = if (dimmed) 0.35f else 0.92f)
            } else if (isSelected) {
                BioCyan.copy(alpha = 0.85f)
            } else if (face.isGlassShell) {
                Color.White.copy(alpha = if (dimmed) 0.08f else 0.22f)
            } else {
                Color.White.copy(alpha = if (dimmed) 0.04f else 0.10f)
            }

            ProjectedSpermFace(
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
                    colors = listOf(BioTeal.copy(alpha = 0.09f), ObsidianVoid),
                    center = Offset(cx, cy - unit * 0.1f),
                    radius = maxOf(size.width, size.height) * 0.62f,
                )
            )

            // Glowing perspective orbital grid beneath the sperm tail
            drawSpermFloorGrid(cx, cy + unit * 1.18f, unit * 1.95f)

            // Soft inner specular glow halos behind Acrosome, Nucleus, and Mitochondria
            val nucGlowCenter = project(applyExplode(Vec3(-0.20f, 0.38f, 0.05f), Vec3(-0.14f, -0.04f, 0.12f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFA77DF2).copy(alpha = 0.32f), Color.Transparent),
                    center = nucGlowCenter,
                    radius = unit * 0.44f,
                ),
                center = nucGlowCenter,
                radius = unit * 0.44f,
            )

            val mitoGlowCenter = project(applyExplode(Vec3(0.28f, -0.34f, 0.02f), Vec3(0.36f, -0.10f, 0.16f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF5A736).copy(alpha = 0.28f), Color.Transparent),
                    center = mitoGlowCenter,
                    radius = unit * 0.48f,
                ),
                center = mitoGlowCenter,
                radius = unit * 0.48f,
            )

            // Render Z-sorted 3D faces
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
                    drawPath(path = path, color = pf.strokeColor, style = Stroke(width = if (pf.isGlass) 0.9.dp.toPx() else 0.55.dp.toPx()))
                } else {
                    drawPath(path = path, color = pf.strokeColor, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
                }
            }

            // Render chromatin speckles inside Nucleus
            if (!wireframeMode) {
                val nucExplode = Vec3(-0.04f, -0.02f, 0.12f)
                sceneData.chromatinPoints.forEachIndexed { idx, pt ->
                    val screen = project(applyExplode(pt, nucExplode))
                    val c = if (idx % 2 == 0) Color(0xFFE3C8FF) else Color(0xFFC196FA)
                    drawCircle(color = c.copy(alpha = 0.85f), radius = (2.1f + (idx % 3) * 0.7f).dp.toPx(), center = screen)
                }
            }

            // Draw bracket callouts for Head and Middle Piece
            sceneData.bracketPoints.forEach { (partId, pair) ->
                val pStart = project(pair.first)
                val pEnd = project(pair.second)
                val isSel = selectedPart == partId
                val bracketColor = if (isSel) BioCyan else BioTeal.copy(alpha = 0.72f)
                val dx = pEnd.x - pStart.x
                val dy = pEnd.y - pStart.y
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                val nx = -dy / len * 6.dp.toPx()
                val ny = dx / len * 6.dp.toPx()
                drawLine(bracketColor, pStart, pEnd, strokeWidth = (if (isSel) 2.dp else 1.2.dp).toPx(), cap = StrokeCap.Round)
                drawLine(bracketColor, pStart, Offset(pStart.x + nx, pStart.y + ny), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(bracketColor, pEnd, Offset(pEnd.x + nx, pEnd.y + ny), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }

            // Draw leader lines connecting each callout box to its anatomical anchor
            val calloutBaseOffsetX = unit * (if (compact) 1.48f else 1.85f)
            sceneData.pins.forEach { pin ->
                val anchorScreen = project(applyExplode(pin.anchor, pin.explodeOffset))
                val isSelected = selectedPart == pin.partId
                val lineColor = if (isSelected) BioCyan else BioTeal.copy(alpha = 0.78f)
                val cardEdgeX = cx + pin.labelSide * (calloutBaseOffsetX - unit * 0.24f)
                val cardY = cy + pin.calloutSlotY * unit * (if (compact) 1.22f else 1.12f)
                val elbowX = anchorScreen.x + pin.labelSide * unit * 0.22f

                drawLine(lineColor, anchorScreen, Offset(elbowX, cardY), strokeWidth = (if (isSelected) 2.2.dp else 1.3.dp).toPx(), cap = StrokeCap.Round)
                drawLine(lineColor, Offset(elbowX, cardY), Offset(cardEdgeX, cardY), strokeWidth = (if (isSelected) 2.2.dp else 1.3.dp).toPx(), cap = StrokeCap.Round)
                drawCircle(color = ObsidianVoid, radius = 4.5.dp.toPx(), center = anchorScreen)
                drawCircle(color = lineColor, radius = 3.dp.toPx(), center = anchorScreen)
            }
        }

        // Interactive 48.dp touch target pin dots and non-overlapping floating callout cards
        val calloutBaseOffsetX = unit * (if (compact) 1.48f else 1.85f)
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
                    .testTag("sperm_pin_${pin.partId.name.lowercase()}"),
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

            val cardWidthPx = with(density) { (if (compact) 126.dp else 164.dp).toPx() }
            val cardHeightPx = with(density) { 48.dp.toPx() }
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
                    .widthIn(max = if (compact) 128.dp else 172.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("sperm_callout_${pin.partId.name.lowercase()}"),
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

private fun DrawScope.drawSpermFloorGrid(cx: Float, cy: Float, radiusX: Float) {
    val radiusY = radiusX * 0.25f
    val ringColor = BioCyan.copy(alpha = 0.22f)
    for (ring in 1..4) {
        val f = ring / 4f
        drawOval(
            color = ringColor.copy(alpha = 0.14f + (1f - f) * 0.14f),
            topLeft = Offset(cx - radiusX * f, cy - radiusY * f),
            size = androidx.compose.ui.geometry.Size(radiusX * 2f * f, radiusY * 2f * f),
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
