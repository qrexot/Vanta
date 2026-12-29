package com.stenograf.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stenograf.app.asr.CustomVocabEntry
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Radius
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import com.stenograf.app.ui.theme.pressScale
import com.stenograf.app.ui.theme.rememberVantaHaptics
import com.stenograf.app.ui.theme.vantaSurfaceCard

@Composable
fun CustomVocabularySheet(
    entries: List<CustomVocabEntry>,
    russian: Boolean,
    onUpdateEntries: (List<CustomVocabEntry>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalStenografColors.current
    val haptics = rememberVantaHaptics()
    var termInput by remember { mutableStateOf("") }
    var aliasesInput by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceRecessed,
        unfocusedContainerColor = colors.surfaceRecessed,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderStrong,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accent
    )

    VantaBottomSheet(
        onDismissRequest = onDismiss,
        title = if (russian) "Словарь терминов и автозамен" else "Custom Vocabulary & Replacements",
        subtitle = if (russian) {
            "Фамилии, аббревиатуры и термины автоматически исправляются в тексте и передаются в контекст Groq Whisper."
        } else {
            "Surnames, acronyms, and terms are auto-corrected in transcripts and passed into Groq Whisper context."
        },
        headerIcon = Icons.AutoMirrored.Rounded.MenuBook
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // Add new term card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vantaSurfaceCard(colors, radius = Radius.md, elevated = false)
                    .padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                OutlinedTextField(
                    value = termInput,
                    onValueChange = { termInput = it },
                    placeholder = {
                        Text(
                            text = if (russian) "Правильное написание (напр. EBITDA, Ковалевский)" else "Correct term (e.g. EBITDA, Kubernetes)",
                            color = colors.textMuted,
                            style = VantaType.bodySmall
                        )
                    },
                    singleLine = true,
                    textStyle = VantaType.body.copy(color = colors.textPrimary),
                    shape = RoundedCornerShape(Radius.md),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = aliasesInput,
                    onValueChange = { aliasesInput = it },
                    placeholder = {
                        Text(
                            text = if (russian) "Ошибочные варианты через запятую (необязательно)" else "Misheard variants, comma-separated (optional)",
                            color = colors.textMuted,
                            style = VantaType.bodySmall
                        )
                    },
                    singleLine = true,
                    textStyle = VantaType.bodySmall.copy(color = colors.textPrimary),
                    shape = RoundedCornerShape(Radius.md),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                VantaPrimaryButton(
                    label = if (russian) "Добавить в словарь" else "Add to vocabulary",
                    icon = Icons.Rounded.Add,
                    enabled = termInput.isNotBlank(),
                    onClick = {
                        val cleanedTerm = termInput.trim()
                        if (cleanedTerm.isNotEmpty()) {
                            haptics.confirm()
                            val cleanedAliases = aliasesInput.trim()
                            val existingIdx = entries.indexOfFirst { it.term.equals(cleanedTerm, ignoreCase = true) }
                            val updated = entries.toMutableList()
                            if (existingIdx >= 0) {
                                val prevAliases = updated[existingIdx].parsedAliases()
                                val nextAliases = CustomVocabEntry(cleanedTerm, cleanedAliases).parsedAliases()
                                val merged = (prevAliases + nextAliases).distinct().joinToString(", ")
                                updated[existingIdx] = CustomVocabEntry(cleanedTerm, merged)
                            } else {
                                updated.add(0, CustomVocabEntry(cleanedTerm, cleanedAliases))
                            }
                            onUpdateEntries(updated)
                            termInput = ""
                            aliasesInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(colors.surfaceRecessed)
                        .border(0.75.dp, colors.border, RoundedCornerShape(Radius.md))
                        .padding(horizontal = Spacing.md, vertical = Spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (russian) {
                            "Словарь пуст. Добавьте фамилии преподавателей, термины или аббревиатуры — они будут применяться при записи и перепроверке."
                        } else {
                            "Your vocabulary is empty. Add names, acronyms, or domain terms to auto-correct transcripts."
                        },
                        color = colors.textMuted,
                        style = VantaType.bodySmall
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (russian) "Активные правила (${entries.size})" else "Active rules (${entries.size})",
                        color = colors.textSecondary,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = if (russian) "Очистить всё" else "Clear all",
                        color = colors.destructive,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.xs))
                            .clickable {
                                haptics.heavy()
                                onUpdateEntries(emptyList())
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    itemsIndexed(entries, key = { idx, e -> "${e.term}_$idx" }) { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.md))
                                .background(colors.surfaceRecessed)
                                .border(0.75.dp, colors.border, RoundedCornerShape(Radius.md))
                                .padding(horizontal = Spacing.md, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.term,
                                    color = colors.textPrimary,
                                    style = VantaType.body.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val parsed = entry.parsedAliases()
                                if (parsed.isNotEmpty()) {
                                    Text(
                                        text = "← ${parsed.joinToString(", ")}",
                                        color = colors.textSecondary,
                                        style = VantaType.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = if (russian) "Контекст распознавания и регистр" else "Recognition context & casing",
                                        color = colors.textMuted,
                                        style = VantaType.bodySmall
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .pressScale(pressedScale = 0.90f)
                                    .clip(CircleShape)
                                    .background(colors.destructiveSoft)
                                    .clickable {
                                        haptics.tick()
                                        val next = entries.toMutableList().apply { removeAt(idx) }
                                        onUpdateEntries(next)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = if (russian) "Удалить" else "Delete",
                                    tint = colors.destructive,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xs))
        }
    }
}
