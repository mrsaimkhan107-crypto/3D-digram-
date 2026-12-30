package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DisposableResource
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private val LhGold = Color(0xFFF5C94C)
private val FshCyan = Color(0xFF3DD5F3)
private val EstrogenPink = Color(0xFFF06A9E)
private val ProgesteroneGreen = Color(0xFF4ADE80)
private val MenstrualTint = Color(0xFF6B2D36)
private val FollicularTint = Color(0xFF1A4357)
private val LutealTint = Color(0xFF302B5B)
private val EndometriumCoral = Color(0xFFD67E75)
private val EndometriumDeep = Color(0xFF9C4246)
private val SpiralArteryRed = Color(0xFFE05258)
private val VenousBlue = Color(0xFF4C8CD9)

/**
 * 4 synchronized phases across the 28-day human menstrual cycle.
 */
enum class MenstrualPhase(
    val title: String,
    val dayRange: String,
    val bannerColor: Color,
    val accentColor: Color,
) {
    MENSTRUAL("Menstrual Phase", "Days 1–5", MenstrualTint, Color(0xFFE58A8C)),
    FOLLICULAR("Follicular / Proliferative Phase", "Days 6–13", FollicularTint, FshCyan),
    OVULATION("Day 14 • OVULATION", "LH Surge • Ovum Release", Color(0xFF4E421B), LhGold),
    LUTEAL("Luteal / Secretory Phase", "Days 15–28", LutealTint, Color(0xFFACA0F0)),
}

/**
 * 4 tap-to-inspect stacked bands synchronized to the vertical day cursor.
 */
enum class MenstrualBandId(val label: String) {
    PITUITARY_HORMONES("Pituitary\nHormones"),
    OVARIAN_EVENTS("Ovarian\nEvents"),
    OVARIAN_HORMONES("Ovarian\nHormones"),
    UTERINE_EVENTS("Uterine Events\n(Endometrium)"),
}

/**
 * Deterministic Class 12 NCERT physiological hormone & tissue curves for Days 1–28.
 */
object MenstrualCycleEngine {

    fun phaseForDay(day: Int): MenstrualPhase = when {
        day <= 5 -> MenstrualPhase.MENSTRUAL
        day <= 13 -> MenstrualPhase.FOLLICULAR
        day == 14 -> MenstrualPhase.OVULATION
        else -> MenstrualPhase.LUTEAL
    }

    /** Normalized [0f..1f] LH curve with sharp surge peak on Day 14. */
    fun lhLevel(day: Float): Float {
        val d = day.coerceIn(1f, 28f)
        val surge = 0.78f * exp(-((d - 14f) * (d - 14f)) / 1.25f)
        val base = 0.16f + 0.04f * sin((d / 28f) * PI.toFloat())
        return (base + surge).coerceIn(0.08f, 0.96f)
    }

    /** Normalized [0f..1f] FSH curve with early rise and smaller Day 14 peak. */
    fun fshLevel(day: Float): Float {
        val d = day.coerceIn(1f, 28f)
        val early = 0.14f * exp(-((d - 4f) * (d - 4f)) / 12f)
        val peak = 0.42f * exp(-((d - 14f) * (d - 14f)) / 1.85f)
        val base = 0.12f
        return (base + early + peak).coerceIn(0.08f, 0.72f)
    }

    /** Normalized [0f..1f] Estrogen curve peaking just before Day 14 with luteal bump. */
    fun estrogenLevel(day: Float): Float {
        val d = day.coerceIn(1f, 28f)
        val preOvulatory = 0.68f * exp(-((d - 12.8f) * (d - 12.8f)) / 8.5f)
        val lutealBump = 0.36f * exp(-((d - 21f) * (d - 21f)) / 16f)
        val base = 0.13f
        return (base + preOvulatory + lutealBump).coerceIn(0.08f, 0.90f)
    }

    /** Normalized [0f..1f] Progesterone curve plateauing Days 15–26, dropping at Day 28. */
    fun progesteroneLevel(day: Float): Float {
        val d = day.coerceIn(1f, 28f)
        val rise = 1f / (1f + exp(-(d - 16.5f) * 0.95f))
        val fall = 1f / (1f + exp((d - 25.4f) * 1.45f))
        val base = 0.08f
        return (base + 0.76f * rise * fall).coerceIn(0.06f, 0.88f)
    }

    /** Normalized [0.16f..0.90f] endometrium mucosal thickness across Days 1–28. */
    fun endometriumThickness(day: Float): Float {
        val d = day.coerceIn(1f, 28f)
        return when {
            d <= 5f -> 0.46f - (d - 1f) / 4f * 0.28f
            d <= 14f -> 0.18f + (d - 5f) / 9f * 0.46f
            d <= 25f -> 0.64f + sin(((d - 14f) / 11f) * PI.toFloat() * 0.65f) * 0.20f
            else -> 0.82f - ((d - 25f) / 3f) * 0.32f
        }.coerceIn(0.16f, 0.86f)
    }

