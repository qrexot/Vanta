package com.stenograf.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stenograf.app.asr.AsrJsonParser
import com.stenograf.app.asr.AsrTextFormatter
import com.stenograf.app.asr.ModelManager
import com.stenograf.app.asr.TinyAsrCatalog
import com.stenograf.app.audio.PlayerState
import com.stenograf.app.data.model.ParagraphEntity
import com.stenograf.app.data.model.RecordingEntity
import com.stenograf.app.i18n.LocalExtraStrings
import com.stenograf.app.i18n.LocalStrings
import com.stenograf.app.ui.components.BookmarkMarker
import com.stenograf.app.ui.components.GroqLanguagePillRow
import com.stenograf.app.ui.components.SectionHeader
import com.stenograf.app.ui.components.SheetOptionRow
import com.stenograf.app.ui.components.SpeakerPill
import com.stenograf.app.ui.components.StatusPill
import com.stenograf.app.ui.components.VantaBottomSheet
import com.stenograf.app.ui.components.VantaIconButton
import com.stenograf.app.ui.components.VantaPrimaryButton
import com.stenograf.app.ui.components.WaveformScrubberWithBookmarks
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Motion
import com.stenograf.app.ui.theme.Radius
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import com.stenograf.app.ui.theme.pressScale
import com.stenograf.app.ui.theme.rememberVantaHaptics
import com.stenograf.app.ui.theme.vantaSurfaceCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DetailReTranscribeSheet(
    groqAvailable: Boolean,
    groqModelId: String,
    russian: Boolean,
    reTransPresetId: String,
    onSelectPresetId: (String) -> Unit,
    reTransBeam: Int,
    onSelectBeam: (Int) -> Unit,
    reTransGroqLang: String,
    onSelectGroqLang: (String) -> Unit,
    modelManager: ModelManager,
    onDismiss: () -> Unit,
    onReTranscribeWithGroq: (langMode: String) -> Unit,
    onReTranscribeLocal: (presetId: String, beam: Int) -> Unit,
    onOpenModelManager: () -> Unit
) {
    val colors = LocalStenografColors.current
    val s = LocalStrings.current
    val haptics = rememberVantaHaptics()
    val selectedPreset = TinyAsrCatalog.findPreset(reTransPresetId)
    val selectedModel = TinyAsrCatalog.findModel(selectedPreset.modelId)
    val modelInstalled = modelManager.isModelInstalled(selectedPreset.modelId) ||
        selectedModel.bundledInApk

    VantaBottomSheet(
        onDismissRequest = onDismiss,
        title = s.reTranscribe,
        subtitle = s.reTranscribeDesc.takeIf { !selectedModel.isOnnxModel },
        headerIcon = Icons.Rounded.AutoFixHigh
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (groqAvailable) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vantaSurfaceCard(colors, radius = Radius.md, elevated = false)
                            .padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Text(
                            text = "Groq API ($groqModelId)",
                            color = colors.accent,
                            style = VantaType.cardTitle
                        )
                        Text(
                            text = if (russian) "Облачная расшифровка Whisper. Разбивка по спикерам выполняется на устройстве, если она включена в настройках."
                            else "Cloud Whisper transcription. Speaker diarization runs on device if enabled in settings.",
                            color = colors.textSecondary,
                            style = VantaType.bodySmall
                        )
                        GroqLanguagePillRow(
                            selectedCode = reTransGroqLang,
                            onSelect = { code ->
                                haptics.tick()
                                onSelectGroqLang(code)
                            }
                        )
                        VantaPrimaryButton(
                            label = if (russian) "Расшифровать через Groq API" else "Transcribe with Groq API",
                            icon = Icons.Rounded.AutoFixHigh,
                            onClick = {
                                haptics.confirm()
                                onDismiss()
                                onReTranscribeWithGroq(reTransGroqLang)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                }
            }

            item {
                if (!selectedModel.isOnnxModel) {
                    SectionHeader(s.decodingAccuracyTitle)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        StatusPill(
                            label = s.accuracyBeam4,
                            containerColor = if (reTransBeam == 4) colors.accentSoft else colors.surface,
                            contentColor = if (reTransBeam == 4) colors.accent else colors.textSecondary,
                            onClick = { onSelectBeam(4) }
                        )
                        StatusPill(
                            label = s.fastGreedy1,
                            containerColor = if (reTransBeam == 1) colors.accentSoft else colors.surface,
                            contentColor = if (reTransBeam == 1) colors.accent else colors.textSecondary,
                            onClick = { onSelectBeam(1) }
                        )
                    }

                    Spacer(Modifier.height(Spacing.sm))
                }
                SectionHeader(s.reTranscribeModelLang)
            }

            items(TinyAsrCatalog.FILE_PRESETS.size) { idx ->
                val preset = TinyAsrCatalog.FILE_PRESETS[idx]
                val inst = modelManager.isModelInstalled(preset.modelId) ||
                    TinyAsrCatalog.findModel(preset.modelId).bundledInApk
                SheetOptionRow(
                    selected = preset.id == reTransPresetId,
                    title = preset.label(s),
                    subtitle = if (inst) preset.modelId else "${preset.modelId} · ${s.modelAvailableLabel}",
                    onClick = {
                        haptics.tick()
                        onSelectPresetId(preset.id)
                    }
                )
            }

            item {
                Spacer(Modifier.height(Spacing.md))
                if (modelInstalled) {
                    VantaPrimaryButton(
                        label = s.startAction,
                        onClick = {
                            haptics.confirm()
                            onDismiss()
                            onReTranscribeLocal(reTransPresetId, reTransBeam)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(
                            text = s.modelRequiredInstallPrompt,
                            color = colors.warning,
                            style = VantaType.bodySmall
                        )
                        VantaPrimaryButton(
                            label = s.manageModelsTitle,
                            onClick = {
                                onDismiss()
                                onOpenModelManager()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailDocHeader(
    recording: RecordingEntity,
    showTimestamps: Boolean,
    autoScrollEnabled: Boolean,
    readerSerif: Boolean,
    readerFontSizeTier: Int,
    onToggleTimestamps: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onToggleFontFamily: () -> Unit,
    onCycleFontSize: () -> Unit
) {
    val colors = LocalStenografColors.current
    val s = LocalStrings.current
    val extra = LocalExtraStrings.current

    val date = remember(recording.createdAtMs) {
        SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.getDefault()).format(Date(recording.createdAtMs))
    }
    val duration = remember(recording.durationMs) {
        AsrTextFormatter.formatDurationMs(recording.durationMs)
    }
    val language = remember(recording.detectedLanguage) {
        recording.detectedLanguage.takeIf { it.isNotBlank() }?.let { TinyAsrCatalog.languageNativeName(it) }.orEmpty()
    }
    val metaLine = remember(date, duration, language, recording.wordCount, s.wordsShort) {
        listOfNotNull(
            date,
            duration,
            language.takeIf { it.isNotBlank() },
            "${recording.wordCount} ${s.wordsShort}"
        ).joinToString(" · ")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs, bottom = Spacing.xs)
            .vantaSurfaceCard(colors, radius = Radius.lg, elevated = false)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = recording.title,
            color = colors.textPrimary,
            style = VantaType.docTitle
        )
        Text(
            text = metaLine,
            color = colors.textSecondary,
            style = VantaType.monoMetric
        )

        // Reader Quick Toolbar
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            ReaderToggleChip(
                icon = Icons.Rounded.Schedule,
                label = s.showTimestampsTitle,
                active = showTimestamps,
                onClick = onToggleTimestamps
            )
            ReaderToggleChip(
                icon = Icons.Rounded.Sync,
                label = extra.autoScrollLabel,
                active = autoScrollEnabled,
                onClick = onToggleAutoScroll
            )
            ReaderToggleChip(
                icon = Icons.Rounded.FormatSize,
                label = if (readerSerif) extra.fontSerifLabel else extra.fontSansLabel,
                active = readerSerif,
                onClick = onToggleFontFamily
            )
            ReaderToggleChip(
                icon = null,
                label = when (readerFontSizeTier) {
                    0 -> "A·S"
                    1 -> "A·M"
                    else -> "A·L"
                },
                active = false,
                onClick = onCycleFontSize
            )
        }
    }
}

@Composable
private fun ReaderToggleChip(
    icon: ImageVector?,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalStenografColors.current
    val bg by animateColorAsState(
        targetValue = if (active) colors.accentSoft else colors.surface,
        animationSpec = Motion.fastTween(),
        label = "reader_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) colors.accent.copy(alpha = 0.4f) else colors.border,
        animationSpec = Motion.fastTween(),
        label = "reader_chip_border"
    )
    val tint = if (active) colors.accent else colors.textSecondary
    val shape = RoundedCornerShape(Radius.pill)
    Row(
        modifier = Modifier
            .pressScale(pressedScale = 0.95f)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(
            text = label,
            color = tint,
            style = VantaType.bodySmall.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ParagraphBlock(
    paragraph: ParagraphEntity,
    showTimestamp: Boolean,
    continuesTurn: Boolean,
    showUnclearSpeaker: Boolean,
    searchQuery: String,
    isCurrentSearchMatch: Boolean,
    playerState: State<PlayerState>?,
    isPlaying: Boolean,
    isActiveParagraph: Boolean,
    transcriptStyle: TextStyle,
    onSeekToMs: (Long) -> Unit,
    onLongClick: () -> Unit,
    onSpeakerClick: (() -> Unit)? = null,
    clipMode: Boolean = false,
    clipRangeSec: Pair<Float, Float>? = null,
    onSelectClipWord: ((Float, Float) -> Unit)? = null
) {
    val colors = LocalStenografColors.current
    val words = remember(paragraph.wordsJson) { AsrJsonParser.parseWords(paragraph.wordsJson) }
    val activeWordIdx by remember(words, playerState, isPlaying) {
        derivedStateOf {
            if (playerState == null || !isPlaying || words.isEmpty()) -1
            else {
                val posSec = playerState.value.positionMs / 1000f
                words.indexOfFirst { posSec >= it.start && posSec <= (it.end + 0.12f) }
            }
        }
    }
    val blockBg by animateColorAsState(
        targetValue = if (isActiveParagraph) colors.surfaceHighlight else Color.Transparent,
        animationSpec = Motion.mediumTween(),
        label = "para_bg"
    )
    val activeBarAlpha by animateFloatAsState(
        targetValue = if (isActiveParagraph) 1f else 0f,
        animationSpec = Motion.mediumTween(),
        label = "para_bar_alpha"
    )

    // Precompute fullText + wordRanges once per paragraph (decoupled from 60fps karaoke ticks)
    val preparedWords = remember(paragraph.text, words) {
        if (words.isEmpty()) {
            paragraph.text to emptyList<WordTextSpan>()
        } else {
            val wordRanges = ArrayList<WordTextSpan>(words.size)
            val sb = StringBuilder(paragraph.text.length + 16)
            words.forEachIndexed { idx, w ->
                val token = w.text.trim()
                if (token.isNotEmpty()) {
                    if (sb.isNotEmpty() && idx > 0 && AsrTextFormatter.needsSpaceBefore(w)) {
                        sb.append(' ')
                    }
                    val st = sb.length
                    sb.append(token)
                    val endSec = w.end.coerceAtLeast(w.start + 0.15f)
                    wordRanges.add(WordTextSpan(st, sb.length, w.start, endSec))
                }
            }
            sb.toString() to wordRanges
        }
    }

    val matchRanges = remember(preparedWords.first, searchQuery) {
        val q = searchQuery
        val fullText = preparedWords.first
        if (q.isEmpty()) emptyList()
        else buildList {
            var cursor = 0
            while (cursor < fullText.length) {
                val hit = fullText.indexOf(q, cursor, ignoreCase = true)
                if (hit < 0) break
                add(hit until (hit + q.length))
                cursor = hit + q.length
            }
        }
    }

    // Unified AnnotatedString supporting simultaneous Word-Seek + Karaoke + Clip Selection + Search Highlight
    val annotated = remember(
        preparedWords,
        matchRanges,
        activeWordIdx,
        isCurrentSearchMatch,
        clipMode,
        clipRangeSec,
        colors
    ) {
        val (fullText, wordRanges) = preparedWords
        buildAnnotatedString {
            append(fullText)
            wordRanges.forEachIndexed { rIdx, span ->
                addStringAnnotation(
                    tag = "WORD_SEC",
                    annotation = span.startSec.toString(),
                    start = span.startIdx,
                    end = span.endIdx
                )
                addStringAnnotation(
                    tag = "WORD_RANGE",
                    annotation = "${span.startSec}:${span.endSec}",
                    start = span.startIdx,
                    end = span.endIdx
                )
                val inClip = clipMode && clipRangeSec != null &&
                    span.endSec >= clipRangeSec.first - 0.02f &&
                    span.startSec <= clipRangeSec.second + 0.02f
                if (inClip) {
                    addStyle(
                        style = SpanStyle(
                            color = colors.textPrimary,
                            background = colors.accent.copy(alpha = 0.28f),
                            fontWeight = FontWeight.SemiBold
                        ),
                        start = span.startIdx,
                        end = span.endIdx
                    )
                } else if (rIdx == activeWordIdx) {
                    addStyle(
                        style = SpanStyle(
                            color = colors.textPrimary,
                            background = colors.highlightWord
                        ),
                        start = span.startIdx,
                        end = span.endIdx
                    )
                }
            }
            if (clipMode && clipRangeSec != null && wordRanges.isEmpty()) {
                val pEnd = paragraph.endSec.coerceAtLeast(paragraph.startSec + 0.35f)
                if (pEnd >= clipRangeSec.first - 0.02f && paragraph.startSec <= clipRangeSec.second + 0.02f) {
                    addStyle(
                        style = SpanStyle(
                            color = colors.textPrimary,
                            background = colors.accent.copy(alpha = 0.24f),
                            fontWeight = FontWeight.SemiBold
                        ),
                        start = 0,
                        end = fullText.length
                    )
                }
            }
            for (range in matchRanges) {
                addStyle(
                    style = SpanStyle(
                        background = if (isCurrentSearchMatch) colors.warning.copy(alpha = 0.35f) else colors.warningSoft,
                        color = colors.warning,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = range.first,
                    end = range.last + 1
                )
            }
        }
    }

    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (continuesTurn) 0.dp else Spacing.sm)
            .clip(RoundedCornerShape(Radius.md))
            .background(blockBg)
            .drawBehind {
                if (activeBarAlpha > 0.01f) {
                    val barW = 3.dp.toPx()
                    drawRoundRect(
                        color = colors.accent.copy(alpha = activeBarAlpha),
                        topLeft = Offset(0f, 6.dp.toPx()),
                        size = Size(barW, (size.height - 12.dp.toPx()).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            .combinedClickable(
                onClick = {
                    if (clipMode && onSelectClipWord != null) {
                        onSelectClipWord(paragraph.startSec, paragraph.endSec.coerceAtLeast(paragraph.startSec + 0.5f))
                    } else {
                        onSeekToMs((paragraph.startSec * 1000f).toLong())
                    }
                },
                onLongClick = onLongClick
            )
            .padding(
                start = Spacing.md,
                end = Spacing.sm,
                top = if (continuesTurn) 0.dp else Spacing.sm,
                bottom = 4.dp
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        if (paragraph.isBookmark && !paragraph.bookmarkLabel.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(colors.warningSoft)
                        .border(0.75.dp, colors.warning.copy(alpha = 0.3f), RoundedCornerShape(Radius.pill))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = paragraph.bookmarkLabel,
                        color = colors.warning,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colors.warning.copy(alpha = 0.25f),
                    thickness = 0.75.dp
                )
            }
        }

        val speakerLabel = paragraph.speaker ?: LocalStrings.current.unclearSpeaker.takeIf { showUnclearSpeaker }
        if (!continuesTurn && (showTimestamp || speakerLabel != null)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                if (speakerLabel != null) {
                    SpeakerPill(
                        speakerKey = paragraph.speaker,
                        label = speakerLabel,
                        onClick = onSpeakerClick
                    )
                }
                if (showTimestamp) {
                    Text(
                        text = AsrTextFormatter.formatTimestampSec(paragraph.startSec),
                        color = if (isActiveParagraph) colors.accent else colors.textMuted,
                        style = VantaType.monoMetric,
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.xxs))
                            .clickable { onSeekToMs((paragraph.startSec * 1000f).toLong()) }
                            .padding(vertical = 1.dp)
                    )
                }
            }
        }

        Text(
            text = annotated,
            style = transcriptStyle.copy(color = colors.textPrimary),
            onTextLayout = { textLayout = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(annotated, clipMode, onSelectClipWord, onLongClick) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val layout = textLayout ?: return@detectTapGestures
                            val charOffset = layout.getOffsetForPosition(tapOffset)
                            if (clipMode && onSelectClipWord != null) {
                                val rangeHit = annotated.getStringAnnotations("WORD_RANGE", charOffset, charOffset).firstOrNull()
                                val parts = rangeHit?.item?.split(':')
                                val wStart = parts?.getOrNull(0)?.toFloatOrNull()
                                val wEnd = parts?.getOrNull(1)?.toFloatOrNull()
                                if (wStart != null && wEnd != null) {
                                    onSelectClipWord(wStart, wEnd)
                                } else {
                                    onSelectClipWord(paragraph.startSec, paragraph.endSec.coerceAtLeast(paragraph.startSec + 0.5f))
                                }
                            } else {
                                val hit = annotated.getStringAnnotations("WORD_SEC", charOffset, charOffset).firstOrNull()
                                val sec = hit?.item?.toFloatOrNull()
                                if (sec != null) {
                                    onSeekToMs((sec * 1000f).toLong())
                                } else {
                                    onSeekToMs((paragraph.startSec * 1000f).toLong())
                                }
                            }
                        },
                        onLongPress = { onLongClick() }
                    )
                }
        )
    }
}

@Composable
internal fun VantaAudioPlayerDock(
    playerState: State<PlayerState>,
    waveformPeaks: List<Float>,
    bookmarks: List<BookmarkMarker>,
    fallbackDurationMs: Long,
    filterLabel: String?,
    onOpenAudioFilters: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onSeekByMs: (Long) -> Unit,
    onJumpBookmark: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLoudnessBoost: () -> Unit
) {
    val s = LocalStrings.current
    val extra = LocalExtraStrings.current
    val colors = LocalStenografColors.current
    val state = playerState.value
    val duration = if (state.durationMs > 0L) state.durationMs else fallbackDurationMs.coerceAtLeast(1L)
    val speeds = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    var showSpeedStrip by remember { mutableStateOf(false) }

    val currentSec = state.positionMs / 1000f
    val prevBookmarkSec = remember(bookmarks, currentSec) {
        bookmarks.lastOrNull { it.sec < currentSec - 1.5f }?.sec
    }
    val nextBookmarkSec = remember(bookmarks, currentSec) {
        bookmarks.firstOrNull { it.sec > currentSec + 0.8f }?.sec
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = colors.border, thickness = 0.5.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
        if (state.error != null) {
            Text(
                text = state.error,
                color = colors.destructive,
                style = VantaType.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Precision Waveform Scrubber with on-track amber bookmark pins
        WaveformScrubberWithBookmarks(
            positionMs = state.positionMs,
            durationMs = duration,
            isPlaying = state.isPlaying,
            waveformPeaks = waveformPeaks,
            bookmarks = bookmarks,
            onSeekToMs = onSeekToMs
        )

        // Expandable inline segmented speed strip (replaces ugly DropdownMenu)
        AnimatedVisibility(
            visible = showSpeedStrip,
            enter = expandVertically(Motion.fastTween()) + fadeIn(Motion.fastTween()),
            exit = shrinkVertically(Motion.fastTween()) + fadeOut(Motion.fastTween())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.surfaceRecessed)
                    .border(0.75.dp, colors.border, RoundedCornerShape(Radius.pill))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                speeds.forEach { spd ->
                    val selected = spd == state.speed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(if (selected) colors.accent else Color.Transparent)
                            .clickable {
                                onSetSpeed(spd)
                                showSpeedStrip = false
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${spd}×",
                            color = if (selected) colors.onAccent else colors.textSecondary,
                            style = VantaType.monoBadge
                        )
                    }
                }
            }
        }

        // Timecodes + Speed & Loudness Boost Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AsrTextFormatter.formatDurationMs(state.positionMs),
                color = colors.textPrimary,
                style = VantaType.monoMetric
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filterLabel != null) StatusPill(
                    label = filterLabel,
                    containerColor = colors.accentSoft,
                    contentColor = colors.accent,
                    onClick = onOpenAudioFilters
                )
                StatusPill(
                    label = "${state.speed}×",
                    containerColor = if (showSpeedStrip) colors.accentSoft else colors.surfaceRecessed,
                    contentColor = if (showSpeedStrip) colors.accent else colors.textSecondary,
                    onClick = { showSpeedStrip = !showSpeedStrip }
                )
                StatusPill(
                    label = if (state.loudnessBoost) "+12 dB" else "+0 dB",
                    dotColor = if (state.loudnessBoost) colors.accent else null,
                    containerColor = if (state.loudnessBoost) colors.accentSoft else colors.surfaceRecessed,
                    contentColor = colors.textSecondary,
                    onClick = onToggleLoudnessBoost
                )
            }
            Text(
                text = AsrTextFormatter.formatDurationMs(duration),
                color = colors.textSecondary,
                style = VantaType.monoMetric
            )
        }

        // Studio Transport Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = Spacing.xxs),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (bookmarks.isNotEmpty()) {
                VantaIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = extra.prevBookmark,
                    tint = if (prevBookmarkSec != null) colors.warning else colors.textMuted.copy(alpha = 0.45f),
                    onClick = { prevBookmarkSec?.let(onJumpBookmark) }
                )
            }

            VantaIconButton(
                icon = Icons.Rounded.Replay10,
                contentDescription = "-10s",
                tint = colors.textPrimary,
                onClick = { onSeekByMs(-10_000L) }
            )

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .pressScale(enabled = state.isReady, pressedScale = 0.91f)
                    .clip(CircleShape)
                    .background(if (state.isReady) colors.accent else colors.surfaceHighlight)
                    .clickable(enabled = state.isReady) { onTogglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = state.isPlaying,
                    transitionSpec = {
                        (fadeIn(Motion.fastTween()) + scaleIn(Motion.tactileSpring(), initialScale = 0.78f)) togetherWith
                            (fadeOut(Motion.fastTween()) + scaleOut(Motion.fastTween(), targetScale = 0.78f))
                    },
                    label = "play_pause_icon"
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) s.pauseButton else s.resumeButton,
                        tint = if (state.isReady) colors.onAccent else colors.textMuted,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            VantaIconButton(
                icon = Icons.Rounded.Forward10,
                contentDescription = "+10s",
                tint = colors.textPrimary,
                onClick = { onSeekByMs(10_000L) }
            )

            if (bookmarks.isNotEmpty()) {
                VantaIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = extra.nextBookmark,
                    tint = if (nextBookmarkSec != null) colors.warning else colors.textMuted.copy(alpha = 0.45f),
                    onClick = { nextBookmarkSec?.let(onJumpBookmark) }
                )
            }
        }
        }
    }
}

