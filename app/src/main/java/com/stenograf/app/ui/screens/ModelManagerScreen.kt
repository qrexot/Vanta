package com.stenograf.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stenograf.app.asr.ModelDownloadPhase
import com.stenograf.app.asr.ModelDownloadProgress
import com.stenograf.app.asr.ModelInstallStatus
import com.stenograf.app.asr.TinyAsrCatalog
import com.stenograf.app.asr.TinyAsrModelSpec
import com.stenograf.app.audio.AudioTreatment
import com.stenograf.app.data.prefs.RecognitionAudioFilter
import com.stenograf.app.i18n.AppLocaleManager
import com.stenograf.app.i18n.LocalExtraStrings
import com.stenograf.app.i18n.LocalStrings
import com.stenograf.app.ui.components.GlassScaffold
import com.stenograf.app.ui.components.SectionHeader
import com.stenograf.app.ui.components.SheetOptionRow
import com.stenograf.app.ui.components.VantaBottomSheet
import com.stenograf.app.ui.components.VantaDialog
import com.stenograf.app.ui.components.VantaIconButton
import com.stenograf.app.ui.components.VantaLinearProgressTrack
import com.stenograf.app.ui.components.VantaPrimaryButton
import com.stenograf.app.ui.components.VantaSearchField
import com.stenograf.app.ui.components.VantaSheetActionRow
import com.stenograf.app.ui.components.VantaTonalButton
import com.stenograf.app.ui.components.VantaTopBar
import com.stenograf.app.ui.components.formatStorageSize
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Motion
import com.stenograf.app.ui.theme.Radius
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import com.stenograf.app.ui.theme.pressScale
import com.stenograf.app.ui.theme.rememberVantaHaptics
import com.stenograf.app.ui.theme.vantaSurfaceCard

private enum class ModelCategory { SPEECH, FILTERS }

private data class ModelCardMeta(
    val subtitle: String,
    val strengthTag: String,
    val modeLabel: String,
    val detailText: String,
    val accentIcon: ImageVector
)

