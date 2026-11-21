package com.calisthenics.ai.ui.components.anatomy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.BodyView
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.model.MuscleRole
import com.calisthenics.ai.domain.model.MuscleVolumeMetric
import com.calisthenics.ai.ui.theme.LocalAppColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class AnatomyViewMode(val label: String) {
    FRONT("Front"),
    BACK("Back"),
    DUAL("Both")
}

enum class ContributionFilter(val displayName: String) {
    COMBINED_EFFECTIVE("Combined"),
    PRIMARY_ONLY("Primary"),
    SECONDARY_ONLY("Secondary")
}

sealed interface AnatomyHighlightMode {
    data class RoleHighlight(val profile: ExerciseMuscleProfile) : AnatomyHighlightMode
    data class HeatmapHighlight(
        val metrics: Map<CanonicalMuscleId, MuscleVolumeMetric>,
        val contributionFilter: ContributionFilter = ContributionFilter.COMBINED_EFFECTIVE
    ) : AnatomyHighlightMode
}

data class SvgCanvasTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val viewBoxMinX: Float,
    val viewBoxMinY: Float,
    val viewBoxWidth: Float,
    val viewBoxHeight: Float
)

/**
 * Pure-Kotlin coordinate transform & hit-testing helpers so canvas tap resolution is
 * deterministic and unit-testable on the JVM without Android framework stubs.
 */
object MuscleHitTester {
    private const val EDGE_SLOP_SVG_UNITS = 3.5f

    fun computeTransform(canvasSize: Size, anatomySvg: ParsedAnatomySvg): SvgCanvasTransform? {
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return null
        if (anatomySvg.viewBoxWidth <= 0f || anatomySvg.viewBoxHeight <= 0f) return null

        val scale = min(
            canvasSize.width / anatomySvg.viewBoxWidth,
            canvasSize.height / anatomySvg.viewBoxHeight
        )
        if (scale <= 0f || !scale.isFinite()) return null

        val renderedWidth = anatomySvg.viewBoxWidth * scale
        val renderedHeight = anatomySvg.viewBoxHeight * scale
        val offsetX = (canvasSize.width - renderedWidth) / 2f
        val offsetY = (canvasSize.height - renderedHeight) / 2f

        return SvgCanvasTransform(
            scale = scale,
            offsetX = offsetX,
            offsetY = offsetY,
            viewBoxMinX = anatomySvg.viewBoxMinX,
            viewBoxMinY = anatomySvg.viewBoxMinY,
            viewBoxWidth = anatomySvg.viewBoxWidth,
            viewBoxHeight = anatomySvg.viewBoxHeight
        )
    }

    fun canvasOffsetToSvgPoint(
        tapOffset: Offset,
        canvasSize: Size,
        anatomySvg: ParsedAnatomySvg
    ): Offset? {
        val transform = computeTransform(canvasSize, anatomySvg) ?: return null
        val svgX = ((tapOffset.x - transform.offsetX) / transform.scale) + transform.viewBoxMinX
        val svgY = ((tapOffset.y - transform.offsetY) / transform.scale) + transform.viewBoxMinY

        val maxX = transform.viewBoxMinX + transform.viewBoxWidth
        val maxY = transform.viewBoxMinY + transform.viewBoxHeight
        if (svgX < transform.viewBoxMinX || svgX > maxX || svgY < transform.viewBoxMinY || svgY > maxY) {
            return null
        }
        return Offset(svgX, svgY)
    }

    fun svgPointToCanvasOffset(
        svgPoint: Offset,
        canvasSize: Size,
        anatomySvg: ParsedAnatomySvg
    ): Offset? {
        val transform = computeTransform(canvasSize, anatomySvg) ?: return null
        val x = ((svgPoint.x - transform.viewBoxMinX) * transform.scale) + transform.offsetX
        val y = ((svgPoint.y - transform.viewBoxMinY) * transform.scale) + transform.offsetY
        return Offset(x, y)
    }