    /** Exact Class 12 NCERT notes synchronized to Day 1–28 and optional tapped band. */
    fun ncertNoteFor(day: Int, band: MenstrualBandId?): String {
        val d = day.coerceIn(1, 28)
        if (band != null) {
            return when (band) {
                MenstrualBandId.PITUITARY_HORMONES -> when {
                    d == 14 -> "Pituitary (Day 14): LH Surge triggers rupture of Graafian follicle and release of ovum (Ovulation)."
                    d in 1..5 -> "Pituitary (Days 1–5): Low LH & FSH levels after corpus luteum regression; FSH begins to rise gently."
                    d in 6..13 -> "Pituitary (Days 6–13): FSH stimulates follicular growth in the ovary; rising estrogen feeds back to trigger the Day 14 surge."
                    else -> "Pituitary (Days 15–28): High progesterone & estrogen suppress LH and FSH via negative feedback."
                }
                MenstrualBandId.OVARIAN_EVENTS -> when {
                    d == 14 -> "Ovary (Day 14): Mature Graafian follicle ruptures, releasing the secondary oocyte (Ovulation)."
                    d in 1..5 -> "Ovary (Days 1–5): Primordial & primary follicles begin early gonadotropin-sensitive development."
                    d in 6..10 -> "Ovary (Days 6–10): Developing follicles enlarge with granulosa layers and forming fluid-filled antrum."
                    d in 11..13 -> "Ovary (Days 11–13): Mature Graafian follicle reaches maximum size with eccentric oocyte and large antrum."
                    d in 15..22 -> "Ovary (Days 15–22): Ruptured follicle transforms into the golden Corpus Luteum secreting progesterone."
                    else -> "Ovary (Days 23–28): Without fertilization, Corpus Luteum degenerates into pale fibrous Corpus Albicans."
                }
                MenstrualBandId.OVARIAN_HORMONES -> when {
                    d == 14 -> "Ovarian Hormones (Day 14): Estrogen drops sharply after its pre-ovulatory peak; progesterone begins to climb."
                    d in 1..5 -> "Ovarian Hormones (Days 1–5): Both estrogen and progesterone are at their lowest baseline levels."
                    d in 6..13 -> "Ovarian Hormones (Days 6–13): Growing follicles secrete increasing estrogen, driving uterine regeneration."
                    d in 15..26 -> "Ovarian Hormones (Days 15–26): Corpus luteum secretes large amounts of Progesterone essential for maintaining endometrium."
                    else -> "Ovarian Hormones (Days 27–28): Corpus luteum regression causes a steep drop in progesterone and estrogen."
                }
                MenstrualBandId.UTERINE_EVENTS -> when {
                    d in 1..5 -> "Uterus (Days 1–5): Menses — functional layer of endometrium and blood vessels shed (3–5 days)."
                    d in 6..13 -> "Uterus (Days 6–13): Proliferative phase — endometrium regenerates and thickens under rising estrogen."
                    d == 14 -> "Uterus (Day 14): Endometrium is primed and vascularized awaiting possible fertilization."
                    d in 15..26 -> "Uterus (Days 15–26): Secretory phase — thick, folded, vascular endometrium maintained by progesterone for implantation."
                    else -> "Uterus (Days 27–28): Withdrawal of progesterone triggers spiral artery constriction and impending endometrial breakdown."
                }
            }
        }

        return when {
            d in 1..5 -> "Menstrual Phase (Day $d): Breakdown and shedding of uterine endometrium lining and blood vessels due to low progesterone."
            d in 6..10 -> "Follicular Phase (Day $d): FSH stimulates growing ovarian follicles to secrete Estrogen, rebuilding the endometrium (Proliferation)."
            d in 11..13 -> "Follicular Phase (Day $d): Mature Graafian follicle peaks Estrogen secretion, priming pituitary for the LH Surge."
            d == 14 -> "LH Surge triggers rupture of Graafian follicle and release of ovum (Ovulation)."
            d in 15..26 -> "Luteal Phase (Day $d): Corpus luteum secretes large amounts of Progesterone essential for maintaining endometrium."
            else -> "Late Luteal Phase (Day $d): Corpus luteum regresses into Corpus Albicans; falling progesterone triggers endometrial breakdown."
        }
    }
}

/**
 * Self-contained disposable scene package registered with MemoryManager for `bio3d-menstrual-cycle`.
 */
