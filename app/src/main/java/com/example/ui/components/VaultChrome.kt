package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppDestination
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BioTeal
import com.example.ui.theme.BioTealContainer
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusOfflineGreen
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight vector emblem representing Bio3D Vault (0 KB external asset).
 */
@Composable
fun Bio3DVaultLogoMark(
    modifier: Modifier = Modifier,
    tint: Color = BioTeal,
) {
    Canvas(modifier = modifier.semantics { contentDescription = "Bio3D Vault emblem" }) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.44f
        val stroke = Stroke(width = size.minDimension * 0.055f, cap = StrokeCap.Round)

        listOf(0f, 60f, 120f).forEachIndexed { idx, deg ->
            val ringColor = if (idx == 1) BioCyan.copy(alpha = 0.85f) else tint.copy(alpha = 0.9f)
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = ringColor,
                    topLeft = Offset(cx - radius, cy - radius * 0.42f),
                    size = Size(radius * 2f, radius * 0.84f),
                    style = stroke,
                )
            }
        }

        val hexPath = Path().apply {
            val r = radius * 0.34f
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 30).toDouble())
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(path = hexPath, color = tint.copy(alpha = 0.28f))
        drawPath(
            path = hexPath,
            color = tint,
            style = Stroke(width = size.minDimension * 0.045f, cap = StrokeCap.Round),
        )
        drawCircle(color = BioCyan, radius = radius * 0.1f, center = Offset(cx, cy))
    }
}

/**
 * Compact top-corner low-RAM telemetry pill persistently shown across views.
 * Displays active view label, loaded model count (0 or 1), and manual Clear Memory action.
 */
@Composable
fun TopCornerStatusPill(
    activeDestination: AppDestination,
    loadedModelCount: Int,
    onInspectMemory: () -> Unit,
    onClearMemory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewLabel = when (activeDestination) {
        AppDestination.LIBRARY -> stringResource(R.string.status_view_library)
        AppDestination.VIEWER -> stringResource(R.string.status_view_viewer)
        AppDestination.MEMORY -> stringResource(R.string.status_view_memory)
    }
    val hasLoaded = loadedModelCount > 0
    val clearCd = stringResource(R.string.status_clear_memory_cd)

    Surface(
        modifier = modifier.testTag("status_pill"),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasLoaded) BioTeal.copy(alpha = 0.65f) else ObsidianOutline,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onInspectMemory)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("status_pill_inspect"),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (hasLoaded) BioTeal else SlateMuted.copy(alpha = 0.65f))
                )
                Spacer(Modifier.width(7.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = viewLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasLoaded) BioTeal else SlateMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "LOAD: $loadedModelCount/1",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceWhite,
                    )
                }
            }

            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(ObsidianOutline)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onClearMemory)
                    .semantics { contentDescription = clearCd }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("clear_memory_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = null,
                        tint = if (hasLoaded) BioTeal else SlateMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.status_clear_memory),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasLoaded) BioTeal else SlateMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Compact hardware safety badge matching the dark-obsidian tablet rail aesthetic.
 */
@Composable
fun OfflineSafetyBadge(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BioTealContainer.copy(alpha = 0.55f))
            .border(1.dp, BioTeal.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SafetyDotLine(color = StatusOfflineGreen, text = stringResource(R.string.tagline_offline))
        SafetyDotLine(color = BioTeal, text = stringResource(R.string.tagline_ram))
        SafetyDotLine(color = BioCyan, text = stringResource(R.string.tagline_preload))
    }
}

@Composable
private fun SafetyDotLine(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = IceWhite.copy(alpha = 0.88f),
        )
    }
}

/**
 * Ultra-lightweight procedural Canvas wireframe silhouette for each registry slot.
 * Keeps APK and RAM footprint virtually zero before real 3D meshes are introduced.
 */
