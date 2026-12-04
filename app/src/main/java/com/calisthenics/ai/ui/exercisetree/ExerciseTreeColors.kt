package com.calisthenics.ai.ui.exercisetree

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseNodeProgressStatus
import com.calisthenics.ai.domain.model.ProgressionRelationType
import com.calisthenics.ai.ui.theme.LocalAppColors

object ExerciseTreeColors {

    @Composable
    fun difficultyColor(difficulty: DifficultyLevel): Color {
        val isDark = LocalAppColors.current.isDark
        return when (difficulty) {
            DifficultyLevel.BEGINNER -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
            DifficultyLevel.INTERMEDIATE -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
            DifficultyLevel.ADVANCED -> if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
            DifficultyLevel.ELITE -> if (isDark) Color(0xFFC084FC) else Color(0xFF9333EA)
            DifficultyLevel.UNKNOWN -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        }
    }

    fun difficultyLabel(difficulty: DifficultyLevel): String = when (difficulty) {
        DifficultyLevel.BEGINNER -> "Beginner"
        DifficultyLevel.INTERMEDIATE -> "Intermediate"
        DifficultyLevel.ADVANCED -> "Advanced"
        DifficultyLevel.ELITE -> "Elite"
        DifficultyLevel.UNKNOWN -> "Unclassified"
    }

    @Composable
    fun progressColor(status: ExerciseNodeProgressStatus): Color {
        val isDark = LocalAppColors.current.isDark
        return when (status) {
            ExerciseNodeProgressStatus.MASTERED -> if (isDark) Color(0xFF22C55E) else Color(0xFF15803D)
            ExerciseNodeProgressStatus.IN_PROGRESS -> if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
            ExerciseNodeProgressStatus.AVAILABLE -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
            ExerciseNodeProgressStatus.LOCKED -> if (isDark) Color(0xFF64748B) else Color(0xFF64748B)
        }
    }

    @Composable
    fun edgeColor(relationType: ProgressionRelationType): Color {
        val isDark = LocalAppColors.current.isDark
        return when (relationType) {
            ProgressionRelationType.NEXT -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
            ProgressionRelationType.PREREQUISITE -> if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
            ProgressionRelationType.ALTERNATIVE -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
            ProgressionRelationType.REGRESSION -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
            ProgressionRelationType.RELATED_SKILL -> if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
        }
    }
}
