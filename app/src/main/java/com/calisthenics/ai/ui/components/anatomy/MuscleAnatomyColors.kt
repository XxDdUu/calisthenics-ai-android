package com.calisthenics.ai.ui.components.anatomy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.calisthenics.ai.domain.model.MuscleTrainingStatus
import com.calisthenics.ai.ui.theme.AppColors
import com.calisthenics.ai.ui.theme.DarkV2AppColors
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.NeutralAppColors

@Immutable
data class MuscleAnatomyPalette(
    val isDark: Boolean,
    val silhouetteFill: Color,
    val silhouetteStroke: Color,
    val guideStroke: Color,
    val inactiveMuscleFill: Color,
    val inactiveMuscleStroke: Color,
    val primaryMuscleFill: Color,
    val primaryMuscleStroke: Color,
    val secondaryMuscleFill: Color,
    val secondaryMuscleStroke: Color,
    val selectedStroke: Color,
    val heatmapLow: Color,
    val heatmapModerate: Color,
    val heatmapOptimal: Color,
    val heatmapHigh: Color,
    val heatmapOverloaded: Color,
    val legendText: Color,
    val cardBackground: Color,
    val chipBackground: Color,
    val chipBorder: Color
)

/**
 * Resolves an accessible, theme-aware [MuscleAnatomyPalette] for all 4 app themes
 * (`DarkAppColors`, `DarkV2AppColors`, `LightAppColors`, `NeutralAppColors`).
 */
fun resolveMuscleAnatomyPalette(appColors: AppColors): MuscleAnatomyPalette {
    val isDarkV2 = appColors.isDark &&
        (appColors == DarkV2AppColors || appColors.background == DarkV2AppColors.background)
    val isNeutral = !appColors.isDark &&
        (appColors == NeutralAppColors || appColors.background == NeutralAppColors.background)

    return when {
        isDarkV2 -> MuscleAnatomyPalette(
            isDark = true,
            silhouetteFill = Color(0xFF1D2021),
            silhouetteStroke = Color(0xFF454C4D),
            guideStroke = Color(0xFF33393A),
            inactiveMuscleFill = Color(0xFF2C3133),
            inactiveMuscleStroke = Color(0xFF404749),
            primaryMuscleFill = Color(0xFFEF6461),
            primaryMuscleStroke = Color(0xFFF69E9C),
            secondaryMuscleFill = Color(0xFF56B4D3),
            secondaryMuscleStroke = Color(0xFF8BD0E6),
            selectedStroke = Color(0xFFF2F4F3),
            heatmapLow = Color(0xFF6B9AC4),
            heatmapModerate = Color(0xFF5FB0B7),
            heatmapOptimal = Color(0xFF77B28C),
            heatmapHigh = Color(0xFFD9AE5F),
            heatmapOverloaded = Color(0xFFE07A7A),
            legendText = appColors.secondaryText,
            cardBackground = appColors.card,
            chipBackground = appColors.surfaceVariant,
            chipBorder = appColors.border
        )

        appColors.isDark -> MuscleAnatomyPalette(
            isDark = true,
            silhouetteFill = Color(0xFF17191B),
            silhouetteStroke = Color(0xFF3E444A),
            guideStroke = Color(0xFF2B3035),
            inactiveMuscleFill = Color(0xFF262A2E),
            inactiveMuscleStroke = Color(0xFF3A4046),
            primaryMuscleFill = Color(0xFFFF5A5F),
            primaryMuscleStroke = Color(0xFFFF9296),
            secondaryMuscleFill = Color(0xFF38BDF8),
            secondaryMuscleStroke = Color(0xFF7DD3FC),
            selectedStroke = Color(0xFFFFFFFF),
            heatmapLow = Color(0xFF3B82F6),
            heatmapModerate = Color(0xFF2DD4BF),
            heatmapOptimal = Color(0xFF4ADE80),
            heatmapHigh = Color(0xFFFBBF24),
            heatmapOverloaded = Color(0xFFF87171),
            legendText = appColors.secondaryText,
            cardBackground = appColors.card,
            chipBackground = appColors.surfaceVariant,
            chipBorder = appColors.border
        )

        isNeutral -> MuscleAnatomyPalette(
            isDark = false,
            silhouetteFill = Color(0xFFDADEE4),
            silhouetteStroke = Color(0xFF8A929E),
            guideStroke = Color(0xFFB5BDC8),
            inactiveMuscleFill = Color(0xFFC3C9D2),
            inactiveMuscleStroke = Color(0xFF7A8390),
            primaryMuscleFill = Color(0xFFDC2626),
            primaryMuscleStroke = Color(0xFF991B1B),
            secondaryMuscleFill = Color(0xFF0369A1),
            secondaryMuscleStroke = Color(0xFF0C4A6E),
            selectedStroke = Color(0xFF18181B),
            heatmapLow = Color(0xFF1D4ED8),
            heatmapModerate = Color(0xFF0F766E),
            heatmapOptimal = Color(0xFF2E7D32),
            heatmapHigh = Color(0xFFB45309),
            heatmapOverloaded = Color(0xFFB91C1C),
            legendText = appColors.secondaryText,
            cardBackground = appColors.card,
            chipBackground = appColors.surface,
            chipBorder = appColors.border
        )

        else -> MuscleAnatomyPalette(
            isDark = false,
            silhouetteFill = Color(0xFFE8ECEF),
            silhouetteStroke = Color(0xFFADB5BD),
            guideStroke = Color(0xFFCBD5E1),
            inactiveMuscleFill = Color(0xFFD2D8E0),
            inactiveMuscleStroke = Color(0xFF94A3B8),
            primaryMuscleFill = Color(0xFFE11D48),
            primaryMuscleStroke = Color(0xFF9F1239),
            secondaryMuscleFill = Color(0xFF0284C7),
            secondaryMuscleStroke = Color(0xFF075985),
            selectedStroke = Color(0xFF111827),
            heatmapLow = Color(0xFF2563EB),
            heatmapModerate = Color(0xFF0D9488),
            heatmapOptimal = Color(0xFF16A34A),
            heatmapHigh = Color(0xFFD97706),
            heatmapOverloaded = Color(0xFFDC2626),
            legendText = appColors.secondaryText,
            cardBackground = appColors.card,
            chipBackground = appColors.surfaceVariant,
            chipBorder = appColors.border
        )
    }
}

