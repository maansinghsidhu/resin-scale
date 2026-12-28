package com.northfield.resinscale.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.resinscale.R
import com.northfield.resinscale.domain.engine.ResinCalculatorEngine
import com.northfield.resinscale.domain.model.ExothermRiskLevel
import com.northfield.resinscale.domain.model.MoldGeometry
import com.northfield.resinscale.domain.model.PourCalculationResult
import com.northfield.resinscale.domain.model.UnitSystem
import com.northfield.resinscale.ui.theme.AmberPourAccent
import com.northfield.resinscale.ui.theme.ExothermCautionDark
import com.northfield.resinscale.ui.theme.ExothermCautionLight
import com.northfield.resinscale.ui.theme.ExothermDangerDark
import com.northfield.resinscale.ui.theme.ExothermDangerLight
import com.northfield.resinscale.ui.theme.ExothermSafeDark
import com.northfield.resinscale.ui.theme.ExothermSafeLight
import com.northfield.resinscale.ui.theme.MonoNumericSmall
import java.util.Locale

@Composable
fun PourDepthCrossSectionCanvas(
    geometry: MoldGeometry,
    unitSystem: UnitSystem,
    totalDepthMm: Double,
    result: PourCalculationResult,
    onDepthScrubbedMm: (Double) -> Unit,
    onAutoSplitLayers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val riskColor = when (result.exothermRisk) {
        ExothermRiskLevel.SAFE -> if (isDark) ExothermSafeDark else ExothermSafeLight
        ExothermRiskLevel.CAUTION -> if (isDark) ExothermCautionDark else ExothermCautionLight
        ExothermRiskLevel.DANGER -> if (isDark) ExothermDangerDark else ExothermDangerLight
    }
    val riskLabel = when (result.exothermRisk) {
        ExothermRiskLevel.SAFE -> stringResource(R.string.exotherm_safe)
        ExothermRiskLevel.CAUTION -> stringResource(R.string.exotherm_caution)
        ExothermRiskLevel.DANGER -> stringResource(R.string.exotherm_danger)
    }

    val maxScaleMm = maxOf(result.effectiveMaxDepthMm * 1.4, totalDepthMm * 1.15, 30.0)
    val maxCeilingStr = formatDepthLabel(result.effectiveMaxDepthMm, unitSystem)
    val passDepthStr = formatDepthLabel(result.passDepthMm, unitSystem)
    val canvasA11y = "${stringResource(R.string.canvas_title)}: $riskLabel, $passDepthStr"

    val moldWallColor = MaterialTheme.colorScheme.outline
    val timberLight = Color(0xFF7A5433)
    val timberDark = Color(0xFF4F341D)
    val tealPour = MaterialTheme.colorScheme.primary
    val canvasBg = MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp),
            ),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.canvas_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.canvas_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.testTag("exotherm_badge"),
                ) {
                    Text(
                        text = riskLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = riskColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(canvasBg)
                    .testTag("pour_depth_canvas")
                    .semantics { contentDescription = canvasA11y }
                    .pointerInput(maxScaleMm) {
                        detectTapGestures { offset ->
                            val frac = (1f - (offset.y / size.height)).coerceIn(0.05f, 1.0f)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDepthScrubbedMm((frac * maxScaleMm).coerceIn(3.0, 200.0))
                        }
                    }
                    .pointerInput(maxScaleMm, totalDepthMm) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaMm = (-dragAmount / size.height) * maxScaleMm
                            val next = (totalDepthMm + deltaMm).coerceIn(3.0, 200.0)
                            if (kotlin.math.abs(next - totalDepthMm) >= 0.4) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDepthScrubbedMm(next)
                            }
                        }
                    },
            ) {
                val padX = 22.dp.toPx()
                val padTop = 16.dp.toPx()
                val padBottom = 18.dp.toPx()
                val innerW = size.width - padX * 2f
                val innerH = size.height - padTop - padBottom
                val baseLineY = size.height - padBottom

                // Subtle lab grid lines
                val gridStep = innerH / 4f
                for (i in 0..4) {
                    val gy = padTop + i * gridStep
                    drawLine(
                        color = moldWallColor.copy(alpha = 0.14f),
                        start = Offset(padX, gy),
                        end = Offset(size.width - padX, gy),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Determine channel cavity bounds
                val hasTimberSides = geometry == MoldGeometry.RIVER_CHANNEL
                val cavityLeft = if (hasTimberSides) padX + innerW * 0.24f else padX + innerW * 0.08f
                val cavityRight = if (hasTimberSides) {
                    size.width - padX - innerW * 0.24f
                } else {
                    size.width - padX - innerW * 0.08f
                }
                val cavityWidth = cavityRight - cavityLeft

                // Draw live-edge timber walls for river channel
                if (hasTimberSides) {
                    val leftSlab = Path().apply {
                        moveTo(padX, padTop + 10.dp.toPx())
                        lineTo(cavityLeft - 6.dp.toPx(), padTop + 10.dp.toPx())
                        cubicTo(
                            cavityLeft + 8.dp.toPx(),
                            padTop + innerH * 0.35f,
                            cavityLeft - 10.dp.toPx(),
                            padTop + innerH * 0.7f,
                            cavityLeft,
                            baseLineY,
                        )
                        lineTo(padX, baseLineY)
                        close()
                    }
                    drawPath(
                        path = leftSlab,
                        brush = Brush.verticalGradient(listOf(timberLight, timberDark)),
                    )

                    val rightSlab = Path().apply {
                        moveTo(size.width - padX, padTop + 10.dp.toPx())
                        lineTo(cavityRight + 6.dp.toPx(), padTop + 10.dp.toPx())
                        cubicTo(
                            cavityRight - 8.dp.toPx(),
                            padTop + innerH * 0.35f,
                            cavityRight + 10.dp.toPx(),
                            padTop + innerH * 0.7f,
                            cavityRight,
                            baseLineY,
                        )
                        lineTo(size.width - padX, baseLineY)
                        close()
                    }
                    drawPath(
                        path = rightSlab,
                        brush = Brush.verticalGradient(listOf(timberLight, timberDark)),
                    )
                }

                // Draw stacked epoxy pour layers
                val totalFillFrac = (totalDepthMm / maxScaleMm).toFloat().coerceIn(0.03f, 1.0f)
                val totalFillPx = innerH * totalFillFrac
                val layerCount = result.layers.size.coerceAtLeast(1)
                val singleLayerPx = totalFillPx / layerCount

                for (idx in 0 until layerCount) {
                    val bottomY = baseLineY - idx * singleLayerPx
                    val topY = bottomY - singleLayerPx
                    val isEven = idx % 2 == 0
                    val layerBrush = Brush.verticalGradient(
                        colors = listOf(
                            if (isEven) tealPour.copy(alpha = 0.74f) else AmberPourAccent.copy(alpha = 0.78f),
                            if (isEven) AmberPourAccent.copy(alpha = 0.56f) else tealPour.copy(alpha = 0.62f),
                        ),
                        startY = topY,
                        endY = bottomY,
                    )
                    drawRoundRect(
                        brush = layerBrush,
                        topLeft = Offset(cavityLeft, topY),
                        size = Size(cavityWidth, singleLayerPx),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    if (idx > 0) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.65f),
                            start = Offset(cavityLeft, bottomY),
                            end = Offset(cavityRight, bottomY),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                    }
                }

                // Highlight exotherm danger cap if a single layer exceeds max safe depth
                if (result.exothermRisk == ExothermRiskLevel.DANGER) {
                    val ceilingPx = innerH * (result.effectiveMaxDepthMm / maxScaleMm).toFloat().coerceIn(0.05f, 1f)
                    val overTopY = baseLineY - totalFillPx
                    val overBottomY = (baseLineY - ceilingPx).coerceAtLeast(overTopY)
                    if (overBottomY > overTopY) {
                        drawRect(
                            color = riskColor.copy(alpha = 0.28f),
                            topLeft = Offset(cavityLeft, overTopY),
                            size = Size(cavityWidth, overBottomY - overTopY),
                        )
                    }
                }

                // Mold container U-profile
                drawLine(
                    color = moldWallColor,
                    start = Offset(padX, padTop),
                    end = Offset(padX, baseLineY),
                    strokeWidth = 2.dp.toPx(),
                )
                drawLine(
                    color = moldWallColor,
                    start = Offset(padX, baseLineY),
                    end = Offset(size.width - padX, baseLineY),
                    strokeWidth = 2.5.dp.toPx(),
                )
                drawLine(
                    color = moldWallColor,
                    start = Offset(size.width - padX, padTop),
                    end = Offset(size.width - padX, baseLineY),
                    strokeWidth = 2.dp.toPx(),
                )

                // Dashed Max Single-Pour Exotherm Ceiling Line
                val singleMaxFrac = (result.effectiveMaxDepthMm / maxScaleMm).toFloat().coerceIn(0.05f, 0.96f)
                val maxLineY = baseLineY - innerH * singleMaxFrac
                drawLine(
                    color = riskColor,
                    start = Offset(padX, maxLineY),
                    end = Offset(size.width - padX, maxLineY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                )

                // Layer pass indicator border on active bottom pass
                drawRect(
                    color = riskColor.copy(alpha = 0.45f),
                    topLeft = Offset(cavityLeft, baseLineY - singleLayerPx),
                    size = Size(cavityWidth, singleLayerPx),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.canvas_max_ceiling, maxCeilingStr),
                        style = MonoNumericSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.canvas_layer_label, result.layers.size, passDepthStr),
                        style = MonoNumericSmall,
                        color = riskColor,
                    )
                }
                if (result.recommendedLayers > result.layers.size || result.layers.size > 1) {
                    FilledTonalButton(
                        onClick = onAutoSplitLayers,
                        modifier = Modifier.testTag("auto_split_layers_button"),
                    ) {
                        Text(text = stringResource(R.string.auto_split_layers))
                    }
                }
            }
        }
    }
}

fun formatDepthLabel(depthMm: Double, unitSystem: UnitSystem): String {
    return if (unitSystem == UnitSystem.IMPERIAL) {
        String.format(Locale.US, "%.2f in", ResinCalculatorEngine.mmToInches(depthMm))
    } else {
        String.format(Locale.US, "%.1f mm", depthMm)
    }
}
