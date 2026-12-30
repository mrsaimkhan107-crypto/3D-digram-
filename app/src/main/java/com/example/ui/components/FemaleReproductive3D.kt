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
 * Class 12 NCERT human female reproductive anatomy structures with exact function descriptions.
 */
enum class FemaleReproPartId(
    val title: String,
    val shortLabel: String,
    val ncertFunction: String,
    val wireColor: Color,
) {
    OVARY(
        title = "Ovary",
        shortLabel = "Ova & estrogen/progesterone",
        ncertFunction = "Primary sex organ producing ova & hormones (estrogen, progesterone).",
        wireColor = Color(0xFFF3D4BE),
    ),
    FIMBRIAE(
        title = "Fimbriae",
        shortLabel = "Captures released ovum",
        ncertFunction = "Finger-like projections that capture the ovum released during ovulation.",
        wireColor = Color(0xFFEA8E85),
    ),
    FALLOPIAN_TUBE(
        title = "Fallopian Tube / Oviduct",
        shortLabel = "Infundibulum • Ampulla • Isthmus",
        ncertFunction = "Includes Infundibulum, Ampulla, Isthmus. Site of fertilization (ampulla).",
        wireColor = Color(0xFFDD7A74),
    ),
    UTERUS(
        title = "Uterus / Womb",
        shortLabel = "Implantation & gestation",
        ncertFunction = "Site of embryo implantation and gestation.",
        wireColor = Color(0xFFE39389),
    ),
    ENDOMETRIUM(
        title = "Endometrium",
        shortLabel = "Glandular menstrual lining",
        ncertFunction = "Inner glandular/vascular layer undergoing cyclic menstrual changes.",
        wireColor = Color(0xFFB85258),
    ),
    MYOMETRIUM(
        title = "Myometrium",
        shortLabel = "Smooth muscle contractions",
        ncertFunction = "Thick middle smooth-muscle layer providing strong contractions during childbirth.",
        wireColor = Color(0xFFD6726D),
    ),
    CERVIX(
        title = "Cervix & Cervical Canal",
        shortLabel = "Forms birth canal with vagina",
        ncertFunction = "Narrow lower neck that forms birth canal together with vagina.",
        wireColor = Color(0xFFC96566),
    ),
    VAGINA(
        title = "Vagina",
        shortLabel = "Copulatory & birth canal",
        ncertFunction = "Fibromuscular copulatory canal and birth canal pathway.",
        wireColor = Color(0xFFBD676A),
    ),
    OVARIAN_LIGAMENT(
        title = "Ovarian Ligament",
        shortLabel = "Connects ovary to uterus",
        ncertFunction = "Connective band securing ovary to the uterus.",
        wireColor = Color(0xFFE6D5C7),
    ),
}

data class FemaleReproFace(
    val vertices: List<Vec3>,
    val baseColor: Color,
    val partId: FemaleReproPartId?, // null = translucent broad ligament sheet
    val explodeOffset: Vec3,
    val isBackdrop: Boolean = false,
)

data class FemaleReproPinAnchor(
    val partId: FemaleReproPartId,
    val position: Vec3,
    val explodeOffset: Vec3,
    val labelOffsetDp: Offset,
)

/**
 * Self-contained disposable scene package registered with MemoryManager.
 * Explicit disposal clears all face/pin lists and marks every attached resource disposed.
 */