@Composable
fun SlotWireframeGlyph(
    glyph: String,
    isReady: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = if (isReady) BioTeal else SlateMuted.copy(alpha = 0.55f)
    val accentSub = if (isReady) BioCyan.copy(alpha = 0.5f) else ObsidianOutline
    val bgTint = if (isReady) BioTealContainer.copy(alpha = 0.45f) else ObsidianSurfaceElevated.copy(alpha = 0.35f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgTint)
            .border(
                width = 1.dp,
                color = if (isReady) BioTeal.copy(alpha = 0.25f) else ObsidianOutline.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
            ),
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val thin = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.38f

            // Faint isometric base grid
            drawLine(accentSub.copy(alpha = 0.35f), Offset(cx - r * 1.1f, cy + r * 0.65f), Offset(cx + r * 1.1f, cy + r * 0.65f), 1.dp.toPx())
            drawLine(accentSub.copy(alpha = 0.2f), Offset(cx - r * 0.8f, cy + r * 0.88f), Offset(cx + r * 0.8f, cy + r * 0.88f), 1.dp.toPx())

            when (glyph) {
                "oogenesis" -> drawOogenesisWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "spermatogenesis" -> drawSpermatogenesisWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "human_ovary" -> drawHumanOvaryWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "seminiferous_tubule" -> drawSeminiferousTubuleWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "human_sperm" -> drawHumanSpermWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "angiosperm_ovule" -> drawAngiospermOvuleWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "embryo_sac" -> drawEmbryoSacWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "menstrual_cycle" -> drawMenstrualCycleWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "female_repro" -> drawFemaleReproWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "male_repro" -> drawMaleReproWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "flower" -> drawFlowerWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "physics" -> drawPhysicsWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "chemistry" -> drawChemistryWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "plant_cell" -> drawPlantCellWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "animal_cell" -> drawAnimalCellWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "neuron" -> drawNeuronWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "heart" -> drawHeartWireframe(cx, cy, r, accent, stroke)
                "brain" -> drawBrainWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "lungs" -> drawLungsWireframe(cx, cy, r, accent, stroke)
                "circulatory" -> drawCirculatoryWireframe(cx, cy, r, accent, accentSub, stroke, thin)
                "skeleton" -> drawSkeletonWireframe(cx, cy, r, accent, stroke)
                else -> drawRect(color = accent, topLeft = Offset(cx - r * 0.6f, cy - r * 0.6f), size = Size(r * 1.2f, r * 1.2f), style = stroke)
            }
        }
    }
}

private fun DrawScope.drawMaleReproWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Urinary bladder dome (sage-green)
    drawOval(Color(0xFF7DAE8A).copy(alpha = 0.85f), Offset(cx - r * 0.28f, cy - r * 0.72f), Size(r * 0.68f, r * 0.44f), style = stroke)
    // Prostate beneath bladder (lavender)
    drawCircle(Color(0xFFA78BFA).copy(alpha = 0.9f), radius = r * 0.16f, center = Offset(cx + r * 0.08f, cy - r * 0.12f), style = stroke)
    // Vas deferens looping path (rose-magenta)
    val vas = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.42f)
        cubicTo(cx - r * 0.42f, cy - r * 0.45f, cx + r * 0.22f, cy - r * 0.95f, cx + r * 0.42f, cy - r * 0.22f)
    }
    drawPath(vas, Color(0xFFE879B8), style = thin)
    // Testis + Scrotum pouch
    drawOval(Color(0xFFD6A888).copy(alpha = 0.85f), Offset(cx - r * 0.34f, cy + r * 0.26f), Size(r * 0.36f, r * 0.46f), style = stroke)
    drawCircle(Color(0xFFF2C94C), radius = r * 0.08f, center = Offset(cx - r * 0.16f, cy + r * 0.24f))
    // Penis / urethra curve
    val shaft = Path().apply {
        moveTo(cx + r * 0.06f, cy + r * 0.02f)
        cubicTo(cx - r * 0.56f, cy + r * 0.06f, cx - r * 0.78f, cy + r * 0.36f, cx - r * 0.66f, cy + r * 0.58f)
    }
    drawPath(shaft, Color(0xFFE58C8A), style = stroke)
    // Seminal vesicle & bulbourethral dots
    drawCircle(Color(0xFFF5B841), radius = r * 0.07f, center = Offset(cx + r * 0.46f, cy - r * 0.26f))
    drawCircle(sub, radius = r * 0.055f, center = Offset(cx + r * 0.24f, cy + r * 0.06f))
}

private fun DrawScope.drawOogenesisWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Fetal Life: Oogonium -> Primary Oocyte
    drawCircle(Color(0xFFD57CF0), radius = r * 0.16f, center = Offset(cx - r * 0.06f, cy - r * 0.64f), style = stroke)
    drawLine(sub, Offset(cx - r * 0.06f, cy - r * 0.48f), Offset(cx - r * 0.06f, cy - r * 0.34f), thin.width)
    drawCircle(Color(0xFF938FF5), radius = r * 0.17f, center = Offset(cx - r * 0.06f, cy - r * 0.18f), style = stroke)
    // Childhood Arrest gate [----]
    drawLine(sub, Offset(cx - r * 0.22f, cy + r * 0.06f), Offset(cx + r * 0.10f, cy + r * 0.06f), thin.width)
    // Unequal Meiosis I -> Secondary Oocyte (large) + First Polar Body (tiny)
    drawLine(sub, Offset(cx - r * 0.10f, cy + r * 0.10f), Offset(cx - r * 0.28f, cy + r * 0.24f), thin.width)
    drawLine(sub, Offset(cx - r * 0.02f, cy + r * 0.10f), Offset(cx + r * 0.34f, cy + r * 0.28f), thin.width)
    drawCircle(Color(0xFF5DC7EE), radius = r * 0.16f, center = Offset(cx - r * 0.30f, cy + r * 0.36f), style = stroke)
    drawCircle(Color(0xFFA8BACD), radius = r * 0.07f, center = Offset(cx + r * 0.36f, cy + r * 0.34f))
    // Unequal Meiosis II -> Ovum (large amber-gold) + Second Polar Body (tiny)
    drawLine(sub, Offset(cx - r * 0.30f, cy + r * 0.52f), Offset(cx - r * 0.34f, cy + r * 0.62f), thin.width)
    drawLine(sub, Offset(cx - r * 0.20f, cy + r * 0.50f), Offset(cx + r * 0.04f, cy + r * 0.66f), thin.width)
    drawCircle(Color(0xFFF3B778), radius = r * 0.16f, center = Offset(cx - r * 0.34f, cy + r * 0.74f))
    drawCircle(accent, radius = r * 0.06f, center = Offset(cx + r * 0.06f, cy + r * 0.70f))
}

