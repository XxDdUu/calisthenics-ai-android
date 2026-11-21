package com.calisthenics.ai.ui.training

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.data.remote.dto.WeeklyMuscleAnalyticsDto
import com.calisthenics.ai.data.remote.dto.isMuscleMapEmpty
import com.calisthenics.ai.data.remote.dto.toDomainMetrics
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.MuscleRegion
import com.calisthenics.ai.domain.model.MuscleTrainingStatus
import com.calisthenics.ai.domain.model.MuscleVolumeMetric
import com.calisthenics.ai.ui.components.anatomy.AnatomyHighlightMode
import com.calisthenics.ai.ui.components.anatomy.AnatomyViewMode
import com.calisthenics.ai.ui.components.anatomy.ContributionFilter
import com.calisthenics.ai.ui.components.anatomy.MuscleAnatomyPalette
import com.calisthenics.ai.ui.components.anatomy.MuscleAnatomyVisualizer
import com.calisthenics.ai.ui.components.anatomy.fillForTrainingStatus
import com.calisthenics.ai.ui.components.anatomy.rememberMuscleAnatomyPalette
import com.calisthenics.ai.ui.theme.LocalAppColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WeekOffsetOption(
    val offset: Int,
    val label: String
)

data class RegionDistributionRow(
    val region: MuscleRegion,
    val percentage: Double,
    val effectiveSets: Double
)

data class MuscleContributionRow(
    val muscle: CanonicalMuscleId,
    val metric: MuscleVolumeMetric,
    val primaryRatio: Float,
    val secondaryRatio: Float
)

data class MuscleBalancePill(
    val rawLabel: String,
    val displayName: String,
    val canonicalMuscle: CanonicalMuscleId?
)

data class TrainingBalanceSummary(
    val optimal: List<MuscleBalancePill>,
    val undertrained: List<MuscleBalancePill>,
    val overloaded: List<MuscleBalancePill>
)

object WeeklyMuscleMapCalculator {
    const val PRIMARY_WEIGHT = 1.0
    const val SECONDARY_WEIGHT = 0.5
    const val UNDERTRAINED_THRESHOLD_SETS = 3.0
    const val OVERLOADED_THRESHOLD_SETS = 22.0

    val weekOffsetOptions: List<WeekOffsetOption> = listOf(
        WeekOffsetOption(offset = 0, label = "This Week"),
        WeekOffsetOption(offset = -1, label = "Last Week"),
        WeekOffsetOption(offset = -2, label = "2 Weeks Ago")
    )

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun computeEffectiveSets(primarySets: Int, secondarySets: Int): Double =
        primarySets.coerceAtLeast(0) * PRIMARY_WEIGHT +
            secondarySets.coerceAtLeast(0) * SECONDARY_WEIGHT

    fun parseMuscleRegion(raw: String?): MuscleRegion? {
        val normalized = raw
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.uppercase(Locale.US)
            ?.replace('-', '_')
            ?.replace(' ', '_')
            ?: return null

        return when (normalized) {
            "UPPER_BODY", "UPPERBODY", "UPPER" -> MuscleRegion.UPPER_BODY
            "CORE", "ABS", "ABDOMINALS", "TRUNK" -> MuscleRegion.CORE
            "LOWER_BODY", "LOWERBODY", "LOWER", "LEGS" -> MuscleRegion.LOWER_BODY
            else -> MuscleRegion.entries.firstOrNull { it.name == normalized }
        }
    }

    fun buildRegionDistribution(muscleMap: WeeklyMuscleAnalyticsDto): List<RegionDistributionRow> {
        val domainMetrics = muscleMap.toDomainMetrics()
        val effectiveByRegion = MuscleRegion.entries.associateWith { region ->
            domainMetrics.values
                .filter { it.muscle.region == region }
                .sumOf { it.effectiveSets }
        }

        @Suppress("UNCHECKED_CAST")
        val rawDistribution = (muscleMap.regionDistribution as? Map<String, Double>).orEmpty()
        val parsedPercentages = linkedMapOf<MuscleRegion, Double>()
        rawDistribution.forEach { (key, value) ->
            val region = parseMuscleRegion(key) ?: return@forEach
            val safeVal = if (value.isFinite() && value > 0.0) value else 0.0
            parsedPercentages[region] = (parsedPercentages[region] ?: 0.0) + safeVal
        }

        val hasExplicitDistribution = parsedPercentages.values.any { it > 0.0 }
        val totalEffective = effectiveByRegion.values.sum()

        return MuscleRegion.entries.map { region ->
            val sets = effectiveByRegion[region] ?: 0.0
            val percentage = when {
                hasExplicitDistribution -> (parsedPercentages[region] ?: 0.0).coerceIn(0.0, 100.0)
                totalEffective > 0.0 -> ((sets / totalEffective) * 100.0).coerceIn(0.0, 100.0)
                else -> 0.0
            }
            RegionDistributionRow(
                region = region,
                percentage = percentage,
                effectiveSets = sets
            )
        }
    }

