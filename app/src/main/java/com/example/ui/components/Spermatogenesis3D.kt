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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Class 12 NCERT Spermatogenesis cellular lineage stages & division phases.
 */
enum class SpermatoPartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    SPERMATOGONIUM(
        title = "Spermatogonium",
        shortLabel = "2n = 46",
        ncertDescription = "Immature male germ cells multiplying by mitosis.",
        wireColor = Color(0xFFD084EE),
    ),
    MITOSIS_GROWTH(
        title = "Mitosis & Growth",
        shortLabel = "Multiplication phase",
        ncertDescription = "Increases number of spermatogonia; some grow into primary spermatocytes.",
        wireColor = Color(0xFF7BE8F5),
    ),
    PRIMARY_SPERMATOCYTE(
        title = "Primary Spermatocyte",
        shortLabel = "2n = 46",
        ncertDescription = "Undergoes first meiotic (reductional) division.",
        wireColor = Color(0xFF948FF2),
    ),
    MEIOSIS_I(
        title = "Meiosis I",
        shortLabel = "Reductional Division",
        ncertDescription = "Halves chromosome number from 2n = 46 to n = 23.",
        wireColor = Color(0xFF6DD9EC),
    ),
    SECONDARY_SPERMATOCYTES(
        title = "Secondary Spermatocytes",
        shortLabel = "n = 23",
        ncertDescription = "Two haploid cells formed after Meiosis I.",
        wireColor = Color(0xFF5DC4EB),
    ),
    MEIOSIS_II(
        title = "Meiosis II",
        shortLabel = "Equational Division",
        ncertDescription = "Divides each secondary spermatocyte into two spermatids.",
        wireColor = Color(0xFF63D9C7),
    ),
    SPERMATIDS(
        title = "Spermatids",
        shortLabel = "n = 23",
        ncertDescription = "Four equal haploid round cells formed from one primary spermatocyte.",
        wireColor = Color(0xFF5EDB96),
    ),
    SPERMIOGENESIS(
        title = "Spermiogenesis",
        shortLabel = "Differentiation",
        ncertDescription = "Transformation of spermatids into motile spermatozoa.",
        wireColor = Color(0xFF7EE5B8),
    ),
    SPERMATOZOA(
        title = "Spermatozoa",
        shortLabel = "4 Sperms, n = 23",
        ncertDescription = "Mature male gametes released into the seminiferous tubule lumen (spermiation).",
        wireColor = Color(0xFF9EE7F2),
    ),
}

data class LineageCellNode(
    val center: Vec3,
    val radius: Float,
    val outerColor: Color,
    val innerColor: Color,
    val nucleusColor: Color,
    val partId: SpermatoPartId,
    val rowIndex: Int, // 0..4
)

data class LineageArrow(
    val start: Vec3,
    val end: Vec3,
    val curvedX: Float,
    val partId: SpermatoPartId,
    val rowIndex: Float, // vertical layer anchor for explode spacing
)

data class LineageSpermNode(
    val head: Vec3,
    val partId: SpermatoPartId = SpermatoPartId.SPERMATOZOA,
    val rowIndex: Int = 4,
)

data class LineageBracket(
    val label: String,
    val subLabel: String?,
    val yTop: Float,
    val yBottom: Float,
    val topRow: Int,
    val bottomRow: Int,
    val partId: SpermatoPartId,
)