@Composable
fun ModelManagerScreen(
    modelStatuses: List<ModelInstallStatus>,
    activePresetId: String,
    onSelectPreset: (String) -> Unit,
    isCheckingUpdates: Boolean,
    onBack: (() -> Unit)? = null,
    bottomDockClearance: Dp = 0.dp,
    onCheckUpdates: () -> Unit,
    onDownloadModel: (String) -> Unit,
    onPauseDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onImportModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    recognitionFilter: RecognitionAudioFilter,
    onSelectRecognitionFilter: (RecognitionAudioFilter) -> Unit
) {
    val colors = LocalStenografColors.current
    val strings = LocalStrings.current
    val haptics = rememberVantaHaptics()
    val language by AppLocaleManager.currentLanguage.collectAsState()
    val russian = language.code == "ru"
    var category by rememberSaveable { mutableStateOf(ModelCategory.SPEECH) }
    var search by rememberSaveable { mutableStateOf("") }
    var showRecognitionFilter by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<TinyAsrModelSpec?>(null) }
    var delete by remember { mutableStateOf<TinyAsrModelSpec?>(null) }
    var languagePicker by remember { mutableStateOf<TinyAsrModelSpec?>(null) }

    val preset = remember(activePresetId) { TinyAsrCatalog.findPreset(activePresetId) }
    val activeModelSpec = remember(preset.modelId) { TinyAsrCatalog.findModel(preset.modelId) }
    val activeModelPresets = remember(preset.modelId) {
        TinyAsrCatalog.PRESETS.filter { it.modelId == preset.modelId }
    }
    val statusesById = remember(modelStatuses) { modelStatuses.associateBy { it.spec.id } }

    val speechModels = remember(modelStatuses, preset.modelId) {
        modelStatuses.filter { AudioTreatment.forModel(it.spec.id) == null }
            .sortedBy { status ->
                when (status.spec.id) {
                    "en-ru-uk" -> 0
                    TinyAsrCatalog.GIGAAM_V4 -> 1
                    TinyAsrCatalog.GIGAAM -> 2
                    "fr-de" -> 3
                    else -> if (status.isInstalled) 4 else 5
                }
            }
    }
    val shownSpeech = remember(speechModels, search, strings, russian) {
        if (search.isBlank()) speechModels
        else speechModels.filter { status ->
            val q = search.trim()
            status.spec.matchesQuery(q, strings) ||
                speechMeta(status.spec, russian).subtitle.contains(q, ignoreCase = true)
        }
    }
    val recommendedSpeech = remember(shownSpeech) {
        shownSpeech.filter { it.spec.id == "en-ru-uk" || it.spec.id == TinyAsrCatalog.GIGAAM_V4 }
    }
    val fileOnlySpeech = remember(shownSpeech) {
        shownSpeech.filter { it.spec.id == TinyAsrCatalog.GIGAAM }
    }
    val otherSpeech = remember(shownSpeech) {
        shownSpeech.filter {
            it.spec.id != "en-ru-uk" && it.spec.id != TinyAsrCatalog.GIGAAM_V4 && it.spec.id != TinyAsrCatalog.GIGAAM
        }
    }
    val filterRows = remember(statusesById) {
        AudioTreatment.entries.mapNotNull { statusesById[it.modelId] }
    }

    GlassScaffold(topBar = {
        VantaTopBar(onBack = onBack, title = LocalExtraStrings.current.modelsShort) {
            if (isCheckingUpdates) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.padding(Spacing.sm).size(20.dp)
                )
            } else {
                VantaIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = if (russian) "Проверить обновления моделей" else "Check model updates",
                    onClick = {
                        haptics.tick()
                        onCheckUpdates()
                    }
                )
            }
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = padding.calculateTopPadding() + Spacing.sm,
                bottom = padding.calculateBottomPadding() + bottomDockClearance + Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // Segmented Switcher
            item(key = "category") {
                val trackShape = remember { RoundedCornerShape(Radius.pill) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(trackShape)
                        .background(colors.surfaceRecessed)
                        .border(0.75.dp, colors.borderStrong.copy(alpha = if (colors.isDark) 0.35f else 0.7f), trackShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModelSegmentTab(
                        label = if (russian) "Распознавание" else "Transcription",
                        selected = category == ModelCategory.SPEECH,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tick()
                            category = ModelCategory.SPEECH
                        }
                    )
                    ModelSegmentTab(
                        label = if (russian) "Фильтры" else "Audio filters",
                        selected = category == ModelCategory.FILTERS,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tick()
                            category = ModelCategory.FILTERS
                        }
                    )
                }
            }

            if (category == ModelCategory.SPEECH) {
                // Active Offline Model Summary Banner
                item(key = "active-hero") {
                    ActiveEngineBanner(
                        title = preset.label(strings),
                        subtitle = if (activeModelSpec.id == TinyAsrCatalog.GIGAAM_V4) {
                            if (russian) "Активный офлайн-движок · GigaAM v4 (макс. точность)" else "Active offline engine · GigaAM v4"
                        } else {
                            if (russian) "Активный офлайн-движок · TinyASR (быстрый)" else "Active offline engine · TinyASR"
                        },
                        canSwitchLanguage = activeModelPresets.size > 1,
                        actionLabel = if (russian) "Язык" else "Language",
                        onAction = {
                            haptics.tick()
                            languagePicker = activeModelSpec
                        }
                    )
                }

                item(key = "search-field") {
                    VantaSearchField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = if (russian) "Поиск языка или модели…" else "Search language or model…"
                    )
                }

                if (shownSpeech.isEmpty()) {
                    item(key = "no-models") {
                        Text(
                            if (modelStatuses.isEmpty()) strings.preparingModel else strings.emptySearchTitle,
                            color = colors.textSecondary,
                            style = VantaType.body,
                            modifier = Modifier.padding(vertical = Spacing.md, horizontal = Spacing.xxs)
                        )
                    }
                } else {
                    if (recommendedSpeech.isNotEmpty()) {
                        item(key = "hdr_rec") {
                            SectionHeader(if (russian) "Рекомендуемые" else "Recommended")
                        }
                        items(recommendedSpeech, key = { it.spec.id }) { status ->
                            SpeechModelCard(
                                status = status,
                                isActive = preset.modelId == status.spec.id,
                                activePresetLabel = preset.shortLabel,
                                russian = russian,
                                strings = strings,
                                onOpenDetails = {
                                    haptics.tick()
                                    details = status.spec
                                },
                                onSelectPreset = onSelectPreset,
                                onOpenLanguagePicker = { languagePicker = status.spec },
                                onDownload = onDownloadModel,
                                onPause = onPauseDownload,
                                onCancel = onCancelDownload,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = Motion.fastTween(),
                                    placementSpec = Motion.snappySpring(),
                                    fadeOutSpec = Motion.fastTween()
                                )
                            )
                        }
                    }

                    if (fileOnlySpeech.isNotEmpty()) {
                        item(key = "hdr_file") {
                            SectionHeader(if (russian) "Для повторной расшифровки файлов" else "For saved file re-transcription")
                        }
                        items(fileOnlySpeech, key = { it.spec.id }) { status ->
                            SpeechModelCard(
                                status = status,
                                isActive = false,
                                activePresetLabel = preset.shortLabel,
                                russian = russian,
                                strings = strings,
                                onOpenDetails = {
                                    haptics.tick()
                                    details = status.spec
                                },
                                onSelectPreset = onSelectPreset,
                                onOpenLanguagePicker = { languagePicker = status.spec },
                                onDownload = onDownloadModel,
                                onPause = onPauseDownload,
                                onCancel = onCancelDownload,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = Motion.fastTween(),
                                    placementSpec = Motion.snappySpring(),
                                    fadeOutSpec = Motion.fastTween()
                                )
                            )
                        }
                    }

                    if (otherSpeech.isNotEmpty()) {
                        item(key = "hdr_other") {
                            SectionHeader(if (russian) "Другие языковые пакеты" else "Other language packs")
                        }
                        items(otherSpeech, key = { it.spec.id }) { status ->
                            SpeechModelCard(
                                status = status,
                                isActive = preset.modelId == status.spec.id,
                                activePresetLabel = preset.shortLabel,
                                russian = russian,
                                strings = strings,
                                onOpenDetails = {
                                    haptics.tick()
                                    details = status.spec
                                },
                                onSelectPreset = onSelectPreset,
                                onOpenLanguagePicker = { languagePicker = status.spec },
                                onDownload = onDownloadModel,
                                onPause = onPauseDownload,
                                onCancel = onCancelDownload,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = Motion.fastTween(),
                                    placementSpec = Motion.snappySpring(),
                                    fadeOutSpec = Motion.fastTween()
                                )
                            )
                        }
                    }
                }
            } else {
                // Audio Filters Tab
                item(key = "rec-filter-banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(pressedScale = 0.985f)
                            .vantaSurfaceCard(colors, radius = Radius.lg, elevated = false)
                            .clickable {
                                haptics.tick()
                                showRecognitionFilter = true
                            }
                            .padding(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(Radius.sm))
                                .background(colors.accentSoft)
                                .border(0.6.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(Radius.sm)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (russian) "Шумоподавление при распознавании" else "Noise filter for transcription",
                                color = colors.textPrimary,
                                style = VantaType.rowLabel
                            )
                            Text(
                                text = recognitionFilter.title(russian),
                                color = colors.accent,
                                style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }

                item(key = "hdr_filters") {
                    SectionHeader(if (russian) "Очистка сохранённых записей" else "Saved recording cleanup")
                }

                item(key = "built-in") {
                    val guide = AudioTreatment.QUICK_CLEANUP.guide(russian)
                    AudioFilterCard(
                        title = guide.title,
                        engineLabel = "${guide.model} · ${if (russian) "Встроен" else "Built in"}",
                        description = guide.description,
                        isRecommended = false,
                        isReady = true,
                        sizeLabel = null,
                        transfer = null,
                        onCardClick = {},
                        onDownload = {},
                        onPause = {},
                        onCancel = {}
                    )
                }

                items(filterRows, key = { it.spec.id }) { status ->
                    val spec = status.spec
                    val treatment = AudioTreatment.forModel(spec.id)
                    val guide = treatment?.guide(russian) ?: return@items
                    val ready = spec.bundledInApk || status.isInstalled
                    val transfer = status.downloadProgress?.takeIf { it.phase != ModelDownloadPhase.IDLE }
                    AudioFilterCard(
                        title = guide.title,
                        engineLabel = guide.model,
                        description = guide.description,
                        isRecommended = treatment == AudioTreatment.DEEP_FILTER_3,
                        isReady = ready,
                        sizeLabel = formatStorageSize(spec.expectedTotalBytes),
                        transfer = transfer,
                        onCardClick = {
                            haptics.tick()
                            details = spec
                        },
                        onDownload = {
                            haptics.click()
                            onDownloadModel(spec.id)
                        },
                        onPause = { onPauseDownload(spec.id) },
                        onCancel = { onCancelDownload(spec.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = Motion.fastTween(),
                            placementSpec = Motion.snappySpring(),
                            fadeOutSpec = Motion.fastTween()
                        )
                    )
                }
            }
        }

        if (showRecognitionFilter) RecognitionFilterSheet(
            current = recognitionFilter,
            russian = russian,
            onChoose = { filter -> onSelectRecognitionFilter(filter); showRecognitionFilter = false },
            onDismiss = { showRecognitionFilter = false }
        )

        languagePicker?.let { spec ->
            VantaBottomSheet(
                onDismissRequest = { languagePicker = null },
                title = if (russian) "Язык распознавания" else "Transcription language",
                subtitle = spec.localizedTitle(strings)
            ) {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    TinyAsrCatalog.PRESETS.filter { it.modelId == spec.id }.forEach { choice ->
                        SheetOptionRow(
                            selected = choice.id == activePresetId,
                            title = choice.label(strings),
                            onClick = {
                                haptics.tick()
                                onSelectPreset(choice.id)
                                languagePicker = null
                            }
                        )
                    }
                }
            }
        }

        // Clean Model Details & Actions Sheet (replaces noisy 3-dot menus on every card)
        details?.let { spec ->
            val guide = AudioTreatment.forModel(spec.id)?.guide(russian)
            val status = statusesById[spec.id]
            val ready = spec.bundledInApk || status?.isInstalled == true
            val hasTransfer = status?.downloadProgress?.phase?.let { it != ModelDownloadPhase.IDLE } == true
            val meta = if (guide == null) speechMeta(spec, russian) else null
            val specsLine = listOfNotNull(
                guide?.model ?: (status?.installedFormat ?: spec.formatVersion),
                formatStorageSize(spec.expectedTotalBytes)
            ).joinToString(" · ")
            val usageHint = when {
                guide != null -> if (russian) "Откройте любую запись → кнопка «Фильтры» в плеере → «${guide.title}»."
                    else "Open a recording → tap Filters in the player → ${guide.title}."
                spec.id == TinyAsrCatalog.GIGAAM -> if (russian) "Откройте сохранённую запись → «Распознать заново» → GigaAM v3 INT8."
                    else "Open a saved recording → Retranscribe → GigaAM v3 INT8."
                else -> meta?.detailText.orEmpty()
            }

            VantaBottomSheet(
                onDismissRequest = { details = null },
                title = guide?.title ?: cleanModelTitle(spec, strings, russian),
                subtitle = specsLine,
                headerIcon = meta?.accentIcon ?: Icons.Rounded.GraphicEq
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = guide?.description ?: meta?.subtitle.orEmpty(),
                        color = colors.textPrimary,
                        style = VantaType.body
                    )
                    if (usageHint.isNotBlank()) {
                        Text(
                            text = usageHint,
                            color = colors.textSecondary,
                            style = VantaType.bodySmall
                        )
                    }
                    if (!ready && !hasTransfer) {
                        Spacer(Modifier.height(Spacing.xxs))
                        VantaPrimaryButton(
                            label = "${if (status?.isIncomplete == true) strings.modelResumeButton else strings.modelDownloadButton} · ${formatStorageSize(spec.expectedTotalBytes)}",
                            icon = Icons.Rounded.Download,
                            onClick = {
                                haptics.click()
                                details = null
                                onDownloadModel(spec.id)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val hasSecondary = (status?.updateAvailable == true && !hasTransfer) ||
                        (!spec.isOnnxModel && !hasTransfer) ||
                        (status?.isInstalled == true && !hasTransfer)
                    if (hasSecondary) {
                        Spacer(Modifier.height(Spacing.xxs))
                        HorizontalDivider(color = colors.border, thickness = 0.5.dp)
                        if (status?.updateAvailable == true && !hasTransfer) {
                            VantaSheetActionRow(
                                icon = Icons.Rounded.Refresh,
                                label = strings.modelUpdateButton,
                                tint = colors.accent,
                                iconBg = colors.accentSoft,
                                onClick = {
                                    details = null
                                    onDownloadModel(spec.id)
                                }
                            )
                        }
                        if (!spec.isOnnxModel && !hasTransfer) {
                            VantaSheetActionRow(
                                icon = Icons.Rounded.FileUpload,
                                label = strings.modelImportButton,
                                onClick = {
                                    details = null
                                    onImportModel(spec.id)
                                }
                            )
                        }
                        if (status?.isInstalled == true && !hasTransfer) {
                            VantaSheetActionRow(
                                icon = Icons.Rounded.DeleteOutline,
                                label = strings.modelDeleteButton,
                                isDestructive = true,
                                onClick = {
                                    details = null
                                    delete = spec
                                }
                            )
                        }
                    }
                }
            }
        }

        delete?.let { spec ->
            VantaDialog(
                onDismissRequest = { delete = null },
                title = strings.modelDeleteTitle,
                icon = Icons.Rounded.DeleteOutline,
                iconTint = colors.destructive,
                iconContainerColor = colors.destructiveSoft,
                message = strings.modelDeleteMessage,
                highlightText = cleanModelTitle(spec, strings, russian),
                confirmLabel = strings.modelDeleteButton,
                dismissLabel = strings.cancel,
                isDestructive = true,
                onConfirm = { onDeleteModel(spec.id); delete = null },
                onDismiss = { delete = null }
            )
        }
    }
}