private fun DrawScope.drawSpermatogenesisWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Row 1: Spermatogonium (purple)
    drawCircle(Color(0xFFD084EE), radius = r * 0.16f, center = Offset(cx, cy - r * 0.68f), style = stroke)
    drawLine(sub, Offset(cx, cy - r * 0.52f), Offset(cx, cy - r * 0.42f), thin.width)
    // Row 2: Primary Spermatocyte (violet-blue)
    drawCircle(Color(0xFF948FF2), radius = r * 0.15f, center = Offset(cx, cy - r * 0.28f), style = stroke)
    // Row 3: 2 Secondary Spermatocytes (cyan-blue)
    drawLine(sub, Offset(cx - r * 0.06f, cy - r * 0.14f), Offset(cx - r * 0.28f, cy + r * 0.02f), thin.width)
    drawLine(sub, Offset(cx + r * 0.06f, cy - r * 0.14f), Offset(cx + r * 0.28f, cy + r * 0.02f), thin.width)
    drawCircle(Color(0xFF5DC4EB), radius = r * 0.12f, center = Offset(cx - r * 0.28f, cy + r * 0.08f), style = stroke)
    drawCircle(Color(0xFF5DC4EB), radius = r * 0.12f, center = Offset(cx + r * 0.28f, cy + r * 0.08f), style = stroke)
    // Row 4: 4 Spermatids (emerald green) + Row 5: 4 tiny sperm tails
    listOf(-0.54f, -0.18f, 0.18f, 0.54f).forEach { fx ->
        val sx = cx + r * fx
        drawCircle(Color(0xFF5EDB96), radius = r * 0.09f, center = Offset(sx, cy + r * 0.40f))
        drawLine(accent, Offset(sx, cy + r * 0.52f), Offset(sx, cy + r * 0.78f), thin.width)
        drawCircle(Color(0xFF9EE7F2), radius = r * 0.045f, center = Offset(sx, cy + r * 0.56f))
    }
}

private fun DrawScope.drawHumanOvaryWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Organic kidney-shaped ovarian capsule cutaway
    val outline = Path().apply {
        moveTo(cx - r * 0.72f, cy - r * 0.30f)
        cubicTo(cx - r * 0.42f, cy - r * 0.68f, cx + r * 0.56f, cy - r * 0.68f, cx + r * 0.80f, cy - r * 0.14f)
        cubicTo(cx + r * 0.92f, cy + r * 0.24f, cx + r * 0.64f, cy + r * 0.56f, cx + r * 0.26f, cy + r * 0.54f)
        cubicTo(cx - r * 0.26f, cy + r * 0.66f, cx - r * 0.82f, cy + r * 0.40f, cx - r * 0.72f, cy - r * 0.30f)
    }
    drawPath(outline, Color(0xFFE3B7A4), style = stroke)
    // Blood vessels entering from upper-left hilum
    drawLine(Color(0xFFD64245), Offset(cx - r * 0.82f, cy - r * 0.40f), Offset(cx + r * 0.18f, cy - r * 0.04f), thin.width)
    drawLine(Color(0xFF4277B8), Offset(cx - r * 0.82f, cy - r * 0.28f), Offset(cx + r * 0.10f, cy + r * 0.06f), thin.width)
    // Clockwise follicle dots (Primary -> Secondary -> Tertiary/Graafian)
    drawCircle(Color(0xFFEFA5B2), radius = r * 0.09f, center = Offset(cx - r * 0.04f, cy - r * 0.36f), style = thin)
    drawCircle(Color(0xFFE996A8), radius = r * 0.13f, center = Offset(cx + r * 0.28f, cy - r * 0.28f), style = thin)
    drawCircle(Color(0xFF9AC9DE), radius = r * 0.17f, center = Offset(cx + r * 0.56f, cy + r * 0.02f), style = stroke)
    // Amber-gold Corpus Luteum rosette & pale Corpus Albicans
    drawCircle(Color(0xFFF5BA4A), radius = r * 0.18f, center = Offset(cx - r * 0.20f, cy + r * 0.30f))
    drawCircle(Color(0xFFECE3CF), radius = r * 0.10f, center = Offset(cx - r * 0.50f, cy + r * 0.16f))
    // Released ovum dot outside lower-right
    drawCircle(accent, radius = r * 0.09f, center = Offset(cx + r * 0.44f, cy + r * 0.56f))
    drawCircle(sub.copy(alpha = 0.6f), radius = r * 0.04f, center = Offset(cx + r * 0.44f, cy + r * 0.56f))
}