class MenstrualCycleSceneData(
    samples: List<Float>,
) {
    private var _lhSamples: MutableList<Float>? = samples.map { MenstrualCycleEngine.lhLevel(it) }.toMutableList()
    private var _fshSamples: MutableList<Float>? = samples.map { MenstrualCycleEngine.fshLevel(it) }.toMutableList()
    private var _estrogenSamples: MutableList<Float>? = samples.map { MenstrualCycleEngine.estrogenLevel(it) }.toMutableList()
    private var _progesteroneSamples: MutableList<Float>? = samples.map { MenstrualCycleEngine.progesteroneLevel(it) }.toMutableList()

    val sampleCount: Int get() = _lhSamples?.size ?: 0
    val lhSamples: List<Float> get() = _lhSamples.orEmpty()
    val fshSamples: List<Float> get() = _fshSamples.orEmpty()
    val estrogenSamples: List<Float> get() = _estrogenSamples.orEmpty()
    val progesteroneSamples: List<Float> get() = _progesteroneSamples.orEmpty()

    @Volatile
    var isDisposed: Boolean = false
        private set

    fun createDisposableResources(): Triple<List<DisposableResource>, List<DisposableResource>, List<DisposableResource>> {
        val geometries = MenstrualBandId.entries.map { band ->
            CycleDisposable("geo_${band.name.lowercase()}") {
                if (!isDisposed) disposeAll()
            }
        }
        val materials = listOf(
            CycleDisposable("mat_lh_gold") { disposeAll() },
            CycleDisposable("mat_fsh_cyan") { disposeAll() },
            CycleDisposable("mat_estrogen_pink") { disposeAll() },
            CycleDisposable("mat_progesterone_green") { disposeAll() },
            CycleDisposable("mat_ovarian_3d_follicles") { disposeAll() },
            CycleDisposable("mat_endometrium_cutaway") { disposeAll() },
        )
        val textures = listOf(
            CycleDisposable("tex_vascular_endometrium_strip") { disposeAll() },
            CycleDisposable("tex_luteal_cellular_shading") { disposeAll() },
        )
        return Triple(geometries, materials, textures)
    }

    fun disposeAll() {
        if (isDisposed) return
        _lhSamples?.clear()
        _fshSamples?.clear()
        _estrogenSamples?.clear()
        _progesteroneSamples?.clear()
        _lhSamples = null
        _fshSamples = null
        _estrogenSamples = null
        _progesteroneSamples = null
        isDisposed = true
    }
}