@Composable
@ReadOnlyComposable
fun rememberMuscleAnatomyPalette(): MuscleAnatomyPalette =
    resolveMuscleAnatomyPalette(LocalAppColors.current)

fun heatmapFillForIntensity(intensity: Float, palette: MuscleAnatomyPalette): Color {
    val clamped = intensity.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return palette.inactiveMuscleFill

    return when {
        clamped < 0.30f -> {
            val fraction = (clamped - 0.01f) / 0.29f
            lerp(palette.heatmapLow, palette.heatmapModerate, fraction)
        }
        clamped < 0.65f -> {
            val fraction = (clamped - 0.30f) / 0.35f
            lerp(palette.heatmapModerate, palette.heatmapOptimal, fraction)
        }
        clamped < 0.85f -> {
            val fraction = (clamped - 0.65f) / 0.20f
            lerp(palette.heatmapOptimal, palette.heatmapHigh, fraction)
        }
        else -> {
            val fraction = (clamped - 0.85f) / 0.15f
            lerp(palette.heatmapHigh, palette.heatmapOverloaded, fraction)
        }
    }
}

fun heatmapStrokeForIntensity(intensity: Float, palette: MuscleAnatomyPalette): Color {
    val clamped = intensity.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return palette.inactiveMuscleStroke
    val fill = heatmapFillForIntensity(clamped, palette)
    val anchor = if (palette.isDark) Color.White else Color.Black
    return lerp(fill, anchor, 0.28f)
}

fun fillForTrainingStatus(status: MuscleTrainingStatus, palette: MuscleAnatomyPalette): Color =
    when (status) {
        MuscleTrainingStatus.UNDERTRAINED -> palette.inactiveMuscleFill
        MuscleTrainingStatus.LOW -> palette.heatmapLow
        MuscleTrainingStatus.OPTIMAL -> palette.heatmapOptimal
        MuscleTrainingStatus.HIGH -> palette.heatmapHigh
        MuscleTrainingStatus.OVERLOADED -> palette.heatmapOverloaded
    }

fun strokeForTrainingStatus(status: MuscleTrainingStatus, palette: MuscleAnatomyPalette): Color =
    when (status) {
        MuscleTrainingStatus.UNDERTRAINED -> palette.inactiveMuscleStroke
        else -> lerp(fillForTrainingStatus(status, palette), if (palette.isDark) Color.White else Color.Black, 0.28f)
    }