private fun DrawScope.drawSeminiferousTubuleWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Outer glossy cylindrical outline & basement membrane ring
    drawCircle(sub.copy(alpha = 0.72f), radius = r * 0.86f, center = Offset(cx, cy), style = thin)
    drawCircle(Color(0xFFD5AFA9), radius = r * 0.68f, center = Offset(cx, cy), style = stroke)
    // Amber Leydig cell dots around interstitial space
    listOf(35f, 55f, 138f, 158f, 222f, 305f).forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        drawCircle(
            color = Color(0xFFF5B841),
            radius = r * 0.068f,
            center = Offset(cx + (cos(rad) * r * 0.77f).toFloat(), cy + (sin(rad) * r * 0.77f).toFloat()),
        )
    }
    // 6 radial teal-green Sertoli pillars pointing toward central lumen
    listOf(18f, 78f, 146f, 200f, 250f, 316f).forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        drawLine(
            color = Color(0xFF66D19E),
            start = Offset(cx + (cos(rad) * r * 0.64f).toFloat(), cy + (sin(rad) * r * 0.64f).toFloat()),
            end = Offset(cx + (cos(rad) * r * 0.24f).toFloat(), cy + (sin(rad) * r * 0.24f).toFloat()),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
    // Lavender spermatogenic cell dots between Sertoli cells
    listOf(48f, 112f, 173f, 225f, 282f, 346f).forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        drawCircle(
            color = Color(0xFFB48EE6),
            radius = r * 0.075f,
            center = Offset(cx + (cos(rad) * r * 0.48f).toFloat(), cy + (sin(rad) * r * 0.48f).toFloat()),
        )
    }
    // Central hollow Lumen ring with cyan sperm accent
    drawCircle(accent, radius = r * 0.19f, center = Offset(cx, cy), style = thin)
}

private fun DrawScope.drawHumanSpermWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Diagonal outer head membrane oval
    val headPath = Path().apply {
        moveTo(cx - r * 0.52f, cy - r * 0.68f)
        cubicTo(cx - r * 0.72f, cy - r * 0.42f, cx - r * 0.52f, cy - r * 0.04f, cx - r * 0.22f, cy - r * 0.02f)
        cubicTo(cx + r * 0.02f, cy - r * 0.04f, cx - r * 0.04f, cy - r * 0.50f, cx - r * 0.26f, cy - r * 0.66f)
        cubicTo(cx - r * 0.36f, cy - r * 0.74f, cx - r * 0.46f, cy - r * 0.74f, cx - r * 0.52f, cy - r * 0.68f)
    }
    drawPath(headPath, sub.copy(alpha = 0.9f), style = stroke)
    // Cyan acrosome cap at anterior tip
    drawArc(
        color = Color(0xFF4FD8E8),
        startAngle = 165f,
        sweepAngle = 135f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.54f, cy - r * 0.66f),
        size = Size(r * 0.38f, r * 0.34f),
        style = stroke,
    )
    // Violet haploid nucleus
    drawCircle(Color(0xFFA77DF2), radius = r * 0.16f, center = Offset(cx - r * 0.28f, cy - r * 0.32f))
    // Amber mitochondrial spiral middle piece
    val coil = Path().apply {
        moveTo(cx - r * 0.14f, cy - r * 0.04f)
        cubicTo(cx + r * 0.06f, cy - r * 0.08f, cx - r * 0.08f, cy + r * 0.14f, cx + r * 0.12f, cy + r * 0.10f)
        cubicTo(cx + r * 0.24f, cy + r * 0.08f, cx + r * 0.06f, cy + r * 0.28f, cx + r * 0.26f, cy + r * 0.26f)
    }
    drawPath(coil, Color(0xFFF5A736), style = stroke)
    // Long tapering S-curve tail flagellum
    val tail = Path().apply {
        moveTo(cx + r * 0.24f, cy + r * 0.24f)
        cubicTo(cx + r * 0.38f, cy + r * 0.48f, cx + r * 0.18f, cy + r * 0.64f, cx + r * 0.72f, cy + r * 0.72f)
    }
    drawPath(tail, accent.copy(alpha = 0.85f), style = thin)
}

