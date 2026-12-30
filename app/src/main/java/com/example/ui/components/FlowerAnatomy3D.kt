package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3D vector used by the lightweight software-projected botanical cutaway renderer.
 */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

enum class FlowerPartId(
    val title: String,
    val subtitle: String,
    val description: String,
    val wireColor: Color,
    val sidePreference: Float, // -1 = left callout, +1 = right callout
) {
    PISTIL(
        title = "Pistil / Carpel (Female)",
        subtitle = "Stigma • Style • Ovary",
        description = "Central female organ: sticky lobed stigma traps pollen, style guides the pollen tube down into the ovary.",
        wireColor = Color(0xFFB5DF75),
        sidePreference = -1f,
    ),
    STAMEN(
        title = "Stamen (Male)",
        subtitle = "Anther • Filament",
        description = "Male reproductive unit: golden bilobed anther produces pollen grains supported by a slender curved filament.",
        wireColor = Color(0xFFF5C94C),
        sidePreference = 1f,
    ),
    PETAL(
        title = "Petal (Corolla)",
        subtitle = "Striated rose-pink whorl",
        description = "Broad pigmented petals arranged in the corolla whorl attract pollinators and shield inner reproductive organs.",
        wireColor = Color(0xFFF07DA1),
        sidePreference = 1f,
    ),
    SEPAL(
        title = "Sepal (Calyx)",
        subtitle = "Protective green whorl",
        description = "Outer leaf-like sepals enclose and protect the flower bud prior to blooming and support the corolla base.",
        wireColor = Color(0xFF72B84A),
        sidePreference = -1f,
    ),
    OVARY(
        title = "Ovary Cutaway",
        subtitle = "Showing interior Ovules",
        description = "Cross-section reveals the hollow ovary chamber holding pale-sage ovules attached to the central placenta; ovules mature into seeds.",
        wireColor = BioTeal,
        sidePreference = 1f,
    ),
    RECEPTACLE(
        title = "Receptacle & Pedicel",
        subtitle = "Floral base & stem",
        description = "Swollen receptacle anchors all floral whorls securely atop the pedicel stalk connecting the flower to the stem.",
        wireColor = Color(0xFFA9CE68),
        sidePreference = 1f,
    ),
}

data class FlowerFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: FlowerPartId,
    val explodeOffset: Vec3,
    val veinPair: Pair<Vec3, Vec3>? = null,
    val doubleSided: Boolean = true,
)

data class FlowerPinAnchor(
    val partId: FlowerPartId,
    val position: Vec3,
    val explodeOffset: Vec3,
    val labelOffsetDp: Offset, // relative callout displacement in dp for crisp layout
)

/**
 * Self-contained disposable scene package registered with MemoryManager.
 * Holding references here guarantees explicit disposal zeros all geometry/material/texture lists.
 */
