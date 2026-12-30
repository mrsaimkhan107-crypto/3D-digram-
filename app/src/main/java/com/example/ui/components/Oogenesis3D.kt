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
import androidx.compose.ui.graphics.PathEffect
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
 * Class 12 NCERT Oogenesis cellular lineage stages & unequal divisions.
 */
enum class OogenesisPartId(
    val title: String,
    val shortLabel: String,
    val ncertDescription: String,
    val wireColor: Color,
) {
    OOGONIUM(
        title = "Oogonium",
        shortLabel = "2n = 46",
        ncertDescription = "Diploid gamete mother cells formed within each fetal ovary.",
        wireColor = Color(0xFFD57CF0),
    ),
    PRIMARY_OOCYTE(
        title = "Primary Oocyte",
        shortLabel = "2n = 46 • Prophase I",
        ncertDescription = "Arrested temporarily at Prophase I of Meiosis I.",
        wireColor = Color(0xFF938FF5),
    ),
    MEIOSIS_I(
        title = "Meiosis I (Unequal)",
        shortLabel = "Prior to Ovulation",
        ncertDescription = "Completed prior to ovulation inside tertiary follicle.",
        wireColor = Color(0xFF6DD9EC),
    ),
    FIRST_POLAR_BODY(
        title = "First Polar Body",
        shortLabel = "n",
        ncertDescription = "Tiny haploid cell formed during unequal Meiosis I.",
        wireColor = Color(0xFF9FB2C4),
    ),
    SECONDARY_OOCYTE(
        title = "Secondary Oocyte",
        shortLabel = "n = 23",
        ncertDescription = "Large haploid cell retaining bulk of nutrient-rich cytoplasm.",
        wireColor = Color(0xFF5DC7EE),
    ),
    MEIOSIS_II(
        title = "Meiosis II (Unequal)",
        shortLabel = "At Fertilization",
        ncertDescription = "Completed only when sperm enters the secondary oocyte.",
        wireColor = Color(0xFF66DFE8),
    ),
    SECOND_POLAR_BODY(
        title = "Second Polar Body",
        shortLabel = "n",
        ncertDescription = "Tiny haploid cell discarded during Meiosis II.",
        wireColor = Color(0xFFA8BACD),
    ),
    OVUM(
        title = "Ovum / Ootid",
        shortLabel = "n = 23",
        ncertDescription = "Single large functional female gamete produced per primary oocyte.",
        wireColor = Color(0xFFF3B778),
    ),
}

data class OogenesisCellNode(
    val center: Vec3,
    val radius: Float,
    val outerColor: Color,
    val innerColor: Color,
    val nucleusColor: Color,
    val partId: OogenesisPartId,
    val rowIndex: Float, // vertical band anchor for explode spacing
    val isFaded: Boolean = false,
)

data class OogenesisArrow(
    val start: Vec3,
    val end: Vec3,
    val curveOffsetX: Float,
    val partId: OogenesisPartId,
    val rowIndex: Float,
    val isDashed: Boolean = false,
    val color: Color = Color(0xFF7BE8F5),
)

data class OogenesisBracket(
    val label: String,
    val subLabel: String,
    val yTop: Float,
    val yBottom: Float,
    val topRow: Float,
    val bottomRow: Float,
    val accentColor: Color,
    val partId: OogenesisPartId,
)