private class CycleDisposable(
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

object MenstrualCycleBuilder {
    fun build(resolution: Int = 112): MenstrualCycleSceneData {
        val days = List(resolution) { i -> 1f + (i.toFloat() / (resolution - 1)) * 27f }
        return MenstrualCycleSceneData(samples = days)
    }
}

/**
 * Interactive 4-band synchronized 28-day Menstrual Cycle timeline & procedural 3D cross-section viewer.
 */
@Composable
fun MenstrualCycleViewport(
    sceneData: MenstrualCycleSceneData,
    selectedDay: Float,
    wireframeMode: Boolean,
    selectedBand: MenstrualBandId?,
    onDayChanged: (Float) -> Unit,
    onSelectBand: (MenstrualBandId?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clampedDay = selectedDay.coerceIn(1f, 28f)
    val dayInt = clampedDay.roundToInt().coerceIn(1, 28)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF13202B), ObsidianVoid),
                )
            )
            .testTag("menstrual_cycle_viewport"),
    ) {
        val needsHorizontalScroll = maxWidth < 680.dp
        val timelineWidth = if (needsHorizontalScroll) 780.dp else maxWidth - 28.dp
        val scrollState = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 108.dp, bottom = 106.dp, start = 14.dp, end = 14.dp)
                .then(
                    if (needsHorizontalScroll) Modifier.horizontalScroll(scrollState) else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .width(timelineWidth)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Band Label Rail (tap any band label to inspect!)
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .fillMaxHeight()
                        .padding(top = 56.dp, bottom = 22.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MenstrualBandId.entries.forEach { band ->
                        val active = selectedBand == band
                        Box(
                            contentAlignment = Alignment.CenterEnd,
                            modifier = Modifier
                                .weight(if (band == MenstrualBandId.OVARIAN_EVENTS) 1.15f else 1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    onSelectBand(if (active) null else band)
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("cycle_band_label_${band.name.lowercase()}"),
                        ) {
                            Text(
                                text = band.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) BioTeal else IceWhite.copy(alpha = 0.92f),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                }

                // Right Synchronized 28-Day Chart & Procedural 3D Strips
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(sceneData) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onDayChanged(1f + frac * 27f)
                            }
                        }
                        .pointerInput(sceneData) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onDayChanged(1f + frac * 27f)
                                val yTop = size.height * 0.14f
                                val yBot = size.height * 0.93f
                                if (offset.y in yTop..yBot) {
                                    val bandFrac = (offset.y - yTop) / (yBot - yTop)
                                    val tapped = when {
                                        bandFrac < 0.24f -> MenstrualBandId.PITUITARY_HORMONES
                                        bandFrac < 0.52f -> MenstrualBandId.OVARIAN_EVENTS
                                        bandFrac < 0.76f -> MenstrualBandId.OVARIAN_HORMONES
                                        else -> MenstrualBandId.UTERINE_EVENTS
                                    }
                                    onSelectBand(if (selectedBand == tapped) null else tapped)
                                }
                            }
                        }
                        .testTag("cycle_timeline_canvas_area"),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Phase column header row
                        PhaseHeaderRow(
                            activeDay = dayInt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                        )

                        // Top Day markers (1..28)
                        DayMarkersRow(
                            activeDay = dayInt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(18.dp),
                        )

                        // 4 Synchronized Bands Canvas + vertical glowing cursor beam
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val gap = 8.dp.toPx()
                                val totalWeight = 4.15f
                                val usableH = h - gap * 3f

                                val band1Top = 0f
                                val band1H = usableH * (1f / totalWeight)

                                val band2Top = band1Top + band1H + gap
                                val band2H = usableH * (1.15f / totalWeight)

                                val band3Top = band2Top + band2H + gap
                                val band3H = usableH * (1f / totalWeight)

                                val band4Top = band3Top + band3H + gap
                                val band4H = usableH * (1f / totalWeight)

                                // Vertical subtle phase backdrop columns across entire height
                                drawPhaseBackdropColumns(w = w, h = h)

                                // Band 1: Pituitary Hormones (LH & FSH)
                                drawBandContainer(
                                    top = band1Top,
                                    height = band1H,
                                    selected = selectedBand == MenstrualBandId.PITUITARY_HORMONES,
                                    wireframe = wireframeMode,
                                )
                                drawHormoneCurve(
                                    samples = sceneData.fshSamples,
                                    top = band1Top + 10.dp.toPx(),
                                    height = band1H - 18.dp.toPx(),
                                    color = FshCyan,
                                    glow = !wireframeMode,
                                    dashed = wireframeMode,
                                )
                                drawHormoneCurve(
                                    samples = sceneData.lhSamples,
                                    top = band1Top + 10.dp.toPx(),
                                    height = band1H - 18.dp.toPx(),
                                    color = LhGold,
                                    glow = !wireframeMode,
                                    dashed = false,
                                )

                                // Band 2: Ovarian Events (3D procedural follicles -> Graafian -> Ovulation -> Corpus Luteum -> Albicans)
                                drawBandContainer(
                                    top = band2Top,
                                    height = band2H,
                                    selected = selectedBand == MenstrualBandId.OVARIAN_EVENTS,
                                    wireframe = wireframeMode,
                                )
                                drawOvarianEventsBand(
                                    top = band2Top,
                                    height = band2H,
                                    activeDay = clampedDay,
                                    wireframe = wireframeMode,
                                )

                                // Band 3: Ovarian Hormones (Estrogen & Progesterone)
                                drawBandContainer(
                                    top = band3Top,
                                    height = band3H,
                                    selected = selectedBand == MenstrualBandId.OVARIAN_HORMONES,
                                    wireframe = wireframeMode,
                                )
                                drawHormoneCurve(
                                    samples = sceneData.estrogenSamples,
                                    top = band3Top + 10.dp.toPx(),
                                    height = band3H - 18.dp.toPx(),
                                    color = EstrogenPink,
                                    glow = !wireframeMode,
                                    dashed = false,
                                )
                                drawHormoneCurve(
                                    samples = sceneData.progesteroneSamples,
                                    top = band3Top + 10.dp.toPx(),
                                    height = band3H - 18.dp.toPx(),
                                    color = ProgesteroneGreen,
                                    glow = !wireframeMode,
                                    dashed = wireframeMode,
                                )

                                // Band 4: Uterine Events (3D Endometrium tissue cutaway strip)
                                drawBandContainer(
                                    top = band4Top,
                                    height = band4H,
                                    selected = selectedBand == MenstrualBandId.UTERINE_EVENTS,
                                    wireframe = wireframeMode,
                                )
                                drawEndometriumCutawayBand(
                                    top = band4Top,
                                    height = band4H,
                                    wireframe = wireframeMode,
                                )

                                // Vertical grid ticks for key days
                                drawDayGridLines(w = w, h = h)

                                // Glowing synchronized Day-Cursor Beam spanning all 4 bands
                                val cursorX = dayToX(clampedDay, w)
                                drawLine(
                                    color = LhGold.copy(alpha = 0.22f),
                                    start = Offset(cursorX, 0f),
                                    end = Offset(cursorX, h),
                                    strokeWidth = 14.dp.toPx(),
                                )
                                drawLine(
                                    color = LhGold.copy(alpha = 0.92f),
                                    start = Offset(cursorX, 0f),
                                    end = Offset(cursorX, h),
                                    strokeWidth = 2.dp.toPx(),
                                )

                                // Intersection glowing marker dots on curves at current Day
                                val lhY = band1Top + 10.dp.toPx() + (1f - MenstrualCycleEngine.lhLevel(clampedDay)) * (band1H - 18.dp.toPx())
                                val fshY = band1Top + 10.dp.toPx() + (1f - MenstrualCycleEngine.fshLevel(clampedDay)) * (band1H - 18.dp.toPx())
                                val estY = band3Top + 10.dp.toPx() + (1f - MenstrualCycleEngine.estrogenLevel(clampedDay)) * (band3H - 18.dp.toPx())
                                val progY = band3Top + 10.dp.toPx() + (1f - MenstrualCycleEngine.progesteroneLevel(clampedDay)) * (band3H - 18.dp.toPx())

                                drawGlowingDot(Offset(cursorX, lhY), LhGold)
                                drawGlowingDot(Offset(cursorX, fshY), FshCyan)
                                drawGlowingDot(Offset(cursorX, estY), EstrogenPink)
                                drawGlowingDot(Offset(cursorX, progY), ProgesteroneGreen)
                            }

                            // Crisp floating legends & stage labels positioned inside the bands
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Band 1 Legend
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 6.dp),
                                    contentAlignment = Alignment.TopStart,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        LegendDotLine(color = LhGold, text = "LH (Luteinizing Hormone)")
                                        LegendDotLine(color = FshCyan, text = "FSH (Follicle Stimulating Hormone)")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))

                                // Band 2 Ovarian Stage Labels
                                Box(
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .fillMaxWidth()
                                        .padding(bottom = 5.dp),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        StageLabel("Developing Follicle")
                                        StageLabel("Mature Graafian Follicle")
                                        StageLabel("Ovulation (Egg Release)", highlight = dayInt == 14)
                                        StageLabel("Developing Corpus Luteum")
                                        StageLabel("Corpus Albicans")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))

                                // Band 3 Legend
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 6.dp),
                                    contentAlignment = Alignment.TopStart,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        LegendDotLine(color = EstrogenPink, text = "Estrogen")
                                        LegendDotLine(color = ProgesteroneGreen, text = "Progesterone")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))

                                // Band 4 Uterine Labels
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                    ) {
                                        Text(
                                            text = "Menses / Shedding",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceWhite.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            modifier = Modifier.weight(5f),
                                        )
                                        Text(
                                            text = "Proliferation",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceWhite.copy(alpha = 0.85f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.weight(9f),
                                        )
                                        Text(
                                            text = "Secretory Phase",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceWhite.copy(alpha = 0.85f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.weight(14f),
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Day markers (1..28)
                        DayMarkersRow(
                            activeDay = dayInt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseHeaderRow(
    activeDay: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhaseChip(
            phase = MenstrualPhase.MENSTRUAL,
            active = activeDay in 1..5,
            modifier = Modifier.weight(5f),
        )
        PhaseChip(
            phase = MenstrualPhase.FOLLICULAR,
            active = activeDay in 6..13,
            modifier = Modifier.weight(8f),
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (activeDay == 14) Color(0xFF5D4D1A) else Color(0xFF3E3416),
            border = BorderStroke(if (activeDay == 14) 1.5.dp else 1.dp, LhGold),
            modifier = Modifier.testTag("ovulation_lh_surge_badge"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Day 14 • OVULATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = LhGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = "LH Surge • Ovum Release",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = IceWhite.copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
        }
        PhaseChip(
            phase = MenstrualPhase.LUTEAL,
            active = activeDay in 15..28,
            modifier = Modifier.weight(14f),
        )
    }
}

@Composable
private fun PhaseChip(
    phase: MenstrualPhase,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        color = phase.bannerColor.copy(alpha = if (active) 0.92f else 0.56f),
        border = BorderStroke(
            width = if (active) 1.2.dp else 0.8.dp,
            color = if (active) phase.accentColor.copy(alpha = 0.85f) else ObsidianOutline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = phase.title,
                style = MaterialTheme.typography.labelSmall,
                color = phase.accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "(${phase.dayRange})",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = IceWhite.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DayMarkersRow(
    activeDay: Int,
    modifier: Modifier = Modifier,
) {
    val marks = listOf(1, 3, 5, 7, 9, 11, 13, 14, 15, 17, 19, 21, 23, 25, 28)
    BoxWithConstraints(modifier = modifier) {
        val total = 27f
        marks.forEach { d ->
            val frac = (d - 1) / total
            val xOff = maxWidth * frac
            val isOvulation = d == 14
            val isActive = d == activeDay
            Box(
                modifier = Modifier
                    .padding(start = (xOff - 10.dp).coerceAtLeast(0.dp))
                    .width(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (d == 1) "1" else d.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isOvulation || isActive) 11.sp else 10.sp
                    ),
                    color = when {
                        isOvulation || isActive -> LhGold
                        else -> SlateLight.copy(alpha = 0.85f)
                    },
                    fontWeight = if (isOvulation || isActive) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun LegendDotLine(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = IceWhite.copy(alpha = 0.9f),
            maxLines = 1,
        )
    }
}

@Composable
private fun StageLabel(text: String, highlight: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
        color = if (highlight) LhGold else IceWhite.copy(alpha = 0.85f),
        fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
    )
}

private fun dayToX(day: Float, width: Float): Float =
    ((day - 1f) / 27f).coerceIn(0f, 1f) * width

private fun DrawScope.drawPhaseBackdropColumns(w: Float, h: Float) {
    val x5 = dayToX(5.6f, w)
    val x13 = dayToX(13.5f, w)
    val x15 = dayToX(14.5f, w)
    drawRect(MenstrualTint.copy(alpha = 0.24f), Offset(0f, 0f), Size(x5, h))
    drawRect(FollicularTint.copy(alpha = 0.22f), Offset(x5, 0f), Size(x13 - x5, h))
    drawRect(LhGold.copy(alpha = 0.14f), Offset(x13, 0f), Size(x15 - x13, h))
    drawRect(LutealTint.copy(alpha = 0.22f), Offset(x15, 0f), Size(w - x15, h))
}

private fun DrawScope.drawBandContainer(
    top: Float,
    height: Float,
    selected: Boolean,
    wireframe: Boolean,
) {
    drawRoundRect(
        color = if (wireframe) Color.Transparent else ObsidianSurface.copy(alpha = 0.50f),
        topLeft = Offset(0f, top),
        size = Size(size.width, height),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
    )
    drawRoundRect(
        color = if (selected) BioTeal else ObsidianOutline.copy(alpha = if (wireframe) 0.72f else 0.52f),
        topLeft = Offset(0f, top),
        size = Size(size.width, height),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        style = Stroke(width = if (selected) 1.6.dp.toPx() else 1.dp.toPx()),
    )
}

private fun DrawScope.drawDayGridLines(w: Float, h: Float) {
    listOf(3, 5, 7, 9, 11, 13, 15, 17, 19, 21, 23, 25).forEach { d ->
        val x = dayToX(d.toFloat(), w)
        drawLine(
            color = IceWhite.copy(alpha = 0.08f),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}

private fun DrawScope.drawHormoneCurve(
    samples: List<Float>,
    top: Float,
    height: Float,
    color: Color,
    glow: Boolean,
    dashed: Boolean,
) {
    if (samples.size < 2) return
    val w = size.width
    val path = Path().apply {
        samples.forEachIndexed { idx, value ->
            val x = (idx.toFloat() / (samples.lastIndex)) * w
            val y = top + (1f - value.coerceIn(0f, 1f)) * height
            if (idx == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    if (glow) {
        drawPath(
            path = path,
            color = color.copy(alpha = 0.24f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = if (dashed) 1.6.dp.toPx() else 2.5.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawGlowingDot(center: Offset, color: Color) {
    drawCircle(color = color.copy(alpha = 0.30f), radius = 9.dp.toPx(), center = center)
    drawCircle(color = color, radius = 4.5.dp.toPx(), center = center)
    drawCircle(color = IceWhite, radius = 2.dp.toPx(), center = center)
}

private fun DrawScope.drawOvarianEventsBand(
    top: Float,
    height: Float,
    activeDay: Float,
    wireframe: Boolean,
) {
    val cy = top + height * 0.45f
    val w = size.width
    val maxR = height * 0.31f

    // 1. Developing follicles (Days 2, 3.8, 6.2, 8.6)
    drawFollicle3D(Offset(dayToX(2.2f, w), cy), maxR * 0.24f, hasAntrum = false, active = activeDay < 3f, wireframe = wireframe)
    drawFollicle3D(Offset(dayToX(4.2f, w), cy), maxR * 0.36f, hasAntrum = false, active = activeDay in 3f..5.5f, wireframe = wireframe)
    drawFollicle3D(Offset(dayToX(6.8f, w), cy), maxR * 0.48f, hasAntrum = true, active = activeDay in 5.5f..8f, wireframe = wireframe)
    drawFollicle3D(Offset(dayToX(9.2f, w), cy), maxR * 0.64f, hasAntrum = true, active = activeDay in 8f..10.5f, wireframe = wireframe)

    // 2. Mature Graafian Follicle (Day 11.4)
    drawFollicle3D(Offset(dayToX(11.4f, w), cy), maxR * 0.88f, hasAntrum = true, mature = true, active = activeDay in 10.5f..13.5f, wireframe = wireframe)

    // 3. Ovulation (Day 14 — ruptured follicle releasing glowing secondary oocyte)
    drawOvulation3D(Offset(dayToX(14f, w), cy), maxR * 0.84f, active = activeDay in 13.5f..14.8f, wireframe = wireframe)

    // 4. Developing & Mature Corpus Luteum (Days 17.2, 20.5)
    drawCorpusLuteum3D(Offset(dayToX(17.2f, w), cy), maxR * 0.72f, active = activeDay in 14.8f..19f, wireframe = wireframe)
    drawCorpusLuteum3D(Offset(dayToX(20.5f, w), cy), maxR * 0.86f, active = activeDay in 19f..22.5f, wireframe = wireframe)

    // 5. Regressing Corpus Albicans (Days 23.8, 26.2)
    drawCorpusAlbicans3D(Offset(dayToX(23.8f, w), cy), maxR * 0.60f, active = activeDay in 22.5f..25f, wireframe = wireframe)
    drawCorpusAlbicans3D(Offset(dayToX(26.2f, w), cy), maxR * 0.44f, active = activeDay >= 25f, wireframe = wireframe)
}

private fun DrawScope.drawFollicle3D(
    center: Offset,
    radius: Float,
    hasAntrum: Boolean,
    mature: Boolean = false,
    active: Boolean,
    wireframe: Boolean,
) {
    if (active) {
        drawCircle(BioCyan.copy(alpha = 0.22f), radius = radius * 1.24f, center = center)
    }
    if (wireframe) {
        drawCircle(EstrogenPink.copy(alpha = 0.9f), radius = radius, center = center, style = Stroke(1.3.dp.toPx()))
        drawCircle(Color(0xFFF3D4BE).copy(alpha = 0.75f), radius = radius * 0.72f, center = center, style = Stroke(0.9.dp.toPx()))
        drawCircle(IceWhite.copy(alpha = 0.85f), radius = radius * 0.22f, center = Offset(center.x - radius * 0.2f, center.y))
        return
    }
    // Outer granulosa shell with radial 3D shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF2B6B2), Color(0xFFA95158)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.25f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(color = Color(0xFFD98A87), radius = radius, center = center, style = Stroke(1.dp.toPx()))

    if (hasAntrum) {
        // Fluid-filled antrum cavity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD47E87), Color(0xFF7D343E)),
                center = Offset(center.x + radius * 0.14f, center.y),
                radius = radius * 0.78f,
            ),
            radius = radius * (if (mature) 0.72f else 0.56f),
            center = Offset(center.x + radius * 0.08f, center.y),
        )
    }
    // Oocyte inside cumulus oophorus
    val eggPos = Offset(center.x - radius * (if (hasAntrum) 0.26f else 0f), center.y + radius * 0.04f)
    drawCircle(color = Color(0xFFFBE7D8), radius = radius * (if (mature) 0.20f else 0.28f), center = eggPos)
    drawCircle(color = Color(0xFFE07D82), radius = radius * (if (mature) 0.08f else 0.12f), center = eggPos)
}

private fun DrawScope.drawOvulation3D(
    center: Offset,
    radius: Float,
    active: Boolean,
    wireframe: Boolean,
) {
    if (active) {
        drawCircle(LhGold.copy(alpha = 0.28f), radius = radius * 1.32f, center = center)
    }
    // Open ruptured C-shaped follicle wall
    val arcPath = Path().apply {
        val segs = 16
        for (i in 0..segs) {
            val a = 0.55f + (i.toFloat() / segs) * (2f * PI.toFloat() - 1.1f)
            val p = Offset(center.x + cos(a) * radius, center.y + sin(a) * radius)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
    }
    if (!wireframe) {
        drawPath(arcPath, color = Color(0xFF9C4246), style = Fill)
    }
    drawPath(
        arcPath,
        color = if (wireframe) LhGold else Color(0xFFE8A29C),
        style = Stroke(width = if (wireframe) 1.5.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round),
    )

    // Released Secondary Oocyte drifting toward right/upper edge with corona radiata halo
    val oocytePos = Offset(center.x + radius * 1.15f, center.y - radius * 0.34f)
    if (!wireframe) {
        drawCircle(color = LhGold.copy(alpha = 0.35f), radius = radius * 0.42f, center = oocytePos)
        drawCircle(color = Color(0xFFFDE4D8), radius = radius * 0.25f, center = oocytePos)
        drawCircle(color = Color(0xFFD96470), radius = radius * 0.11f, center = oocytePos)
    } else {
        drawCircle(LhGold, radius = radius * 0.26f, center = oocytePos, style = Stroke(1.2.dp.toPx()))
    }
}

private fun DrawScope.drawCorpusLuteum3D(
    center: Offset,
    radius: Float,
    active: Boolean,
    wireframe: Boolean,
) {
    if (active) {
        drawCircle(LhGold.copy(alpha = 0.24f), radius = radius * 1.24f, center = center)
    }
    val lobes = 10
    val path = Path().apply {
        val steps = lobes * 4
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * 2f * PI.toFloat()
            val rr = radius * (0.86f + 0.14f * cos(a * lobes))
            val x = center.x + cos(a) * rr
            val y = center.y + sin(a) * rr
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    if (wireframe) {
        drawPath(path, LhGold, style = Stroke(1.3.dp.toPx()))
        drawCircle(LhGold.copy(alpha = 0.65f), radius = radius * 0.40f, center = center, style = Stroke(1.dp.toPx()))
        return
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFBE083), Color(0xFFC98B2B)),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.2f,
        ),
    )
    drawPath(path, Color(0xFFE7B64C), style = Stroke(1.dp.toPx()))
    drawCircle(color = Color(0xFF7D5321), radius = radius * 0.36f, center = center)
}

private fun DrawScope.drawCorpusAlbicans3D(
    center: Offset,
    radius: Float,
    active: Boolean,
    wireframe: Boolean,
) {
    if (active) {
        drawCircle(IceWhite.copy(alpha = 0.16f), radius = radius * 1.28f, center = center)
    }
    val lobes = 7
    val path = Path().apply {
        val steps = lobes * 4
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * 2f * PI.toFloat()
            val rr = radius * (0.78f + 0.20f * cos(a * lobes))
            val x = center.x + cos(a) * rr
            val y = center.y + sin(a) * rr
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    if (wireframe) {
        drawPath(path, SlateLight, style = Stroke(1.2.dp.toPx()))
        return
    }
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF2ECE0), Color(0xFFB5A996)),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.2f,
        ),
    )
    drawPath(path, Color(0xFFDDD4C6), style = Stroke(0.9.dp.toPx()))
}

private fun DrawScope.drawEndometriumCutawayBand(
    top: Float,
    height: Float,
    wireframe: Boolean,
) {
    val w = size.width
    val bottom = top + height - 20.dp.toPx()
    val maxThickness = height - 28.dp.toPx()
    val segs = 56

    val surfacePath = Path().apply {
        for (i in 0..segs) {
            val d = 1f + (i.toFloat() / segs) * 27f
            val x = dayToX(d, w)
            val baseThick = MenstrualCycleEngine.endometriumThickness(d) * maxThickness
            val fold = if (d in 12f..26f) sin(i * 1.4f) * 3.dp.toPx() else 0f
            val y = bottom - baseThick + fold
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        lineTo(w, bottom)
        lineTo(0f, bottom)
        close()
    }

    if (wireframe) {
        drawPath(surfacePath, EndometriumCoral, style = Stroke(1.3.dp.toPx()))
        for (i in 0..segs step 4) {
            val d = 1f + (i.toFloat() / segs) * 27f
            val x = dayToX(d, w)
            val yTop = bottom - MenstrualCycleEngine.endometriumThickness(d) * maxThickness
            drawLine(EndometriumCoral.copy(alpha = 0.45f), Offset(x, yTop), Offset(x, bottom), 0.9.dp.toPx())
        }
        return
    }

    // 3D-shaded mucosal cross-section gradient
    drawPath(
        path = surfacePath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF0ABA2), EndometriumCoral, EndometriumDeep),
            startY = bottom - maxThickness,
            endY = bottom,
        ),
    )
    drawPath(surfacePath, Color(0xFFF6C2BA).copy(alpha = 0.7f), style = Stroke(1.dp.toPx()))

    // Basal myometrium floor rim
    drawRect(
        color = Color(0xFF7D3438),
        topLeft = Offset(0f, bottom - 6.dp.toPx()),
        size = Size(w, 6.dp.toPx()),
    )

    // Spiral arteries (red) & venous capillaries (blue) growing richly in Secretory phase
    for (d in 2..27 step 2) {
        val x = dayToX(d.toFloat(), w)
        val thick = MenstrualCycleEngine.endometriumThickness(d.toFloat()) * maxThickness
        val yTop = bottom - thick + 7.dp.toPx()
        if (thick > 18.dp.toPx()) {
            val vesselColor = if (d % 4 == 0) VenousBlue else SpiralArteryRed
            val vessel = Path().apply {
                moveTo(x, bottom - 3.dp.toPx())
                cubicTo(
                    x - 4.dp.toPx(), bottom - thick * 0.35f,
                    x + 4.dp.toPx(), bottom - thick * 0.65f,
                    x, yTop,
                )
            }
            drawPath(vessel, vesselColor.copy(alpha = 0.85f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
        }
    }

    // Shedding tissue droplets during Days 1–5 (Menses) and Days 27–28 (Breakdown)
    listOf(1.6f, 2.8f, 3.9f, 4.7f, 26.8f, 27.6f).forEachIndexed { idx, d ->
        val x = dayToX(d, w)
        val y = bottom - MenstrualCycleEngine.endometriumThickness(d) * maxThickness - (4 + idx % 3 * 3).dp.toPx()
        drawCircle(color = Color(0xFFE05A61), radius = 2.5.dp.toPx(), center = Offset(x, y))
    }
}