    fun hitTest(
        tapOffset: Offset,
        canvasSize: Size,
        anatomySvg: ParsedAnatomySvg
    ): CanonicalMuscleId? {
        val svgPoint = canvasOffsetToSvgPoint(tapOffset, canvasSize, anatomySvg) ?: return null

        // Pass 1: exact polygon containment (smallest bounding area wins if two regions ever touch/overlap).
        var exactWinner: CanonicalMuscleId? = null
        var exactWinnerArea = Float.POSITIVE_INFINITY

        for (shape in anatomySvg.muscles.values) {
            if (!shape.combinedBounds.contains(svgPoint)) continue
            val matched = shape.paths.any { path ->
                path.bounds.contains(svgPoint) && isPointInPolygons(svgPoint, path.polygons)
            }
            if (matched) {
                val area = max(1f, shape.combinedBounds.width * shape.combinedBounds.height)
                if (area < exactWinnerArea) {
                    exactWinnerArea = area
                    exactWinner = shape.muscle
                }
            }
        }
        if (exactWinner != null) return exactWinner

        // Pass 2: tiny edge touch-slop for narrow muscles (forearms, adductors) while keeping outside clicks null.
        var nearWinner: CanonicalMuscleId? = null
        var minDistance = EDGE_SLOP_SVG_UNITS

        for (shape in anatomySvg.muscles.values) {
            val bounds = shape.combinedBounds
            if (svgPoint.x < bounds.left - EDGE_SLOP_SVG_UNITS ||
                svgPoint.x > bounds.right + EDGE_SLOP_SVG_UNITS ||
                svgPoint.y < bounds.top - EDGE_SLOP_SVG_UNITS ||
                svgPoint.y > bounds.bottom + EDGE_SLOP_SVG_UNITS
            ) {
                continue
            }
            for (path in shape.paths) {
                val dist = distanceToPolygons(svgPoint, path.polygons)
                if (dist <= minDistance) {
                    minDistance = dist
                    nearWinner = shape.muscle
                }
            }
        }

        return nearWinner
    }

    internal fun isPointInPolygons(point: Offset, polygons: List<List<SvgPoint>>): Boolean {
        for (poly in polygons) {
            if (poly.size < 3) continue
            var inside = false
            var j = poly.lastIndex
            for (i in poly.indices) {
                val xi = poly[i].x
                val yi = poly[i].y
                val xj = poly[j].x
                val yj = poly[j].y
                val crossesY = (yi > point.y) != (yj > point.y)
                if (crossesY) {
                    val denom = (yj - yi)
                    val intersectX = if (abs(denom) < 1e-6f) xi else (xj - xi) * (point.y - yi) / denom + xi
                    if (point.x < intersectX) {
                        inside = !inside
                    }
                }
                j = i
            }
            if (inside) return true
        }
        return false
    }

    private fun distanceToPolygons(point: Offset, polygons: List<List<SvgPoint>>): Float {
        var best = Float.POSITIVE_INFINITY
        for (poly in polygons) {
            if (poly.size < 2) continue
            for (i in poly.indices) {
                val a = poly[i]
                val b = poly[(i + 1) % poly.size]
                val dist = distancePointToSegment(point.x, point.y, a.x, a.y, b.x, b.y)
                if (dist < best) best = dist
            }
        }
        return best
    }

    private fun distancePointToSegment(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 1e-6f) {
            val dx = px - ax
            val dy = py - ay
            return sqrt(dx * dx + dy * dy)
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = ax + t * abx
        val projY = ay + t * aby
        val dx = px - projX
        val dy = py - projY
        return sqrt(dx * dx + dy * dy)
    }
}

fun hitTestMuscle(
    tapOffset: Offset,
    canvasSize: Size,
    anatomySvg: ParsedAnatomySvg
): CanonicalMuscleId? = MuscleHitTester.hitTest(tapOffset, canvasSize, anatomySvg)

