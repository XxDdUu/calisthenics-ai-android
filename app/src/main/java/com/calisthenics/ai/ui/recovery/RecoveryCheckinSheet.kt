package com.calisthenics.ai.ui.recovery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Elevated
import com.calisthenics.ai.ui.theme.Error
import com.calisthenics.ai.ui.theme.Info
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.MutedText
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.SubtleBorder
import com.calisthenics.ai.ui.theme.Warning
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryCheckinSheet(
    draft: RecoveryCheckinDraft,
    isSubmitting: Boolean,
    onUpdateDraft: ((RecoveryCheckinDraft) -> RecoveryCheckinDraft) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalAppColors.current.surface,
        contentColor = PrimaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Recovery Check-in",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    Text(
                        text = "Log at least one signal. Leave anything blank if unsure.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = SecondaryText)
                }
            }

            RatingRow(
                label = "Energy",
                hint = "1 = Drained, 5 = High",
                selected = draft.energy,
                onSelect = { value -> onUpdateDraft { it.copy(energy = if (it.energy == value) null else value) } }
            )

            RatingRow(
                label = "Fatigue",
                hint = "1 = Fresh, 5 = Exhausted",
                selected = draft.fatigue,
                onSelect = { value -> onUpdateDraft { it.copy(fatigue = if (it.fatigue == value) null else value) } }
            )

            RatingRow(
                label = "Soreness",
                hint = "1 = None, 5 = Very Sore",
                selected = draft.soreness,
                onSelect = { value -> onUpdateDraft { it.copy(soreness = if (it.soreness == value) null else value) } }
            )

            RatingRow(
                label = "Sleep Quality",
                hint = "1 = Poor, 5 = Restorative",
                selected = draft.sleepQuality,
                onSelect = { value -> onUpdateDraft { it.copy(sleepQuality = if (it.sleepQuality == value) null else value) } }
            )

            RatingRow(
                label = "Motivation",
                hint = "1 = Low, 5 = Eager",
                selected = draft.motivation,
                onSelect = { value -> onUpdateDraft { it.copy(motivation = if (it.motivation == value) null else value) } }
            )

            // Sleep Hours (nullable, never defaulted)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sleep Hours",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = draft.sleepHours?.let { String.format(Locale.US, "%.1f h", it) } ?: "Not reported",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (draft.sleepHours != null) Info else MutedText
                        )
                        if (draft.sleepHours != null) {
                            TextButton(onClick = { onUpdateDraft { it.copy(sleepHours = null) } }) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            onUpdateDraft {
                                val next = ((it.sleepHours ?: 7.5) - 0.5).coerceIn(0.0, 14.0)
                                it.copy(sleepHours = (next * 2).roundToInt() / 2.0)
                            }
                        }
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease sleep", tint = PrimaryText)
                    }
                    Slider(
                        value = (draft.sleepHours ?: 7.0).toFloat(),
                        onValueChange = { raw ->
                            val snapped = (raw * 2f).roundToInt() / 2.0
                            onUpdateDraft { it.copy(sleepHours = snapped.coerceIn(0.0, 14.0)) }
                        },
                        valueRange = 0f..14f,
                        steps = 27,
                        colors = SliderDefaults.colors(
                            thumbColor = Info,
                            activeTrackColor = Info
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onUpdateDraft {
                                val next = ((it.sleepHours ?: 7.0) + 0.5).coerceIn(0.0, 14.0)
                                it.copy(sleepHours = (next * 2).roundToInt() / 2.0)
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase sleep", tint = PrimaryText)
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Optional Pain section
            val hasPainReported = draft.painLevel != null
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Report Pain or Discomfort",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                        Text(
                            text = "Optional (0–10 scale). High pain triggers safety guidance.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                    Switch(
                        checked = hasPainReported,
                        onCheckedChange = { checked ->
                            onUpdateDraft {
                                if (checked) it.copy(painLevel = it.painLevel ?: 3)
                                else it.copy(painLevel = null, painArea = null)
                            }
                        }
                    )
                }

                if (hasPainReported) {
                    val lvl = draft.painLevel ?: 0
                    val painTint = if (lvl >= 5) Error else Warning
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pain Level", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text(
                            text = "$lvl / 10",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = painTint
                        )
                    }
                    Slider(
                        value = lvl.toFloat(),
                        onValueChange = { v -> onUpdateDraft { it.copy(painLevel = v.roundToInt().coerceIn(0, 10)) } },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = painTint,
                            activeTrackColor = painTint
                        )
                    )
                    OutlinedTextField(
                        value = draft.painArea.orEmpty(),
                        onValueChange = { text -> onUpdateDraft { it.copy(painArea = text.take(100)) } },
                        label = { Text("Pain area (optional, e.g. left shoulder)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = painTint,
                            unfocusedBorderColor = Border,
                            focusedTextColor = PrimaryText,
                            unfocusedTextColor = PrimaryText
                        )
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = draft.notes.orEmpty(),
                onValueChange = { text -> onUpdateDraft { it.copy(notes = text.take(1000)) } },
                label = { Text("Notes (optional)") },
                placeholder = { Text("How did your body feel today?") },
                minLines = 2,
                maxLines = 4,
                supportingText = {
                    Text("${draft.notes?.length ?: 0} / 1000", color = MutedText)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Border,
                    focusedTextColor = PrimaryText,
                    unfocusedTextColor = PrimaryText
                )
            )

            Button(
                onClick = onSubmit,
                enabled = draft.hasSignal && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Ink
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Ink)
                } else {
                    Text(
                        text = if (draft.hasSignal) "Save Check-in" else "Select at least one signal",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RatingRow(
    label: String,
    hint: String,
    selected: Int?,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = MutedText
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { value ->
                val isSelected = selected == value
                Surface(
                    onClick = { onSelect(value) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Accent else Elevated,
                    border = BorderStroke(1.dp, if (isSelected) Accent else Border),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Ink else PrimaryText,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}