private fun DrawScope.drawAngiospermOvuleWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Curved funicle stalk along the left side running down from hilum
    val funicle = Path().apply {
        moveTo(cx - r * 0.44f, cy + r * 0.78f)
        cubicTo(cx - r * 0.46f, cy + r * 0.16f, cx - r * 0.74f, cy - r * 0.28f, cx - r * 0.36f, cy - r * 0.70f)
    }
    drawPath(funicle, sub.copy(alpha = 0.9f), style = stroke)
    // Outer translucent integument horseshoe (open at bottom micropyle)
    val outer = Path().apply {
        moveTo(cx - r * 0.04f, cy + r * 0.62f)
        cubicTo(cx - r * 0.46f, cy + r * 0.44f, cx - r * 0.50f, cy - r * 0.76f, cx + r * 0.08f, cy - r * 0.78f)
        cubicTo(cx + r * 0.68f, cy - r * 0.76f, cx + r * 0.70f, cy + r * 0.42f, cx + r * 0.20f, cy + r * 0.62f)
    }
    drawPath(outer, Color(0xFF87C4DE), style = stroke)
    // Inner integument teal shell
    val inner = Path().apply {
        moveTo(cx + r * 0.00f, cy + r * 0.54f)
        cubicTo(cx - r * 0.32f, cy + r * 0.36f, cx - r * 0.34f, cy - r * 0.60f, cx + r * 0.08f, cy - r * 0.62f)
        cubicTo(cx + r * 0.52f, cy - r * 0.60f, cx + r * 0.54f, cy + r * 0.34f, cx + r * 0.16f, cy + r * 0.54f)
    }
    drawPath(inner, Color(0xFF56C2AD), style = thin)
    // Amber-gold nucellus cellular oval
    drawOval(
        color = Color(0xFFF5B841),
        topLeft = Offset(cx - r * 0.18f, cy - r * 0.44f),
        size = Size(r * 0.54f, r * 0.78f),
        style = thin,
    )
    // Central cream-ivory embryo sac core
    drawOval(
        color = Color(0xFFF5EBD0),
        topLeft = Offset(cx - r * 0.04f, cy - r * 0.24f),
        size = Size(r * 0.26f, r * 0.38f),
    )
    // Micropyle & hilum dots
    drawCircle(accent, radius = r * 0.06f, center = Offset(cx + r * 0.08f, cy + r * 0.64f))
    drawCircle(Color(0xFF9EC9DE), radius = r * 0.055f, center = Offset(cx - r * 0.42f, cy - r * 0.04f))
}

private fun DrawScope.drawEmbryoSacWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    // Outer translucent sac capsule
    drawOval(sub.copy(alpha = 0.85f), Offset(cx - r * 0.56f, cy - r * 0.82f), Size(r * 1.12f, r * 1.62f), style = stroke)
    // 3 Antipodal cells (top mint)
    val mint = Color(0xFF69D49C)
    drawCircle(mint, radius = r * 0.13f, center = Offset(cx - r * 0.24f, cy - r * 0.44f), style = thin)
    drawCircle(mint, radius = r * 0.14f, center = Offset(cx, cy - r * 0.52f), style = thin)
    drawCircle(mint, radius = r * 0.13f, center = Offset(cx + r * 0.24f, cy - r * 0.44f), style = thin)
    // 2 Polar Nuclei (middle gold)
    val gold = Color(0xFFF5C14C)
    drawCircle(gold, radius = r * 0.11f, center = Offset(cx - r * 0.14f, cy - r * 0.02f))
    drawCircle(gold, radius = r * 0.11f, center = Offset(cx + r * 0.14f, cy + r * 0.04f))
    // Egg Apparatus (bottom magenta egg + 2 cyan synergids)
    drawCircle(Color(0xFFEF6AA4), radius = r * 0.15f, center = Offset(cx, cy + r * 0.36f), style = stroke)
    drawCircle(accent, radius = r * 0.11f, center = Offset(cx - r * 0.26f, cy + r * 0.46f), style = thin)
    drawCircle(accent, radius = r * 0.11f, center = Offset(cx + r * 0.26f, cy + r * 0.46f), style = thin)
}