class FemaleReproSceneData(
    faces: List<FemaleReproFace>,
    pins: List<FemaleReproPinAnchor>,
) {
    private var _faces: MutableList<FemaleReproFace>? = faces.toMutableList()
    private var _pins: MutableList<FemaleReproPinAnchor>? = pins.toMutableList()

    val faces: List<FemaleReproFace> get() = _faces.orEmpty()
    val pins: List<FemaleReproPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = FemaleReproPartId.entries.map { part ->
            FemaleReproDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            FemaleReproDisposable("mat_ovary_follicular") { disposeAll() },
            FemaleReproDisposable("mat_fimbriae_coral") { disposeAll() },
            FemaleReproDisposable("mat_oviduct_serosa") { disposeAll() },
            FemaleReproDisposable("mat_perimetrium_rim") { disposeAll() },
            FemaleReproDisposable("mat_myometrium_muscle") { disposeAll() },
            FemaleReproDisposable("mat_endometrium_mucosa") { disposeAll() },
            FemaleReproDisposable("mat_vaginal_rugae") { disposeAll() },
            FemaleReproDisposable("mat_broad_ovarian_ligament") { disposeAll() },
        )
        val textures = listOf(
            FemaleReproDisposable("tex_coronal_cutaway_section") { disposeAll() },
            FemaleReproDisposable("tex_muscular_striation_map") { disposeAll() },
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

private class FemaleReproDisposable(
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
 * Builds the procedural 3D frontal coronal cutaway of the Human Female Reproductive System
 * matching Class 12 NCERT diagrams. Symmetric along X = 0, superior = +Y, anterior = +Z.
 */
object FemaleReproBuilder {

    fun build(): FemaleReproSceneData {
        val faces = mutableListOf<FemaleReproFace>()

        // 1. Bilateral Broad Ligament (translucent connective drape) & Ovarian Ligaments
        for (side in listOf(-1f, 1f)) {
            buildBroadLigament(faces, side)
            buildOvarianLigament(faces, side)
        }

        // 2. Uterus outer Perimetrium / Fundus rear cutaway shell
        buildUterusOuterShell(faces)

        // 3. Uterus thick Myometrium striated muscular cutaway wall
        buildMyometriumWall(faces)

        // 4. Uterus inner Endometrium vascular lining & recessed uterine cavity
        buildEndometriumAndCavity(faces)

        // 5. Cervix & Cervical Canal tapering into vaginal vault
        buildCervixAndCanal(faces)

        // 6. Vagina fibromuscular canal with ribbed rugae lining
        buildVaginaCanal(faces)

        // 7. Bilateral Fallopian Tubes (Isthmus -> Ampulla -> Infundibulum), Fimbriae & Ovaries
        for (side in listOf(-1f, 1f)) {
            buildFallopianTubeAndFimbriae(faces, side)
            buildOvary(faces, side)
        }

        // Interactive floating pin anchors arranged to mirror the reference layout cleanly
        val pins = listOf(
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.OVARY,
                position = Vec3(-1.14f, 0.22f, 0.22f),
                explodeOffset = Vec3(-0.62f, -0.08f, 0.28f),
                labelOffsetDp = Offset(-152f, -44f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.FIMBRIAE,
                position = Vec3(-1.46f, 0.22f, 0.16f),
                explodeOffset = Vec3(-0.48f, 0.42f, 0.10f),
                labelOffsetDp = Offset(-136f, 34f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.OVARIAN_LIGAMENT,
                position = Vec3(-0.68f, 0.12f, 0.04f),
                explodeOffset = Vec3(-0.34f, -0.04f, -0.10f),
                labelOffsetDp = Offset(-144f, 68f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.UTERUS,
                position = Vec3(0.0f, 0.64f, 0.14f),
                explodeOffset = Vec3(0.0f, 0.22f, -0.32f),
                labelOffsetDp = Offset(108f, -52f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.FALLOPIAN_TUBE,
                position = Vec3(1.36f, 0.72f, 0.14f),
                explodeOffset = Vec3(0.46f, 0.46f, 0.10f),
                labelOffsetDp = Offset(124f, -20f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.ENDOMETRIUM,
                position = Vec3(0.16f, 0.16f, 0.18f),
                explodeOffset = Vec3(0.0f, 0.04f, 0.34f),
                labelOffsetDp = Offset(208f, 8f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.MYOMETRIUM,
                position = Vec3(0.26f, -0.10f, 0.12f),
                explodeOffset = Vec3(0.0f, 0.06f, -0.04f),
                labelOffsetDp = Offset(164f, 34f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.CERVIX,
                position = Vec3(0.02f, -0.60f, 0.14f),
                explodeOffset = Vec3(0.0f, -0.32f, 0.06f),
                labelOffsetDp = Offset(146f, 44f),
            ),
            FemaleReproPinAnchor(
                partId = FemaleReproPartId.VAGINA,
                position = Vec3(0.0f, -1.16f, 0.14f),
                explodeOffset = Vec3(0.0f, -0.64f, 0.12f),
                labelOffsetDp = Offset(146f, 28f),
            ),
        )

        return FemaleReproSceneData(faces = faces, pins = pins)
    }

    private fun buildBroadLigament(out: MutableList<FemaleReproFace>, side: Float) {
        val explode = Vec3(side * 0.22f, 0.05f, -0.40f)
        val cols = 5
        val rows = 4
        val topPts = listOf(
            Vec3(side * 0.42f, 0.56f, -0.10f),
            Vec3(side * 0.68f, 0.64f, -0.10f),
            Vec3(side * 0.96f, 0.62f, -0.10f),
            Vec3(side * 1.24f, 0.56f, -0.08f),
            Vec3(side * 1.44f, 0.44f, -0.06f),
        )
        val bottomPts = listOf(
            Vec3(side * 0.28f, -0.32f, -0.12f),
            Vec3(side * 0.48f, -0.18f, -0.12f),
            Vec3(side * 0.68f, 0.00f, -0.10f),
            Vec3(side * 0.92f, 0.12f, -0.08f),
            Vec3(side * 1.18f, 0.18f, -0.06f),
        )
        for (c in 0 until cols - 1) {
            for (r in 0 until rows) {
                val t0 = r.toFloat() / rows
                val t1 = (r + 1).toFloat() / rows
                fun interp(col: Int, t: Float): Vec3 = Vec3(
                    x = bottomPts[col].x + (topPts[col].x - bottomPts[col].x) * t,
                    y = bottomPts[col].y + (topPts[col].y - bottomPts[col].y) * t,
                    z = bottomPts[col].z + (topPts[col].z - bottomPts[col].z) * t - sin(t * PI.toFloat()) * 0.04f,
                )
                out += FemaleReproFace(
                    vertices = listOf(interp(c, t0), interp(c + 1, t0), interp(c + 1, t1), interp(c, t1)),
                    baseColor = Color(0xFFD7C2B4),
                    partId = null,
                    explodeOffset = explode,
                    isBackdrop = true,
                )
            }
        }
    }

    private fun buildOvarianLigament(out: MutableList<FemaleReproFace>, side: Float) {
        val explode = Vec3(side * 0.34f, -0.04f, -0.10f)
        buildVariableTube(
            out = out,
            points = listOf(
                Vec3(side * 0.48f, 0.50f, -0.01f),
                Vec3(side * 0.72f, 0.39f, 0.02f),
                Vec3(side * 0.96f, 0.28f, 0.05f),
            ),
            radii = listOf(0.055f, 0.042f, 0.048f),
            color = Color(0xFFE7D6C8),
            partId = FemaleReproPartId.OVARIAN_LIGAMENT,
            explode = explode,
        )
        // Secondary round ligament drape line beneath ovarian ligament
        buildVariableTube(
            out = out,
            points = listOf(
                Vec3(side * 0.42f, 0.24f, -0.04f),
                Vec3(side * 0.62f, 0.08f, -0.04f),
                Vec3(side * 0.80f, -0.02f, -0.05f),
            ),
            radii = listOf(0.032f, 0.024f, 0.020f),
            color = Color(0xFFDCC6B8),
            partId = FemaleReproPartId.OVARIAN_LIGAMENT,
            explode = explode,
        )
    }

    private fun buildUterusOuterShell(out: MutableList<FemaleReproFace>) {
        val explode = Vec3(0f, 0.22f, -0.32f)
        // Horizontal slice profile of inverted pear-shaped uterus (y, halfWidth, depth)
        val slices = listOf(
            Triple(-0.36f, 0.27f, 0.24f),
            Triple(-0.20f, 0.31f, 0.28f),
            Triple(0.00f, 0.40f, 0.34f),
            Triple(0.24f, 0.52f, 0.38f),
            Triple(0.48f, 0.60f, 0.38f),
            Triple(0.68f, 0.56f, 0.34f),
            Triple(0.84f, 0.38f, 0.26f),
            Triple(0.92f, 0.16f, 0.14f),
        )
        val lonSteps = 12
        for (i in 0 until slices.lastIndex) {
            val (y0, rx0, rz0) = slices[i]
            val (y1, rx1, rz1) = slices[i + 1]
            for (j in 0 until lonSteps) {
                // Rear half (PI .. 2*PI) keeps the coronal front cutaway open
                val a0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val a1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += FemaleReproFace(
                    vertices = listOf(
                        Vec3(cos(a0) * rx0, y0, sin(a0) * rz0),
                        Vec3(cos(a1) * rx0, y0, sin(a1) * rz0),
                        Vec3(cos(a1) * rx1, y1, sin(a1) * rz1),
                        Vec3(cos(a0) * rx1, y1, sin(a0) * rz1),
                    ),
                    baseColor = Color(0xFFD8847C),
                    partId = FemaleReproPartId.UTERUS,
                    explodeOffset = explode,
                )
            }
        }
        // Perimetrium outer rim band visible on coronal front cut edge
        val rimOuter = listOf(
            Vec3(-0.27f, -0.36f, 0.02f),
            Vec3(-0.34f, -0.10f, 0.02f),
            Vec3(-0.48f, 0.24f, 0.02f),
            Vec3(-0.62f, 0.54f, 0.02f),
            Vec3(-0.56f, 0.76f, 0.02f),
            Vec3(-0.32f, 0.89f, 0.02f),
            Vec3(0.0f, 0.94f, 0.02f),
            Vec3(0.32f, 0.89f, 0.02f),
            Vec3(0.56f, 0.76f, 0.02f),
            Vec3(0.62f, 0.54f, 0.02f),
            Vec3(0.48f, 0.24f, 0.02f),
            Vec3(0.34f, -0.10f, 0.02f),
            Vec3(0.27f, -0.36f, 0.02f),
        )
        val rimInner = rimOuter.map { p ->
            Vec3(p.x * 0.91f, p.y - if (p.y > 0.6f) 0.055f else 0f, 0.03f)
        }
        for (i in 0 until rimOuter.lastIndex) {
            out += FemaleReproFace(
                vertices = listOf(rimOuter[i], rimOuter[i + 1], rimInner[i + 1], rimInner[i]),
                baseColor = Color(0xFFEDA69A),
                partId = FemaleReproPartId.UTERUS,
                explodeOffset = explode,
            )
        }
    }

    private fun buildMyometriumWall(out: MutableList<FemaleReproFace>) {
        val explode = Vec3(0f, 0.06f, -0.04f)
        // Thick muscular lateral & fundal cutaway cross-section surrounding uterine cavity
        val outerLeft = listOf(
            Vec3(-0.24f, -0.36f, 0.03f),
            Vec3(-0.31f, -0.10f, 0.03f),
            Vec3(-0.44f, 0.24f, 0.03f),
            Vec3(-0.56f, 0.54f, 0.03f),
            Vec3(-0.50f, 0.73f, 0.03f),
            Vec3(-0.28f, 0.84f, 0.03f),
            Vec3(0.0f, 0.88f, 0.03f),
        )
        val innerLeft = listOf(
            Vec3(-0.08f, -0.36f, 0.04f),
            Vec3(-0.11f, -0.10f, 0.04f),
            Vec3(-0.18f, 0.22f, 0.04f),
            Vec3(-0.34f, 0.49f, 0.04f),
            Vec3(-0.32f, 0.56f, 0.04f),
            Vec3(-0.16f, 0.58f, 0.04f),
            Vec3(0.0f, 0.59f, 0.04f),
        )

        for (side in listOf(-1f, 1f)) {
            val oList = outerLeft.map { Vec3(it.x * -side, it.y, it.z) }
            val iList = innerLeft.map { Vec3(it.x * -side, it.y, it.z) }
            for (seg in 0 until oList.lastIndex) {
                val p0 = oList[seg]
                val p1 = oList[seg + 1]
                val q0 = iList[seg]
                val q1 = iList[seg + 1]
                // Two subtle muscular rings for realistic striated thickness
                val m0 = Vec3((p0.x + q0.x) * 0.5f, (p0.y + q0.y) * 0.5f, 0.055f)
                val m1 = Vec3((p1.x + q1.x) * 0.5f, (p1.y + q1.y) * 0.5f, 0.055f)
                out += FemaleReproFace(
                    vertices = listOf(p0, p1, m1, m0),
                    baseColor = if (seg % 2 == 0) Color(0xFFD97B74) else Color(0xFFCF7069),
                    partId = FemaleReproPartId.MYOMETRIUM,
                    explodeOffset = explode,
                )
                out += FemaleReproFace(
                    vertices = listOf(m0, m1, q1, q0),
                    baseColor = if (seg % 2 == 0) Color(0xFFC86663) else Color(0xFFBE5D5B),
                    partId = FemaleReproPartId.MYOMETRIUM,
                    explodeOffset = explode,
                )
            }
        }
    }

    private fun buildEndometriumAndCavity(out: MutableList<FemaleReproFace>) {
        val explode = Vec3(0f, 0.04f, 0.34f)
        // Recessed warm glandular uterine cavity backdrop
        val cavityLevels = listOf(
            Pair(-0.34f, 0.075f),
            Pair(-0.14f, 0.11f),
            Pair(0.14f, 0.18f),
            Pair(0.42f, 0.31f),
            Pair(0.57f, 0.24f),
        )
        for (i in 0 until cavityLevels.lastIndex) {
            val (y0, w0) = cavityLevels[i]
            val (y1, w1) = cavityLevels[i + 1]
            out += FemaleReproFace(
                vertices = listOf(
                    Vec3(-w0, y0, -0.05f),
                    Vec3(w0, y0, -0.05f),
                    Vec3(w1, y1, -0.05f),
                    Vec3(-w1, y1, -0.05f),
                ),
                baseColor = Color(0xFF8C3940),
                partId = FemaleReproPartId.ENDOMETRIUM,
                explodeOffset = explode,
            )
        }
        // Rich inner vascular endometrium rim framing the triangular lumen
        val endoOuter = listOf(
            Vec3(-0.11f, -0.34f, 0.07f),
            Vec3(-0.15f, -0.10f, 0.07f),
            Vec3(-0.22f, 0.22f, 0.07f),
            Vec3(-0.35f, 0.50f, 0.07f),
            Vec3(-0.24f, 0.58f, 0.07f),
            Vec3(0.0f, 0.61f, 0.07f),
            Vec3(0.24f, 0.58f, 0.07f),
            Vec3(0.35f, 0.50f, 0.07f),
            Vec3(0.22f, 0.22f, 0.07f),
            Vec3(0.15f, -0.10f, 0.07f),
            Vec3(0.11f, -0.34f, 0.07f),
        )
        val endoInner = listOf(
            Vec3(-0.06f, -0.34f, 0.05f),
            Vec3(-0.085f, -0.10f, 0.05f),
            Vec3(-0.14f, 0.22f, 0.05f),
            Vec3(-0.26f, 0.46f, 0.05f),
            Vec3(-0.18f, 0.52f, 0.05f),
            Vec3(0.0f, 0.54f, 0.05f),
            Vec3(0.18f, 0.52f, 0.05f),
            Vec3(0.26f, 0.46f, 0.05f),
            Vec3(0.14f, 0.22f, 0.05f),
            Vec3(0.085f, -0.10f, 0.05f),
            Vec3(0.06f, -0.34f, 0.05f),
        )
        for (i in 0 until endoOuter.lastIndex) {
            out += FemaleReproFace(
                vertices = listOf(endoOuter[i], endoOuter[i + 1], endoInner[i + 1], endoInner[i]),
                baseColor = Color(0xFFA9444B),
                partId = FemaleReproPartId.ENDOMETRIUM,
                explodeOffset = explode,
            )
        }
    }

    private fun buildCervixAndCanal(out: MutableList<FemaleReproFace>) {
        val explode = Vec3(0f, -0.32f, 0.06f)
        // Outer cervical neck walls (bilateral) curving gently into the vaginal fornices
        for (side in listOf(-1f, 1f)) {
            val outer = listOf(
                Vec3(side * 0.27f, -0.34f, 0.03f),
                Vec3(side * 0.24f, -0.52f, 0.03f),
                Vec3(side * 0.19f, -0.72f, 0.04f),
                Vec3(side * 0.14f, -0.82f, 0.04f),
            )
            val inner = listOf(
                Vec3(side * 0.06f, -0.34f, 0.05f),
                Vec3(side * 0.05f, -0.52f, 0.05f),
                Vec3(side * 0.045f, -0.72f, 0.05f),
                Vec3(side * 0.055f, -0.82f, 0.05f),
            )
            for (i in 0 until outer.lastIndex) {
                out += FemaleReproFace(
                    vertices = listOf(outer[i], outer[i + 1], inner[i + 1], inner[i]),
                    baseColor = if (i % 2 == 0) Color(0xFFD57B75) else Color(0xFFC46465),
                    partId = FemaleReproPartId.CERVIX,
                    explodeOffset = explode,
                )
            }
        }
        // Dark ribbed interior cervical canal backdrop
        val canalSegs = 5
        for (i in 0 until canalSegs) {
            val y0 = -0.34f - (i.toFloat() / canalSegs) * 0.48f
            val y1 = -0.34f - ((i + 1).toFloat() / canalSegs) * 0.48f
            out += FemaleReproFace(
                vertices = listOf(
                    Vec3(-0.065f, y0, -0.05f),
                    Vec3(0.065f, y0, -0.05f),
                    Vec3(0.065f, y1, -0.05f),
                    Vec3(-0.065f, y1, -0.05f),
                ),
                baseColor = if (i % 2 == 0) Color(0xFF833A3F) else Color(0xFF9B4B50),
                partId = FemaleReproPartId.CERVIX,
                explodeOffset = explode,
            )
        }
    }

    private fun buildVaginaCanal(out: MutableList<FemaleReproFace>) {
        val explode = Vec3(0f, -0.64f, 0.12f)
        val rows = 8
        val yTop = -0.72f
        val yBottom = -1.62f

        fun halfW(t: Float): Float = 0.25f + sin(t * PI.toFloat()) * 0.04f

        // Posterior ribbed rugae inner lining
        for (r in 0 until rows) {
            val t0 = r.toFloat() / rows
            val t1 = (r + 1).toFloat() / rows
            val y0 = yTop + (yBottom - yTop) * t0
            val y1 = yTop + (yBottom - yTop) * t1
            val w0 = halfW(t0) * 0.78f
            val w1 = halfW(t1) * 0.78f
            val rugaeColor = if (r % 2 == 0) Color(0xFF9B4F53) else Color(0xFFB8676A)
            out += FemaleReproFace(
                vertices = listOf(
                    Vec3(-w0, y0, -0.04f),
                    Vec3(w0, y0, -0.04f),
                    Vec3(w1, y1, -0.04f),
                    Vec3(-w1, y1, -0.04f),
                ),
                baseColor = rugaeColor,
                partId = FemaleReproPartId.VAGINA,
                explodeOffset = explode,
            )
            // Outer bilateral vaginal muscular wall cut edges
            for (side in listOf(-1f, 1f)) {
                val outer0 = halfW(t0)
                val outer1 = halfW(t1)
                out += FemaleReproFace(
                    vertices = listOf(
                        Vec3(side * outer0, y0, 0.04f),
                        Vec3(side * w0, y0, 0.05f),
                        Vec3(side * w1, y1, 0.05f),
                        Vec3(side * outer1, y1, 0.04f),
                    ),
                    baseColor = Color(0xFFD57D78),
                    partId = FemaleReproPartId.VAGINA,
                    explodeOffset = explode,
                )
            }
        }
        // Rounded rear cylinder shell for 3D depth during orbit
        val lonSteps = 8
        for (r in 0 until 4) {
            val t0 = r.toFloat() / 4f
            val t1 = (r + 1).toFloat() / 4f
            val y0 = yTop + (yBottom - yTop) * t0
            val y1 = yTop + (yBottom - yTop) * t1
            val rx0 = halfW(t0)
            val rx1 = halfW(t1)
            for (j in 0 until lonSteps) {
                val a0 = PI.toFloat() + (j.toFloat() / lonSteps) * PI.toFloat()
                val a1 = PI.toFloat() + ((j + 1).toFloat() / lonSteps) * PI.toFloat()
                out += FemaleReproFace(
                    vertices = listOf(
                        Vec3(cos(a0) * rx0, y0, sin(a0) * 0.22f),
                        Vec3(cos(a1) * rx0, y0, sin(a1) * 0.22f),
                        Vec3(cos(a1) * rx1, y1, sin(a1) * 0.22f),
                        Vec3(cos(a0) * rx1, y1, sin(a0) * 0.22f),
                    ),
                    baseColor = Color(0xFFC06C6A),
                    partId = FemaleReproPartId.VAGINA,
                    explodeOffset = explode,
                )
            }
        }
    }

    private fun buildFallopianTubeAndFimbriae(out: MutableList<FemaleReproFace>, side: Float) {
        val explode = Vec3(side * 0.46f, 0.46f, 0.10f)
        // Smooth curve: Isthmus -> high arching Ampulla -> drooping Infundibulum funnel
        val path = listOf(
            Vec3(side * 0.48f, 0.66f, 0.0f),
            Vec3(side * 0.72f, 0.74f, 0.02f),
            Vec3(side * 0.98f, 0.80f, 0.04f),
            Vec3(side * 1.24f, 0.82f, 0.05f),
            Vec3(side * 1.44f, 0.72f, 0.06f),
            Vec3(side * 1.54f, 0.54f, 0.08f),
            Vec3(side * 1.48f, 0.36f, 0.10f),
        )
        val radii = listOf(0.068f, 0.064f, 0.078f, 0.104f, 0.122f, 0.132f, 0.145f)
        buildVariableTube(
            out = out,
            points = path,
            radii = radii,
            color = Color(0xFFD97872),
            partId = FemaleReproPartId.FALLOPIAN_TUBE,
            explode = explode,
            segs = 9,
        )

        // Finger-like Fimbriae radiating from Infundibulum opening over the ovary
        val mouth = Vec3(side * 1.46f, 0.36f, 0.10f)
        val fingerCount = 7
        for (f in 0 until fingerCount) {
            val spread = (f.toFloat() / (fingerCount - 1) - 0.5f) * 1.4f
            val basePt = mouth + Vec3(side * cos(spread) * 0.06f, 0f, sin(spread) * 0.08f)
            val midPt = basePt + Vec3(-side * (0.04f + f * 0.015f), -0.11f, sin(spread) * 0.12f)
            val tipPt = midPt + Vec3(-side * (0.05f + (f % 3) * 0.02f), -0.11f - (f % 2) * 0.03f, sin(spread) * 0.08f)
            buildVariableTube(
                out = out,
                points = listOf(basePt, midPt, tipPt),
                radii = listOf(0.036f, 0.024f, 0.010f),
                color = if (f % 2 == 0) Color(0xFFE78D86) else Color(0xFFCB6865),
                partId = FemaleReproPartId.FIMBRIAE,
                explode = explode,
                segs = 6,
            )
        }
    }

    private fun buildOvary(out: MutableList<FemaleReproFace>, side: Float) {
        val explode = Vec3(side * 0.62f, -0.08f, 0.28f)
        val center = Vec3(side * 1.14f, 0.22f, 0.08f)
        // Main almond-shaped pale pink/tan gland
        addOvoid(
            out = out,
            center = center,
            rx = 0.24f,
            ry = 0.16f,
            rz = 0.15f,
            color = Color(0xFFEED0BA),
            partId = FemaleReproPartId.OVARY,
            explode = explode,
            tiltZ = -side * 0.22f,
        )
        // Subtle developing ovarian follicle bumps across front surface
        val follicles = listOf(
            Vec3(side * 0.08f, 0.04f, 0.12f) to 0.048f,
            Vec3(-side * 0.06f, 0.05f, 0.13f) to 0.042f,
            Vec3(side * 0.02f, -0.05f, 0.13f) to 0.052f,
            Vec3(side * 0.13f, -0.03f, 0.09f) to 0.036f,
            Vec3(-side * 0.12f, -0.02f, 0.10f) to 0.038f,
        )
        follicles.forEach { (offset, r) ->
            addOvoid(
                out = out,
                center = center + offset,
                rx = r,
                ry = r * 0.92f,
                rz = r * 0.85f,
                color = Color(0xFFF6E4D1),
                partId = FemaleReproPartId.OVARY,
                explode = explode,
                latSteps = 3,
                lonSteps = 6,
            )
        }
    }

    private fun buildVariableTube(
        out: MutableList<FemaleReproFace>,
        points: List<Vec3>,
        radii: List<Float>,
        color: Color,
        partId: FemaleReproPartId?,
        explode: Vec3,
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
                out += FemaleReproFace(
                    vertices = listOf(r0[s], r0[n], r1[n], r1[s]),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                )
            }
        }
    }

    private fun addOvoid(
        out: MutableList<FemaleReproFace>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        color: Color,
        partId: FemaleReproPartId?,
        explode: Vec3,
        tiltZ: Float = 0f,
        latSteps: Int = 5,
        lonSteps: Int = 8,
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
                out += FemaleReproFace(
                    vertices = listOf(pt(lat0, lon0), pt(lat0, lon1), pt(lat1, lon1), pt(lat1, lon0)),
                    baseColor = color,
                    partId = partId,
                    explodeOffset = explode,
                )
            }
        }
    }
}

private data class ProjectedFemaleFace(
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
)

/**
 * Interactive 3D frontal coronal viewport for the Human Female Reproductive System (`bio3d-female-repro`).
 */
@Composable
fun FemaleRepro3DViewport(
    sceneData: FemaleReproSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: FemaleReproPartId?,
    onSelectPart: (FemaleReproPartId?) -> Unit,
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
            .testTag("female_repro_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cx = widthPx / 2f
        val cy = heightPx * 0.46f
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

        val lightDir = Vec3(0.32f, 0.72f, 0.88f).normalized()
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
            drawFemaleReproFloorGrid(radius = 2.5f, y = -1.72f - explodeFraction * 0.56f, project = ::project)

            val projected = ArrayList<ProjectedFemaleFace>(sceneData.faces.size)
            for (face in sceneData.faces) {
                val shift = face.explodeOffset * explodeFraction
                val worldVerts = face.vertices.map { it + shift }
                val rotVerts = worldVerts.map { rotateVec(it) }
                val avgDepth = rotVerts.map { it.z }.average().toFloat()

                val e1 = worldVerts[1] - worldVerts[0]
                val e2 = worldVerts[2] - worldVerts[0]
                val normal = rotateVec(e1.cross(e2).normalized())
                val diffuse = abs(normal.dot(lightDir)).coerceIn(0f, 1f)
                val shade = 0.58f + 0.48f * diffuse

                val isSelected = selectedPart != null && face.partId == selectedPart
                val dimOthers = selectedPart != null && face.partId != selectedPart
                val base = face.baseColor

                val fillColor = when {
                    face.isBackdrop -> base.copy(alpha = if (wireframeMode) 0.08f else 0.46f)
                    wireframeMode -> base.copy(alpha = if (isSelected) 0.22f else 0.06f)
                    else -> Color(
                        red = (base.red * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        green = (base.green * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        blue = (base.blue * shade + if (isSelected) 0.14f else 0f).coerceIn(0f, 1f),
                        alpha = if (dimOthers) 0.34f else 0.96f,
                    )
                }

                val strokeColor = when {
                    face.isBackdrop -> Color(0xFF9C8D84).copy(alpha = if (wireframeMode) 0.34f else 0.20f)
                    wireframeMode -> (face.partId?.wireColor ?: BioTeal).copy(alpha = if (dimOthers) 0.28f else 0.90f)
                    isSelected -> BioTeal.copy(alpha = 0.95f)
                    else -> base.copy(alpha = 0.30f)
                }

                projected += ProjectedFemaleFace(worldVerts.map(::project), avgDepth, fillColor, strokeColor)
            }

            projected.sortByDescending { it.depth }
            val strokeStyle = Stroke(
                width = if (wireframeMode) 1.15.dp.toPx() else 0.6.dp.toPx(),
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

            // Crisp cyan leader lines linking pins to callout cards on tablet/wide viewports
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

        // Interactive 3D tap-to-inspect pins for ALL 9 anatomical structures (48.dp touch target)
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
                    .testTag("female_repro_pin_${pin.partId.name.lowercase()}"),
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
                                (tx - with(density) { 80.dp.toPx() }).roundToInt(),
                                (ty - with(density) { 21.dp.toPx() }).roundToInt(),
                            )
                        }
                        .widthIn(min = 132.dp, max = 192.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) {
                            onSelectPart(if (isSelected) null else pin.partId)
                        }
                        .testTag("female_repro_callout_${pin.partId.name.lowercase()}"),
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

private fun DrawScope.drawFemaleReproFloorGrid(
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
