package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.ui.theme.Accent

/**
 * Standardized AI thinking/generating/tool-execution status row.
 * Reusable across all AI interfaces with the pulsating accent dot matching AI Workout Planner.
 */
@Composable
fun AiStatusRow(
    statusText: String?,
    modifier: Modifier = Modifier
) {
    if (statusText.isNullOrBlank()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Accent)
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Accent,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
fun AiStatusRow(
    state: AIChatState,
    modifier: Modifier = Modifier
) {
    AiStatusRow(
        statusText = state.statusText,
        modifier = modifier
    )
}