private fun DrawScope.drawMenstrualCycleWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val lhGold = Color(0xFFF5C94C)
    val estPink = Color(0xFFF06A9E)
    val progGreen = Color(0xFF4ADE80)
    // LH Surge curve with sharp Day 14 center peak
    val lhPath = Path().apply {
        moveTo(cx - r * 0.88f, cy - r * 0.10f)
        lineTo(cx - r * 0.18f, cy - r * 0.10f)
        lineTo(cx, cy - r * 0.72f)
        lineTo(cx + r * 0.18f, cy - r * 0.10f)
        lineTo(cx + r * 0.88f, cy - r * 0.10f)
    }
    drawPath(lhPath, lhGold, style = stroke)
    // Vertical Day 14 beam
    drawLine(lhGold.copy(alpha = 0.55f), Offset(cx, cy - r * 0.76f), Offset(cx, cy + r * 0.54f), thin.width)
    // Estrogen & Progesterone lower curves
    val estPath = Path().apply {
        moveTo(cx - r * 0.88f, cy + r * 0.30f)
        cubicTo(cx - r * 0.42f, cy + r * 0.28f, cx - r * 0.22f, cy - r * 0.04f, cx - r * 0.08f, cy + r * 0.18f)
        cubicTo(cx + r * 0.18f, cy + r * 0.36f, cx + r * 0.48f, cy + r * 0.14f, cx + r * 0.88f, cy + r * 0.32f)
    }
    drawPath(estPath, estPink, style = thin)
    val progPath = Path().apply {
        moveTo(cx - r * 0.88f, cy + r * 0.46f)
        lineTo(cx, cy + r * 0.46f)
        cubicTo(cx + r * 0.24f, cy + r * 0.02f, cx + r * 0.58f, cy + r * 0.02f, cx + r * 0.88f, cy + r * 0.46f)
    }
    drawPath(progPath, progGreen, style = thin)
    drawCircle(sub, radius = r * 0.08f, center = Offset(cx, cy - r * 0.72f))
    drawCircle(accent.copy(alpha = 0.7f), radius = r * 0.06f, center = Offset(cx, cy + r * 0.46f))
}

private fun DrawScope.drawFemaleReproWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val uterineRose = Color(0xFFD97B74)
    val ovaryCream = Color(0xFFF3D4BE)
    // Uterus inverted-pear body
    val uterus = Path().apply {
        moveTo(cx - r * 0.14f, cy + r * 0.16f)
        cubicTo(cx - r * 0.24f, cy - r * 0.18f, cx - r * 0.42f, cy - r * 0.44f, cx, cy - r * 0.50f)
        cubicTo(cx + r * 0.42f, cy - r * 0.44f, cx + r * 0.24f, cy - r * 0.18f, cx + r * 0.14f, cy + r * 0.16f)
    }
    drawPath(uterus, uterineRose.copy(alpha = 0.92f), style = stroke)
    // Inner cavity V-shape
    val cavity = Path().apply {
        moveTo(cx - r * 0.16f, cy - r * 0.26f)
        lineTo(cx, cy + r * 0.06f)
        lineTo(cx + r * 0.16f, cy - r * 0.26f)
    }
    drawPath(cavity, Color(0xFFB85258), style = thin)
    // Vaginal canal & cervix
    drawLine(uterineRose.copy(alpha = 0.85f), Offset(cx - r * 0.12f, cy + r * 0.16f), Offset(cx - r * 0.12f, cy + r * 0.62f), thin.width)
    drawLine(uterineRose.copy(alpha = 0.85f), Offset(cx + r * 0.12f, cy + r * 0.16f), Offset(cx + r * 0.12f, cy + r * 0.62f), thin.width)
    // Bilateral Fallopian tubes curving over ovaries
    for (side in listOf(-1f, 1f)) {
        val tube = Path().apply {
            moveTo(cx + side * r * 0.28f, cy - r * 0.36f)
            cubicTo(
                cx + side * r * 0.66f, cy - r * 0.58f,
                cx + side * r * 0.92f, cy - r * 0.36f,
                cx + side * r * 0.82f, cy - r * 0.06f,
            )
        }
        drawPath(tube, uterineRose, style = stroke)
        // Ovarian ligament
        drawLine(sub, Offset(cx + side * r * 0.24f, cy - r * 0.18f), Offset(cx + side * r * 0.58f, cy - r * 0.08f), thin.width)
        // Almond-shaped ovary
        drawOval(
            ovaryCream,
            Offset(cx + side * r * 0.66f - r * 0.14f, cy - r * 0.08f - r * 0.09f),
            Size(r * 0.28f, r * 0.18f),
            style = stroke,
        )
    }
    drawCircle(accent.copy(alpha = 0.7f), radius = r * 0.05f, center = Offset(cx, cy - r * 0.34f))
}

private fun DrawScope.drawPhysicsWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    listOf(0f, 60f, 120f).forEach { deg ->
        rotate(deg, Offset(cx, cy)) {
            drawOval(sub, Offset(cx - r * 0.85f, cy - r * 0.34f), Size(r * 1.7f, r * 0.68f), style = thin)
        }
    }
    drawCircle(accent, radius = r * 0.16f, center = Offset(cx, cy), style = stroke)
}

private fun DrawScope.drawChemistryWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val flask = Path().apply {
        moveTo(cx - r * 0.2f, cy - r * 0.68f)
        lineTo(cx - r * 0.2f, cy - r * 0.18f)
        lineTo(cx - r * 0.68f, cy + r * 0.62f)
        lineTo(cx + r * 0.68f, cy + r * 0.62f)
        lineTo(cx + r * 0.2f, cy - r * 0.18f)
        lineTo(cx + r * 0.2f, cy - r * 0.68f)
        close()
    }
    drawPath(flask, accent, style = stroke)
    drawLine(sub, Offset(cx - r * 0.42f, cy + r * 0.2f), Offset(cx + r * 0.42f, cy + r * 0.2f), thin.width)
}