data class OogenesisPinAnchor(
    val partId: OogenesisPartId,
    val anchor: Vec3,
    val rowIndex: Float,
    val calloutSlotY: Float, // normalized [-1..1]
)

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-oogenesis`.
 */
class OogenesisSceneData(
    cells: List<OogenesisCellNode>,
    arrows: List<OogenesisArrow>,
    brackets: List<OogenesisBracket>,
    pins: List<OogenesisPinAnchor>,
    val arrestGateCenter: Vec3,
) {
    private var _cells: MutableList<OogenesisCellNode>? = cells.toMutableList()
    private var _arrows: MutableList<OogenesisArrow>? = arrows.toMutableList()
    private var _brackets: MutableList<OogenesisBracket>? = brackets.toMutableList()
    private var _pins: MutableList<OogenesisPinAnchor>? = pins.toMutableList()

    val cells: List<OogenesisCellNode> get() = _cells.orEmpty()
    val arrows: List<OogenesisArrow> get() = _arrows.orEmpty()
    val brackets: List<OogenesisBracket> get() = _brackets.orEmpty()
    val pins: List<OogenesisPinAnchor> get() = _pins.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = OogenesisPartId.entries.map { part ->
            OogenesisDisposable("geo_oogen_${part.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            OogenesisDisposable("mat_oogonium_magenta") { disposeAll() },
            OogenesisDisposable("mat_primary_oocyte_violet") { disposeAll() },
            OogenesisDisposable("mat_secondary_oocyte_cyan") { disposeAll() },
            OogenesisDisposable("mat_ovum_amber_pink") { disposeAll() },
            OogenesisDisposable("mat_polar_body_silver") { disposeAll() },
        )
        val textures = listOf(
            OogenesisDisposable("tex_oogen_sphere_gloss") { disposeAll() },
            OogenesisDisposable("tex_oogen_arrow_glow") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _cells?.clear()
        _arrows?.clear()
        _brackets?.clear()
        _pins?.clear()
        _cells = null
        _arrows = null
        _brackets = null
        _pins = null
        isDisposed = true
    }
}

private class OogenesisDisposable(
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
 * Pure-Kotlin procedural 3D builder for the Oogenesis female gametogenesis lineage flowchart.
 */
object OogenesisBuilder {

    // Top-to-bottom Y positions across the 3 life stages
    private const val Y_OOGONIUM = 0.90f
    private const val Y_PRIMARY_OOCYTE = 0.36f
    private const val Y_ARREST_GATE = -0.02f
    private const val Y_SECONDARY_OOCYTE = -0.34f
    private const val Y_POLAR_DEGEN = -0.58f
    private const val Y_OVUM = -0.84f

    fun build(): OogenesisSceneData {
        val cells = listOf(
            // Fetal Life — Oogonium (2n = 46)
            OogenesisCellNode(
                center = Vec3(-0.08f, Y_OOGONIUM, 0.04f),
                radius = 0.21f,
                outerColor = Color(0xFFD97BF0),
                innerColor = Color(0xFF9C42BF),
                nucleusColor = Color(0xFFF3B5FA),
                partId = OogenesisPartId.OOGONIUM,
                rowIndex = 0f,
            ),
            // Fetal Life — Primary Oocyte (2n = 46, arrested at Prophase I)
            OogenesisCellNode(
                center = Vec3(-0.08f, Y_PRIMARY_OOCYTE, 0.04f),
                radius = 0.22f,
                outerColor = Color(0xFF9C93F8),
                innerColor = Color(0xFF5655BE),
                nucleusColor = Color(0xFFD4D0FF),
                partId = OogenesisPartId.PRIMARY_OOCYTE,
                rowIndex = 1f,
            ),
            // Puberty — Secondary Oocyte (n = 23, large nutrient-rich haploid cell)
            OogenesisCellNode(
                center = Vec3(-0.28f, Y_SECONDARY_OOCYTE, 0.06f),
                radius = 0.21f,
                outerColor = Color(0xFF6AD5F5),
                innerColor = Color(0xFF287FA8),
                nucleusColor = Color(0xFFCFF4FF),
                partId = OogenesisPartId.SECONDARY_OOCYTE,
                rowIndex = 2.6f,
            ),
            // Puberty — First Polar Body (n, tiny haploid cell from unequal Meiosis I)
            OogenesisCellNode(
                center = Vec3(0.24f, Y_SECONDARY_OOCYTE - 0.04f, -0.02f),
                radius = 0.085f,
                outerColor = Color(0xFFB3C3D4),
                innerColor = Color(0xFF5A6B7D),
                nucleusColor = Color(0xFFE7EFF7),
                partId = OogenesisPartId.FIRST_POLAR_BODY,
                rowIndex = 2.6f,
            ),
            // Optional degenerating polar bodies (from First Polar Body dashed arrows)
            OogenesisCellNode(
                center = Vec3(0.14f, Y_POLAR_DEGEN - 0.02f, -0.04f),
                radius = 0.046f,
                outerColor = Color(0xFF8EA1B4),
                innerColor = Color(0xFF435262),
                nucleusColor = Color(0xFFCBD7E3),
                partId = OogenesisPartId.FIRST_POLAR_BODY,
                rowIndex = 3.2f,
                isFaded = true,
            ),
            OogenesisCellNode(
                center = Vec3(0.36f, Y_POLAR_DEGEN - 0.02f, -0.04f),
                radius = 0.046f,
                outerColor = Color(0xFF8EA1B4),
                innerColor = Color(0xFF435262),
                nucleusColor = Color(0xFFCBD7E3),
                partId = OogenesisPartId.FIRST_POLAR_BODY,
                rowIndex = 3.2f,
                isFaded = true,
            ),
            // Fertilization — Ovum / Ootid (n = 23, large amber-gold/pink functional gamete)
            OogenesisCellNode(
                center = Vec3(-0.34f, Y_OVUM, 0.08f),
                radius = 0.22f,
                outerColor = Color(0xFFF6C285),
                innerColor = Color(0xFFC9736D),
                nucleusColor = Color(0xFFFFD8A8),
                partId = OogenesisPartId.OVUM,
                rowIndex = 4f,
            ),
            // Fertilization — Second Polar Body (n, tiny haploid cell discarded during Meiosis II)
            OogenesisCellNode(
                center = Vec3(-0.02f, Y_OVUM + 0.03f, 0.0f),
                radius = 0.082f,
                outerColor = Color(0xFFB3C3D4),
                innerColor = Color(0xFF5A6B7D),
                nucleusColor = Color(0xFFE7EFF7),
                partId = OogenesisPartId.SECOND_POLAR_BODY,
                rowIndex = 4f,
            ),
        )

        val arrows = listOf(
            // Mitosis & Differentiation: Oogonium -> Primary Oocyte
            OogenesisArrow(
                start = Vec3(-0.08f, Y_OOGONIUM - 0.21f, 0.04f),
                end = Vec3(-0.08f, Y_PRIMARY_OOCYTE + 0.24f, 0.04f),
                curveOffsetX = 0f,
                partId = OogenesisPartId.OOGONIUM,
                rowIndex = 0.5f,
            ),
            // Primary Oocyte -> Arrest bracket [----]
            OogenesisArrow(
                start = Vec3(-0.08f, Y_PRIMARY_OOCYTE - 0.22f, 0.04f),
                end = Vec3(-0.08f, Y_ARREST_GATE + 0.08f, 0.04f),
                curveOffsetX = 0f,
                partId = OogenesisPartId.PRIMARY_OOCYTE,
                rowIndex = 1.45f,
                color = Color(0xFF6BC7E2),
            ),
            // Unequal Meiosis I -> Secondary Oocyte (large)
            OogenesisArrow(
                start = Vec3(-0.11f, Y_ARREST_GATE - 0.06f, 0.04f),
                end = Vec3(-0.24f, Y_SECONDARY_OOCYTE + 0.22f, 0.05f),
                curveOffsetX = -0.05f,
                partId = OogenesisPartId.MEIOSIS_I,
                rowIndex = 2.0f,
            ),
            // Unequal Meiosis I -> First Polar Body (tiny)
            OogenesisArrow(
                start = Vec3(-0.03f, Y_ARREST_GATE - 0.06f, 0.02f),
                end = Vec3(0.20f, Y_SECONDARY_OOCYTE + 0.08f, -0.01f),
                curveOffsetX = 0.07f,
                partId = OogenesisPartId.MEIOSIS_I,
                rowIndex = 2.0f,
            ),
            // Optional faded dashed arrows from First Polar Body -> two tiny polar bodies
            OogenesisArrow(
                start = Vec3(0.22f, Y_SECONDARY_OOCYTE - 0.13f, -0.02f),
                end = Vec3(0.15f, Y_POLAR_DEGEN + 0.05f, -0.04f),
                curveOffsetX = -0.02f,
                partId = OogenesisPartId.FIRST_POLAR_BODY,
                rowIndex = 2.95f,
                isDashed = true,
                color = Color(0xFF8AA2B5),
            ),
            OogenesisArrow(
                start = Vec3(0.27f, Y_SECONDARY_OOCYTE - 0.13f, -0.02f),
                end = Vec3(0.35f, Y_POLAR_DEGEN + 0.05f, -0.04f),
                curveOffsetX = 0.02f,
                partId = OogenesisPartId.FIRST_POLAR_BODY,
                rowIndex = 2.95f,
                isDashed = true,
                color = Color(0xFF8AA2B5),
            ),
            // Unequal Meiosis II -> Ovum / Ootid (large)
            OogenesisArrow(
                start = Vec3(-0.31f, Y_SECONDARY_OOCYTE - 0.21f, 0.06f),
                end = Vec3(-0.34f, Y_OVUM + 0.24f, 0.07f),
                curveOffsetX = -0.04f,
                partId = OogenesisPartId.MEIOSIS_II,
                rowIndex = 3.35f,
            ),
            // Unequal Meiosis II -> Second Polar Body (tiny)
            OogenesisArrow(
                start = Vec3(-0.22f, Y_SECONDARY_OOCYTE - 0.20f, 0.04f),
                end = Vec3(-0.06f, Y_OVUM + 0.12f, 0.01f),
                curveOffsetX = 0.06f,
                partId = OogenesisPartId.MEIOSIS_II,
                rowIndex = 3.35f,
            ),
        )

        val brackets = listOf(
            OogenesisBracket(
                label = "Fetal Life",
                subLabel = "Embryonic development",
                yTop = Y_OOGONIUM + 0.19f,
                yBottom = Y_PRIMARY_OOCYTE - 0.16f,
                topRow = 0f,
                bottomRow = 1f,
                accentColor = Color(0xFFC58BF2),
                partId = OogenesisPartId.OOGONIUM,
            ),
            OogenesisBracket(
                label = "Childhood",
                subLabel = "Birth to Puberty Arrest",
                yTop = Y_PRIMARY_OOCYTE - 0.21f,
                yBottom = Y_ARREST_GATE - 0.13f,
                topRow = 1f,
                bottomRow = 2f,
                accentColor = Color(0xFF7B9FD8),
                partId = OogenesisPartId.PRIMARY_OOCYTE,
            ),
            OogenesisBracket(
                label = "Puberty / Adult",
                subLabel = "Ovulation & Fertilization",
                yTop = Y_SECONDARY_OOCYTE + 0.22f,
                yBottom = Y_OVUM - 0.18f,
                topRow = 2.6f,
                bottomRow = 4f,
                accentColor = Color(0xFF6DD9EC),
                partId = OogenesisPartId.MEIOSIS_I,
            ),
        )

        // 8 non-overlapping right-side interactive floating pin anchors
        val pins = listOf(
            OogenesisPinAnchor(OogenesisPartId.OOGONIUM, Vec3(0.12f, Y_OOGONIUM, 0.04f), 0f, -0.80f),
            OogenesisPinAnchor(OogenesisPartId.PRIMARY_OOCYTE, Vec3(0.14f, Y_PRIMARY_OOCYTE, 0.04f), 1f, -0.54f),
            OogenesisPinAnchor(OogenesisPartId.MEIOSIS_I, Vec3(0.08f, Y_ARREST_GATE - 0.15f, 0.04f), 2f, -0.29f),
            OogenesisPinAnchor(OogenesisPartId.FIRST_POLAR_BODY, Vec3(0.33f, Y_SECONDARY_OOCYTE - 0.04f, -0.02f), 2.6f, -0.04f),
            OogenesisPinAnchor(OogenesisPartId.SECONDARY_OOCYTE, Vec3(-0.06f, Y_SECONDARY_OOCYTE - 0.03f, 0.06f), 2.6f, 0.19f),
            OogenesisPinAnchor(OogenesisPartId.MEIOSIS_II, Vec3(-0.14f, (Y_SECONDARY_OOCYTE + Y_OVUM) * 0.5f, 0.04f), 3.35f, 0.42f),
            OogenesisPinAnchor(OogenesisPartId.SECOND_POLAR_BODY, Vec3(0.06f, Y_OVUM + 0.03f, 0.0f), 4f, 0.64f),
            OogenesisPinAnchor(OogenesisPartId.OVUM, Vec3(-0.12f, Y_OVUM, 0.08f), 4f, 0.85f),
        )

        return OogenesisSceneData(
            cells = cells,
            arrows = arrows,
            brackets = brackets,
            pins = pins,
            arrestGateCenter = Vec3(-0.08f, Y_ARREST_GATE, 0.04f),
        )
    }
}

/**
 * Interactive 3D Oogenesis cellular lineage viewport with orbit/zoom, vertical Explode/Layers spacing,
 * wireframe mode, 3 left-side life-stage brackets, arrest pause gate, and 8 non-overlapping NCERT pins.
 */
@Composable
fun Oogenesis3DViewport(
    sceneData: OogenesisSceneData,
    camera: ViewportCameraState,
    explodeFraction: Float,
    wireframeMode: Boolean,
    selectedPart: OogenesisPartId?,
    onSelectPart: (OogenesisPartId?) -> Unit,
    onOrbitCamera: (deltaYaw: Float, deltaPitch: Float) -> Unit,
    onZoomCamera: (zoomFactor: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E2130), ObsidianVoid, Color(0xFF05080D))
                )
            )
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan.x != 0f || pan.y != 0f) {
                        onOrbitCamera(pan.x * 0.35f, -pan.y * 0.25f)
                    }
                    if (zoom != 1f) {
                        onZoomCamera(zoom)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { onSelectPart(null) }
            }
            .testTag("oogenesis_3d_viewport"),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val isWide = maxWidth >= 680.dp

        val centerX = if (isWide) widthPx * 0.44f else widthPx * 0.37f
        val centerY = heightPx * 0.47f
        val baseScale = minOf(widthPx, heightPx) * (if (isWide) 0.34f else 0.37f) * camera.zoomScale

        val yawRad = camera.yawDegrees * (PI.toFloat() / 180f)
        val pitchRad = camera.pitchDegrees * (PI.toFloat() / 180f)
        val explodeGap = explodeFraction * 0.16f

        fun yOffsetForRow(rowIndex: Float): Float = (2.0f - rowIndex) * explodeGap

        fun project(v: Vec3, rowIndex: Float): Pair<Offset, Float> {
            val explodedY = v.y + yOffsetForRow(rowIndex)
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)
            val rx = v.x * cosY + v.z * sinY
            val rz = -v.x * sinY + v.z * cosY
            val cosP = cos(pitchRad)
            val sinP = sin(pitchRad)
            val ry = explodedY * cosP - rz * sinP
            val rz2 = explodedY * sinP + rz * cosP
            val perspective = 3.9f / (3.9f - rz2.coerceIn(-2.0f, 2.2f))
            return Pair(
                Offset(centerX + rx * baseScale * perspective, centerY - ry * baseScale * perspective),
                perspective,
            )
        }

        val calloutAnchorX = if (isWide) {
            (centerX + baseScale * 1.18f).coerceAtMost(widthPx - with(density) { 186.dp.toPx() })
        } else {
            (centerX + baseScale * 0.90f).coerceAtMost(widthPx - with(density) { 150.dp.toPx() })
        }
        val bracketX = (centerX - baseScale * 0.96f).coerceAtLeast(with(density) { 88.dp.toPx() })

        // Precompute projected right-side pin positions
        val projectedPins = sceneData.pins.map { pin ->
            val (pt, _) = project(pin.anchor, pin.rowIndex)
            val labelCenterY = (centerY + pin.calloutSlotY * baseScale * 1.00f)
                .coerceIn(with(density) { 96.dp.toPx() }, heightPx - with(density) { 126.dp.toPx() })
            Triple(pin, pt, Offset(calloutAnchorX, labelCenterY))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Circular perspective grid base beneath the Ovum
            drawOogenesisGridBase(centerX, centerY + baseScale * (0.98f + explodeGap * 2.2f), baseScale * 1.48f)

            // Left-side life-stage brackets
            sceneData.brackets.forEach { bracket ->
                val yTopPt = project(Vec3(0f, bracket.yTop, 0f), bracket.topRow).first.y
                val yBotPt = project(Vec3(0f, bracket.yBottom, 0f), bracket.bottomRow).first.y
                val tick = 10.dp.toPx()
                val isSelected = selectedPart == bracket.partId
                val color = if (isSelected) BioCyan else bracket.accentColor.copy(alpha = 0.72f)
                val sw = if (isSelected) 2.2.dp.toPx() else 1.4.dp.toPx()
                drawLine(color, Offset(bracketX, yTopPt), Offset(bracketX + tick, yTopPt), sw, StrokeCap.Round)
                drawLine(color, Offset(bracketX, yTopPt), Offset(bracketX, yBotPt), sw, StrokeCap.Round)
                drawLine(color, Offset(bracketX, yBotPt), Offset(bracketX + tick, yBotPt), sw, StrokeCap.Round)
            }

            // Arrest pause bracket [----] between Primary Oocyte and Meiosis I
            val (gateCenter, gatePersp) = project(sceneData.arrestGateCenter, 1.85f)
            drawArrestPauseGate(gateCenter, baseScale * 0.14f * gatePersp, wireframeMode)

            // Solid & dashed cyan directional arrows
            sceneData.arrows.forEach { arrow ->
                val (s, _) = project(arrow.start, arrow.rowIndex)
                val (e, _) = project(arrow.end, arrow.rowIndex)
                val highlighted = selectedPart == arrow.partId
                drawOogenesisArrow(
                    start = s,
                    end = e,
                    curveX = arrow.curveOffsetX * baseScale,
                    color = if (highlighted) BioCyan else arrow.color,
                    wireframe = wireframeMode,
                    isDashed = arrow.isDashed,
                    highlighted = highlighted,
                )
            }

            // Depth-sorted glowing translucent 3D cells
            val sortedCells = sceneData.cells
                .map { cell ->
                    val (pt, persp) = project(cell.center, cell.rowIndex)
                    Triple(cell, pt, persp)
                }
                .sortedBy { it.third }

            sortedCells.forEach { (cell, pt, persp) ->
                val r = cell.radius * baseScale * persp
                val isSelected = selectedPart == cell.partId
                drawGlowingOogenesisCell(cell, pt, r, wireframeMode, isSelected)
            }

            // Leader lines from each pin anchor to its right-side callout badge
            projectedPins.forEach { (pin, anchorPt, labelPt) ->
                val isSelected = selectedPart == pin.partId
                val lineColor = if (isSelected) BioCyan else pin.partId.wireColor.copy(alpha = 0.72f)
                drawLine(
                    color = lineColor,
                    start = anchorPt,
                    end = labelPt,
                    strokeWidth = if (isSelected) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = if (isSelected) BioCyan else pin.partId.wireColor,
                    radius = if (isSelected) 4.2.dp.toPx() else 3.dp.toPx(),
                    center = anchorPt,
                )
            }
        }

        // Left-side life-stage text labels
        sceneData.brackets.forEach { bracket ->
            val yTopPt = project(Vec3(0f, bracket.yTop, 0f), bracket.topRow).first.y
            val yBotPt = project(Vec3(0f, bracket.yBottom, 0f), bracket.bottomRow).first.y
            val midY = ((yTopPt + yBotPt) * 0.5f).coerceIn(
                with(density) { 96.dp.toPx() },
                heightPx - with(density) { 126.dp.toPx() },
            )
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (bracketX - with(density) { 112.dp.toPx() }).roundToInt().coerceAtLeast(8),
                            y = (midY - with(density) { 16.dp.toPx() }).roundToInt(),
                        )
                    }
                    .widthIn(max = 104.dp),
            ) {
                Text(
                    text = bracket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = IceWhite.copy(alpha = 0.92f),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = bracket.subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateLight.copy(alpha = 0.74f),
                    fontWeight = FontWeight.Normal,
                )
            }
        }

        // Interactive 48.dp touch target pin dots on the cells/arrows
        projectedPins.forEach { (pin, anchorPt, _) ->
            val isSelected = selectedPart == pin.partId
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (anchorPt.x - with(density) { 24.dp.toPx() }).roundToInt(),
                            y = (anchorPt.y - with(density) { 24.dp.toPx() }).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Inspect ${pin.partId.title}",
                    ) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("oogenesis_pin_${pin.partId.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 12.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) BioCyan else pin.partId.wireColor.copy(alpha = 0.85f))
                        .border(1.dp, ObsidianVoid, CircleShape),
                )
            }
        }

        // Right-side non-overlapping interactive callout cards
        projectedPins.forEach { (pin, _, labelPt) ->
            val isSelected = selectedPart == pin.partId
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) BioTealContainer.copy(alpha = 0.95f) else ObsidianSurface.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) BioCyan else ObsidianOutline.copy(alpha = 0.75f),
                ),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = labelPt.x.roundToInt(),
                            y = (labelPt.y - with(density) { 24.dp.toPx() }).roundToInt(),
                        )
                    }
                    .size(width = if (isWide) 172.dp else 140.dp, height = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Select ${pin.partId.title}",
                    ) {
                        onSelectPart(if (isSelected) null else pin.partId)
                    }
                    .testTag("oogenesis_callout_${pin.partId.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = pin.partId.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) BioTeal else IceWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Text(
                        text = pin.partId.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateLight.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawOogenesisGridBase(cx: Float, cy: Float, rx: Float) {
    val ry = rx * 0.28f
    val ringColor = BioCyan.copy(alpha = 0.22f)
    for (i in 1..4) {
        val f = i / 4f
        drawOval(
            color = ringColor.copy(alpha = 0.08f + f * 0.14f),
            topLeft = Offset(cx - rx * f, cy - ry * f),
            size = Size(rx * 2f * f, ry * 2f * f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
    for (deg in 0 until 360 step 30) {
        val rad = deg * (PI.toFloat() / 180f)
        drawLine(
            color = ringColor.copy(alpha = 0.14f),
            start = Offset(cx, cy),
            end = Offset(cx + cos(rad) * rx, cy + sin(rad) * ry),
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}

private fun DrawScope.drawArrestPauseGate(center: Offset, halfW: Float, wireframe: Boolean) {
    val halfH = halfW * 0.36f
    val color = if (wireframe) BioCyan else Color(0xFF83C9E2)
    val sw = 1.7.dp.toPx()
    // Left bracket [
    drawLine(color, Offset(center.x - halfW, center.y - halfH), Offset(center.x - halfW, center.y + halfH), sw, StrokeCap.Round)
    drawLine(color, Offset(center.x - halfW, center.y - halfH), Offset(center.x - halfW * 0.65f, center.y - halfH), sw, StrokeCap.Round)
    drawLine(color, Offset(center.x - halfW, center.y + halfH), Offset(center.x - halfW * 0.65f, center.y + halfH), sw, StrokeCap.Round)
    // Right bracket ]
    drawLine(color, Offset(center.x + halfW, center.y - halfH), Offset(center.x + halfW, center.y + halfH), sw, StrokeCap.Round)
    drawLine(color, Offset(center.x + halfW, center.y - halfH), Offset(center.x + halfW * 0.65f, center.y - halfH), sw, StrokeCap.Round)
    drawLine(color, Offset(center.x + halfW, center.y + halfH), Offset(center.x + halfW * 0.65f, center.y + halfH), sw, StrokeCap.Round)
    // Dashed pause bar ----
    drawLine(
        color = color.copy(alpha = 0.9f),
        start = Offset(center.x - halfW * 0.52f, center.y),
        end = Offset(center.x + halfW * 0.52f, center.y),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
    )
}

private fun DrawScope.drawOogenesisArrow(
    start: Offset,
    end: Offset,
    curveX: Float,
    color: Color,
    wireframe: Boolean,
    isDashed: Boolean,
    highlighted: Boolean,
) {
    val ctrl = Offset((start.x + end.x) * 0.5f + curveX, (start.y + end.y) * 0.5f)
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    }
    val alpha = if (isDashed) 0.48f else 0.92f
    val effect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(7f, 6f)) else null
    if (!wireframe && !isDashed) {
        drawPath(
            path = path,
            color = color.copy(alpha = if (highlighted) 0.44f else 0.22f),
            style = Stroke(width = if (highlighted) 7.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
    drawPath(
        path = path,
        color = color.copy(alpha = alpha),
        style = Stroke(
            width = if (highlighted) 2.5.dp.toPx() else if (isDashed) 1.4.dp.toPx() else 2.0.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = effect,
        ),
    )

    // Arrowhead
    val angle = atan2(end.y - ctrl.y, end.x - ctrl.x)
    val headLen = if (isDashed) 6.dp.toPx() else 8.dp.toPx()
    val spread = 0.52f
    val head = Path().apply {
        moveTo(end.x, end.y)
        lineTo(end.x - headLen * cos(angle - spread), end.y - headLen * sin(angle - spread))
        lineTo(end.x - headLen * cos(angle + spread), end.y - headLen * sin(angle + spread))
        close()
    }
    if (wireframe || isDashed) {
        drawPath(head, color.copy(alpha = alpha), style = Stroke(width = 1.2.dp.toPx()))
    } else {
        drawPath(head, color.copy(alpha = 0.95f))
    }
}

private fun DrawScope.drawGlowingOogenesisCell(
    cell: OogenesisCellNode,
    center: Offset,
    radius: Float,
    wireframe: Boolean,
    isSelected: Boolean,
) {
    val alphaScale = if (cell.isFaded) 0.42f else 1f
    if (wireframe) {
        drawCircle(
            color = (if (isSelected) BioCyan else cell.outerColor).copy(alpha = alphaScale),
            radius = radius,
            center = center,
            style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.4.dp.toPx()),
        )
        drawOval(
            color = cell.outerColor.copy(alpha = 0.45f * alphaScale),
            topLeft = Offset(center.x - radius, center.y - radius * 0.34f),
            size = Size(radius * 2f, radius * 0.68f),
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = cell.nucleusColor.copy(alpha = 0.72f * alphaScale),
            radius = radius * 0.42f,
            center = center,
            style = Stroke(width = 1.1.dp.toPx()),
        )
        return
    }

    // Outer ambient glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                cell.outerColor.copy(alpha = (if (isSelected) 0.56f else 0.30f) * alphaScale),
                Color.Transparent,
            ),
            center = center,
            radius = radius * 1.46f,
        ),
        radius = radius * 1.46f,
        center = center,
    )

    // Translucent cytoplasm body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                cell.outerColor.copy(alpha = 0.92f * alphaScale),
                cell.innerColor.copy(alpha = 0.84f * alphaScale),
                cell.innerColor.copy(alpha = 0.46f * alphaScale),
            ),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.25f,
        ),
        radius = radius,
        center = center,
    )

    // Inner nucleus sphere
    val nucCenter = Offset(center.x - radius * 0.04f, center.y + radius * 0.03f)
    val nucR = radius * 0.45f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                cell.nucleusColor.copy(alpha = 0.96f * alphaScale),
                cell.innerColor.copy(alpha = 0.90f * alphaScale),
            ),
            center = Offset(nucCenter.x - nucR * 0.28f, nucCenter.y - nucR * 0.28f),
            radius = nucR * 1.2f,
        ),
        radius = nucR,
        center = nucCenter,
    )

    // Specular rim & highlight dot
    drawCircle(
        color = (if (isSelected) BioCyan else Color.White.copy(alpha = 0.55f)).copy(alpha = alphaScale),
        radius = radius,
        center = center,
        style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.2.dp.toPx()),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f * alphaScale),
        radius = radius * 0.14f,
        center = Offset(center.x - radius * 0.36f, center.y - radius * 0.36f),
    )
}