internal fun resolveHeatmapIntensityForFilter(
    metric: MuscleVolumeMetric,
    filter: ContributionFilter,
    maxPrimaryWeighted: Double,
    maxSecondaryWeighted: Double
): Float = when (filter) {
    ContributionFilter.COMBINED_EFFECTIVE -> metric.activationIntensity.coerceIn(0f, 1f)
    ContributionFilter.PRIMARY_ONLY -> {
        val hasPrimaryActivity = metric.primarySets > 0 ||
            metric.primaryReps > 0 ||
            metric.primaryHoldSeconds > 0 ||
            metric.primaryVolumeKg > 0.0
        if (!hasPrimaryActivity) {
            0f
        } else if (maxPrimaryWeighted > 0.0) {
            val primaryScore = metric.primarySets.toDouble() +
                metric.primaryReps * 0.05 +
                metric.primaryHoldSeconds * 0.02 +
                metric.primaryVolumeKg * 0.001
            (primaryScore / maxPrimaryWeighted).toFloat().coerceIn(0.15f, 1f)
        } else {
            metric.activationIntensity.coerceIn(0.15f, 1f)
        }
    }
    ContributionFilter.SECONDARY_ONLY -> {
        val hasSecondaryActivity = metric.secondarySets > 0 ||
            metric.secondaryReps > 0 ||
            metric.secondaryHoldSeconds > 0 ||
            metric.secondaryVolumeKg > 0.0
        if (!hasSecondaryActivity) {
            0f
        } else if (maxSecondaryWeighted > 0.0) {
            val secondaryScore = metric.secondarySets.toDouble() +
                metric.secondaryReps * 0.05 +
                metric.secondaryHoldSeconds * 0.02 +
                metric.secondaryVolumeKg * 0.001
            (secondaryScore / maxSecondaryWeighted).toFloat().coerceIn(0.15f, 1f)
        } else {
            (metric.activationIntensity * 0.8f).coerceIn(0.15f, 1f)
        }
    }
}