private data class WordTextSpan(
    val startIdx: Int,
    val endIdx: Int,
    val startSec: Float,
    val endSec: Float
)

@Composable
internal fun VantaClipActionBar(
    russian: Boolean,
    clipRangeSec: Pair<Float, Float>?,
    isPlaying: Boolean,
    isExporting: Boolean,
    onPreview: () -> Unit,
    onStopPreview: () -> Unit,
    onShareMp3: () -> Unit,
    onSaveMp3: () -> Unit,
    onResetSelection: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalStenografColors.current
    val haptics = rememberVantaHaptics()
    val hasRange = clipRangeSec != null
    val durationSec = clipRangeSec?.let { (it.second - it.first).coerceAtLeast(0.3f) } ?: 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
            .clip(RoundedCornerShape(Radius.lg))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.accent.copy(alpha = 0.42f), RoundedCornerShape(Radius.lg))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(Radius.xs))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (russian) "Нарезка аудио · MP3" else "Audio Clip Cutter · MP3",
                    color = colors.textPrimary,
                    style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = if (hasRange) {
                        val startStr = AsrTextFormatter.formatTimestampSec(clipRangeSec!!.first)
                        val endStr = AsrTextFormatter.formatTimestampSec(clipRangeSec.second)
                        val durStr = String.format(Locale.US, "%.1f", durationSec)
                        if (russian) "$startStr – $endStr · ${durStr}с" else "$startStr – $endStr · ${durStr}s"
                    } else {
                        if (russian) "Нажмите на первое и последнее слово цитаты"
                        else "Tap first and last word of the quote"
                    },
                    color = if (hasRange) colors.accent else colors.textSecondary,
                    style = if (hasRange) VantaType.monoMetric else VantaType.bodySmall
                )
            }
            if (hasRange && !isExporting) {
                VantaIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = if (russian) "Сбросить" else "Reset",
                    tint = colors.textSecondary,
                    size = 32.dp,
                    iconSize = 17.dp,
                    onClick = {
                        haptics.tick()
                        onResetSelection()
                    }
                )
            }
            VantaIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = if (russian) "Закрыть" else "Close",
                tint = colors.textMuted,
                size = 32.dp,
                iconSize = 17.dp,
                onClick = {
                    haptics.tick()
                    onClose()
                }
            )
        }

        if (isExporting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.md))
                    .background(colors.surfaceRecessed)
                    .padding(horizontal = Spacing.md, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.accent
                )
                Text(
                    text = if (russian) "Вырезаю и кодирую MP3…" else "Cutting & encoding MP3…",
                    color = colors.textSecondary,
                    style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Preview button
                Row(
                    modifier = Modifier
                        .pressScale(enabled = hasRange, pressedScale = 0.95f)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(if (hasRange) colors.surfaceRecessed else colors.surface)
                        .border(0.75.dp, if (hasRange) colors.borderStrong else colors.border, RoundedCornerShape(Radius.md))
                        .clickable(enabled = hasRange) {
                            haptics.tick()
                            if (isPlaying) onStopPreview() else onPreview()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (hasRange) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPlaying) {
                            if (russian) "Стоп" else "Stop"
                        } else {
                            if (russian) "Слушать" else "Preview"
                        },
                        color = if (hasRange) colors.textPrimary else colors.textMuted,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }

                // Share MP3 primary button
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(enabled = hasRange, pressedScale = 0.96f)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(if (hasRange) colors.accent else colors.surfaceHighlight)
                        .clickable(enabled = hasRange) {
                            haptics.confirm()
                            onShareMp3()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = if (hasRange) colors.onAccent else colors.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (russian) "Отправить MP3" else "Share MP3",
                        color = if (hasRange) colors.onAccent else colors.textMuted,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }

                // Save MP4 tonal button
                Row(
                    modifier = Modifier
                        .pressScale(enabled = hasRange, pressedScale = 0.95f)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(if (hasRange) colors.accentSoft else colors.surface)
                        .border(0.75.dp, if (hasRange) colors.accent.copy(alpha = 0.35f) else colors.border, RoundedCornerShape(Radius.md))
                        .clickable(enabled = hasRange) {
                            haptics.click()
                            onSaveMp3()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        tint = if (hasRange) colors.accent else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (russian) "Сохранить" else "Save",
                        color = if (hasRange) colors.accent else colors.textMuted,
                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
