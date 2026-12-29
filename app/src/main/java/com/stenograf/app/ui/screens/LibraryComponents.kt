package com.stenograf.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stenograf.app.asr.AsrTextFormatter
import com.stenograf.app.asr.GroqAsrClient
import com.stenograf.app.asr.TinyAsrCatalog
import com.stenograf.app.data.model.FolderEntity
import com.stenograf.app.data.model.RecordingEntity
import com.stenograf.app.data.model.RecordingStatus
import com.stenograf.app.i18n.AppStrings
import com.stenograf.app.ui.components.VantaIconButton
import com.stenograf.app.ui.components.VantaSelectionMark
import com.stenograf.app.ui.components.parseFolderColor
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Motion
import com.stenograf.app.ui.theme.Radius
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryFolderTab(
    label: String,
    count: Int,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val colors = LocalStenografColors.current
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textSecondary,
        animationSpec = Motion.fastTween(),
        label = "tab_text"
    )
    Row(
        modifier = Modifier
            .semantics { this.selected = selected }
            .drawBehind {
                if (selected) {
                    val y = size.height - 1.25.dp.toPx()
                    drawLine(colors.accent, Offset(0f, y), Offset(size.width, y),
                        strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            .clip(RoundedCornerShape(Radius.sm))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Tab)
            .heightIn(min = 48.dp)
            .padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(Modifier.size(7.dp).background(dotColor, CircleShape))
        }
        Text(
            text = label, color = if (selected) colors.textPrimary else contentColor,
            style = VantaType.rowLabel.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 175.dp)
        )
        Text(count.toString(), color = contentColor, style = VantaType.monoMetric)
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun RecordingCard(
    recording: RecordingEntity,
    strings: AppStrings,
    folder: FolderEntity?,
    bookmarkCount: Int,
    selectionMode: Boolean,
    selected: Boolean,
    removing: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStenografColors.current
    val time = remember(recording.createdAtMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(recording.createdAtMs))
    }
    val duration = remember(recording.durationMs) {
        AsrTextFormatter.formatDurationMs(recording.durationMs)
    }
    val language = remember(recording.languagePresetId, recording.modelId, recording.detectedLanguage) {
        if (GroqAsrClient.SUPPORTED_MODELS.any { it.first == recording.modelId } && recording.detectedLanguage.isNotBlank()) {
            recording.detectedLanguage.uppercase()
        } else {
            TinyAsrCatalog.findPreset(recording.languagePresetId).shortLabel
        }
    }
    val formatBadge = remember(recording.audioFormatEnum) {
        recording.audioFormatEnum.extension.uppercase()
    }
    val warning = when {
        recording.statusEnum == RecordingStatus.INTERRUPTED -> strings.statusRecovered
        recording.hasUnprocessedAudio -> strings.statusUnprocessedTail
        else -> null
    }
    val folderColor = folder?.let { parseFolderColor(it.colorHex, colors.accent) } ?: colors.accent
    val rowBg by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.bg,
        animationSpec = Motion.fastTween(), label = "recordingRow"
    )
    Row(
        modifier = modifier.fillMaxWidth()
            .background(rowBg)
            .drawBehind {
                val inset = 20.dp.toPx()
                drawLine(colors.border, Offset(inset, size.height), Offset(size.width - inset, size.height))
            }
            .semantics { if (selectionMode) this.selected = selected }
            .combinedClickable(
                enabled = !removing, onClick = onClick, onLongClick = onLongClick,
                role = if (selectionMode) Role.Checkbox else Role.Button
            )
            .padding(start = Spacing.xl, end = if (selectionMode) Spacing.xl else Spacing.xs),
        verticalAlignment = Alignment.Top
    ) {
        if (selectionMode) {
            Box(Modifier.padding(top = Spacing.lg, end = Spacing.md)) {
                VantaSelectionMark(selected = selected)
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = recording.title, color = colors.textPrimary,
                    style = VantaType.cardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = Spacing.sm)
                )
                Text(time, color = colors.textMuted, style = VantaType.monoMetric)
            }
            if (recording.previewText.isNotBlank()) {
                Text(
                    text = recording.previewText, color = colors.textSecondary,
                    style = VantaType.bodySmall.copy(textDirection = TextDirection.Content),
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null,
                        tint = colors.accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(duration, color = colors.textPrimary, style = VantaType.monoMetric)
                }
                Text("$language  ·  $formatBadge", color = colors.textMuted, style = VantaType.monoMetric)
                if (folder != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(folderColor, CircleShape))
                        Spacer(Modifier.width(5.dp))
                        Text(folder.name, color = colors.textSecondary, style = VantaType.monoMetric,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (bookmarkCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = strings.bookmarkButton,
                            tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                        Text(bookmarkCount.toString(), color = colors.textSecondary, style = VantaType.monoMetric)
                    }
                }
                if (!recording.hasTranscript) {
                    Text(strings.statusNoTranscript, color = colors.textMuted, style = VantaType.monoMetric)
                }
            }
            if (warning != null) {
                Text(warning, color = colors.warning, style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium))
            }
        }
        if (!selectionMode && !removing) {
            VantaIconButton(Icons.Rounded.MoreVert, strings.menu, onClick = onOpenMenu,
                modifier = Modifier.padding(top = 2.dp), iconSize = 20.dp)
        }
    }
}

internal fun groupByDate(list: List<RecordingEntity>, strings: AppStrings): List<Pair<String, List<RecordingEntity>>> {
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayMs = todayCal.timeInMillis
    val yesterdayMs = todayMs - 86_400_000L
    val weekMs = todayMs - 6 * 86_400_000L
    val monthFmt = SimpleDateFormat("LLLL yyyy", Locale.getDefault())

    return list.groupBy { rec ->
        when {
            rec.createdAtMs >= todayMs -> strings.dateToday
            rec.createdAtMs >= yesterdayMs -> strings.dateYesterday
            rec.createdAtMs >= weekMs -> strings.dateThisWeek
            else -> monthFmt.format(Date(rec.createdAtMs))
        }
    }.entries.map { it.key to it.value }
}
