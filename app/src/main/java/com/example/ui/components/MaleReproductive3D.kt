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
 * Class 12 NCERT human male reproductive anatomy structures with exact function descriptions.
 */
enum class MaleReproPartId(
    val title: String,
    val shortLabel: String,
    val ncertFunction: String,
    val wireColor: Color,
) {
    TESTIS(
        title = "Testis",
        shortLabel = "Primary sex organ",
        ncertFunction = "Primary sex organ producing sperm & testosterone.",
        wireColor = Color(0xFFF3D7CE),
    ),
    SCROTUM(
        title = "Scrotum",
        shortLabel = "2–2.5°C lower temp",
        ncertFunction = "Maintains 2-2.5°C lower temperature for spermatogenesis.",
        wireColor = Color(0xFFC99B78),
    ),
    EPIDIDYMIS(
        title = "Epididymis",
        shortLabel = "Sperm storage & maturation",
        ncertFunction = "Sperm storage and maturation.",
        wireColor = Color(0xFFF2C94C),
    ),
    VAS_DEFERENS(
        title = "Vas Deferens",
        shortLabel = "Transport duct looping bladder",
        ncertFunction = "Duct transporting sperm from epididymis to ejaculatory duct.",
        wireColor = Color(0xFFE879B8),
    ),
    SEMINAL_VESICLE(
        title = "Seminal Vesicle",
        shortLabel = "Fructose-rich alkaline fluid",
        ncertFunction = "Secretes alkaline fluid rich in fructose (nourishment).",
        wireColor = Color(0xFFF5B841),
    ),
    PROSTATE(
        title = "Prostate Gland",
        shortLabel = "Milky nourishing fluid",
        ncertFunction = "Secretes milky fluid for sperm motility & viability.",
        wireColor = Color(0xFFA78BFA),
    ),
    BULBOURETHRAL(
        title = "Bulbourethral Gland",
        shortLabel = "Alkaline mucus lubrication",
        ncertFunction = "Secretes alkaline mucus for urethra lubrication.",
        wireColor = Color(0xFF38BDF8),
    ),
    URETHRA_PENIS(
        title = "Urethra & Penis",
        shortLabel = "Common urogenital pathway",
        ncertFunction = "Common passage for urine and semen; copulatory organ.",
        wireColor = Color(0xFFE58C8A),
    ),
    URINARY_BLADDER(
        title = "Urinary Bladder",
        shortLabel = "Landmark reference",
        ncertFunction = "Landmark reference organ storing urine superior to the prostate gland and anterior to the seminal vesicles.",
        wireColor = Color(0xFF7DAE8A),
    ),
}

data class ReproFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: MaleReproPartId?, // null = translucent pelvic context shell
    val explodeOffset: Vec3,
    val isBackdrop: Boolean = false,
)

data class ReproPinAnchor(
    val partId: MaleReproPartId,
    val position: Vec3,
    val explodeOffset: Vec3,
    val labelOffsetDp: Offset,
)

/**
 * Self-contained disposable scene package registered with MemoryManager.
 * Explicit disposal clears all face/pin lists and marks every attached resource disposed.
 */
