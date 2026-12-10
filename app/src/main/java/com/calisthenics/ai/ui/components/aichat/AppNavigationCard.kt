package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiAgentAction
import com.calisthenics.ai.ui.navigation.AppDestinationId
import com.calisthenics.ai.ui.navigation.AppNavigationRegistry
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText

@Composable
fun AppNavigationCard(
    action: AiAgentAction,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val destination = AppDestinationId.fromRaw(action.destination)
    val descriptor = destination?.let { AppNavigationRegistry.descriptors[it] }
    val title = descriptor?.title ?: action.destination
    val description = action.description.ifBlank { descriptor?.description.orEmpty() }
    val actionLabel = action.label.ifBlank { "Open $title" }

    AppNavigationCard(
        card = AiActionCard.AppNavigation(
            destinationId = action.destination,
            title = title,
            description = description,
            actionLabel = actionLabel,
            parameters = action.parameters
        ),
        onNavigate = onNavigate,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppNavigationCard(
    card: AiActionCard.AppNavigation,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val destination = AppDestinationId.fromRaw(card.destinationId)
    val icon = destinationIcon(destination)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_navigation_card_${card.destinationId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Ink),
        border = BorderStroke(1.5.dp, Accent.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    if (card.description.isNotBlank()) {
                        Text(
                            text = card.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }

            if (card.parameters.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    card.parameters.values.filter { it.isNotBlank() }.forEach { paramValue ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = appColors.surfaceVariant,
                            border = BorderStroke(1.dp, Border)
                        ) {
                            Text(
                                text = paramValue,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onNavigate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_navigation_button_${card.destinationId}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = appColors.onAccent
                )
            ) {
                Text(
                    text = card.actionLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun destinationIcon(destination: AppDestinationId?): ImageVector = when (destination) {
    AppDestinationId.LIVE_ANALYSIS -> Icons.Default.Videocam
    AppDestinationId.WORKOUT_HISTORY -> Icons.Default.History
    AppDestinationId.WORKOUT_PLANNER -> Icons.Default.CalendarToday
    AppDestinationId.RECOVERY_DASHBOARD -> Icons.Default.Favorite
    AppDestinationId.PROGRESS_DASHBOARD -> Icons.AutoMirrored.Filled.TrendingUp
    AppDestinationId.DISCOVER_COACHES -> Icons.Default.Groups
    AppDestinationId.PROFILE -> Icons.Default.Person
    AppDestinationId.AI_COACH, null -> Icons.Default.AutoAwesome
}