    fun buildMuscleContributions(
        muscleMap: WeeklyMuscleAnalyticsDto,
        filter: ContributionFilter
    ): List<MuscleContributionRow> {
        val metrics = muscleMap.toDomainMetrics().values
        if (metrics.isEmpty()) return emptyList()

        return when (filter) {
            ContributionFilter.COMBINED_EFFECTIVE -> {
                val active = metrics.filter {
                    it.effectiveSets > 0.0 || it.primarySets > 0 || it.secondarySets > 0
                }.sortedWith(
                    compareByDescending<MuscleVolumeMetric> { it.effectiveSets }
                        .thenByDescending { it.primarySets }
                        .thenByDescending { it.secondarySets }
                        .thenBy { it.muscle.ordinal }
                )
                if (active.isEmpty()) return emptyList()

                val maxWeighted = active.maxOf { metric ->
                    maxOf(
                        metric.effectiveSets,
                        computeEffectiveSets(metric.primarySets, metric.secondarySets)
                    )
                }.coerceAtLeast(1.0)

                active.map { metric ->
                    val primaryWeighted = metric.primarySets * PRIMARY_WEIGHT
                    val secondaryWeighted = metric.secondarySets * SECONDARY_WEIGHT
                    val weightedSum = primaryWeighted + secondaryWeighted
                    val effective = if (metric.effectiveSets > 0.0) metric.effectiveSets else weightedSum

                    val (primaryPart, secondaryPart) = if (weightedSum > 0.0) {
                        val scale = effective / weightedSum
                        (primaryWeighted * scale) to (secondaryWeighted * scale)
                    } else {
                        effective to 0.0
                    }

                    val primaryRatio = (primaryPart / maxWeighted).toFloat().coerceIn(0f, 1f)
                    val secondaryRatio = (secondaryPart / maxWeighted).toFloat().coerceIn(0f, 1f - primaryRatio)

                    MuscleContributionRow(
                        muscle = metric.muscle,
                        metric = metric,
                        primaryRatio = primaryRatio,
                        secondaryRatio = secondaryRatio
                    )
                }
            }

            ContributionFilter.PRIMARY_ONLY -> {
                val active = metrics.filter {
                    it.primarySets > 0 ||
                        it.primaryReps > 0 ||
                        it.primaryHoldSeconds > 0 ||
                        it.primaryVolumeKg > 0.0
                }.sortedWith(
                    compareByDescending<MuscleVolumeMetric> { it.primarySets }
                        .thenByDescending { it.primaryReps }
                        .thenByDescending { it.primaryHoldSeconds }
                        .thenBy { it.muscle.ordinal }
                )
                if (active.isEmpty()) return emptyList()

                val maxPrimary = active.maxOf { it.primarySets }.coerceAtLeast(1)
                active.map { metric ->
                    MuscleContributionRow(
                        muscle = metric.muscle,
                        metric = metric,
                        primaryRatio = (metric.primarySets.toFloat() / maxPrimary.toFloat()).coerceIn(0f, 1f),
                        secondaryRatio = 0f
                    )
                }
            }

            ContributionFilter.SECONDARY_ONLY -> {
                val active = metrics.filter {
                    it.secondarySets > 0 ||
                        it.secondaryReps > 0 ||
                        it.secondaryHoldSeconds > 0 ||
                        it.secondaryVolumeKg > 0.0
                }.sortedWith(
                    compareByDescending<MuscleVolumeMetric> { it.secondarySets }
                        .thenByDescending { it.secondaryReps }
                        .thenByDescending { it.secondaryHoldSeconds }
                        .thenBy { it.muscle.ordinal }
                )
                if (active.isEmpty()) return emptyList()

                val maxSecondary = active.maxOf { it.secondarySets }.coerceAtLeast(1)
                active.map { metric ->
                    MuscleContributionRow(
                        muscle = metric.muscle,
                        metric = metric,
                        primaryRatio = 0f,
                        secondaryRatio = (metric.secondarySets.toFloat() / maxSecondary.toFloat()).coerceIn(0f, 1f)
                    )
                }
            }
        }
    }