private fun DrawScope.drawFlowerWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val petalColor = Color(0xFFF07DA1).copy(alpha = if (accent == BioTeal) 0.92f else 0.45f)
    // Left and right petals
    drawOval(petalColor, Offset(cx - r * 0.92f, cy - r * 0.36f), Size(r * 0.72f, r * 0.5f), style = stroke)
    drawOval(petalColor, Offset(cx + r * 0.2f, cy - r * 0.36f), Size(r * 0.72f, r * 0.5f), style = stroke)
    // Central back petal
    drawOval(petalColor.copy(alpha = 0.6f), Offset(cx - r * 0.36f, cy - r * 0.72f), Size(r * 0.72f, r * 0.68f), style = thin)
    // Sepals & stem
    drawLine(accent, Offset(cx, cy + r * 0.16f), Offset(cx, cy + r * 0.78f), stroke.width, StrokeCap.Round)
    drawLine(accent, Offset(cx - r * 0.62f, cy + r * 0.26f), Offset(cx, cy + r * 0.18f), thin.width, StrokeCap.Round)
    drawLine(accent, Offset(cx + r * 0.62f, cy + r * 0.26f), Offset(cx, cy + r * 0.18f), thin.width, StrokeCap.Round)
    // Ovary chamber & golden stamen tips
    drawOval(sub, Offset(cx - r * 0.2f, cy - r * 0.16f), Size(r * 0.4f, r * 0.46f), style = stroke)
    drawCircle(Color(0xFFF2C94C), radius = r * 0.08f, center = Offset(cx - r * 0.36f, cy - r * 0.46f))
    drawCircle(Color(0xFFF2C94C), radius = r * 0.08f, center = Offset(cx + r * 0.36f, cy - r * 0.46f))
    drawCircle(accent, radius = r * 0.08f, center = Offset(cx, cy - r * 0.6f))
}