@Composable
private fun ActiveEngineBanner(
    title: String,
    subtitle: String,
    canSwitchLanguage: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = LocalStenografColors.current
    val shape = remember { RoundedCornerShape(Radius.lg) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(0.9.dp, colors.accent.copy(alpha = 0.36f), shape)
            .padding(horizontal = Spacing.md, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(Radius.sm))
                .background(colors.accentSoft)
                .border(0.6.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(Radius.sm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Layers, contentDescription = null, tint = colors.accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = subtitle,
                color = colors.accent,
                style = VantaType.monoBadge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                color = colors.textPrimary,
                style = VantaType.cardTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (canSwitchLanguage) {
            val pillShape = remember { RoundedCornerShape(Radius.pill) }
            Row(
                modifier = Modifier
                    .pressScale(pressedScale = 0.94f)
                    .clip(pillShape)
                    .background(colors.accentSoft)
                    .border(0.6.dp, colors.accent.copy(alpha = 0.32f), pillShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = colors.accent,
                    style = VantaType.monoBadge
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SpeechModelCard(
    status: ModelInstallStatus,
    isActive: Boolean,
    activePresetLabel: String,
    russian: Boolean,
    strings: com.stenograf.app.i18n.AppStrings,
    onOpenDetails: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onDownload: (String) -> Unit,
    onPause: (String) -> Unit,
    onCancel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStenografColors.current
    val haptics = rememberVantaHaptics()
    val spec = status.spec
    val ready = spec.bundledInApk || status.isInstalled
    val fileOnly = spec.id == TinyAsrCatalog.GIGAAM
    val transfer = status.downloadProgress?.takeIf { it.phase != ModelDownloadPhase.IDLE }
    val meta = remember(spec.id, russian) { speechMeta(spec, russian) }
    val presets = remember(spec.id) { TinyAsrCatalog.PRESETS.filter { it.modelId == spec.id } }
    val title = remember(spec.id, strings, russian) { cleanModelTitle(spec, strings, russian) }
    val sizeText = remember(spec.expectedTotalBytes) { formatStorageSize(spec.expectedTotalBytes) }

    val cardShape = remember { RoundedCornerShape(Radius.lg) }
    val cardBorder by animateColorAsState(
        targetValue = if (isActive) colors.accent.copy(alpha = 0.50f) else colors.borderStrong.copy(alpha = if (colors.isDark) 0.36f else 0.75f),
        animationSpec = Motion.fastTween(),
        label = "model_card_border"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(pressedScale = 0.988f)
            .clip(cardShape)
            .background(colors.surface)
            .border(if (isActive) 1.dp else 0.75.dp, cardBorder, cardShape)
            .clickable(onClick = onOpenDetails)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = VantaType.cardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${meta.strengthTag} · $sizeText · ${meta.modeLabel}",
                    color = if (isActive) colors.accent else colors.textMuted,
                    style = VantaType.monoBadge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Single clean contextual action pill (zero 3-dot clutter)
            if (transfer == null) {
                val pillShape = remember { RoundedCornerShape(Radius.pill) }
                when {
                    !ready -> {
                        Row(
                            modifier = Modifier
                                .pressScale(pressedScale = 0.94f)
                                .clip(pillShape)
                                .background(colors.accent)
                                .clickable {
                                    haptics.click()
                                    onDownload(spec.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = colors.onAccent, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (status.isIncomplete) strings.modelResumeButton else strings.modelDownloadButton,
                                color = colors.onAccent,
                                style = VantaType.monoBadge
                            )
                        }
                    }
                    isActive -> {
                        Row(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(colors.successSoft)
                                .border(0.6.dp, colors.success.copy(alpha = 0.30f), pillShape)
                                .then(
                                    if (presets.size > 1) Modifier.clickable {
                                        haptics.tick()
                                        onOpenLanguagePicker()
                                    } else Modifier
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = colors.success, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (presets.size > 1) activePresetLabel else (if (russian) "Активна" else "Active"),
                                color = colors.success,
                                style = VantaType.monoBadge
                            )
                        }
                    }
                    fileOnly -> {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(colors.surfaceElevated)
                                .border(0.6.dp, colors.borderStrong.copy(alpha = 0.5f), pillShape)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (russian) "Готова" else "Ready",
                                color = colors.textSecondary,
                                style = VantaType.monoBadge
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .pressScale(pressedScale = 0.94f)
                                .clip(pillShape)
                                .background(colors.accentSoft)
                                .border(0.6.dp, colors.accent.copy(alpha = 0.30f), pillShape)
                                .clickable {
                                    haptics.tick()
                                    if (presets.size == 1) onSelectPreset(presets.single().id)
                                    else onOpenLanguagePicker()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (russian) "Выбрать" else "Select",
                                color = colors.accent,
                                style = VantaType.monoBadge
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = meta.subtitle,
            color = colors.textSecondary,
            style = VantaType.bodySmall
        )

        if (transfer != null) {
            ModelTransferControls(
                transfer = transfer,
                onResume = { onDownload(spec.id) },
                onPause = { onPause(spec.id) },
                onCancel = { onCancel(spec.id) }
            )
        }
    }
}

@Composable
private fun AudioFilterCard(
    title: String,
    engineLabel: String,
    description: String,
    isRecommended: Boolean,
    isReady: Boolean,
    sizeLabel: String?,
    transfer: ModelDownloadProgress?,
    onCardClick: () -> Unit,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStenografColors.current
    val pillShape = remember { RoundedCornerShape(Radius.pill) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(pressedScale = 0.988f)
            .vantaSurfaceCard(colors, radius = Radius.lg, elevated = false)
            .clickable(onClick = onCardClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = VantaType.cardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subMeta = listOfNotNull(
                    engineLabel,
                    if (isRecommended) (if (title.any { it in 'А'..'я' }) "Рекомендуется" else "Recommended") else null,
                    if (!isReady) sizeLabel else null
                ).joinToString(" · ")
                Text(
                    text = subMeta,
                    color = if (isRecommended) colors.accent else colors.textMuted,
                    style = VantaType.monoBadge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (transfer == null) {
                if (isReady) {
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(colors.successSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = colors.success, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (title.any { it in 'А'..'я' }) "Готов" else "Ready",
                            color = colors.success,
                            style = VantaType.monoBadge
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .pressScale(pressedScale = 0.94f)
                            .clip(pillShape)
                            .background(colors.accent)
                            .clickable(onClick = onDownload)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = colors.onAccent, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (title.any { it in 'А'..'я' }) "Скачать" else "Download",
                            color = colors.onAccent,
                            style = VantaType.monoBadge
                        )
                    }
                }
            }
        }
        Text(
            text = description,
            color = colors.textSecondary,
            style = VantaType.bodySmall
        )
        if (transfer != null) {
            ModelTransferControls(
                transfer = transfer,
                onResume = onDownload,
                onPause = onPause,
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun ModelSegmentTab(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = LocalStenografColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.surfaceElevated else Color.Transparent,
        animationSpec = Motion.fastTween(),
        label = "seg_tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = Motion.fastTween(),
        label = "seg_tab_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.borderStrong.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = Motion.fastTween(),
        label = "seg_tab_border"
    )
    val shape = remember { RoundedCornerShape(Radius.pill) }
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .pressScale(pressedScale = 0.96f)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            style = VantaType.rowLabel.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ModelTransferControls(
    transfer: ModelDownloadProgress, onResume: () -> Unit, onPause: () -> Unit, onCancel: () -> Unit
) {
    val strings = LocalStrings.current
    val colors = LocalStenografColors.current
    val verifying = transfer.phase == ModelDownloadPhase.VERIFYING
    val canPause = transfer.phase == ModelDownloadPhase.DOWNLOADING
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        VantaLinearProgressTrack(progress = transfer.fraction.takeUnless { verifying || transfer.totalBytes <= 0L })
        Text(
            if (verifying) strings.modelVerifyingLabel
            else "${formatStorageSize(transfer.downloadedBytes)} / ${formatStorageSize(transfer.totalBytes)}",
            color = colors.textSecondary, style = VantaType.monoMetric
        )
        transfer.errorMessage?.takeIf { it.isNotBlank() }?.let { message ->
            Text(message, color = colors.destructive, style = VantaType.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (!verifying) VantaTonalButton(
                label = when {
                    canPause -> strings.modelPauseButton
                    transfer.phase == ModelDownloadPhase.ERROR -> strings.retry
                    else -> strings.modelResumeButton
                },
                onClick = if (canPause) onPause else onResume
            )
            VantaIconButton(icon = Icons.Rounded.Close, contentDescription = strings.cancel, onClick = onCancel)
        }
    }
}

private fun cleanModelTitle(spec: TinyAsrModelSpec, strings: com.stenograf.app.i18n.AppStrings, russian: Boolean): String = when (spec.id) {
    "en-ru-uk" -> if (russian) "TinyASR · Русский / EN / UK" else "TinyASR · RU / EN / UK"
    TinyAsrCatalog.GIGAAM_V4 -> if (russian) "GigaAM v4 · Русский + EN" else "GigaAM v4 · RU + EN"
    TinyAsrCatalog.GIGAAM -> "GigaAM v3 INT8"
    else -> spec.localizedTitle(strings)
}

private fun speechMeta(spec: TinyAsrModelSpec, russian: Boolean): ModelCardMeta = when (spec.id) {
    "en-ru-uk" -> ModelCardMeta(
        subtitle = if (russian) "Оптимальна на каждый день: мгновенные субтитры в реальном времени без нагрева и нагрузки на батарею."
        else "Best everyday choice: instant live subtitles with minimal CPU and battery usage.",
        strengthTag = if (russian) "Быстрая · Встроена" else "Fast · Built in",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Поддерживает русский, английский и украинский языки. Работает сразу после установки."
        else "Supports Russian, English and Ukrainian out of the box.",
        accentIcon = Icons.Rounded.Bolt
    )
    TinyAsrCatalog.GIGAAM_V4 -> ModelCardMeta(
        subtitle = if (russian) "Флагманская точность на сложной русской и смешанной RU+EN речи, терминах и лекциях."
        else "Flagship accuracy for Russian and mixed RU+EN speech, lectures and terminology.",
        strengthTag = if (russian) "Макс. точность" else "Best accuracy",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Крупная нейросеть RNN-T: заметно точнее на быстрой речи, требует больше памяти и места."
        else "Large RNN-T model: higher accuracy on fast or technical speech, uses more storage.",
        accentIcon = Icons.Rounded.AutoAwesome
    )
    TinyAsrCatalog.GIGAAM -> ModelCardMeta(
        subtitle = if (russian) "Альтернативный офлайн-движок для перерасшифровки уже сохранённых русских записей."
        else "Alternative offline engine for re-transcribing already saved Russian recordings.",
        strengthTag = if (russian) "Только русский" else "Russian only",
        modeLabel = if (russian) "Только файлы" else "Files only",
        detailText = if (russian) "Используется на экране готовой записи через «Распознать заново»."
        else "Available inside any saved recording via Retranscribe.",
        accentIcon = Icons.Rounded.Layers
    )
    "fr-de" -> ModelCardMeta(
        subtitle = if (russian) "Компактная офлайн-модель для французской и немецкой речи." else "Compact offline pack for French and German speech.",
        strengthTag = if (russian) "Встроена" else "Built in",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Готова к работе без скачивания." else "Ready to use without downloading.",
        accentIcon = Icons.Rounded.Bolt
    )
    "en-es-it-pt" -> ModelCardMeta(
        subtitle = if (russian) "Романские языки и английский в одном лёгком пакете: ES, IT, PT, EN." else "Spanish, Italian, Portuguese and English in one compact pack.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "После скачивания выберите нужную пару языков." else "Choose your preferred language pair after download.",
        accentIcon = Icons.Rounded.Layers
    )
    "zh" -> ModelCardMeta(
        subtitle = if (russian) "Китайская речь с переключением между упрощённым и традиционным письмом." else "Chinese speech with Simplified or Traditional script output.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Поддерживает 简体中文 и 繁體中文." else "Supports Simplified and Traditional Chinese.",
        accentIcon = Icons.Rounded.Layers
    )
    "ar" -> ModelCardMeta(
        subtitle = if (russian) "Литературный арабский и основные разговорные диалекты." else "Modern Standard Arabic and major spoken dialects.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Охватывает египетский, левантийский, заливный и магрибский диалекты." else "Covers Egyptian, Levantine, Gulf and Maghrebi dialects.",
        accentIcon = Icons.Rounded.Layers
    )
    "uz" -> ModelCardMeta(
        subtitle = if (russian) "Узбекская речь с выводом на латинице или кириллице." else "Uzbek speech in Latin or Cyrillic script.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Доступен выбор алфавита после скачивания." else "Script choice available after download.",
        accentIcon = Icons.Rounded.Layers
    )
    "en-fa" -> ModelCardMeta(
        subtitle = if (russian) "Персидская речь, включая смешанные фразы с английским." else "Persian speech including mixed English phrases.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Подходит для лекций и заметок на фарси." else "Suited for Persian lectures and notes.",
        accentIcon = Icons.Rounded.Layers
    )
    "en-km" -> ModelCardMeta(
        subtitle = if (russian) "Кхмерская речь с поддержкой английских терминов." else "Khmer speech with English terminology support.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Работает полностью офлайн." else "Works completely offline.",
        accentIcon = Icons.Rounded.Layers
    )
    "id-ms" -> ModelCardMeta(
        subtitle = if (russian) "Индонезийская и малайская речь в одном пакете." else "Indonesian and Malay speech in a single pack.",
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = if (russian) "Работает полностью офлайн." else "Works completely offline.",
        accentIcon = Icons.Rounded.Layers
    )
    else -> ModelCardMeta(
        subtitle = spec.languages.joinToString(" · ", transform = TinyAsrCatalog::languageNativeName),
        strengthTag = "TinyASR",
        modeLabel = if (russian) "Эфир + файлы" else "Live + files",
        detailText = spec.formatVersion,
        accentIcon = Icons.Rounded.Layers
    )
}