    fun buildTrainingBalanceSummary(muscleMap: WeeklyMuscleAnalyticsDto): TrainingBalanceSummary {
        @Suppress("UNCHECKED_CAST")
        val rawOptimal = (muscleMap.optimalMuscles as? List<String>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawUndertrained = (muscleMap.undertrainedMuscles as? List<String>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawOverloaded = (muscleMap.overloadedMuscles as? List<String>).orEmpty()

        val hasDtoBuckets = rawOptimal.isNotEmpty() || rawUndertrained.isNotEmpty() || rawOverloaded.isNotEmpty()

        if (hasDtoBuckets) {
            return TrainingBalanceSummary(
                optimal = toPills(rawOptimal),
                undertrained = toPills(rawUndertrained),
                overloaded = toPills(rawOverloaded)
            )
        }

        val metrics = muscleMap.toDomainMetrics().values
        val derivedOptimal = mutableListOf<String>()
        val derivedUndertrained = mutableListOf<String>()
        val derivedOverloaded = mutableListOf<String>()

        metrics.forEach { metric ->
            when (metric.trainingStatus) {
                MuscleTrainingStatus.OPTIMAL -> derivedOptimal += metric.muscle.id
                MuscleTrainingStatus.UNDERTRAINED -> derivedUndertrained += metric.muscle.id
                MuscleTrainingStatus.OVERLOADED -> derivedOverloaded += metric.muscle.id
                MuscleTrainingStatus.LOW -> if (metric.effectiveSets < UNDERTRAINED_THRESHOLD_SETS) {
                    derivedUndertrained += metric.muscle.id
                }
                MuscleTrainingStatus.HIGH -> if (metric.effectiveSets > OVERLOADED_THRESHOLD_SETS) {
                    derivedOverloaded += metric.muscle.id
                }
            }
        }

        return TrainingBalanceSummary(
            optimal = toPills(derivedOptimal),
            undertrained = toPills(derivedUndertrained),
            overloaded = toPills(derivedOverloaded)
        )
    }

    private fun toPills(rawLabels: List<String>): List<MuscleBalancePill> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<MuscleBalancePill>()
        rawLabels.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEach
            val canonical = CanonicalMuscleId.fromId(trimmed)
                ?: CanonicalMuscleId.entries.firstOrNull {
                    it.displayName.equals(trimmed, ignoreCase = true)
                }
            val key = canonical?.id ?: trimmed.lowercase(Locale.US)
            if (seen.add(key)) {
                result += MuscleBalancePill(
                    rawLabel = trimmed,
                    displayName = canonical?.displayName ?: formatRawMuscleLabel(trimmed),
                    canonicalMuscle = canonical
                )
            }
        }
        return result
    }