class FlowerSceneData(
    faces: List<FlowerFace>,
    pins: List<FlowerPinAnchor>,
) {
    private var _faces: MutableList<FlowerFace>? = faces.toMutableList()
    private var _pins: MutableList<FlowerPinAnchor>? = pins.toMutableList()

    val faces: List<FlowerFace> get() = _faces.orEmpty()
    val pins: List<FlowerPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = FlowerPartId.entries.map { part ->
            SimpleDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            SimpleDisposable("mat_corolla_pink") { disposeAll() },
            SimpleDisposable("mat_calyx_green") { disposeAll() },
            SimpleDisposable("mat_anther_gold") { disposeAll() },
            SimpleDisposable("mat_pistil_lime") { disposeAll() },
            SimpleDisposable("mat_ovule_sage") { disposeAll() },
        )
        val textures = listOf(
            SimpleDisposable("tex_petal_venation") { disposeAll() },
            SimpleDisposable("tex_ovary_cutaway_ao") { disposeAll() },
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

private class SimpleDisposable(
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
 * Builds the procedural 3D Angiosperm (Hibiscus-style) cutaway flower geometry.
 * Matches the reference cross-section cleanly with real 3D coordinates for orbiting & exploding.
 */
object FlowerAnatomyBuilder {

    fun build(): FlowerSceneData {
        val faces = mutableListOf<FlowerFace>()

        // 1. Pedicel & swollen Receptacle base
        buildReceptacleAndPedicel(faces)

        // 2. Sepals (Calyx) — 2 prominent lateral wings + 2 rear depth sepals
        buildSepal(faces, side = -1f, angleY = 0f, length = 1.55f, droop = 0.08f, explode = Vec3(-0.75f, -0.35f, 0.1f))
        buildSepal(faces, side = 1f, angleY = 0f, length = 1.55f, droop = 0.08f, explode = Vec3(0.75f, -0.35f, 0.1f))
        buildSepal(faces, side = -0.55f, angleY = -0.55f, length = 1.25f, droop = 0.16f, explode = Vec3(-0.4f, -0.4f, -0.5f))
        buildSepal(faces, side = 0.55f, angleY = 0.55f, length = 1.25f, droop = 0.16f, explode = Vec3(0.4f, -0.4f, -0.5f))

        // 3. Petals (Corolla) — 2 broad lateral cutaway wings + 3 layered back petals
        buildPetal(
            out = faces,
            yaw = -1.18f,
            tilt = 0.92f,
            length = 2.05f,
            width = 1.08f,
            zBias = 0.02f,
            baseHue = Color(0xFFE46F94),
            deepHue = Color(0xFFC2436D),
            explode = Vec3(-1.05f, 0.12f, 0.12f),
        )
        buildPetal(
            out = faces,
            yaw = 1.18f,
            tilt = 0.92f,
            length = 2.05f,
            width = 1.08f,
            zBias = 0.02f,
            baseHue = Color(0xFFEA7C9F),
            deepHue = Color(0xFFC64873),
            explode = Vec3(1.05f, 0.12f, 0.12f),
        )
        buildPetal(
            out = faces,
            yaw = -0.48f,
            tilt = 0.42f,
            length = 2.15f,
            width = 0.95f,
            zBias = -0.34f,
            baseHue = Color(0xFFD96086),
            deepHue = Color(0xFFB53B64),
            explode = Vec3(-0.55f, 0.25f, -0.75f),
        )
        buildPetal(
            out = faces,
            yaw = 0.48f,
            tilt = 0.42f,
            length = 2.15f,
            width = 0.95f,
            zBias = -0.34f,
            baseHue = Color(0xFFE0698F),
            deepHue = Color(0xFFB93E67),
            explode = Vec3(0.55f, 0.25f, -0.75f),
        )
        buildPetal(
            out = faces,
            yaw = 0f,
            tilt = 0.26f,
            length = 1.92f,
            width = 0.92f,
            zBias = -0.52f,
            baseHue = Color(0xFFCC547B),
            deepHue = Color(0xFFA8345B),
            explode = Vec3(0f, 0.35f, -0.95f),
        )

        // 4. Stamens (4 golden curved Filaments + bilobed Anthers)
        buildStamen(faces, side = -1f, spread = 0.85f, height = 1.48f, z = 0.08f, explode = Vec3(-0.62f, 0.28f, 0.22f))
        buildStamen(faces, side = 1f, spread = 0.85f, height = 1.48f, z = 0.08f, explode = Vec3(0.62f, 0.28f, 0.22f))
        buildStamen(faces, side = -1f, spread = 0.52f, height = 1.66f, z = -0.06f, explode = Vec3(-0.36f, 0.38f, -0.18f))
        buildStamen(faces, side = 1f, spread = 0.52f, height = 1.66f, z = -0.06f, explode = Vec3(0.36f, 0.38f, -0.18f))

        // 5. Pistil / Carpel (Ovary cutaway + hollow chamber + Style + lobed Stigma)
        buildPistilAndOvaryCutaway(faces)

        // 6. Interior Ovules (6 pale-sage ovoid ovules inside cutaway chamber)
        buildOvules(faces)

        // Anchored 3D callout pins matching the reference diagram layout
        val pins = listOf(
            FlowerPinAnchor(
                partId = FlowerPartId.PISTIL,
                position = Vec3(0f, 1.32f, 0.16f),
                explodeOffset = Vec3(0f, 0.22f, 0f),
                labelOffsetDp = Offset(-168f, -44f),
            ),
            FlowerPinAnchor(
                partId = FlowerPartId.STAMEN,
                position = Vec3(0.54f, 1.04f, 0.14f),
                explodeOffset = Vec3(0.36f, 0.38f, -0.18f),
                labelOffsetDp = Offset(112f, -48f),
            ),
            FlowerPinAnchor(
                partId = FlowerPartId.PETAL,
                position = Vec3(1.56f, 0.32f, 0.12f),
                explodeOffset = Vec3(1.05f, 0.12f, 0.12f),
                labelOffsetDp = Offset(118f, -12f),
            ),
            FlowerPinAnchor(
                partId = FlowerPartId.SEPAL,
                position = Vec3(-1.12f, -0.62f, 0.12f),
                explodeOffset = Vec3(-0.75f, -0.35f, 0.1f),
                labelOffsetDp = Offset(-136f, 34f),
            ),
            FlowerPinAnchor(
                partId = FlowerPartId.OVARY,
                position = Vec3(0.24f, -0.38f, 0.22f),
                explodeOffset = Vec3(0f, 0f, 0.56f),
                labelOffsetDp = Offset(122f, 44f),
            ),
            FlowerPinAnchor(
                partId = FlowerPartId.RECEPTACLE,
                position = Vec3(0f, -1.12f, 0.16f),
                explodeOffset = Vec3(0f, -0.78f, 0f),
                labelOffsetDp = Offset(102f, 52f),
            ),
        )

        return FlowerSceneData(faces = faces, pins = pins)
    }

    private fun buildReceptacleAndPedicel(out: MutableList<FlowerFace>) {
        val rings = listOf(
            -1.92f to 0.14f,
            -1.45f to 0.18f,
            -1.15f to 0.36f,
            -0.95f to 0.54f,
        )
        val segs = 12
        val explode = Vec3(0f, -0.78f, 0f)
        for (r in 0 until rings.lastIndex) {
            val (y0, rad0) = rings[r]
            val (y1, rad1) = rings[r + 1]
            for (s in 0 until segs) {
                val a0 = (s.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((s + 1).toFloat() / segs) * 2f * PI.toFloat()
                val p00 = Vec3(cos(a0) * rad0, y0, sin(a0) * rad0)
                val p10 = Vec3(cos(a1) * rad0, y0, sin(a1) * rad0)
                val p11 = Vec3(cos(a1) * rad1, y1, sin(a1) * rad1)
                val p01 = Vec3(cos(a0) * rad1, y1, sin(a0) * rad1)
                val shadeColor = if (r >= 2) Color(0xFFA9C968) else Color(0xFF88AA4E)
                out += FlowerFace(listOf(p00, p10, p11, p01), shadeColor, FlowerPartId.RECEPTACLE, explode)
            }
        }
        // Top receptacle rim cap
        val topPts = (0 until segs).map { s ->
            val a = (s.toFloat() / segs) * 2f * PI.toFloat()
            Vec3(cos(a) * 0.54f, -0.95f, sin(a) * 0.54f)
        }
        out += FlowerFace(topPts, Color(0xFFC2DC82), FlowerPartId.RECEPTACLE, explode)
    }

    private fun buildSepal(
        out: MutableList<FlowerFace>,
        side: Float,
        angleY: Float,
        length: Float,
        droop: Float,
        explode: Vec3,
    ) {
        val segs = 5
        val baseX = side * 0.34f
        val baseY = -0.92f
        val cosA = cos(angleY)
        val sinA = sin(angleY)

        fun rot(localX: Float, y: Float, localZ: Float): Vec3 = Vec3(
            x = localX * cosA - localZ * sinA,
            y = y,
            z = localX * sinA + localZ * cosA,
        )

        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val w0 = 0.28f * (1f - t0 * t0 * 0.92f)
            val w1 = 0.28f * (1f - t1 * t1 * 0.92f)
            val x0 = baseX + side * (length * t0)
            val x1 = baseX + side * (length * t1)
            val y0 = baseY + sin(t0 * PI.toFloat()) * 0.28f - t0 * droop
            val y1 = baseY + sin(t1 * PI.toFloat()) * 0.28f - t1 * droop
            val zOff0 = -0.04f + t0 * 0.08f
            val zOff1 = -0.04f + t1 * 0.08f

            val color = if (i < 2) Color(0xFF538534) else Color(0xFF6DA846)
            out += FlowerFace(
                vertices = listOf(
                    rot(x0, y0 - w0 * 0.55f, zOff0 + w0),
                    rot(x1, y1 - w1 * 0.55f, zOff1 + w1),
                    rot(x1, y1 + w1 * 0.45f, zOff1 - w1 * 0.4f),
                    rot(x0, y0 + w0 * 0.45f, zOff0 - w0 * 0.4f),
                ),
                baseColor = color,
                partId = FlowerPartId.SEPAL,
                explodeOffset = explode,
            )
        }
    }

    private fun buildPetal(
        out: MutableList<FlowerFace>,
        yaw: Float,
        tilt: Float,
        length: Float,
        width: Float,
        zBias: Float,
        baseHue: Color,
        deepHue: Color,
        explode: Vec3,
    ) {
        val rows = 6
        val cols = 4
        val grid = Array(rows + 1) { r ->
            val v = r.toFloat() / rows
            val profile = sin(v * PI.toFloat() * 0.88f) * (0.45f + 0.72f * v)
            val dist = 0.22f + length * v
            Array(cols + 1) { c ->
                val u = (c.toFloat() / cols) * 2f - 1f
                val ruffle = sin(u * PI.toFloat() * 1.5f) * 0.09f * v
                val cup = (1f - u * u) * 0.16f * sin(v * PI.toFloat())
                // Build upright petal curve then tilt outward and yaw
                val px = u * width * profile
                val py = dist * cos(tilt) - cup * sin(tilt) + ruffle
                val pz = -dist * sin(tilt) * 0.65f - cup * cos(tilt) + zBias
                val cosY = cos(yaw)
                val sinY = sin(yaw)
                Vec3(
                    x = px * cosY + (dist * sin(tilt)) * sinY * 0.85f,
                    y = -0.82f + py * 1.05f,
                    z = pz * cosY - px * sinY * 0.4f,
                )
            }
        }

        for (r in 0 until rows) {
            val shade = if (r < 2) deepHue else if (r < 4) baseHue else baseHue.copy(
                red = (baseHue.red + 0.06f).coerceAtMost(1f),
                green = (baseHue.green + 0.06f).coerceAtMost(1f),
                blue = (baseHue.blue + 0.06f).coerceAtMost(1f),
            )
            for (c in 0 until cols) {
                val p00 = grid[r][c]
                val p10 = grid[r][c + 1]
                val p11 = grid[r + 1][c + 1]
                val p01 = grid[r + 1][c]
                val vein = if (r >= 1) {
                    Pair(
                        Vec3((p00.x + p10.x) * 0.5f, (p00.y + p10.y) * 0.5f, (p00.z + p10.z) * 0.5f),
                        Vec3((p01.x + p11.x) * 0.5f, (p01.y + p11.y) * 0.5f, (p01.z + p11.z) * 0.5f),
                    )
                } else null
                out += FlowerFace(
                    vertices = listOf(p00, p10, p11, p01),
                    baseColor = shade,
                    partId = FlowerPartId.PETAL,
                    explodeOffset = explode,
                    veinPair = vein,
                )
            }
        }
    }

    private fun buildStamen(
        out: MutableList<FlowerFace>,
        side: Float,
        spread: Float,
        height: Float,
        z: Float,
        explode: Vec3,
    ) {
        val segs = 7
        val pts = (0..segs).map { i ->
            val t = i.toFloat() / segs
            Vec3(
                x = side * (0.28f + spread * t * t * 0.85f + 0.14f * sin(t * PI.toFloat())),
                y = -0.82f + height * t,
                z = z + sin(t * PI.toFloat()) * 0.14f,
            )
        }
        // Slender golden filament ribbon
        for (i in 0 until segs) {
            val a = pts[i]
            val b = pts[i + 1]
            val thick = 0.042f * (1f - i * 0.06f)
            out += FlowerFace(
                vertices = listOf(
                    Vec3(a.x - thick, a.y, a.z),
                    Vec3(a.x + thick, a.y, a.z + 0.02f),
                    Vec3(b.x + thick, b.y, b.z + 0.02f),
                    Vec3(b.x - thick, b.y, b.z),
                ),
                baseColor = Color(0xFFD5A632),
                partId = FlowerPartId.STAMEN,
                explodeOffset = explode,
            )
        }
        // Bilobed golden anther sac at tip
        val tip = pts.last()
        addOvoid(
            out = out,
            center = Vec3(tip.x - side * 0.06f, tip.y + 0.12f, tip.z + 0.03f),
            rx = 0.11f,
            ry = 0.23f,
            rz = 0.09f,
            color = Color(0xFFF2C94C),
            partId = FlowerPartId.STAMEN,
            explode = explode,
            tiltZ = -side * 0.35f,
        )
        addOvoid(
            out = out,
            center = Vec3(tip.x + side * 0.06f, tip.y + 0.1f, tip.z - 0.03f),
            rx = 0.1f,
            ry = 0.21f,
            rz = 0.09f,
            color = Color(0xFFD9A021),
            partId = FlowerPartId.STAMEN,
            explode = explode,
            tiltZ = -side * 0.35f,
        )
    }

    private fun buildPistilAndOvaryCutaway(out: MutableList<FlowerFace>) {
        // Back hemisphere of green ovary flask so cutaway clearly exposes interior ovules!
        val ovaryRings = listOf(
            -0.95f to 0.24f,
            -0.80f to 0.44f,
            -0.48f to 0.52f,
            -0.15f to 0.44f,
            0.16f to 0.23f,
            0.40f to 0.15f,
        )
        val halfSegs = 8
        val explode = Vec3(0f, 0.1f, 0f)
        for (r in 0 until ovaryRings.lastIndex) {
            val (y0, rad0) = ovaryRings[r]
            val (y1, rad1) = ovaryRings[r + 1]
            for (s in 0 until halfSegs) {
                // Back arc from PI to 2*PI (z <= 0)
                val a0 = PI.toFloat() + (s.toFloat() / halfSegs) * PI.toFloat()
                val a1 = PI.toFloat() + ((s + 1).toFloat() / halfSegs) * PI.toFloat()
                val outer00 = Vec3(cos(a0) * rad0, y0, sin(a0) * rad0)
                val outer10 = Vec3(cos(a1) * rad0, y0, sin(a1) * rad0)
                val outer11 = Vec3(cos(a1) * rad1, y1, sin(a1) * rad1)
                val outer01 = Vec3(cos(a0) * rad1, y1, sin(a0) * rad1)
                out += FlowerFace(
                    listOf(outer00, outer10, outer11, outer01),
                    Color(0xFF9EBF5F),
                    FlowerPartId.PISTIL,
                    explode,
                )
            }
            // Cutaway inner chamber wall (bright rim + dark interior backing)
            val iw0 = rad0 * 0.78f
            val iw1 = rad1 * 0.78f
            out += FlowerFace(
                listOf(
                    Vec3(-iw0, y0, -0.02f),
                    Vec3(iw0, y0, -0.02f),
                    Vec3(iw1, y1, -0.02f),
                    Vec3(-iw1, y1, -0.02f),
                ),
                Color(0xFF475F27),
                FlowerPartId.OVARY,
                explode,
            )
            // Left and right cutaway wall thickness bevels
            out += FlowerFace(
                listOf(
                    Vec3(-rad0, y0, 0.04f),
                    Vec3(-iw0, y0, 0.04f),
                    Vec3(-iw1, y1, 0.04f),
                    Vec3(-rad1, y1, 0.04f),
                ),
                Color(0xFFC4DF88),
                FlowerPartId.OVARY,
                explode,
            )
            out += FlowerFace(
                listOf(
                    Vec3(iw0, y0, 0.04f),
                    Vec3(rad0, y0, 0.04f),
                    Vec3(rad1, y1, 0.04f),
                    Vec3(iw1, y1, 0.04f),
                ),
                Color(0xFFC4DF88),
                FlowerPartId.OVARY,
                explode,
            )
        }

        // Slender vertical Style column
        val styleRings = listOf(0.40f to 0.14f, 0.92f to 0.10f, 1.38f to 0.11f, 1.56f to 0.22f)
        val segs = 10
        val styleExplode = Vec3(0f, 0.22f, 0f)
        for (r in 0 until styleRings.lastIndex) {
            val (y0, rad0) = styleRings[r]
            val (y1, rad1) = styleRings[r + 1]
            for (s in 0 until segs) {
                val a0 = (s.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((s + 1).toFloat() / segs) * 2f * PI.toFloat()
                out += FlowerFace(
                    listOf(
                        Vec3(cos(a0) * rad0, y0, sin(a0) * rad0),
                        Vec3(cos(a1) * rad0, y0, sin(a1) * rad0),
                        Vec3(cos(a1) * rad1, y1, sin(a1) * rad1),
                        Vec3(cos(a0) * rad1, y1, sin(a0) * rad1),
                    ),
                    Color(0xFFB4D174),
                    FlowerPartId.PISTIL,
                    styleExplode,
                )
            }
        }
        // 3-lobed sticky Stigma crown
        listOf(-0.18f, 0f, 0.18f).forEachIndexed { idx, x ->
            addOvoid(
                out = out,
                center = Vec3(x, 1.62f + if (idx == 1) 0.05f else 0f, if (idx == 1) 0.05f else -0.02f),
                rx = 0.13f,
                ry = 0.10f,
                rz = 0.11f,
                color = Color(0xFFD0E790),
                partId = FlowerPartId.PISTIL,
                explode = styleExplode,
            )
        }
    }

    private fun buildOvules(out: MutableList<FlowerFace>) {
        val explode = Vec3(0f, 0f, 0.56f)
        // Central placenta column inside ovary cutaway
        out += FlowerFace(
            listOf(
                Vec3(-0.045f, -0.78f, 0.02f),
                Vec3(0.045f, -0.78f, 0.02f),
                Vec3(0.045f, -0.02f, 0.02f),
                Vec3(-0.045f, -0.02f, 0.02f),
            ),
            Color(0xFF9CB85C),
            FlowerPartId.OVARY,
            explode,
        )
        val rowsY = listOf(-0.66f, -0.44f, -0.22f)
        rowsY.forEach { y ->
            listOf(-1f, 1f).forEach { side ->
                // Funiculus stalk connecting placenta to ovule
                out += FlowerFace(
                    listOf(
                        Vec3(0f, y - 0.02f, 0.05f),
                        Vec3(side * 0.14f, y - 0.02f, 0.07f),
                        Vec3(side * 0.14f, y + 0.02f, 0.07f),
                        Vec3(0f, y + 0.02f, 0.05f),
                    ),
                    Color(0xFFA7C26B),
                    FlowerPartId.OVARY,
                    explode,
                )
                addOvoid(
                    out = out,
                    center = Vec3(side * 0.19f, y, 0.09f),
                    rx = 0.12f,
                    ry = 0.085f,
                    rz = 0.095f,
                    color = Color(0xFFDDEBB2),
                    partId = FlowerPartId.OVARY,
                    explode = explode,
                )
            }
        }
    }

    private fun addOvoid(
        out: MutableList<FlowerFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        partId: FlowerPartId,
        explode: Vec3,
        tiltZ: Float = 0f,
    ) {
        val latSteps = 4
        val lonSteps = 8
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
                out += FlowerFace(
                    vertices = listOf(pt(lat0, lon0), pt(lat0, lon1), pt(lat1, lon1), pt(lat1, lon0)),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                )
            }
        }
    }
}

private data class ProjectedFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
    val vein: Pair<Offset, Offset>?,
    val partId: FlowerPartId,
)

/**
 * Interactive 3D cutaway viewport for Angiosperm Flower Anatomy (`bio3d-flower-01`).
 * Supports orbit swipe, pinch-zoom, explode-layers slider, wireframe mode, and tap-to-inspect pins.
 */
@Composable
fun Flower3DViewport(
    sceneData: FlowerSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: FlowerPartId?,
    onSelectPart: (FlowerPartId?) -> Unit,
    onOrbitCamera: (Float, Float) -> Unit,
    onZoomCamera: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var showAllLabels by remember { mutableStateOf(true) }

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
                detectTapGestures {
                    onSelectPart(null)
                    showAllLabels = true
                }
            }
            .testTag("flower_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cx = widthPx / 2f
        val cy = heightPx * 0.50f
        val unit = (minOf(widthPx, heightPx) * 0.21f) * camera.zoomScale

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

        fun project(v: Vec3): Pair<Offset, Float> {
            val r = rotateVec(v)
            val perspective = 7.2f / (7.2f + r.z * 0.65f)
            return Offset(
                x = cx + r.x * unit * perspective,
                y = cy - r.y * unit * perspective,
            ) to r.z
        }

        val lightDir = Vec3(0.45f, 0.72f, 0.85f).normalized()
        val explodedPins = sceneData.pins.map { pin ->
            val world = pin.position + pin.explodeOffset * explodeFraction
            val (screenPt, _) = project(world)
            pin to screenPt
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle radial botanical studio backdrop matching the obsidian mockup
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF14212C),
                        ObsidianVoid,
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.72f,
                )
            )

            // Perspective radial floor grid disk
            drawCircularFloorGrid(
                radius = 2.65f,
                y = -1.94f - explodeFraction * 0.4f,
                project = { p -> project(p).first },
            )

            // Transform, light, and painter-sort all 3D faces
            val projectedFaces = ArrayList<ProjectedFace>(sceneData.faces.size)
            for (face in sceneData.faces) {
                val shift = face.explodeOffset * explodeFraction
                val worldVerts = face.vertices.map { it + shift }
                val rotVerts = worldVerts.map { rotateVec(it) }
                val avgDepth = rotVerts.map { it.z }.average().toFloat()

                val e1 = worldVerts[1] - worldVerts[0]
                val e2 = worldVerts[2] - worldVerts[0]
                val normal = rotateVec(e1.cross(e2).normalized())
                val diffuse = kotlin.math.abs(normal.dot(lightDir)).coerceIn(0f, 1f)
                val shadeFactor = 0.56f + 0.52f * diffuse

                val isSelected = selectedPart == face.partId
                val dimOthers = selectedPart != null && !isSelected
                val base = face.baseColor
                val lit = Color(
                    red = (base.red * shadeFactor + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                    green = (base.green * shadeFactor + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                    blue = (base.blue * shadeFactor + if (isSelected) 0.12f else 0f).coerceIn(0f, 1f),
                    alpha = when {
                        wireframeMode -> if (isSelected) 0.24f else 0.08f
                        dimOthers -> 0.36f
                        else -> 0.98f
                    },
                )

                val stroke = when {
                    wireframeMode -> face.partId.wireColor.copy(alpha = if (dimOthers) 0.3f else 0.88f)
                    isSelected -> BioTeal.copy(alpha = 0.95f)
                    else -> base.copy(alpha = 0.38f)
                }

                val pts = worldVerts.map { project(it).first }
                val veinPts = face.veinPair?.let { (v0, v1) ->
                    project(v0 + shift).first to project(v1 + shift).first
                }
                projectedFaces += ProjectedFace(pts, avgDepth, lit, stroke, veinPts, face.partId)
            }

            // Draw back-to-front (largest depth first)
            projectedFaces.sortByDescending { it.depth }
            val strokeStyle = Stroke(
                width = if (wireframeMode) 1.25.dp.toPx() else 0.7.dp.toPx(),
                join = StrokeJoin.Round,
            )
            for (pf in projectedFaces) {
                val path = Path().apply {
                    moveTo(pf.points[0].x, pf.points[0].y)
                    for (i in 1 until pf.points.size) {
                        lineTo(pf.points[i].x, pf.points[i].y)
                    }
                    close()
                }
                drawPath(path = path, color = pf.fillColor, style = Fill)
                drawPath(path = path, color = pf.strokeColor, style = strokeStyle)

                if (!wireframeMode && pf.vein != null && (selectedPart == null || selectedPart == pf.partId)) {
                    drawLine(
                        color = Color(0xFFFFD6E4).copy(alpha = 0.22f),
                        start = pf.vein.first,
                        end = pf.vein.second,
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Draw thin callout leader lines connecting each 3D anchor dot to its pill
            val compactMode = widthPx < with(density) { 560.dp.toPx() }
            if (!compactMode) {
                explodedPins.forEach { (pin, anchorPt) ->
                    val targetX = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                        .coerceIn(with(density) { 96.dp.toPx() }, widthPx - with(density) { 96.dp.toPx() })
                    val targetY = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                        .coerceIn(with(density) { 78.dp.toPx() }, heightPx - with(density) { 108.dp.toPx() })
                    val active = selectedPart == pin.partId
                    drawLine(
                        color = if (active) BioTeal else IceWhite.copy(alpha = 0.55f),
                        start = anchorPt,
                        end = Offset(targetX, targetY),
                        strokeWidth = if (active) 1.8.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Interactive tap-to-inspect pins projected at real 3D coordinates
        val compactMode = maxWidth < 560.dp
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
                    .testTag("flower_pin_${pin.partId.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 16.dp else 11.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioTeal else IceWhite.copy(alpha = 0.92f))
                        .border(
                            width = 2.dp,
                            color = if (isSelected) ObsidianVoid else pin.partId.wireColor,
                            shape = CircleShape,
                        )
                )
            }

            // Floating descriptive callout badges on wider tablet/landscape layouts
            if (!compactMode && showAllLabels) {
                val tx = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                    .coerceIn(with(density) { 92.dp.toPx() }, widthPx - with(density) { 92.dp.toPx() })
                val ty = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                    .coerceIn(with(density) { 78.dp.toPx() }, heightPx - with(density) { 108.dp.toPx() })

                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (tx - with(density) { 76.dp.toPx() }).roundToInt(),
                                (ty - with(density) { 22.dp.toPx() }).roundToInt(),
                            )
                        }
                        .widthIn(min = 128.dp, max = 186.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) {
                            onSelectPart(if (isSelected) null else pin.partId)
                        }
                        .testTag("flower_callout_${pin.partId.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) BioTealContainer.copy(alpha = 0.95f) else ObsidianSurface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) BioTeal else ObsidianOutline,
                    ),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = pin.partId.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) BioTeal else IceWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            text = pin.partId.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateLight.copy(alpha = 0.9f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Focused description card when any part pin is tapped (great on both phone & tablet!)
        if (selectedPart != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 78.dp)
                    .widthIn(max = 520.dp)
                    .testTag("flower_part_detail_card"),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBase.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, BioTeal.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(selectedPart.wireColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${selectedPart.title} — ${selectedPart.subtitle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = BioTeal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = selectedPart.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCircularFloorGrid(
    radius: Float,
    y: Float,
    project: (Vec3) -> Offset,
) {
    val gridColor = BioCyan.copy(alpha = 0.14f)
    val rimColor = BioTeal.copy(alpha = 0.22f)
    val segs = 32
    val rimPts = (0..segs).map { i ->
        val a = (i.toFloat() / segs) * 2f * PI.toFloat()
        project(Vec3(cos(a) * radius, y, sin(a) * radius))
    }
    for (i in 0 until segs) {
        drawLine(rimColor, rimPts[i], rimPts[i + 1], strokeWidth = 1.dp.toPx())
    }
    // Concentric rings
    listOf(0.35f, 0.68f).forEach { f ->
        val rr = radius * f
        val ring = (0..segs).map { i ->
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            project(Vec3(cos(a) * rr, y, sin(a) * rr))
        }
        for (i in 0 until segs) {
            drawLine(gridColor, ring[i], ring[i + 1], strokeWidth = 0.8.dp.toPx())
        }
    }
    // Radial spokes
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