@Composable
fun MuscleAnatomyVisualizer(
    highlightMode: AnatomyHighlightMode,
    viewMode: AnatomyViewMode = AnatomyViewMode.DUAL,
    onViewModeChange: ((AnatomyViewMode) -> Unit)? = null,
    selectedMuscle: CanonicalMuscleId? = null,
    onMuscleSelected: ((CanonicalMuscleId?) -> Unit)? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    showLegend: Boolean = true,
    showViewToggle: Boolean = true,
    canvasHeight: Dp = 320.dp,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val palette = rememberMuscleAnatomyPalette()

    var internalViewMode by remember(viewMode) { mutableStateOf(viewMode) }
    val activeViewMode = if (onViewModeChange != null) viewMode else internalViewMode
    val updateViewMode: (AnatomyViewMode) -> Unit = { next ->
        if (onViewModeChange != null) onViewModeChange(next) else internalViewMode = next
    }

    var internalSelectedMuscle by remember(selectedMuscle) { mutableStateOf(selectedMuscle) }
    val activeSelectedMuscle = if (onMuscleSelected != null) selectedMuscle else internalSelectedMuscle
    val updateSelectedMuscle: (CanonicalMuscleId?) -> Unit = { next ->
        if (onMuscleSelected != null) onMuscleSelected(next) else internalSelectedMuscle = next
    }

    val frontSvgState by rememberAnatomySvg(BodyView.FRONT)
    val backSvgState by rememberAnatomySvg(BodyView.BACK)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showViewToggle) {
            AnatomyViewModeToggle(
                activeViewMode = activeViewMode,
                onSelectMode = updateViewMode
            )
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(canvasHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(appColors.surfaceVariant.copy(alpha = 0.55f))
                        .border(1.dp, appColors.subtleBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = appColors.accent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Loading muscle anatomy...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.secondaryText
                        )
                    }
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(canvasHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(appColors.surfaceVariant.copy(alpha = 0.65f))
                        .border(1.dp, appColors.error.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Anatomy load error",
                            tint = appColors.error,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.primaryText,
                            textAlign = TextAlign.Center
                        )
                        if (onRetry != null) {
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appColors.accent,
                                    contentColor = appColors.onAccent
                                )
                            ) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            else -> {
                val heatmapScaleBounds = remember(highlightMode) {
                    if (highlightMode is AnatomyHighlightMode.HeatmapHighlight) {
                        val metrics = highlightMode.metrics.values
                        val maxPrimary = metrics.maxOfOrNull {
                            it.primarySets.toDouble() +
                                it.primaryReps * 0.05 +
                                it.primaryHoldSeconds * 0.02 +
                                it.primaryVolumeKg * 0.001
                        } ?: 0.0
                        val maxSecondary = metrics.maxOfOrNull {
                            it.secondarySets.toDouble() +
                                it.secondaryReps * 0.05 +
                                it.secondaryHoldSeconds * 0.02 +
                                it.secondaryVolumeKg * 0.001
                        } ?: 0.0
                        maxPrimary to maxSecondary
                    } else {
                        0.0 to 0.0
                    }
                }

                when (activeViewMode) {
                    AnatomyViewMode.FRONT -> {
                        AnatomyBodyFigureCard(
                            bodyView = BodyView.FRONT,
                            svgState = frontSvgState,
                            highlightMode = highlightMode,
                            heatmapScaleBounds = heatmapScaleBounds,
                            selectedMuscle = activeSelectedMuscle,
                            palette = palette,
                            canvasHeight = canvasHeight,
                            showLabel = false,
                            onMuscleTapped = { tapped ->
                                val next = if (tapped != null && tapped == activeSelectedMuscle) null else tapped
                                updateSelectedMuscle(next)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnatomyViewMode.BACK -> {
                        AnatomyBodyFigureCard(
                            bodyView = BodyView.BACK,
                            svgState = backSvgState,
                            highlightMode = highlightMode,
                            heatmapScaleBounds = heatmapScaleBounds,
                            selectedMuscle = activeSelectedMuscle,
                            palette = palette,
                            canvasHeight = canvasHeight,
                            showLabel = false,
                            onMuscleTapped = { tapped ->
                                val next = if (tapped != null && tapped == activeSelectedMuscle) null else tapped
                                updateSelectedMuscle(next)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnatomyViewMode.DUAL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnatomyBodyFigureCard(
                                bodyView = BodyView.FRONT,
                                svgState = frontSvgState,
                                highlightMode = highlightMode,
                                heatmapScaleBounds = heatmapScaleBounds,
                                selectedMuscle = activeSelectedMuscle,
                                palette = palette,
                                canvasHeight = canvasHeight,
                                showLabel = true,
                                onMuscleTapped = { tapped ->
                                    val next = if (tapped != null && tapped == activeSelectedMuscle) null else tapped
                                    updateSelectedMuscle(next)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AnatomyBodyFigureCard(
                                bodyView = BodyView.BACK,
                                svgState = backSvgState,
                                highlightMode = highlightMode,
                                heatmapScaleBounds = heatmapScaleBounds,
                                selectedMuscle = activeSelectedMuscle,
                                palette = palette,
                                canvasHeight = canvasHeight,
                                showLabel = true,
                                onMuscleTapped = { tapped ->
                                    val next = if (tapped != null && tapped == activeSelectedMuscle) null else tapped
                                    updateSelectedMuscle(next)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Graceful unmapped / empty notice
                val emptyNoticeText = remember(highlightMode, heatmapScaleBounds) {
                    when (highlightMode) {
                        is AnatomyHighlightMode.RoleHighlight -> {
                            if (highlightMode.profile.isEmpty) {
                                "No specific muscle mapping available"
                            } else {
                                null
                            }
                        }
                        is AnatomyHighlightMode.HeatmapHighlight -> {
                            val hasAnyIntensity = highlightMode.metrics.values.any { metric ->
                                resolveHeatmapIntensityForFilter(
                                    metric = metric,
                                    filter = highlightMode.contributionFilter,
                                    maxPrimaryWeighted = heatmapScaleBounds.first,
                                    maxSecondaryWeighted = heatmapScaleBounds.second
                                ) > 0.01f
                            }
                            if (!hasAnyIntensity) {
                                when (highlightMode.contributionFilter) {
                                    ContributionFilter.PRIMARY_ONLY -> "No primary muscle volume recorded"
                                    ContributionFilter.SECONDARY_ONLY -> "No secondary muscle volume recorded"
                                    ContributionFilter.COMBINED_EFFECTIVE -> "No muscle training volume recorded"
                                }
                            } else {
                                null
                            }
                        }
                    }
                }

                if (emptyNoticeText != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = appColors.surfaceVariant,
                        border = BorderStroke(1.dp, appColors.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = emptyNoticeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = appColors.secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = activeSelectedMuscle != null && !isLoading && errorMessage == null) {
            activeSelectedMuscle?.let { muscle ->
                SelectedMuscleDetailBanner(
                    muscle = muscle,
                    highlightMode = highlightMode,
                    palette = palette,
                    onClear = { updateSelectedMuscle(null) }
                )
            }
        }

        if (showLegend && !isLoading && errorMessage == null) {
            AnatomyLegendBar(
                highlightMode = highlightMode,
                palette = palette
            )
        }
    }
}

@Composable
private fun AnatomyViewModeToggle(
    activeViewMode: AnatomyViewMode,
    onSelectMode: (AnatomyViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(appColors.surfaceVariant)
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnatomyViewMode.entries.forEach { mode ->
            val selected = mode == activeViewMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) appColors.accent else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelectMode(mode) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) appColors.onAccent else appColors.secondaryText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AnatomyBodyFigureCard(
    bodyView: BodyView,
    svgState: AnatomySvgLoadState,
    highlightMode: AnatomyHighlightMode,
    heatmapScaleBounds: Pair<Double, Double>,
    selectedMuscle: CanonicalMuscleId?,
    palette: MuscleAnatomyPalette,
    canvasHeight: Dp,
    showLabel: Boolean,
    onMuscleTapped: (CanonicalMuscleId?) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val resolvedSvg = when (svgState) {
        is AnatomySvgLoadState.Loading -> null
        is AnatomySvgLoadState.Loaded -> svgState.svg
        is AnatomySvgLoadState.Error -> svgState.fallbackSvg
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(appColors.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (resolvedSvg == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = appColors.accent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            AnatomyCanvas(
                bodyView = bodyView,
                parsedSvg = resolvedSvg,
                highlightMode = highlightMode,
                heatmapScaleBounds = heatmapScaleBounds,
                selectedMuscle = selectedMuscle,
                palette = palette,
                accentColor = appColors.accent,
                canvasHeight = canvasHeight,
                onMuscleTapped = onMuscleTapped
            )
        }

        if (showLabel) {
            Text(
                text = bodyView.displayName.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = appColors.secondaryText,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun AnatomyCanvas(
    bodyView: BodyView,
    parsedSvg: ParsedAnatomySvg,
    highlightMode: AnatomyHighlightMode,
    heatmapScaleBounds: Pair<Double, Double>,
    selectedMuscle: CanonicalMuscleId?,
    palette: MuscleAnatomyPalette,
    accentColor: Color,
    canvasHeight: Dp,
    onMuscleTapped: (CanonicalMuscleId?) -> Unit
) {
    val description = "${bodyView.displayName} anatomy diagram"
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(canvasHeight)
            .semantics { contentDescription = description }
            .pointerInput(parsedSvg) {
                detectTapGestures { offset ->
                    val tapped = hitTestMuscle(
                        tapOffset = offset,
                        canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                        anatomySvg = parsedSvg
                    )
                    onMuscleTapped(tapped)
                }
            }
    ) {
        val transform = MuscleHitTester.computeTransform(size, parsedSvg) ?: return@Canvas

        withTransform({
            translate(left = transform.offsetX, top = transform.offsetY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
            if (transform.viewBoxMinX != 0f || transform.viewBoxMinY != 0f) {
                translate(left = -transform.viewBoxMinX, top = -transform.viewBoxMinY)
            }
        }) {
            // 1. Silhouette background & outline
            parsedSvg.bodyOutline?.let { outline ->
                drawPath(path = outline.path, color = palette.silhouetteFill)
                drawPath(
                    path = outline.path,
                    color = palette.silhouetteStroke,
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 2. Subtle anatomical line guides
            parsedSvg.anatomicalGuides?.let { guides ->
                drawPath(
                    path = guides.path,
                    color = palette.guideStroke,
                    style = Stroke(width = 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 3. Classify muscle shapes into inactive vs highlighted layers for clean z-ordering
            val inactiveShapes = mutableListOf<ParsedMuscleShape>()
            val secondaryShapes = mutableListOf<ParsedMuscleShape>()
            val primaryShapes = mutableListOf<ParsedMuscleShape>()
            val heatmapShapes = mutableListOf<Pair<ParsedMuscleShape, Float>>()

            for (shape in parsedSvg.muscles.values) {
                when (highlightMode) {
                    is AnatomyHighlightMode.RoleHighlight -> {
                        when (highlightMode.profile.roleFor(shape.muscle)) {
                            MuscleRole.PRIMARY -> primaryShapes += shape
                            MuscleRole.SECONDARY -> secondaryShapes += shape
                            null -> inactiveShapes += shape
                        }
                    }

                    is AnatomyHighlightMode.HeatmapHighlight -> {
                        val metric = highlightMode.metrics[shape.muscle]
                        val intensity = if (metric != null) {
                            resolveHeatmapIntensityForFilter(
                                metric = metric,
                                filter = highlightMode.contributionFilter,
                                maxPrimaryWeighted = heatmapScaleBounds.first,
                                maxSecondaryWeighted = heatmapScaleBounds.second
                            )
                        } else {
                            0f
                        }
                        if (intensity <= 0.01f) {
                            inactiveShapes += shape
                        } else {
                            heatmapShapes += (shape to intensity)
                        }
                    }
                }
            }

            // 3a. Inactive muscles
            for (shape in inactiveShapes) {
                for (svgPath in shape.paths) {
                    drawPath(path = svgPath.path, color = palette.inactiveMuscleFill)
                    drawPath(
                        path = svgPath.path,
                        color = palette.inactiveMuscleStroke,
                        style = Stroke(width = 1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 3b. Role secondary, then role primary, or sorted heatmap intensity
            for (shape in secondaryShapes) {
                for (svgPath in shape.paths) {
                    drawPath(path = svgPath.path, color = palette.secondaryMuscleFill)
                    drawPath(
                        path = svgPath.path,
                        color = palette.secondaryMuscleStroke,
                        style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            for (shape in primaryShapes) {
                for (svgPath in shape.paths) {
                    drawPath(path = svgPath.path, color = palette.primaryMuscleFill)
                    drawPath(
                        path = svgPath.path,
                        color = palette.primaryMuscleStroke,
                        style = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            heatmapShapes.sortedBy { it.second }.forEach { (shape, intensity) ->
                val fill = heatmapFillForIntensity(intensity, palette)
                val stroke = heatmapStrokeForIntensity(intensity, palette)
                for (svgPath in shape.paths) {
                    drawPath(path = svgPath.path, color = fill)
                    drawPath(
                        path = svgPath.path,
                        color = stroke,
                        style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 4. Crisp selection highlight ring on top so it's never occluded by neighbors
            val selectedShape = selectedMuscle?.let { parsedSvg.muscles[it] }
            if (selectedShape != null) {
                for (svgPath in selectedShape.paths) {
                    drawPath(
                        path = svgPath.path,
                        color = accentColor.copy(alpha = 0.38f),
                        style = Stroke(width = 5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = svgPath.path,
                        color = palette.selectedStroke,
                        style = Stroke(width = 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedMuscleDetailBanner(
    muscle: CanonicalMuscleId,
    highlightMode: AnatomyHighlightMode,
    palette: MuscleAnatomyPalette,
    onClear: () -> Unit
) {
    val appColors = LocalAppColors.current

    val (swatchColor, statusLabel, detailLine) = when (highlightMode) {
        is AnatomyHighlightMode.RoleHighlight -> {
            when (highlightMode.profile.roleFor(muscle)) {
                MuscleRole.PRIMARY -> Triple(
                    palette.primaryMuscleFill,
                    "Primary Target",
                    "${muscle.region.displayName} · ${formatViewsLabel(muscle)}"
                )
                MuscleRole.SECONDARY -> Triple(
                    palette.secondaryMuscleFill,
                    "Secondary Synergist",
                    "${muscle.region.displayName} · ${formatViewsLabel(muscle)}"
                )
                null -> Triple(
                    palette.inactiveMuscleFill,
                    "Not Targeted",
                    "${muscle.region.displayName} · ${formatViewsLabel(muscle)}"
                )
            }
        }

        is AnatomyHighlightMode.HeatmapHighlight -> {
            val metric = highlightMode.metrics[muscle]
            if (metric == null) {
                Triple(
                    palette.inactiveMuscleFill,
                    "No Volume",
                    "${muscle.region.displayName} · ${formatViewsLabel(muscle)}"
                )
            } else {
                val intensity = resolveHeatmapIntensityForFilter(
                    metric = metric,
                    filter = highlightMode.contributionFilter,
                    maxPrimaryWeighted = metric.primarySets.toDouble().coerceAtLeast(1.0),
                    maxSecondaryWeighted = metric.secondarySets.toDouble().coerceAtLeast(1.0)
                )
                val fill = if (intensity <= 0.01f) {
                    palette.inactiveMuscleFill
                } else {
                    heatmapFillForIntensity(metric.activationIntensity, palette)
                }
                val effText = String.format(Locale.US, "%.1f", metric.effectiveSets)
                val setSummary = when (highlightMode.contributionFilter) {
                    ContributionFilter.COMBINED_EFFECTIVE ->
                        "$effText eff. sets (${metric.primarySets}P / ${metric.secondarySets}S)"
                    ContributionFilter.PRIMARY_ONLY ->
                        "${metric.primarySets} primary sets"
                    ContributionFilter.SECONDARY_ONLY ->
                        "${metric.secondarySets} secondary sets"
                }
                Triple(
                    fill,
                    metric.trainingStatus.displayName,
                    "${muscle.region.displayName} · $setSummary · ${formatViewsLabel(muscle)}"
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = appColors.surfaceVariant,
        border = BorderStroke(1.dp, swatchColor.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = muscle.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = swatchColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (swatchColor == palette.inactiveMuscleFill) appColors.secondaryText else swatchColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear selected muscle",
                    tint = appColors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AnatomyLegendBar(
    highlightMode: AnatomyHighlightMode,
    palette: MuscleAnatomyPalette
) {
    when (highlightMode) {
        is AnatomyHighlightMode.RoleHighlight -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendSwatch(color = palette.primaryMuscleFill, label = "Primary")
                Spacer(modifier = Modifier.width(16.dp))
                LegendSwatch(color = palette.secondaryMuscleFill, label = "Secondary")
                Spacer(modifier = Modifier.width(16.dp))
                LegendSwatch(color = palette.inactiveMuscleFill, label = "Inactive")
            }
        }

        is AnatomyHighlightMode.HeatmapHighlight -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Low",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.legendText
                    )
                    Text(
                        text = "Optimal",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.legendText
                    )
                    Text(
                        text = "Overload",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.legendText
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        palette.inactiveMuscleFill,
                        palette.heatmapLow,
                        palette.heatmapModerate,
                        palette.heatmapOptimal,
                        palette.heatmapHigh,
                        palette.heatmapOverloaded
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String) {
    val appColors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appColors.secondaryText
        )
    }
}

private fun formatViewsLabel(muscle: CanonicalMuscleId): String = when {
    BodyView.FRONT in muscle.views && BodyView.BACK in muscle.views -> "Front & Back"
    BodyView.FRONT in muscle.views -> "Front View"
    else -> "Back View"
}

/**
 * Reusable expandable card showcasing target muscles with an interactive Front/Back/Both
 * anatomical visualizer and clickable Primary & Secondary muscle chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseMuscleTargetSection(
    profile: ExerciseMuscleProfile,
    legacyTargetText: String = "",
    title: String = "Target Muscles",
    initiallyExpanded: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val palette = rememberMuscleAnatomyPalette()

    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    var selectedMuscle by remember(profile) { mutableStateOf<CanonicalMuscleId?>(null) }

    val initialViewMode = remember(profile) {
        when {
            profile.isEmpty -> AnatomyViewMode.DUAL
            profile.allMuscles.all { BodyView.FRONT in it.views && BodyView.BACK !in it.views } ->
                AnatomyViewMode.FRONT
            profile.allMuscles.all { BodyView.BACK in it.views && BodyView.FRONT !in it.views } ->
                AnatomyViewMode.BACK
            else -> AnatomyViewMode.DUAL
        }
    }
    var viewMode by remember(profile) { mutableStateOf(initialViewMode) }

    fun onChipClick(muscle: CanonicalMuscleId) {
        val nextSelected = if (selectedMuscle == muscle) null else muscle
        selectedMuscle = nextSelected
        if (nextSelected != null) {
            val visibleInCurrent = when (viewMode) {
                AnatomyViewMode.DUAL -> true
                AnatomyViewMode.FRONT -> BodyView.FRONT in nextSelected.views
                AnatomyViewMode.BACK -> BodyView.BACK in nextSelected.views
            }
            if (!visibleInCurrent) {
                viewMode = if (nextSelected.primaryView == BodyView.FRONT) {
                    AnatomyViewMode.FRONT
                } else {
                    AnatomyViewMode.BACK
                }
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.card),
        border = BorderStroke(1.dp, appColors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText
                    )
                    val subtitle = if (profile.isEmpty) {
                        "No specific muscle mapping available"
                    } else {
                        "${profile.primaryMuscles.size} primary · ${profile.secondaryMuscles.size} secondary"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = appColors.secondaryText
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse target muscles" else "Expand target muscles",
                    tint = appColors.secondaryText
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MuscleAnatomyVisualizer(
                        highlightMode = AnatomyHighlightMode.RoleHighlight(profile),
                        viewMode = viewMode,
                        onViewModeChange = { viewMode = it },
                        selectedMuscle = selectedMuscle,
                        onMuscleSelected = { selectedMuscle = it },
                        showLegend = true,
                        showViewToggle = true,
                        canvasHeight = if (compact) 220.dp else 300.dp
                    )

                    if (profile.isEmpty) {
                        if (legacyTargetText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = appColors.surfaceVariant,
                                border = BorderStroke(1.dp, appColors.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Listed Target Regions",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = appColors.secondaryText
                                    )
                                    Text(
                                        text = legacyTargetText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = appColors.primaryText
                                    )
                                }
                            }
                        }
                    } else {
                        if (profile.primaryMuscles.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Primary Muscles",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appColors.secondaryText
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    profile.primaryMuscles.forEach { muscle ->
                                        MuscleTargetChip(
                                            muscle = muscle,
                                            roleColor = palette.primaryMuscleFill,
                                            selected = selectedMuscle == muscle,
                                            onClick = { onChipClick(muscle) }
                                        )
                                    }
                                }
                            }
                        }

                        if (profile.secondaryMuscles.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Secondary Muscles",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appColors.secondaryText
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    profile.secondaryMuscles.forEach { muscle ->
                                        MuscleTargetChip(
                                            muscle = muscle,
                                            roleColor = palette.secondaryMuscleFill,
                                            selected = selectedMuscle == muscle,
                                            onClick = { onChipClick(muscle) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleTargetChip(
    muscle: CanonicalMuscleId,
    roleColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) roleColor.copy(alpha = 0.22f) else appColors.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) roleColor else roleColor.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(roleColor)
            )
            Text(
                text = muscle.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = appColors.primaryText
            )
        }
    }
}