data class SpermatoPinAnchor(
    val partId: SpermatoPartId,
    val anchor: Vec3,
    val rowIndex: Float,
    val calloutSlotY: Float, // normalized [-1..1]
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-spermatogenesis`.
 */
class SpermatogenesisSceneData(
    cells: List<LineageCellNode>,
    arrows: List<LineageArrow>,
    sperms: List<LineageSpermNode>,
    brackets: List<LineageBracket>,
    pins: List<SpermatoPinAnchor>,
) {
    private var _cells: MutableList<LineageCellNode>? = cells.toMutableList()
    private var _arrows: MutableList<LineageArrow>? = arrows.toMutableList()
    private var _sperms: MutableList<LineageSpermNode>? = sperms.toMutableList()
    private var _brackets: MutableList<LineageBracket>? = brackets.toMutableList()
    private var _pins: MutableList<SpermatoPinAnchor>? = pins.toMutableList()

    val cells: List<LineageCellNode> get() = _cells.orEmpty()
    val arrows: List<LineageArrow> get() = _arrows.orEmpty()
    val sperms: List<LineageSpermNode> get() = _sperms.orEmpty()
    val brackets: List<LineageBracket> get() = _brackets.orEmpty()
    val pins: List<SpermatoPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = SpermatoPartId.entries.map { part ->
            SpermatoDisposable("geo_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            SpermatoDisposable("mat_spermatogonium_purple") { disposeAll() },
            SpermatoDisposable("mat_primary_violet_blue") { disposeAll() },
            SpermatoDisposable("mat_secondary_cyan_blue") { disposeAll() },
            SpermatoDisposable("mat_spermatid_emerald") { disposeAll() },
            SpermatoDisposable("mat_spermatozoa_cyan_white") { disposeAll() },
        )
        val textures = listOf(
            SpermatoDisposable("tex_lineage_sphere_gloss") { disposeAll() },
            SpermatoDisposable("tex_division_arrow_glow") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _cells?.clear()
        _arrows?.clear()
        _sperms?.clear()
        _brackets?.clear()
        _pins?.clear()
        _cells = null
        _arrows = null
        _sperms = null
        _brackets = null
        _pins = null
        isDisposed = true
    }
}

private class SpermatoDisposable(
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
 * Pure-Kotlin procedural 3D builder for the Spermatogenesis cellular lineage flowchart.
 */
object SpermatogenesisBuilder {

    // Top-to-bottom Y coordinates of the 5 lineage rows
    private const val Y_ROW1 = 0.88f
    private const val Y_ROW2 = 0.36f
    private const val Y_ROW3 = -0.08f
    private const val Y_ROW4 = -0.48f
    private const val Y_ROW5 = -0.82f

    fun build(): SpermatogenesisSceneData {
        val cells = mutableListOf<LineageCellNode>()
        val arrows = mutableListOf<LineageArrow>()
        val sperms = mutableListOf<LineageSpermNode>()

        // Row 1 — Spermatogonium (2n = 46): Single large purple diploid sphere
        cells.add(
            LineageCellNode(
                center = Vec3(0f, Y_ROW1, 0f),
                radius = 0.175f,
                outerColor = Color(0xFFD77DEE),
                innerColor = Color(0xFF9F4EC2),
                nucleusColor = Color(0xFF6B288B),
                partId = SpermatoPartId.SPERMATOGONIUM,
                rowIndex = 0,
            )
        )

        // Row 2 — Primary Spermatocyte (2n = 46): Violet-blue diploid cell
        cells.add(
            LineageCellNode(
                center = Vec3(0f, Y_ROW2, 0f),
                radius = 0.160f,
                outerColor = Color(0xFFA098F5),
                innerColor = Color(0xFF6B63D6),
                nucleusColor = Color(0xFF3E3A96),
                partId = SpermatoPartId.PRIMARY_SPERMATOCYTE,
                rowIndex = 1,
            )
        )

        // Mitosis & Growth arrows branching from Row 1 (2 side mitotic + 1 central into Row 2)
        arrows.add(LineageArrow(Vec3(0f, Y_ROW1 - 0.18f, 0f), Vec3(0f, Y_ROW2 + 0.18f, 0f), 0f, SpermatoPartId.MITOSIS_GROWTH, 0.5f))
        arrows.add(LineageArrow(Vec3(-0.14f, Y_ROW1 - 0.12f, 0f), Vec3(-0.30f, Y_ROW2 + 0.24f, 0f), 0f, SpermatoPartId.MITOSIS_GROWTH, 0.5f))
        arrows.add(LineageArrow(Vec3(0.14f, Y_ROW1 - 0.12f, 0f), Vec3(0.30f, Y_ROW2 + 0.24f, 0f), 0f, SpermatoPartId.MITOSIS_GROWTH, 0.5f))

        // Row 3 — Secondary Spermatocytes (n = 23): Two cyan-blue haploid cells
        val secXs = listOf(-0.28f, 0.28f)
        secXs.forEach { x ->
            cells.add(
                LineageCellNode(
                    center = Vec3(x, Y_ROW3, 0f),
                    radius = 0.130f,
                    outerColor = Color(0xFF77CCF2),
                    innerColor = Color(0xFF3D92C4),
                    nucleusColor = Color(0xFF1F5D88),
                    partId = SpermatoPartId.SECONDARY_SPERMATOCYTES,
                    rowIndex = 2,
                )
            )
            // Meiosis I arrows from Primary -> Secondary
            arrows.add(LineageArrow(Vec3(x * 0.28f, Y_ROW2 - 0.15f, 0f), Vec3(x * 0.78f, Y_ROW3 + 0.15f, 0f), 0f, SpermatoPartId.MEIOSIS_I, 1.5f))
        }

        // Row 4 — Spermatids (n = 23): Four emerald-green round haploid cells
        val spdXs = listOf(-0.48f, -0.16f, 0.16f, 0.48f)
        spdXs.forEachIndexed { idx, x ->
            cells.add(
                LineageCellNode(
                    center = Vec3(x, Y_ROW4, 0f),
                    radius = 0.106f,
                    outerColor = Color(0xFF6FE4A8),
                    innerColor = Color(0xFF359E6E),
                    nucleusColor = Color(0xFF1E6648),
                    partId = SpermatoPartId.SPERMATIDS,
                    rowIndex = 3,
                )
            )
            // Meiosis II arrows from Secondary -> Spermatids
            val parentX = if (idx < 2) secXs[0] else secXs[1]
            arrows.add(LineageArrow(Vec3(parentX + (x - parentX) * 0.25f, Y_ROW3 - 0.13f, 0f), Vec3(x, Y_ROW4 + 0.13f, 0f), 0f, SpermatoPartId.MEIOSIS_II, 2.5f))
        }

        // Row 5 — Spermatozoa (4 Sperms, n = 23): Mature cyan-white motile sperms
        spdXs.forEach { x ->
            sperms.add(LineageSpermNode(Vec3(x, Y_ROW5, 0f)))
            // Curved Spermiogenesis differentiation arrow
            val bow = if (x < 0f) -0.05f else 0.05f
            arrows.add(LineageArrow(Vec3(x, Y_ROW4 - 0.11f, 0f), Vec3(x, Y_ROW5 + 0.08f, 0f), bow, SpermatoPartId.SPERMIOGENESIS, 3.5f))
        }

        // Left-side phase brackets matching reference image
        val brackets = listOf(
            LineageBracket("Multiplication", "& Growth", Y_ROW1 + 0.10f, Y_ROW2 - 0.06f, 0, 1, SpermatoPartId.MITOSIS_GROWTH),
            LineageBracket("Meiosis I", "(Reductional)", Y_ROW2 - 0.08f, Y_ROW3 - 0.06f, 1, 2, SpermatoPartId.MEIOSIS_I),
            LineageBracket("Meiosis II", "(Equational)", Y_ROW3 - 0.08f, Y_ROW4 - 0.06f, 2, 3, SpermatoPartId.MEIOSIS_II),
            LineageBracket("Spermiogenesis", "(Differentiation)", Y_ROW4 - 0.08f, Y_ROW5 - 0.06f, 3, 4, SpermatoPartId.SPERMIOGENESIS),
        )

        // All 9 non-overlapping right-side floating pin anchors
        val pins = listOf(
            SpermatoPinAnchor(SpermatoPartId.SPERMATOGONIUM, Vec3(0.16f, Y_ROW1, 0f), 0f, -0.88f),
            SpermatoPinAnchor(SpermatoPartId.MITOSIS_GROWTH, Vec3(0.22f, (Y_ROW1 + Y_ROW2) * 0.5f, 0f), 0.5f, -0.66f),
            SpermatoPinAnchor(SpermatoPartId.PRIMARY_SPERMATOCYTE, Vec3(0.15f, Y_ROW2, 0f), 1f, -0.44f),
            SpermatoPinAnchor(SpermatoPartId.MEIOSIS_I, Vec3(0.16f, (Y_ROW2 + Y_ROW3) * 0.5f, 0f), 1.5f, -0.22f),
            SpermatoPinAnchor(SpermatoPartId.SECONDARY_SPERMATOCYTES, Vec3(0.40f, Y_ROW3, 0f), 2f, 0.00f),
            SpermatoPinAnchor(SpermatoPartId.MEIOSIS_II, Vec3(0.38f, (Y_ROW3 + Y_ROW4) * 0.5f, 0f), 2.5f, 0.22f),
            SpermatoPinAnchor(SpermatoPartId.SPERMATIDS, Vec3(0.58f, Y_ROW4, 0f), 3f, 0.44f),
            SpermatoPinAnchor(SpermatoPartId.SPERMIOGENESIS, Vec3(0.50f, (Y_ROW4 + Y_ROW5) * 0.5f, 0f), 3.5f, 0.66f),
            SpermatoPinAnchor(SpermatoPartId.SPERMATOZOA, Vec3(0.52f, Y_ROW5 - 0.02f, 0f), 4f, 0.88f),
        )

        return SpermatogenesisSceneData(cells, arrows, sperms, brackets, pins)
    }
}

/**
 * Interactive 3D cellular lineage viewport for Spermatogenesis (`bio3d-spermatogenesis`).
 */
@Composable
fun Spermatogenesis3DViewport(
    sceneData: SpermatogenesisSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: SpermatoPartId?,
    onSelectPart: (SpermatoPartId?) -> Unit,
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
            .testTag("spermatogenesis_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val compact = maxWidth < 700.dp

        val cx = widthPx * (if (compact) 0.41f else 0.48f)
        val cy = heightPx * (if (compact) 0.46f else 0.47f)
        val unit = (minOf(widthPx, heightPx) * (if (compact) 0.245f else 0.295f)) * camera.zoomScale

        val yawRad = Math.toRadians(camera.yawDegrees.toDouble())
        val pitchRad = Math.toRadians(camera.pitchDegrees.toDouble())
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()

        fun explodeVec(v: Vec3, rowIndex: Float): Vec3 {
            val centered = 2f - rowIndex
            return Vec3(
                x = v.x,
                y = v.y + centered * 0.14f * explodeFraction,
                z = v.z + (rowIndex - 2f) * 0.08f * explodeFraction,
            )
        }

        fun project(v: Vec3): Offset {
            val rx = v.x * cosY - v.z * sinY
            val rz = v.x * sinY + v.z * cosY
            val ry = v.y * cosP - rz * sinP
            val depth = rz * cosP + v.y * sinP
            val perspective = 5.6f / (5.6f + depth * 0.34f)
            return Offset(cx + rx * unit * perspective, cy - ry * unit * perspective)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Atmospheric dark-obsidian backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(BioTeal.copy(alpha = 0.09f), ObsidianVoid),
                    center = Offset(cx, cy),
                    radius = maxOf(size.width, size.height) * 0.62f,
                )
            )

            // Glowing circular perspective floor grid below Row 5 Spermatozoa
            drawSpermatoFloorGrid(cx, cy + unit * (1.06f + explodeFraction * 0.24f), unit * 2.0f)

            // Draw glowing cyan directional arrows connecting lineage rows
            sceneData.arrows.forEach { arrow ->
                val start = project(explodeVec(arrow.start, arrow.rowIndex))
                val end = project(explodeVec(arrow.end, arrow.rowIndex))
                val isSelected = selectedPart == arrow.partId
                val dimmed = selectedPart != null && !isSelected
                val arrowColor = if (isSelected) BioCyan else arrow.partId.wireColor.copy(alpha = if (dimmed) 0.25f else 0.88f)
                val midWorld = Vec3((arrow.start.x + arrow.end.x) * 0.5f + arrow.curvedX, (arrow.start.y + arrow.end.y) * 0.5f, 0f)
                val ctrl = project(explodeVec(midWorld, arrow.rowIndex))
                val arrowPath = Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                }
                drawPath(arrowPath, arrowColor, style = Stroke(width = (if (isSelected) 3.dp else 2.1.dp).toPx(), cap = StrokeCap.Round))
                // Arrowhead chevron
                val ang = atan2((end.y - ctrl.y).toDouble(), (end.x - ctrl.x).toDouble())
                val headLen = 8.dp.toPx()
                val left = Offset(end.x - (cos(ang - 0.5) * headLen).toFloat(), end.y - (sin(ang - 0.5) * headLen).toFloat())
                val right = Offset(end.x - (cos(ang + 0.5) * headLen).toFloat(), end.y - (sin(ang + 0.5) * headLen).toFloat())
                val headPath = Path().apply { moveTo(end.x, end.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }
                drawPath(headPath, arrowColor)
            }

            // Draw glowing 3D spheres for Rows 1–4
            sceneData.cells.forEach { cell ->
                val p = project(explodeVec(cell.center, cell.rowIndex.toFloat()))
                val rPx = cell.radius * unit
                val isSelected = selectedPart == cell.partId
                val dimmed = selectedPart != null && !isSelected
                val alpha = if (dimmed) 0.30f else 0.96f

                if (wireframeMode) {
                    drawCircle(cell.partId.wireColor.copy(alpha = alpha), radius = rPx, center = p, style = Stroke(width = 1.4.dp.toPx()))
                    drawCircle(cell.partId.wireColor.copy(alpha = alpha * 0.7f), radius = rPx * 0.48f, center = p, style = Stroke(width = 0.9.dp.toPx()))
                } else {
                    // Ambient radial glow halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(cell.outerColor.copy(alpha = alpha * 0.36f), Color.Transparent),
                            center = p,
                            radius = rPx * 1.45f,
                        ),
                        radius = rPx * 1.45f,
                        center = p,
                    )
                    // Translucent glossy outer cytoplasm sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = alpha * 0.58f),
                                cell.outerColor.copy(alpha = alpha * 0.92f),
                                cell.innerColor.copy(alpha = alpha),
                            ),
                            center = Offset(p.x - rPx * 0.28f, p.y - rPx * 0.28f),
                            radius = rPx * 1.25f,
                        ),
                        radius = rPx,
                        center = p,
                    )
                    // Inner nucleus sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(cell.outerColor.copy(alpha = alpha * 0.65f), cell.nucleusColor.copy(alpha = alpha)),
                            center = Offset(p.x - rPx * 0.12f, p.y - rPx * 0.12f),
                            radius = rPx * 0.52f,
                        ),
                        radius = rPx * 0.46f,
                        center = p,
                    )
                    if (isSelected) {
                        drawCircle(BioCyan, radius = rPx + 2.dp.toPx(), center = p, style = Stroke(width = 2.dp.toPx()))
                    } else {
                        drawCircle(Color.White.copy(alpha = alpha * 0.35f), radius = rPx, center = p, style = Stroke(width = 0.9.dp.toPx()))
                    }
                }
            }

            // Draw Row 5 — 4 mature cyan-white Spermatozoa with waving tails
            val spDimmed = selectedPart != null && selectedPart != SpermatoPartId.SPERMATOZOA
            val spColor = Color(0xFFA7EBF5).copy(alpha = if (spDimmed) 0.30f else 0.98f)
            val tailColor = Color(0xFFD5F4FA).copy(alpha = if (spDimmed) 0.24f else 0.88f)
            sceneData.sperms.forEach { sp ->
                val headScreen = project(explodeVec(sp.head, sp.rowIndex.toFloat()))
                val headR = 0.036f * unit
                val tailPath = Path().apply {
                    moveTo(headScreen.x, headScreen.y + headR * 1.15f)
                    cubicTo(
                        headScreen.x - headR * 0.8f, headScreen.y + headR * 3.0f,
                        headScreen.x + headR * 1.0f, headScreen.y + headR * 4.8f,
                        headScreen.x - headR * 0.2f, headScreen.y + headR * 7.2f,
                    )
                }
                drawPath(tailPath, tailColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawOval(
                    color = spColor,
                    topLeft = Offset(headScreen.x - headR * 0.82f, headScreen.y - headR * 1.25f),
                    size = Size(headR * 1.64f, headR * 2.5f),
                    style = if (wireframeMode) Stroke(width = 1.2.dp.toPx()) else androidx.compose.ui.graphics.drawscope.Fill,
                )
            }

            // Draw subtle left-side phase brackets
            val bx = cx - unit * (if (compact) 0.72f else 0.90f)
            sceneData.brackets.forEach { br ->
                val yTop = project(explodeVec(Vec3(0f, br.yTop, 0f), br.topRow.toFloat())).y
                val yBot = project(explodeVec(Vec3(0f, br.yBottom, 0f), br.bottomRow.toFloat())).y
                val sel = selectedPart == br.partId
                val bc = if (sel) BioCyan else SlateLight.copy(alpha = 0.45f)
                val tick = 7.dp.toPx()
                drawLine(bc, Offset(bx, yTop), Offset(bx, yBot), strokeWidth = 1.2.dp.toPx())
                drawLine(bc, Offset(bx, yTop), Offset(bx + tick, yTop), strokeWidth = 1.2.dp.toPx())
                drawLine(bc, Offset(bx, yBot), Offset(bx + tick, yBot), strokeWidth = 1.2.dp.toPx())
            }

            // Right-side leader lines linking all 9 callouts
            val cardLeftEdge = cx + unit * (if (compact) 0.78f else 0.96f)
            sceneData.pins.forEach { pin ->
                val anchorScreen = project(explodeVec(pin.anchor, pin.rowIndex))
                val isSelected = selectedPart == pin.partId
                val lineColor = if (isSelected) BioCyan else BioTeal.copy(alpha = 0.76f)
                val cardY = cy + pin.calloutSlotY * unit * (if (compact) 1.18f else 1.05f)
                drawLine(lineColor, anchorScreen, Offset(cardLeftEdge, cardY), strokeWidth = (if (isSelected) 2.2.dp else 1.3.dp).toPx(), cap = StrokeCap.Round)
                drawCircle(color = ObsidianVoid, radius = 4.dp.toPx(), center = anchorScreen)
                drawCircle(color = lineColor, radius = 2.6.dp.toPx(), center = anchorScreen)
            }
        }

        // Left-side phase bracket labels (compact hidden if very tight)
        if (!compact) {
            sceneData.brackets.forEach { br ->
                val yTop = project(explodeVec(Vec3(0f, br.yTop, 0f), br.topRow.toFloat())).y
                val yBot = project(explodeVec(Vec3(0f, br.yBottom, 0f), br.bottomRow.toFloat())).y
                val midY = (yTop + yBot) * 0.5f - with(density) { 18.dp.toPx() }
                val lx = (cx - unit * 0.94f - with(density) { 134.dp.toPx() }).coerceAtLeast(with(density) { 12.dp.toPx() })
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .offset { IntOffset(lx.roundToInt(), midY.roundToInt()) }
                        .widthIn(min = 120.dp, max = 128.dp),
                ) {
                    Text(
                        text = br.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedPart == br.partId) BioCyan else IceWhite.copy(alpha = 0.92f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    br.subLabel?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateLight.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Interactive 48.dp touch target pins + all 9 non-overlapping right-side callout cards
        val cardLeftEdge = cx + unit * (if (compact) 0.78f else 0.96f)
        sceneData.pins.forEach { pin ->
            val anchorScreen = project(explodeVec(pin.anchor, pin.rowIndex))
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
                    .testTag("spermato_pin_${pin.partId.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 11.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioCyan else pin.partId.wireColor)
                        .border(1.5.dp, ObsidianVoid, CircleShape)
                )
            }

            val cardWidthPx = with(density) { (if (compact) 142.dp else 196.dp).toPx() }
            val cardHeightPx = with(density) { 42.dp.toPx() }
            val cardX = cardLeftEdge.coerceIn(with(density) { 8.dp.toPx() }, widthPx - cardWidthPx - with(density) { 8.dp.toPx() })
            val cardY = (cy + pin.calloutSlotY * unit * (if (compact) 1.18f else 1.05f) - cardHeightPx * 0.5f)
                .coerceIn(with(density) { 96.dp.toPx() }, heightPx - cardHeightPx - with(density) { 78.dp.toPx() })

            Surface(
                modifier = Modifier
                    .offset { IntOffset(cardX.roundToInt(), cardY.roundToInt()) }
                    .widthIn(max = if (compact) 146.dp else 204.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("spermato_callout_${pin.partId.name.lowercase()}"),
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) BioTealContainer.copy(alpha = 0.94f) else ObsidianSurface.copy(alpha = 0.88f),
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) BioCyan else ObsidianOutline),
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) {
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

private fun DrawScope.drawSpermatoFloorGrid(cx: Float, cy: Float, radiusX: Float) {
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