class MaleReproSceneData(
    faces: List<ReproFace>,
    pins: List<ReproPinAnchor>,
) {
    private var _faces: MutableList<ReproFace>? = faces.toMutableList()
    private var _pins: MutableList<ReproPinAnchor>? = pins.toMutableList()

    val faces: List<ReproFace> get() = _faces.orEmpty()
    val pins: List<ReproPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = MaleReproPartId.entries.map { part ->
            ReproDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            ReproDisposable("mat_bladder_sage") { disposeAll() },
            ReproDisposable("mat_vas_magenta") { disposeAll() },
            ReproDisposable("mat_seminal_amber") { disposeAll() },
            ReproDisposable("mat_prostate_violet") { disposeAll() },
            ReproDisposable("mat_bulbo_cyan") { disposeAll() },
            ReproDisposable("mat_scrotum_dermal") { disposeAll() },
            ReproDisposable("mat_penis_erectile") { disposeAll() },
        )
        val textures = listOf(
            ReproDisposable("tex_sagittal_cross_section") { disposeAll() },
            ReproDisposable("tex_pelvic_context_mask") { disposeAll() },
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

private class ReproDisposable(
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
 * Builds the procedural 3D sagittal cross-section of the Human Male Reproductive System.
 * Coordinates use anterior = -X, posterior = +X, superior = +Y, inferior = -Y.
 */
object MaleReproBuilder {

    fun build(): MaleReproSceneData {
        val faces = mutableListOf<ReproFace>()

        // 0. Subtle pelvic sagittal backdrop reference (posterior rectum curve & anterior contour)
        buildPelvicContext(faces)

        // 1. Urinary Bladder (rounded hollow cutaway sac superior to prostate)
        buildUrinaryBladder(faces)

        // 2. Prostate Gland (walnut-sized violet-lavender organ beneath bladder neck)
        addOvoid(
            out = faces,
            center = Vec3(0.18f, -0.02f, 0f),
            rx = 0.28f,
            ry = 0.25f,
            rz = 0.24f,
            color = Color(0xFF8C72C9),
            partId = MaleReproPartId.PROSTATE,
            explode = Vec3(0.55f, 0.05f, 0.1f),
        )

        // 3. Seminal Vesicle (lobed golden gland behind posterior-inferior bladder)
        val seminalExplode = Vec3(0.95f, 0.42f, 0.08f)
        listOf(
            Vec3(0.58f, 0.18f, 0.04f) to 0.09f,
            Vec3(0.68f, 0.30f, 0.05f) to 0.11f,
            Vec3(0.76f, 0.44f, 0.04f) to 0.10f,
            Vec3(0.84f, 0.56f, 0.02f) to 0.085f,
        ).forEach { (pos, rad) ->
            addOvoid(
                out = faces,
                center = pos,
                rx = rad * 1.15f,
                ry = rad * 0.9f,
                rz = rad,
                color = Color(0xFFF2B63D),
                partId = MaleReproPartId.SEMINAL_VESICLE,
                explode = seminalExplode,
                tiltZ = 0.45f,
            )
        }
        // Duct linking seminal vesicle into prostate ejaculatory zone
        buildTube(
            out = faces,
            points = listOf(Vec3(0.56f, 0.14f, 0.02f), Vec3(0.36f, 0.05f, 0.02f), Vec3(0.18f, -0.02f, 0.02f)),
            radius = 0.032f,
            color = Color(0xFFD99A26),
            partId = MaleReproPartId.SEMINAL_VESICLE,
            explode = seminalExplode,
        )

        // 4. Bulbourethral (Cowper's) Gland (pea-sized cyan-teal gland inferior-posterior to prostate)
        addOvoid(
            out = faces,
            center = Vec3(0.30f, -0.34f, 0.04f),
            rx = 0.085f,
            ry = 0.07f,
            rz = 0.075f,
            color = Color(0xFF2CB5E8),
            partId = MaleReproPartId.BULBOURETHRAL,
            explode = Vec3(0.82f, -0.25f, 0.2f),
        )
        buildTube(
            out = faces,
            points = listOf(Vec3(0.28f, -0.34f, 0.04f), Vec3(0.08f, -0.36f, 0.04f)),
            radius = 0.02f,
            color = Color(0xFF4FD1F5),
            partId = MaleReproPartId.BULBOURETHRAL,
            explode = Vec3(0.82f, -0.25f, 0.2f),
        )

        // 5. Scrotum (cutaway pouch cradling the testis)
        buildScrotumPouch(faces)

        // 6. Testis (primary ovoid sex organ inside scrotum)
        addOvoid(
            out = faces,
            center = Vec3(-0.34f, -1.16f, 0.06f),
            rx = 0.22f,
            ry = 0.28f,
            rz = 0.19f,
            color = Color(0xFFEBD2CB),
            partId = MaleReproPartId.TESTIS,
            explode = Vec3(-0.45f, -0.58f, 0.16f),
            tiltZ = -0.15f,
        )

        // 7. Epididymis (golden comma-shaped cap over superior-posterior testis)
        buildTube(
            out = faces,
            points = listOf(
                Vec3(-0.52f, -1.04f, 0.12f),
                Vec3(-0.38f, -0.84f, 0.13f),
                Vec3(-0.18f, -0.88f, 0.12f),
                Vec3(-0.12f, -1.08f, 0.10f),
                Vec3(-0.16f, -1.30f, 0.08f),
            ),
            radius = 0.072f,
            color = Color(0xFFEAB941),
            partId = MaleReproPartId.EPIDIDYMIS,
            explode = Vec3(-0.28f, -0.32f, 0.42f),
        )

        // 8. Vas Deferens (distinct rose-magenta tube looping up and over the urinary bladder)
        buildTube(
            out = faces,
            points = listOf(
                Vec3(-0.16f, -1.26f, 0.08f),
                Vec3(-0.22f, -0.82f, 0.14f),
                Vec3(-0.38f, -0.25f, 0.18f),
                Vec3(-0.48f, 0.42f, 0.20f),
                Vec3(-0.34f, 0.88f, 0.18f),
                Vec3(0.08f, 1.06f, 0.14f),
                Vec3(0.52f, 0.90f, 0.10f),
                Vec3(0.68f, 0.56f, 0.06f),
                Vec3(0.52f, 0.18f, 0.04f),
                Vec3(0.26f, 0.04f, 0.02f),
            ),
            radius = 0.045f,
            color = Color(0xFFD964A4),
            partId = MaleReproPartId.VAS_DEFERENS,
            explode = Vec3(0.25f, 0.65f, 0.35f),
        )

        // 9. Penis (erectile tissue cutaway) & continuous Urethra common pathway
        buildPenisAndUrethra(faces)

        // Interactive floating pin anchors matching the reference screenshot callout spacing
        val pins = listOf(
            ReproPinAnchor(
                partId = MaleReproPartId.URINARY_BLADDER,
                position = Vec3(0.08f, 0.62f, 0.12f),
                explodeOffset = Vec3(0.0f, 0.55f, -0.1f),
                labelOffsetDp = Offset(-152f, -26f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.VAS_DEFERENS,
                position = Vec3(0.52f, 0.90f, 0.12f),
                explodeOffset = Vec3(0.25f, 0.65f, 0.35f),
                labelOffsetDp = Offset(116f, -34f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.SEMINAL_VESICLE,
                position = Vec3(0.76f, 0.44f, 0.08f),
                explodeOffset = Vec3(0.95f, 0.42f, 0.08f),
                labelOffsetDp = Offset(116f, -8f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.PROSTATE,
                position = Vec3(0.32f, -0.02f, 0.22f),
                explodeOffset = Vec3(0.55f, 0.05f, 0.1f),
                labelOffsetDp = Offset(132f, 8f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.BULBOURETHRAL,
                position = Vec3(0.30f, -0.34f, 0.10f),
                explodeOffset = Vec3(0.82f, -0.25f, 0.2f),
                labelOffsetDp = Offset(126f, 26f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.URETHRA_PENIS,
                position = Vec3(-0.34f, -0.44f, 0.12f),
                explodeOffset = Vec3(-0.72f, -0.22f, 0.12f),
                labelOffsetDp = Offset(132f, 66f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.EPIDIDYMIS,
                position = Vec3(-0.32f, -0.88f, 0.16f),
                explodeOffset = Vec3(-0.28f, -0.32f, 0.42f),
                labelOffsetDp = Offset(-152f, -18f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.SCROTUM,
                position = Vec3(-0.62f, -1.16f, 0.08f),
                explodeOffset = Vec3(-0.55f, -0.85f, -0.05f),
                labelOffsetDp = Offset(-144f, 8f),
            ),
            ReproPinAnchor(
                partId = MaleReproPartId.TESTIS,
                position = Vec3(-0.34f, -1.24f, 0.20f),
                explodeOffset = Vec3(-0.45f, -0.58f, 0.16f),
                labelOffsetDp = Offset(-146f, 44f),
            ),
        )

        return MaleReproSceneData(faces = faces, pins = pins)
    }

    private fun buildPelvicContext(out: MutableList<ReproFace>) {
        // Posterior rectal column silhouette for anatomical orientation
        buildTube(
            out = out,
            points = listOf(
                Vec3(0.95f, 0.85f, -0.18f),
                Vec3(1.18f, 0.35f, -0.18f),
                Vec3(1.12f, -0.22f, -0.18f),
                Vec3(0.84f, -0.78f, -0.18f),
            ),
            radius = 0.20f,
            color = Color(0xFF334353),
            partId = null,
            explode = Vec3(0.5f, 0f, -0.45f),
            isBackdrop = true,
        )
        // Subtle anterior pubic symphysis pad landmark
        addOvoid(
            out = out,
            center = Vec3(-0.56f, 0.20f, -0.12f),
            rx = 0.11f,
            ry = 0.28f,
            rz = 0.10f,
            color = Color(0xFF4C6074),
            partId = null,
            explode = Vec3(-0.45f, 0.15f, -0.35f),
            tiltZ = -0.32f,
            isBackdrop = true,
        )
    }

    private fun buildUrinaryBladder(out: MutableList<ReproFace>) {
        val center = Vec3(0.08f, 0.56f, -0.02f)
        val explode = Vec3(0f, 0.55f, -0.1f)
        // Back hemisphere cutaway of sage-green muscular bladder wall
        val latSteps = 6
        val lonSteps = 8
        val rx = 0.48f
        val ry = 0.38f
        val rz = 0.38f

        fun pt(lat: Float, lon: Float, scale: Float): Vec3 = Vec3(
            x = center.x + cos(lat) * cos(lon) * rx * scale,
            y = center.y + sin(lat) * ry * scale,
            z = center.z + cos(lat) * sin(lon) * rz * scale,
        )

        for (i in 0 until latSteps) {
            val lat0 = -PI.toFloat() / 2f + (i.toFloat() / latSteps) * PI.toFloat()
            val lat1 = -PI.toFloat() / 2f + ((i + 1).toFloat() / latSteps) * PI.toFloat()
            for (j in 0 until lonSteps) {
                // Rear half PI..2*PI keeps cutaway front open
                val lon0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val lon1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += ReproFace(
                    vertices = listOf(pt(lat0, lon0, 1f), pt(lat0, lon1, 1f), pt(lat1, lon1, 1f), pt(lat1, lon0, 1f)),
                    baseColor = Color(0xFF83B28F),
                    partId = MaleReproPartId.URINARY_BLADDER,
                    explodeOffset = explode,
                )
                // Inner dark-sage mucosal cavity wall
                out += ReproFace(
                    vertices = listOf(pt(lat0, lon0, 0.78f), pt(lat0, lon1, 0.78f), pt(lat1, lon1, 0.78f), pt(lat1, lon0, 0.78f)),
                    baseColor = Color(0xFF476950),
                    partId = MaleReproPartId.URINARY_BLADDER,
                    explodeOffset = explode,
                )
            }
        }
        // Cutaway rim highlight ring
        val rimSegs = 18
        for (s in 0 until rimSegs) {
            val a0 = (s.toFloat() / rimSegs) * 2f * PI.toFloat()
            val a1 = ((s + 1).toFloat() / rimSegs) * 2f * PI.toFloat()
            out += ReproFace(
                vertices = listOf(
                    Vec3(center.x + cos(a0) * rx, center.y + sin(a0) * ry, 0.02f),
                    Vec3(center.x + cos(a1) * rx, center.y + sin(a1) * ry, 0.02f),
                    Vec3(center.x + cos(a1) * rx * 0.80f, center.y + sin(a1) * ry * 0.80f, 0.02f),
                    Vec3(center.x + cos(a0) * rx * 0.80f, center.y + sin(a0) * ry * 0.80f, 0.02f),
                ),
                baseColor = Color(0xFFA8CCA9),
                partId = MaleReproPartId.URINARY_BLADDER,
                explodeOffset = explode,
            )
        }
    }

    private fun buildScrotumPouch(out: MutableList<ReproFace>) {
        val center = Vec3(-0.34f, -1.16f, -0.02f)
        val explode = Vec3(-0.55f, -0.85f, -0.05f)
        val latSteps = 6
        val lonSteps = 8
        val rx = 0.34f
        val ry = 0.42f
        val rz = 0.30f

        fun pt(lat: Float, lon: Float): Vec3 = Vec3(
            x = center.x + cos(lat) * cos(lon) * rx,
            y = center.y + sin(lat) * ry,
            z = center.z + cos(lat) * sin(lon) * rz,
        )

        for (i in 0 until latSteps) {
            val lat0 = -PI.toFloat() / 2f + (i.toFloat() / latSteps) * PI.toFloat() * 0.85f
            val lat1 = -PI.toFloat() / 2f + ((i + 1).toFloat() / latSteps) * PI.toFloat() * 0.85f
            for (j in 0 until lonSteps) {
                // Rear half cutaway pouch
                val lon0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val lon1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += ReproFace(
                    vertices = listOf(pt(lat0, lon0), pt(lat0, lon1), pt(lat1, lon1), pt(lat1, lon0)),
                    baseColor = Color(0xFFB58665),
                    partId = MaleReproPartId.SCROTUM,
                    explodeOffset = explode,
                )
            }
        }
    }

    private fun buildPenisAndUrethra(out: MutableList<ReproFace>) {
        val explode = Vec3(-0.72f, -0.22f, 0.12f)
        val shaftPath = listOf(
            Vec3(0.02f, -0.34f, 0.0f),
            Vec3(-0.42f, -0.34f, 0.0f),
            Vec3(-0.82f, -0.44f, 0.0f),
            Vec3(-1.04f, -0.78f, 0.0f),
            Vec3(-1.00f, -1.16f, 0.0f),
        )
        // Outer erectile tissue shaft (coral/pinkish cutaway)
        buildTube(
            out = out,
            points = shaftPath,
            radius = 0.165f,
            color = Color(0xFFD67E7B),
            partId = MaleReproPartId.URETHRA_PENIS,
            explode = explode,
        )
        // Rounded glans tip
        addOvoid(
            out = out,
            center = Vec3(-0.99f, -1.24f, 0.0f),
            rx = 0.18f,
            ry = 0.14f,
            rz = 0.16f,
            color = Color(0xFFDF928E),
            partId = MaleReproPartId.URETHRA_PENIS,
            explode = explode,
        )
        // Inner continuous Urethra duct running from bladder neck -> prostate -> penis tip
        val urethraPath = listOf(
            Vec3(0.12f, 0.24f, 0.18f),
            Vec3(0.14f, -0.02f, 0.18f),
            Vec3(0.08f, -0.34f, 0.16f),
            Vec3(-0.42f, -0.34f, 0.16f),
            Vec3(-0.82f, -0.44f, 0.15f),
            Vec3(-1.04f, -0.78f, 0.14f),
            Vec3(-0.99f, -1.30f, 0.12f),
        )
        buildTube(
            out = out,
            points = urethraPath,
            radius = 0.036f,
            color = Color(0xFFF6C2B8),
            partId = MaleReproPartId.URETHRA_PENIS,
            explode = explode,
        )
    }

    private fun buildTube(
        out: MutableList<ReproFace>,
        points: List<Vec3>,
        radius: Float,
        color: Color,
        partId: MaleReproPartId?,
        explode: Vec3,
        segs: Int = 8,
        isBackdrop: Boolean = false,
    ) {
        if (points.size < 2) return
        val rings = points.mapIndexed { idx, p ->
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
                p + u * (cos(a) * radius) + v * (sin(a) * radius)
            }
        }
        for (i in 0 until rings.lastIndex) {
            val r0 = rings[i]
            val r1 = rings[i + 1]
            for (s in 0 until segs) {
                val n = (s + 1) % segs
                out += ReproFace(
                    vertices = listOf(r0[s], r0[n], r1[n], r1[s]),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                    isBackdrop = isBackdrop,
                )
            }
        }
    }

    private fun addOvoid(
        out: MutableList<ReproFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        partId: MaleReproPartId?,
        explode: Vec3,
        tiltZ: Float = 0f,
        isBackdrop: Boolean = false,
    ) {
        val latSteps = 5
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
                out += ReproFace(
                    vertices = listOf(pt(lat0, lon0), pt(lat0, lon1), pt(lat1, lon1), pt(lat1, lon0)),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                    isBackdrop = isBackdrop,
                )
            }
        }
    }
}

private data class ProjectedReproFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
)

/**
 * Interactive 3D sagittal viewport for the Human Male Reproductive System (`bio3d-male-repro`).
 */
@Composable
fun MaleRepro3DViewport(
    sceneData: MaleReproSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: MaleReproPartId?,
    onSelectPart: (MaleReproPartId?) -> Unit,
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
            .testTag("male_repro_3d_viewport"),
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

        val lightDir = Vec3(0.45f, 0.72f, 0.85f).normalized()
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
                    radius = size.minDimension * 0.74f,
                )
            )

            // Subtle floor reference grid
            drawReproFloorGrid(radius = 2.4f, y = -1.64f - explodeFraction * 0.45f, project = ::project)

            val projected = ArrayList<ProjectedReproFace>(sceneData.faces.size)
            for (face in sceneData.faces) {
                val shift = face.explodeOffset * explodeFraction
                val worldVerts = face.vertices.map { it + shift }
                val rotVerts = worldVerts.map { rotateVec(it) }
                val avgDepth = rotVerts.map { it.z }.average().toFloat()

                val e1 = worldVerts[1] - worldVerts[0]
                val e2 = worldVerts[2] - worldVerts[0]
                val normal = rotateVec(e1.cross(e2).normalized())
                val diffuse = abs(normal.dot(lightDir)).coerceIn(0f, 1f)
                val shade = 0.56f + 0.52f * diffuse

                val isSelected = selectedPart != null && face.partId == selectedPart
                val dimOthers = selectedPart != null && face.partId != selectedPart
                val base = face.baseColor

                val fillColor = when {
                    face.isBackdrop -> base.copy(alpha = if (wireframeMode) 0.08f else 0.34f)
                    wireframeMode -> base.copy(alpha = if (isSelected) 0.22f else 0.06f)
                    else -> Color(
                        red = (base.red * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        green = (base.green * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        blue = (base.blue * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        alpha = if (dimOthers) 0.34f else 0.96f,
                    )
                }

                val strokeColor = when {
                    face.isBackdrop -> Color(0xFF475C70).copy(alpha = if (wireframeMode) 0.3f else 0.18f)
                    wireframeMode -> (face.partId?.wireColor ?: BioTeal).copy(alpha = if (dimOthers) 0.28f else 0.88f)
                    isSelected -> BioTeal.copy(alpha = 0.95f)
                    else -> base.copy(alpha = 0.32f)
                }

                projected += ProjectedReproFace(worldVerts.map(::project), avgDepth, fillColor, strokeColor)
            }

            projected.sortByDescending { it.depth }
            val strokeStyle = Stroke(
                width = if (wireframeMode) 1.15.dp.toPx() else 0.65.dp.toPx(),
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

            // Leader lines connecting pins to floating labels on wide/tablet displays
            if (!compactMode) {
                explodedPins.forEach { (pin, anchorPt) ->
                    val tx = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                        .coerceIn(with(density) { 104.dp.toPx() }, widthPx - with(density) { 104.dp.toPx() })
                    val ty = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                        .coerceIn(with(density) { 96.dp.toPx() }, heightPx - with(density) { 116.dp.toPx() })
                    val active = selectedPart == pin.partId
                    drawLine(
                        color = if (active) BioTeal else pin.partId.wireColor.copy(alpha = 0.65f),
                        start = anchorPt,
                        end = Offset(tx, ty),
                        strokeWidth = if (active) 1.8.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Interactive 3D tap-to-inspect pins for ALL 9 requested anatomical structures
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
                    .testTag("repro_pin_${pin.partId.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 16.dp else 10.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioTeal else IceWhite.copy(alpha = 0.92f))
                        .border(
                            width = 2.dp,
                            color = if (isSelected) ObsidianVoid else pin.partId.wireColor,
                            shape = CircleShape,
                        )
                )
            }

            if (!compactMode) {
                val tx = (anchorPt.x + with(density) { pin.labelOffsetDp.x.dp.toPx() })
                    .coerceIn(with(density) { 104.dp.toPx() }, widthPx - with(density) { 104.dp.toPx() })
                val ty = (anchorPt.y + with(density) { pin.labelOffsetDp.y.dp.toPx() })
                    .coerceIn(with(density) { 96.dp.toPx() }, heightPx - with(density) { 116.dp.toPx() })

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
                        .testTag("repro_callout_${pin.partId.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) BioTealContainer.copy(alpha = 0.95f) else ObsidianSurface.copy(alpha = 0.88f),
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

private fun DrawScope.drawReproFloorGrid(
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