    private fun formatRawMuscleLabel(raw: String): String =
        raw.replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
            }

    fun buildCaveatBullets(dtoCaveats: List<String>?): List<String> {
        val defaults = listOf(
            "Effective sets weight primary target muscles at 1.0x and secondary synergist muscles at 0.5x per completed set.",
            "Volume status guides: Undertrained (<3 effective sets), Optimal (10–20 target / 3–22 active range), Overloaded (>22 effective sets).",
            "Scientific caveat: Raw set counts do not capture isometric/skill hold intensity (e.g., planche, front lever, handstand), tendon/CNS recovery, RPE, or proximity to failure."
        )
        val merged = mutableListOf<String>()
        merged += defaults
        val seenLower = defaults.mapTo(mutableSetOf()) { it.lowercase(Locale.US) }

        dtoCaveats.orEmpty().forEach { caveat ->
            val trimmed = caveat.trim()
            if (trimmed.isNotEmpty() && seenLower.add(trimmed.lowercase(Locale.US))) {
                merged += trimmed
            }
        }
        return merged
    }

    fun formatWeekDateRange(startDate: String, endDate: String): String {
        val start = startDate.trim()
        val end = endDate.trim()
        if (start.isBlank() || end.isBlank()) return ""
        return runCatching {
            val parsedStart = LocalDate.parse(start)
            val parsedEnd = LocalDate.parse(end)
            "${parsedStart.format(shortDateFormatter)} – ${parsedEnd.format(shortDateFormatter)}"
        }.getOrElse {
            "${start.takeLast(5)} – ${end.takeLast(5)}"
        }
    }

    fun formatVolumeSummary(
        reps: Int,
        holdSeconds: Int,
        volumeKg: Double
    ): String {
        val parts = mutableListOf<String>()
        if (reps > 0) parts += "$reps reps"
        if (holdSeconds > 0) parts += "${holdSeconds}s hold"
        if (volumeKg > 0.0) {
            val formattedKg = if (volumeKg % 1.0 == 0.0) {
                "${volumeKg.toLong()} kg"
            } else {
                String.format(Locale.US, "%.1f kg", volumeKg)
            }
            parts += formattedKg
        }
        return if (parts.isEmpty()) "0 reps / 0s" else parts.joinToString(" · ")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyMuscleMapSection(
    muscleMap: WeeklyMuscleAnalyticsDto?,
    isLoading: Boolean,
    errorMessage: String?,
    selectedWeekOffset: Int,
    selectedMuscle: CanonicalMuscleId?,
    viewMode: AnatomyViewMode,
    contributionFilter: ContributionFilter,
    onWeekOffsetSelected: (Int) -> Unit,
    onMuscleSelected: (CanonicalMuscleId?) -> Unit,
    onViewModeChange: (AnatomyViewMode) -> Unit,
    onContributionFilterChange: (ContributionFilter) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val palette = rememberMuscleAnatomyPalette()

    val domainMetrics = remember(muscleMap) {
        muscleMap?.toDomainMetrics().orEmpty()
    }
    val regionRows = remember(muscleMap) {
        muscleMap?.let { WeeklyMuscleMapCalculator.buildRegionDistribution(it) }.orEmpty()
    }
    val contributionRows = remember(muscleMap, contributionFilter) {
        muscleMap?.let { WeeklyMuscleMapCalculator.buildMuscleContributions(it, contributionFilter) }.orEmpty()
    }
    val balanceSummary = remember(muscleMap) {
        muscleMap?.let { WeeklyMuscleMapCalculator.buildTrainingBalanceSummary(it) }
    }
    val caveatBullets = remember(muscleMap) {
        @Suppress("UNCHECKED_CAST")
        val rawCaveats = (muscleMap?.caveats as? List<String>).orEmpty()
        WeeklyMuscleMapCalculator.buildCaveatBullets(rawCaveats)
    }

    var showAllContributions by remember(selectedWeekOffset, contributionFilter) { mutableStateOf(false) }
    var caveatsExpanded by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header with week range and totals
            WeeklyMuscleMapHeader(
                muscleMap = muscleMap,
                selectedWeekOffset = selectedWeekOffset
            )

            // 2. Week offset selector chips
            WeekOffsetSelectorRow(
                selectedWeekOffset = selectedWeekOffset,
                onWeekOffsetSelected = onWeekOffsetSelected
            )

            if (isLoading && muscleMap != null) {
                LinearProgressIndicator(
                    color = appColors.accent,
                    trackColor = appColors.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            when {
                isLoading && muscleMap == null -> {
                    MuscleMapLoadingCard()
                }

                errorMessage != null && muscleMap == null -> {
                    MuscleMapErrorCard(
                        message = errorMessage,
                        onRetry = onRetry
                    )
                }

                muscleMap == null || muscleMap.isMuscleMapEmpty() -> {
                    MuscleMapEmptyCard(selectedWeekOffset = selectedWeekOffset)
                }

                else -> {
                    // 3. Weekly workouts & sets KPI strip
                    WeeklyMuscleSummaryStrip(muscleMap = muscleMap)

                    // 4. Contribution filter toggle chips
                    ContributionFilterRow(
                        activeFilter = contributionFilter,
                        onFilterSelected = onContributionFilterChange
                    )

                    // 5. Interactive Body Heatmap Visualizer
                    MuscleAnatomyVisualizer(
                        highlightMode = AnatomyHighlightMode.HeatmapHighlight(
                            metrics = domainMetrics,
                            contributionFilter = contributionFilter
                        ),
                        viewMode = viewMode,
                        onViewModeChange = onViewModeChange,
                        selectedMuscle = selectedMuscle,
                        onMuscleSelected = onMuscleSelected,
                        showLegend = true,
                        showViewToggle = true,
                        canvasHeight = 290.dp
                    )

                    // 6. Selected Muscle Detailed Breakdown Panel
                    AnimatedVisibility(visible = selectedMuscle != null) {
                        selectedMuscle?.let { muscle ->
                            SelectedMuscleMetricsDetailCard(
                                muscle = muscle,
                                metric = domainMetrics[muscle],
                                palette = palette,
                                onClear = { onMuscleSelected(null) }
                            )
                        }
                    }

                    // 7. Region Distribution Breakdown Bars
                    if (regionRows.isNotEmpty()) {
                        RegionDistributionCard(
                            rows = regionRows,
                            palette = palette
                        )
                    }

                    // 8. Separate Primary vs Secondary Contribution List
                    PrimarySecondaryBreakdownCard(
                        rows = contributionRows,
                        filter = contributionFilter,
                        selectedMuscle = selectedMuscle,
                        showAll = showAllContributions,
                        palette = palette,
                        onToggleShowAll = { showAllContributions = !showAllContributions },
                        onMuscleClick = { clicked ->
                            val next = if (selectedMuscle == clicked) null else clicked
                            onMuscleSelected(next)
                        }
                    )

                    // 9. Training Balance Indicators Card
                    if (balanceSummary != null) {
                        TrainingBalanceIndicatorsCard(
                            summary = balanceSummary,
                            selectedMuscle = selectedMuscle,
                            palette = palette,
                            onMuscleSelected = { muscle ->
                                val next = if (selectedMuscle == muscle) null else muscle
                                onMuscleSelected(next)
                            }
                        )
                    }

                    // 10. Expandable Methodology & Caveats Card
                    MethodologyAndCaveatsCard(
                        expanded = caveatsExpanded,
                        bullets = caveatBullets,
                        onToggle = { caveatsExpanded = !caveatsExpanded }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyMuscleMapHeader(
    muscleMap: WeeklyMuscleAnalyticsDto?,
    selectedWeekOffset: Int
) {
    val appColors = LocalAppColors.current
    val dateRange = muscleMap?.let {
        WeeklyMuscleMapCalculator.formatWeekDateRange(it.startDate, it.endDate)
    }.orEmpty()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Weekly Muscle Map",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = appColors.primaryText
            )
            val subtitle = when {
                dateRange.isNotBlank() -> dateRange
                selectedWeekOffset == 0 -> "Current training week"
                selectedWeekOffset == -1 -> "Previous training week"
                else -> "2 weeks ago"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = appColors.secondaryText
            )
        }

        if (muscleMap != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = appColors.accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, appColors.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${muscleMap.totalCompletedWorkouts} wkt · ${muscleMap.totalCompletedSets} sets",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = appColors.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun WeekOffsetSelectorRow(
    selectedWeekOffset: Int,
    onWeekOffsetSelected: (Int) -> Unit
) {
    val appColors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(appColors.surfaceVariant)
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WeeklyMuscleMapCalculator.weekOffsetOptions.forEach { option ->
            val selected = option.offset == selectedWeekOffset
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) appColors.accent else Color.Transparent)
                    .clickable(role = Role.Tab) { onWeekOffsetSelected(option.offset) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) appColors.onAccent else appColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WeeklyMuscleSummaryStrip(muscleMap: WeeklyMuscleAnalyticsDto) {
    val appColors = LocalAppColors.current
    val effText = String.format(Locale.US, "%.1f", muscleMap.totalEffectiveSets)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MuscleMapStatTile(
            label = "Workouts",
            value = muscleMap.totalCompletedWorkouts.toString(),
            valueColor = appColors.primaryText,
            modifier = Modifier.weight(1f)
        )
        MuscleMapStatTile(
            label = "Completed Sets",
            value = muscleMap.totalCompletedSets.toString(),
            valueColor = appColors.primaryText,
            modifier = Modifier.weight(1f)
        )
        MuscleMapStatTile(
            label = "Effective Sets",
            value = effText,
            valueColor = appColors.accent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MuscleMapStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(appColors.surfaceVariant.copy(alpha = 0.7f))
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appColors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContributionFilterRow(
    activeFilter: ContributionFilter,
    onFilterSelected: (ContributionFilter) -> Unit
) {
    val appColors = LocalAppColors.current
    val options = remember {
        listOf(
            ContributionFilter.COMBINED_EFFECTIVE to "Combined (1.0x / 0.5x)",
            ContributionFilter.PRIMARY_ONLY to "Primary Only",
            ContributionFilter.SECONDARY_ONLY to "Secondary Only"
        )
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (filter, label) ->
            val selected = filter == activeFilter
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (selected) appColors.accent.copy(alpha = 0.18f) else appColors.surfaceVariant,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) appColors.accent else appColors.subtleBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.RadioButton) { onFilterSelected(filter) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) appColors.accent else appColors.secondaryText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedMuscleMetricsDetailCard(
    muscle: CanonicalMuscleId,
    metric: MuscleVolumeMetric?,
    palette: MuscleAnatomyPalette,
    onClear: () -> Unit
) {
    val appColors = LocalAppColors.current
    val status = metric?.trainingStatus ?: MuscleTrainingStatus.UNDERTRAINED
    val statusColor = fillForTrainingStatus(status, palette)
    val badgeTextColor = if (status == MuscleTrainingStatus.UNDERTRAINED) appColors.secondaryText else statusColor

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = appColors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, appColors.accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = muscle.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = appColors.primaryText
                        )
                        TrainingStatusPill(
                            status = status,
                            pillColor = statusColor,
                            textColor = badgeTextColor
                        )
                    }
                    Text(
                        text = muscle.region.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = appColors.secondaryText
                    )
                }

                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close muscle details",
                        tint = appColors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (metric == null || (metric.primarySets == 0 && metric.secondarySets == 0 && metric.effectiveSets <= 0.0)) {
                Text(
                    text = "No completed sets logged for ${muscle.displayName} in this week.",
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.secondaryText
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricMiniBox(
                        label = "Primary",
                        value = "${metric.primarySets} sets",
                        accent = palette.primaryMuscleFill,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricMiniBox(
                        label = "Secondary",
                        value = "${metric.secondarySets} sets",
                        accent = palette.secondaryMuscleFill,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricMiniBox(
                        label = "Effective",
                        value = String.format(Locale.US, "%.1f", metric.effectiveSets),
                        accent = appColors.accent,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricMiniBox(
                        label = "Share",
                        value = String.format(Locale.US, "%.1f%%", metric.distributionPercentage),
                        accent = appColors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = appColors.subtleBorder)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailContributionWorkLine(
                        roleLabel = "Primary (1.0x)",
                        roleColor = palette.primaryMuscleFill,
                        detailText = WeeklyMuscleMapCalculator.formatVolumeSummary(
                            reps = metric.primaryReps,
                            holdSeconds = metric.primaryHoldSeconds,
                            volumeKg = metric.primaryVolumeKg
                        )
                    )
                    DetailContributionWorkLine(
                        roleLabel = "Secondary (0.5x)",
                        roleColor = palette.secondaryMuscleFill,
                        detailText = WeeklyMuscleMapCalculator.formatVolumeSummary(
                            reps = metric.secondaryReps,
                            holdSeconds = metric.secondaryHoldSeconds,
                            volumeKg = metric.secondaryVolumeKg
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricMiniBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(appColors.card)
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appColors.secondaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailContributionWorkLine(
    roleLabel: String,
    roleColor: Color,
    detailText: String
) {
    val appColors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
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
                text = roleLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = appColors.primaryText
            )
        }
        Text(
            text = detailText,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.secondaryText
        )
    }
}

@Composable
private fun RegionDistributionCard(
    rows: List<RegionDistributionRow>,
    palette: MuscleAnatomyPalette
) {
    val appColors = LocalAppColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = appColors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, appColors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Region Distribution",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = appColors.primaryText
                )
                Text(
                    text = "% of effective sets",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.secondaryText
                )
            }

            rows.forEach { row ->
                val barColor = when (row.region) {
                    MuscleRegion.UPPER_BODY -> palette.primaryMuscleFill
                    MuscleRegion.CORE -> palette.heatmapHigh
                    MuscleRegion.LOWER_BODY -> palette.secondaryMuscleFill
                }
                val fraction = (row.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.region.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = appColors.primaryText
                        )
                        val setsLabel = String.format(Locale.US, "%.1f eff. sets", row.effectiveSets)
                        val pctLabel = String.format(Locale.US, "%.1f%%", row.percentage)
                        Text(
                            text = "$pctLabel ($setsLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = appColors.secondaryText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(appColors.surface)
                    ) {
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimarySecondaryBreakdownCard(
    rows: List<MuscleContributionRow>,
    filter: ContributionFilter,
    selectedMuscle: CanonicalMuscleId?,
    showAll: Boolean,
    palette: MuscleAnatomyPalette,
    onToggleShowAll: () -> Unit,
    onMuscleClick: (CanonicalMuscleId) -> Unit
) {
    val appColors = LocalAppColors.current
    val visibleRows = if (showAll || rows.size <= 8) rows else rows.take(8)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = appColors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, appColors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Primary vs Secondary Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = appColors.primaryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (filter != ContributionFilter.SECONDARY_ONLY) {
                        MiniRoleLegendSwatch(color = palette.primaryMuscleFill, label = "1.0x P")
                    }
                    if (filter != ContributionFilter.PRIMARY_ONLY) {
                        MiniRoleLegendSwatch(color = palette.secondaryMuscleFill, label = "0.5x S")
                    }
                }
            }

            if (visibleRows.isEmpty()) {
                val emptyFilterText = when (filter) {
                    ContributionFilter.PRIMARY_ONLY -> "No primary muscle sets recorded for this week."
                    ContributionFilter.SECONDARY_ONLY -> "No secondary muscle sets recorded for this week."
                    ContributionFilter.COMBINED_EFFECTIVE -> "No active muscle contributions recorded for this week."
                }
                Text(
                    text = emptyFilterText,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.secondaryText
                )
            } else {
                visibleRows.forEach { row ->
                    val isSelected = row.muscle == selectedMuscle
                    val metric = row.metric
                    val statusColor = fillForTrainingStatus(metric.trainingStatus, palette)
                    val statusTextColor = if (metric.trainingStatus == MuscleTrainingStatus.UNDERTRAINED) {
                        appColors.secondaryText
                    } else {
                        statusColor
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) appColors.accent.copy(alpha = 0.12f) else appColors.card.copy(alpha = 0.7f))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) appColors.accent else appColors.subtleBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onMuscleClick(row.muscle) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = row.muscle.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appColors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TrainingStatusPill(
                                    status = metric.trainingStatus,
                                    pillColor = statusColor,
                                    textColor = statusTextColor
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f%%", metric.distributionPercentage),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.secondaryText
                            )
                        }

                        // Dual-segment Primary + Secondary horizontal bar
                        val remainingRatio = (1f - row.primaryRatio - row.secondaryRatio).coerceAtLeast(0f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(appColors.surfaceVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                if (row.primaryRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(row.primaryRatio)
                                            .fillMaxHeight()
                                            .background(palette.primaryMuscleFill)
                                    )
                                }
                                if (row.secondaryRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(row.secondaryRatio)
                                            .fillMaxHeight()
                                            .background(palette.secondaryMuscleFill)
                                    )
                                }
                                if (remainingRatio > 0f) {
                                    Spacer(modifier = Modifier.weight(remainingRatio))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${metric.primarySets} primary · ${metric.secondarySets} secondary",
                                style = MaterialTheme.typography.labelSmall,
                                color = appColors.secondaryText
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f eff. sets", metric.effectiveSets),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.accent
                            )
                        }
                    }
                }

                if (rows.size > 8) {
                    TextButton(
                        onClick = onToggleShowAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (showAll) "Show top 8" else "Show all ${rows.size} active muscles",
                            style = MaterialTheme.typography.labelMedium,
                            color = appColors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniRoleLegendSwatch(color: Color, label: String) {
    val appColors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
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

@Composable
private fun TrainingBalanceIndicatorsCard(
    summary: TrainingBalanceSummary,
    selectedMuscle: CanonicalMuscleId?,
    palette: MuscleAnatomyPalette,
    onMuscleSelected: (CanonicalMuscleId) -> Unit
) {
    val appColors = LocalAppColors.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = appColors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, appColors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Training Balance Indicators",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = appColors.primaryText
            )

            BalanceBucketSection(
                title = "Optimal",
                subtitle = "Well-stimulated weekly volume",
                pills = summary.optimal,
                bucketColor = palette.heatmapOptimal,
                emptyText = "No muscles in the optimal zone yet",
                selectedMuscle = selectedMuscle,
                onMuscleSelected = onMuscleSelected
            )

            BalanceBucketSection(
                title = "Undertrained (<3 eff. sets)",
                subtitle = "May benefit from extra weekly volume",
                pills = summary.undertrained,
                bucketColor = palette.heatmapLow,
                emptyText = "All tracked muscle groups meet minimum volume",
                selectedMuscle = selectedMuscle,
                onMuscleSelected = onMuscleSelected
            )

            BalanceBucketSection(
                title = "Overloaded (>22 eff. sets)",
                subtitle = "Monitor fatigue, recovery & joint stress",
                pills = summary.overloaded,
                bucketColor = palette.heatmapOverloaded,
                emptyText = "No overloaded muscle groups this week",
                selectedMuscle = selectedMuscle,
                onMuscleSelected = onMuscleSelected
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalanceBucketSection(
    title: String,
    subtitle: String,
    pills: List<MuscleBalancePill>,
    bucketColor: Color,
    emptyText: String,
    selectedMuscle: CanonicalMuscleId?,
    onMuscleSelected: (CanonicalMuscleId) -> Unit
) {
    val appColors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(bucketColor)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = appColors.primaryText
            )
            Text(
                text = "· $subtitle",
                style = MaterialTheme.typography.labelSmall,
                color = appColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (pills.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.labelSmall,
                color = appColors.mutedText
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pills.forEach { pill ->
                    val isSelected = pill.canonicalMuscle != null && pill.canonicalMuscle == selectedMuscle
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) bucketColor.copy(alpha = 0.28f) else bucketColor.copy(alpha = 0.14f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) bucketColor else bucketColor.copy(alpha = 0.45f)
                        ),
                        modifier = if (pill.canonicalMuscle != null) {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onMuscleSelected(pill.canonicalMuscle) }
                        } else {
                            Modifier
                        }
                    ) {
                        Text(
                            text = pill.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = bucketColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodologyAndCaveatsCard(
    expanded: Boolean,
    bullets: List<String>,
    onToggle: () -> Unit
) {
    val appColors = LocalAppColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = appColors.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, appColors.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggle() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = appColors.info,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Methodology & Caveats",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = appColors.primaryText
                        )
                        Text(
                            text = "1.0x primary / 0.5x secondary sets · Scientific limits",
                            style = MaterialTheme.typography.labelSmall,
                            color = appColors.secondaryText
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse caveats" else "Expand caveats",
                    tint = appColors.secondaryText
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = appColors.subtleBorder)
                    bullets.forEach { bullet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(appColors.info)
                            )
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodySmall,
                                color = appColors.secondaryText,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingStatusPill(
    status: MuscleTrainingStatus,
    pillColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f)
    ) {
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MuscleMapLoadingCard() {
    val appColors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(appColors.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(14.dp)),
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
                text = "Loading weekly muscle map...",
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.secondaryText
            )
        }
    }
}

@Composable
private fun MuscleMapErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    val appColors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(appColors.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, appColors.error.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Muscle map error",
                tint = appColors.error,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.primaryText,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = appColors.accent,
                    contentColor = appColors.onAccent
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Retry", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MuscleMapEmptyCard(selectedWeekOffset: Int) {
    val appColors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(appColors.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, appColors.subtleBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Complete a workout this week to populate your weekly muscle map",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = appColors.primaryText,
                textAlign = TextAlign.Center
            )
            if (selectedWeekOffset < 0) {
                Text(
                    text = "No completed sets were recorded during this earlier week.",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.secondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
