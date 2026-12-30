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
                "flower" -> drawFlowerWireframe(cx, cy, r, accent, accentSub, stroke, thin)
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