private fun DrawScope.drawPlantCellWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val hex = Path().apply {
        for (i in 0 until 6) {
            val a = Math.toRadians((60 * i - 30).toDouble())
            val x = cx + (r * 0.96f * cos(a)).toFloat()
            val y = cy - 4f + (r * 0.82f * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(hex, accent.copy(alpha = 0.14f))
    drawPath(hex, accent, style = stroke)
    // Inner plasma membrane
    val inner = Path().apply {
        for (i in 0 until 6) {
            val a = Math.toRadians((60 * i - 30).toDouble())
            val x = cx + (r * 0.72f * cos(a)).toFloat()
            val y = cy - 4f + (r * 0.6f * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(inner, sub, style = thin)
    // Nucleus & vacuole outlines
    drawCircle(accent, radius = r * 0.23f, center = Offset(cx - r * 0.18f, cy - r * 0.12f), style = thin)
    drawCircle(accent.copy(alpha = 0.6f), radius = r * 0.08f, center = Offset(cx - r * 0.18f, cy - r * 0.12f))
    drawRoundRect(
        color = sub,
        topLeft = Offset(cx + r * 0.04f, cy - r * 0.06f),
        size = Size(r * 0.42f, r * 0.28f),
        cornerRadius = CornerRadius(10f, 10f),
        style = thin,
    )
}

private fun DrawScope.drawAnimalCellWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    drawOval(accent, topLeft = Offset(cx - r * 0.9f, cy - r * 0.72f), size = Size(r * 1.8f, r * 1.32f), style = stroke)
    drawCircle(sub, radius = r * 0.28f, center = Offset(cx, cy - 4f), style = thin)
    drawCircle(accent.copy(alpha = 0.5f), radius = r * 0.1f, center = Offset(cx, cy - 4f))
}

private fun DrawScope.drawNeuronWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    val soma = Offset(cx - r * 0.28f, cy - 4f)
    drawCircle(accent, radius = r * 0.26f, center = soma, style = stroke)
    drawCircle(sub, radius = r * 0.09f, center = soma)
    // Dendrites
    drawLine(accent, Offset(soma.x - r * 0.22f, soma.y - r * 0.1f), Offset(cx - r * 0.85f, cy - r * 0.55f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawLine(accent, Offset(soma.x - r * 0.26f, soma.y + r * 0.08f), Offset(cx - r * 0.88f, cy + r * 0.28f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawLine(accent, Offset(soma.x - r * 0.06f, soma.y - r * 0.26f), Offset(cx - r * 0.2f, cy - r * 0.76f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    // Axon
    drawLine(accent, Offset(soma.x + r * 0.26f, soma.y), Offset(cx + r * 0.86f, cy - 4f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(sub, Offset(cx + r * 0.12f, cy - r * 0.22f), Size(r * 0.24f, r * 0.2f), CornerRadius(6f, 6f), style = thin)
    drawRoundRect(sub, Offset(cx + r * 0.44f, cy - r * 0.22f), Size(r * 0.24f, r * 0.2f), CornerRadius(6f, 6f), style = thin)
}

private fun DrawScope.drawHeartWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, stroke: Stroke
) {
    val path = Path().apply {
        moveTo(cx, cy + r * 0.58f)
        cubicTo(cx - r * 0.9f, cy + r * 0.05f, cx - r * 0.82f, cy - r * 0.75f, cx, cy - r * 0.28f)
        cubicTo(cx + r * 0.82f, cy - r * 0.75f, cx + r * 0.9f, cy + r * 0.05f, cx, cy + r * 0.58f)
        close()
    }
    drawPath(path, accent, style = stroke)
    drawLine(accent.copy(alpha = 0.5f), Offset(cx, cy - r * 0.28f), Offset(cx - r * 0.08f, cy - r * 0.72f), 1.6.dp.toPx())
}

private fun DrawScope.drawBrainWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    drawOval(accent, Offset(cx - r * 0.82f, cy - r * 0.6f), Size(r * 0.84f, r * 1.05f), style = stroke)
    drawOval(accent, Offset(cx - r * 0.02f, cy - r * 0.6f), Size(r * 0.84f, r * 1.05f), style = stroke)
    drawLine(sub, Offset(cx - r * 0.5f, cy - r * 0.2f), Offset(cx - r * 0.2f, cy - r * 0.05f), thin.width)
    drawLine(sub, Offset(cx + r * 0.2f, cy - r * 0.05f), Offset(cx + r * 0.5f, cy - r * 0.2f), thin.width)
}

private fun DrawScope.drawLungsWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, stroke: Stroke
) {
    drawLine(accent, Offset(cx, cy - r * 0.78f), Offset(cx, cy - r * 0.12f), stroke.width, StrokeCap.Round)
    drawOval(accent, Offset(cx - r * 0.86f, cy - r * 0.36f), Size(r * 0.68f, r * 0.96f), style = stroke)
    drawOval(accent, Offset(cx + r * 0.18f, cy - r * 0.36f), Size(r * 0.68f, r * 0.96f), style = stroke)
    drawLine(accent, Offset(cx, cy - r * 0.2f), Offset(cx - r * 0.38f, cy + r * 0.02f), 1.4.dp.toPx())
    drawLine(accent, Offset(cx, cy - r * 0.2f), Offset(cx + r * 0.38f, cy + r * 0.02f), 1.4.dp.toPx())
}

private fun DrawScope.drawCirculatoryWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, sub: Color, stroke: Stroke, thin: Stroke
) {
    drawCircle(accent, radius = r * 0.18f, center = Offset(cx, cy - r * 0.18f), style = stroke)
    drawLine(accent, Offset(cx, cy - r * 0.76f), Offset(cx, cy + r * 0.58f), thin.width, StrokeCap.Round)
    drawLine(sub, Offset(cx, cy - r * 0.35f), Offset(cx - r * 0.68f, cy + r * 0.28f), thin.width, StrokeCap.Round)
    drawLine(sub, Offset(cx, cy - r * 0.35f), Offset(cx + r * 0.68f, cy + r * 0.28f), thin.width, StrokeCap.Round)
    drawLine(accent.copy(alpha = 0.7f), Offset(cx, cy + r * 0.15f), Offset(cx - r * 0.42f, cy + r * 0.58f), thin.width, StrokeCap.Round)
    drawLine(accent.copy(alpha = 0.7f), Offset(cx, cy + r * 0.15f), Offset(cx + r * 0.42f, cy + r * 0.58f), thin.width, StrokeCap.Round)
}

private fun DrawScope.drawSkeletonWireframe(
    cx: Float, cy: Float, r: Float, accent: Color, stroke: Stroke
) {
    drawCircle(accent, radius = r * 0.2f, center = Offset(cx, cy - r * 0.55f), style = stroke)
    drawLine(accent, Offset(cx, cy - r * 0.35f), Offset(cx, cy + r * 0.28f), stroke.width, StrokeCap.Round)
    drawLine(accent, Offset(cx - r * 0.34f, cy - r * 0.16f), Offset(cx + r * 0.34f, cy - r * 0.16f), 1.6.dp.toPx(), StrokeCap.Round)
    drawLine(accent, Offset(cx - r * 0.28f, cy + r * 0.02f), Offset(cx + r * 0.28f, cy + r * 0.02f), 1.4.dp.toPx(), StrokeCap.Round)
    drawLine(accent, Offset(cx - r * 0.2f, cy + r * 0.28f), Offset(cx - r * 0.32f, cy + r * 0.62f), 1.6.dp.toPx(), StrokeCap.Round)
    drawLine(accent, Offset(cx + r * 0.2f, cy + r * 0.28f), Offset(cx + r * 0.32f, cy + r * 0.62f), 1.6.dp.toPx(), StrokeCap.Round)
}
