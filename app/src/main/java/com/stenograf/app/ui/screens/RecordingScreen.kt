package com.stenograf.app.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.stenograf.app.asr.AsrTextFormatter
import com.stenograf.app.asr.ModelManager
import com.stenograf.app.asr.TinyAsrCatalog
import com.stenograf.app.asr.TranscriptReviewModel
import com.stenograf.app.asr.TranscriptWord
import com.stenograf.app.data.model.ParagraphEntity
import com.stenograf.app.i18n.AppLocaleManager
import com.stenograf.app.i18n.LocalExtraStrings
import com.stenograf.app.i18n.LocalStrings
import com.stenograf.app.service.LiveRecordingUiState
import com.stenograf.app.service.ReTranscribeWorker.AudioReview
import com.stenograf.app.ui.components.AnimatedRecordingDot
import com.stenograf.app.ui.components.LiveWaveformView
import com.stenograf.app.ui.components.SpeakerPill
import com.stenograf.app.ui.components.StatusPill
import com.stenograf.app.ui.components.VantaIconButton
import com.stenograf.app.ui.components.VantaLinearProgressTrack
import com.stenograf.app.ui.components.VantaScaffold
import com.stenograf.app.ui.components.VantaTonalButton
import com.stenograf.app.ui.components.rememberLiveTextReveal
import com.stenograf.app.ui.components.vantaPanel
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Motion
import com.stenograf.app.ui.theme.Radius
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import com.stenograf.app.ui.theme.pressScale
import com.stenograf.app.ui.theme.rememberVantaHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecordingScreen(
    state: LiveRecordingUiState,
    hasCloudKey: Boolean,
    reviewModelId: String,
    onSelectReviewModel: (TranscriptReviewModel) -> Unit,
    onSetLiveAiEnabled: (Boolean, TranscriptReviewModel) -> Unit,
    onOpenGroqSettings: () -> Unit,
    onRecognizeBlock: suspend (ParagraphEntity, TranscriptReviewModel?, Boolean, String?, String, String, String, (Float) -> Unit) -> AudioReview,
    onApplyBlock: suspend (ParagraphEntity, String, List<TranscriptWord>?) -> Boolean,
    waveform: Flow<List<Float>>,
    showTimestamps: Boolean,
    keepScreenOn: Boolean,
    readerSerif: Boolean,
    readerFontSizeTier: Int,
    modelManager: ModelManager,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onAddBookmark: (String?) -> Unit,
    onCycleFontSize: () -> Unit,
    onSwitchLanguagePreset: (String) -> Unit,
    onOpenModelManager: () -> Unit
) {
    val colors = LocalStenografColors.current
    val s = LocalStrings.current
    val extra = LocalExtraStrings.current
    val view = LocalView.current
    val haptics = rememberVantaHaptics()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var fullScreen by rememberSaveable { mutableStateOf(false) }
    var teleprompterHudVisible by remember { mutableStateOf(true) }
    var autoFollow by remember { mutableStateOf(true) }
    val activeLang by AppLocaleManager.currentLanguage.collectAsState()
    val russian = activeLang.code == "ru"
    var reviewBlock by remember { mutableStateOf<ParagraphEntity?>(null) }
    var confirmLiveAi by remember { mutableStateOf(false) }
    var liveAiModel by rememberSaveable { mutableStateOf(TranscriptReviewModel.Fast) }
    var showLangSheet by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkNote by remember { mutableStateOf("") }
    var missingModelIdPrompt by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(fullScreen, teleprompterHudVisible) {
        if (fullScreen && teleprompterHudVisible) {
            delay(3500L)
            teleprompterHudVisible = false
        }
    }

    DisposableEffect(keepScreenOn) {
        val window = (view.context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    BackHandler(enabled = fullScreen) { fullScreen = false }
    DisposableEffect(view, fullScreen) {
        val window = (view.context as? Activity)?.window
        if (!fullScreen || window == null) {
            onDispose {}
        } else {
            val controller = WindowCompat.getInsetsController(window, view)
            val systemBars = WindowInsetsCompat.Type.systemBars()
            val previousBehavior = controller.systemBarsBehavior
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(systemBars)
            onDispose {
                controller.show(systemBars)
                controller.systemBarsBehavior = previousBehavior
            }
        }
    }

    val transcriptStyle = remember(readerSerif, readerFontSizeTier, fullScreen) {
        VantaType.transcriptStyle(
            serif = readerSerif,
            sizeTier = readerFontSizeTier,
            teleprompter = fullScreen
        )
    }

    val isDragging by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragging) {
        if (isDragging) autoFollow = false
    }
    LaunchedEffect(autoFollow) {
        if (!autoFollow) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()
            if (last != null && last.index == layout.totalItemsCount - 1) {
                (last.offset + last.size + layout.afterContentPadding - layout.viewportEndOffset).coerceAtLeast(0)
            } else if (layout.totalItemsCount > 0) {
                Int.MAX_VALUE
            } else {
                0
            }
        }.collect { overflow ->
            if (overflow > 0 && !isDragging) {
                val last = listState.layoutInfo.totalItemsCount - 1
                if (overflow == Int.MAX_VALUE && last >= 0) {
                    listState.scrollToItem(last)
                } else if (overflow != Int.MAX_VALUE) {
                    listState.animateScrollBy(overflow.toFloat(), Motion.fastTween())
                }
            }
        }
    }

    val activePreset = TinyAsrCatalog.findPreset(state.languagePresetId)
    val draftWords = remember(state.pendingSpeakerWords, state.openWords) {
        state.pendingSpeakerWords + state.openWords
    }
    val bookmarkCount = state.pendingCloudMarks + remember(state.committedParagraphs) {
        state.committedParagraphs.count { it.isBookmark }
    }
    val canControl = state.isActive && !state.isFinishing
    val suspended = state.isPaused || state.waitingForMic
    val liveLabel = when {
        state.isFinishing -> s.notifSaving
        state.isPaused -> s.recordingPaused
        state.waitingForMic -> if (russian) "Нет звука" else "Waiting for audio"
        !state.isActive -> if (state.asrError != null) s.micAccessFailed else s.preparingModel
        else -> s.activeRecordingBanner
    }
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    val narrow = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 360

    VantaScaffold(
        bottomBar = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Floating scroll-to-live pill
                AnimatedVisibility(
                    visible = !autoFollow,
                    enter = fadeIn(Motion.fastTween()),
                    exit = fadeOut(Motion.fastTween()),
                    modifier = Modifier.padding(bottom = Spacing.xxs)
                ) {
                    Row(
                        modifier = Modifier
                            .pressScale(pressedScale = 0.95f)
                            .vantaPanel()
                            .clickable {
                                haptics.tick()
                                autoFollow = true
                                scope.launch {
                                    val last = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(last)
                                }
                            }
                            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            text = s.jumpToLiveText,
                            color = colors.textPrimary,
                            style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }
                if (!fullScreen) {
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
                                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                        // Secondary controls stay separate from the transport buttons.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .pressScale(pressedScale = 0.97f)
                                        .clip(RoundedCornerShape(Radius.md))
                                        .background(colors.surfaceHighlight.copy(alpha = 0.55f))
                                        .clickable(enabled = !state.isGroqEngine && canControl) {
                                            haptics.tick()
                                            showLangSheet = true
                                        }
                                        .padding(horizontal = Spacing.md, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(Spacing.xs))
                                    Text(
                                        text = when {
                                            state.isGroqEngine -> "Groq · ${state.groqModelId}"
                                            state.modelId == TinyAsrCatalog.GIGAAM_V4 -> "GigaAM v4 · ${state.activeLanguage.uppercase()}"
                                            else -> "TinyASR · ${state.activeLanguage.uppercase()}"
                                        },
                                        color = colors.textPrimary,
                                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!state.isGroqEngine) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                            // Split Bookmark control: 1-tap instant bookmark + quick edit note icon
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(Radius.md))
                                    .background(colors.surfaceHighlight.copy(alpha = 0.55f)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .pressScale(pressedScale = 0.95f)
                                        .combinedClickable(
                                            enabled = canControl,
                                            onClick = {
                                                haptics.tick()
                                                onAddBookmark(null)
                                            },
                                            onLongClick = {
                                                haptics.heavy()
                                                bookmarkNote = ""
                                                showBookmarkDialog = true
                                            }
                                        )
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = if (narrow) s.bookmarkButton else null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (!narrow) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = s.bookmarkButton,
                                            color = colors.textPrimary,
                                            style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.75.dp)
                                        .height(18.dp)
                                        .background(colors.borderStrong)
                                )
                                Box(
                                    modifier = Modifier
                                        .pressScale(enabled = canControl, pressedScale = 0.94f)
                                        .clickable(enabled = canControl) {
                                            haptics.tick()
                                            bookmarkNote = ""
                                            showBookmarkDialog = true
                                        }
                                        .size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = extra.editNoteAction,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        val transportBg by animateColorAsState(
                            if (state.isPaused) colors.accent else colors.surfaceHighlight,
                            Motion.mediumTween(), label = "transportBackground")
                        val transportFg by animateColorAsState(
                            if (state.isPaused) colors.onAccent else colors.textPrimary,
                            Motion.mediumTween(), label = "transportForeground")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    haptics.click()
                                    if (state.isPaused) onResume() else onPause()
                                },
                                enabled = canControl,
                                shape = RoundedCornerShape(Radius.md),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = transportBg,
                                    contentColor = transportFg,
                                    disabledContainerColor = colors.surfaceRecessed,
                                    disabledContentColor = colors.textMuted
                                ),
                                contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.sm),
                                modifier = Modifier
                                    .weight(1.05f)
                                    .heightIn(min = 54.dp)
                                    .pressScale(enabled = canControl, pressedScale = 0.97f)
                            ) {
                                AnimatedContent(
                                    targetState = state.isPaused,
                                    transitionSpec = {
                                        (fadeIn(Motion.fastTween()) + scaleIn(Motion.tactileSpring(), initialScale = 0.96f)) togetherWith
                                            (fadeOut(Motion.fastTween()) + scaleOut(Motion.fastTween(), targetScale = 0.96f))
                                    },
                                    label = "pause_resume_content"
                                ) { paused ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (paused) s.resumeButton else s.pauseButton,
                                            style = (if (narrow) VantaType.bodySmall else VantaType.rowLabel).copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onStop()
                                },
                                enabled = (canControl || state.isStarting) && !state.isFinishing,
                                shape = RoundedCornerShape(Radius.md),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.liveRed,
                                    contentColor = colors.onDestructive,
                                    disabledContainerColor = colors.surfaceHighlight,
                                    disabledContentColor = colors.textMuted
                                ),
                                contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.sm),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .pressScale(enabled = (canControl || state.isStarting) && !state.isFinishing, pressedScale = 0.97f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isFinishing) s.notifSaving else s.stopButton,
                                    style = (if (narrow) VantaType.bodySmall else VantaType.rowLabel).copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        }
                    }
                } else {
                    // Fullscreen Teleprompter Auto-hiding Floating HUD
                    AnimatedVisibility(
                        visible = teleprompterHudVisible,
                        enter = slideInVertically(Motion.mediumTween()) { it / 2 } + fadeIn(Motion.fastTween()),
                        exit = slideOutVertically(Motion.fastTween()) { it / 2 } + fadeOut(Motion.fastTween()),
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = Spacing.lg)
                    ) {
                        Row(
                            modifier = Modifier
                                .vantaPanel()
                                .padding(horizontal = Spacing.sm, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            VantaIconButton(
                                enabled = canControl,
                                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (state.isPaused) s.resumeButton else s.pauseButton,
                                tint = if (state.isPaused) colors.accent else colors.textPrimary,
                                containerColor = colors.surface,
                                size = 42.dp,
                                onClick = {
                                    haptics.click()
                                    if (state.isPaused) onResume() else onPause()
                                }
                            )
                            VantaIconButton(
                                enabled = canControl,
                                icon = Icons.Rounded.BookmarkAdd,
                                contentDescription = s.bookmarkButton,
                                tint = colors.warning,
                                containerColor = colors.warningSoft,
                                size = 42.dp,
                                onClick = {
                                    haptics.tick()
                                    onAddBookmark(null)
                                }
                            )
                            VantaIconButton(
                                icon = Icons.Rounded.FormatSize,
                                contentDescription = extra.fontStyleLabel,
                                tint = colors.textSecondary,
                                containerColor = colors.surface,
                                size = 42.dp,
                                onClick = {
                                    haptics.tick()
                                    onCycleFontSize()
                                }
                            )
                            VantaIconButton(
                                icon = Icons.Rounded.FullscreenExit,
                                contentDescription = s.exitFullScreenTranscript,
                                tint = colors.textPrimary,
                                containerColor = colors.surface,
                                size = 42.dp,
                                onClick = { fullScreen = false }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (fullScreen) {
                        Modifier.windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                        )
                    } else {
                        Modifier.statusBarsPadding()
                    }
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Area
                if (fullScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        AnimatedRecordingDot(isPaused = suspended || !canControl)
                        Text(
                            text = AsrTextFormatter.formatDurationMs(state.durationMs),
                            color = colors.textPrimary,
                            style = VantaType.monoMetric
                        )
                        if (bookmarkCount > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.warningSoft)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Bookmark, null, tint = colors.warning, modifier = Modifier.size(11.dp))
                                Text(bookmarkCount.toString(), color = colors.warning, style = VantaType.monoBadge)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        VantaIconButton(
                            icon = Icons.Rounded.FullscreenExit,
                            contentDescription = s.exitFullScreenTranscript,
                            tint = colors.textPrimary,
                            onClick = { fullScreen = false }
                        )
                    }
                    HorizontalDivider(color = colors.border, thickness = 0.75.dp)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg)
                            .padding(top = Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        // Capture session and full-screen controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            VantaIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.back,
                                tint = colors.textPrimary,
                                onClick = onBack
                            )

                            val queueWarning = state.isGroqEngine && !state.isFinishing &&
                                (state.isGroqRetrying || state.backlogSeconds >= 24f)
                            var showLocalQueue by remember(state.recordingId) { mutableStateOf(false) }
                            val monitorLocalQueue = state.isActive && !state.isGroqEngine &&
                                !state.isPaused && !state.isFinishing
                            val localQueuePending = state.backlogSeconds >= (if (showLocalQueue) 1.5f else 3f)
                            LaunchedEffect(monitorLocalQueue, localQueuePending) {
                                if (!monitorLocalQueue) {
                                    showLocalQueue = false
                                } else if (showLocalQueue != localQueuePending) {
                                    delay(2_000L)
                                    showLocalQueue = localQueuePending
                                }
                            }
                            val backlog = AsrTextFormatter.formatDurationMs((state.backlogSeconds * 1000).toLong())
                            val statusText = when {
                                state.isFinishing -> s.notifSaving
                                state.isGroqRetrying -> "${s.groqRetryStatus} · $backlog"
                                queueWarning -> "${s.groqCatchUpStatus} · $backlog"
                                else -> state.asrStatusText.ifBlank { s.preparingModel }
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .pressScale(pressedScale = 0.97f)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(
                                        when {
                                            state.isFinishing -> colors.accentSoft
                                            queueWarning -> colors.warningSoft
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable(enabled = !state.isGroqEngine && !state.isFinishing) {
                                        haptics.tick()
                                        showLangSheet = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = statusText,
                                        color = when {
                                            state.isFinishing -> colors.accent
                                            queueWarning -> colors.warning
                                            else -> colors.textSecondary
                                        },
                                        style = VantaType.monoMetric,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (monitorLocalQueue && showLocalQueue) {
                                        Text(
                                            text = "${s.queueLabel} · $backlog",
                                            color = colors.warning,
                                            style = VantaType.monoBadge,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (bookmarkCount > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .background(colors.warningSoft)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Bookmark, null, tint = colors.warning, modifier = Modifier.size(12.dp))
                                    Text(bookmarkCount.toString(), color = colors.warning, style = VantaType.monoBadge)
                                }
                            }

                            VantaIconButton(
                                icon = Icons.Rounded.Fullscreen,
                                contentDescription = s.expandLiveTranscript,
                                tint = colors.textPrimary,
                                onClick = {
                                    haptics.tick()
                                    teleprompterHudVisible = true
                                    fullScreen = true
                                }
                            )
                        }

                        val clock = AsrTextFormatter.formatDurationMs(state.durationMs)
                        val statusColor by animateColorAsState(
                            when {
                                !canControl -> colors.textSecondary
                                suspended -> colors.warning
                                else -> colors.liveRed
                            }, Motion.mediumTween(), label = "recordingState"
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.lg))
                                .background(colors.surface)
                                .border(0.75.dp, colors.border, RoundedCornerShape(Radius.lg))
                                .padding(horizontal = Spacing.lg, vertical = if (compactHeight) 6.dp else 14.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 2.dp else Spacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Text(
                                    text = clock,
                                    color = colors.textPrimary,
                                    style = when {
                                        compactHeight -> VantaType.docTitle
                                        narrow || clock.length > 7 -> VantaType.heroTimer.copy(
                                            fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = (-0.7).sp
                                        )
                                        else -> VantaType.heroTimer
                                    },
                                    maxLines = 1
                                )
                                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(Radius.md))
                                            .background(statusColor.copy(alpha = 0.10f))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (canControl && !narrow) AnimatedRecordingDot(isPaused = suspended)
                                        Text(
                                            text = liveLabel, color = statusColor,
                                            style = if (narrow) VantaType.monoBadge else VantaType.sectionLabel,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            LiveWaveformView(
                                waveform = waveform, isActive = state.isActive,
                                isPaused = suspended || state.isFinishing,
                                modifier = Modifier.height(if (compactHeight) 26.dp else 60.dp)
                            )
                        }

                        // Single clean warning notice
                        AnimatedVisibility(
                            visible = !state.statusNotice.isNullOrBlank() && state.statusNotice != s.pausedPrompt,
                            enter = expandVertically(Motion.mediumTween()) + fadeIn(Motion.mediumTween()),
                            exit = shrinkVertically(Motion.fastTween()) + fadeOut(Motion.fastTween())
                        ) {
                            state.statusNotice?.let { notice ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(Radius.sm))
                                        .background(colors.warningSoft)
                                        .border(0.75.dp, colors.warning.copy(alpha = 0.3f), RoundedCornerShape(Radius.sm))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.warning)
                                    )
                                    Spacer(Modifier.width(Spacing.sm))
                                    Text(
                                        text = notice,
                                        color = colors.warning,
                                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Single clean error notice (never duplicated)
                        AnimatedVisibility(
                            visible = !state.asrError.isNullOrBlank(),
                            enter = expandVertically(Motion.mediumTween()) + fadeIn(Motion.mediumTween()),
                            exit = shrinkVertically(Motion.fastTween()) + fadeOut(Motion.fastTween())
                        ) {
                            state.asrError?.let { err ->
                                val noticeColor = if (state.isGroqRetrying) colors.warning else colors.destructive
                                val background = if (state.isGroqRetrying) colors.warningSoft else colors.destructiveSoft
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(Radius.sm))
                                        .background(background)
                                        .border(0.75.dp, noticeColor.copy(alpha = 0.35f), RoundedCornerShape(Radius.sm))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (state.isGroqRetrying) "$err\n${s.groqRetryBody}" else err,
                                        color = noticeColor,
                                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Pinned studio live controls strip (stays accessible, never scrolls away into subtitles)
                        if (state.isActive && !state.isFinishing) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = when {
                                        state.liveAiWorking -> if (russian) "ИИ проверяет…" else "AI reviewing…"
                                        state.liveAiEnabled -> if (russian) "Live AI · Вкл" else "Live AI · On"
                                        else -> "Live AI"
                                    },
                                    dotColor = when {
                                        state.liveAiWorking -> colors.warning
                                        state.liveAiEnabled -> colors.success
                                        else -> null
                                    },
                                    containerColor = if (state.liveAiEnabled) colors.accentSoft else colors.surface,
                                    contentColor = if (state.liveAiEnabled) colors.accent else colors.textSecondary,
                                    onClick = {
                                        haptics.tick()
                                        if (state.liveAiEnabled) onSetLiveAiEnabled(false, liveAiModel)
                                        else if (hasCloudKey) confirmLiveAi = true
                                        else onOpenGroqSettings()
                                    }
                                )
                                if (!state.isGroqEngine && state.languagePresetId != "ru_only") {
                                    StatusPill(
                                        label = if (russian) "Только RU" else "RU only",
                                        containerColor = colors.surface,
                                        contentColor = colors.textSecondary,
                                        onClick = {
                                            haptics.tick()
                                            onSwitchLanguagePreset("ru_only")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live transcript feed
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (fullScreen) {
                                Modifier.clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    teleprompterHudVisible = !teleprompterHudVisible
                                }
                            } else Modifier
                        ),
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.lg,
                        bottom = innerPadding.calculateBottomPadding() + Spacing.xxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (fullScreen) Spacing.xl else Spacing.lg)
                ) {
                    if (state.committedParagraphs.isEmpty() && draftWords.isEmpty() && state.tailWords.isEmpty()) {
                        item(key = "live_empty_cue") {
                            val failedToStart = !state.isActive && !state.isFinishing && state.recordingId == 0L && !state.asrError.isNullOrBlank()
                            val isLoading = !failedToStart && (state.asrStatusText == s.loadingModelProgress || state.asrStatusText.isBlank())
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                if (failedToStart) {
                                    Text(
                                        text = state.asrError.orEmpty(),
                                        color = colors.destructive,
                                        style = VantaType.body
                                    )
                                    VantaTonalButton(label = s.back, onClick = onBack)
                                } else {
                                    if (suspended || state.isFinishing) {
                                        Text(text = if (state.isPaused) s.pausedPrompt else liveLabel,
                                            color = colors.textSecondary, style = VantaType.body)
                                    } else if (isLoading) {
                                        VantaLinearProgressTrack(progress = null, modifier = Modifier.width(120.dp))
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            AnimatedRecordingDot(isPaused = suspended || !canControl)
                                            Text(
                                                text = if (state.isPaused) s.pausedPrompt else extra.listeningPrompt,
                                                color = if (state.isPaused) colors.warning else colors.accent,
                                                style = VantaType.monoMetric
                                            )
                                        }
                                    }
                                    if (!suspended && !state.isFinishing) Text(
                                        text = when {
                                            isLoading -> s.loadingModelProgress
                                            state.isPaused -> s.pausedPrompt
                                            else -> s.speakPrompt
                                        },
                                        color = colors.textMuted,
                                        style = transcriptStyle
                                    )
                                }
                            }
                        }
                    }

                    val hasLiveDraft = draftWords.isNotEmpty() || state.tailWords.isNotEmpty()
                    items(state.committedParagraphs, key = { "${it.orderIndex}_${it.id}" }) { para ->
                        val isLatestCommitted = para.id == state.committedParagraphs.lastOrNull()?.id
                        val canReview = !fullScreen && !state.isFinishing && !isLatestCommitted && para.endSec > para.startSec
                        val historyDim = if (fullScreen && (hasLiveDraft || !isLatestCommitted)) 0.60f else 1f
                        Column(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = Motion.mediumTween(),
                                    fadeOutSpec = null,
                                    placementSpec = null
                                )
                                .fillMaxWidth()
                                .graphicsLayer { alpha = historyDim }
                                .clip(RoundedCornerShape(Radius.md))
                                .then(
                                    if (canReview) Modifier.clickable(
                                        onClickLabel = if (russian) "Распознать блок заново" else "Recognize block again"
                                    ) { haptics.tick(); reviewBlock = para } else Modifier
                                )
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (para.isBookmark) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        tint = colors.warning,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = para.bookmarkLabel ?: s.bookmarkDefaultLabel,
                                        color = colors.warning,
                                        style = VantaType.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = colors.warning.copy(alpha = 0.28f),
                                        thickness = 0.75.dp
                                    )
                                }
                            }
                            val speakerLabel = para.speaker ?: s.unclearSpeaker.takeIf { state.speakerDiarization }
                            if (showTimestamps || speakerLabel != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                                ) {
                                    if (speakerLabel != null) {
                                        SpeakerPill(speakerKey = para.speaker, label = speakerLabel)
                                    }
                                    if (showTimestamps) {
                                        Text(
                                            text = AsrTextFormatter.formatTimestampSec(para.startSec),
                                            color = colors.textMuted,
                                            style = VantaType.monoMetric
                                        )
                                    }
                                }
                            }
                            Text(
                                text = rememberLiveTextReveal(AnnotatedString(para.text), colors.textPrimary),
                                color = colors.textPrimary,
                                style = transcriptStyle
                            )
                        }
                    }

                    if (hasLiveDraft) {
                        item(key = "live_draft") {
                            val liveAnnotated = remember(draftWords, state.tailWords, colors) {
                                buildAnnotatedString {
                                    if (draftWords.isNotEmpty()) {
                                        withStyle(SpanStyle(color = colors.textPrimary)) {
                                            append(AsrTextFormatter.joinWords(draftWords))
                                        }
                                    }
                                    if (state.tailWords.isNotEmpty()) {
                                        if (draftWords.isNotEmpty() && AsrTextFormatter.needsSpaceBefore(state.tailWords.first())) {
                                            append(" ")
                                        }
                                        withStyle(SpanStyle(color = colors.textSecondary)) {
                                            append(AsrTextFormatter.joinWords(state.tailWords))
                                        }
                                    }
                                }
                            }
                            val revealed = rememberLiveTextReveal(liveAnnotated, colors.textPrimary, animateInitial = true)
                            val accentBarColor = if (state.isPaused) colors.warning else colors.accent
                            val captionShape = remember { RoundedCornerShape(Radius.md) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(captionShape)
                                    .background(colors.surface.copy(alpha = if (fullScreen) 0.55f else 0.80f))
                                    .border(0.75.dp, accentBarColor.copy(alpha = 0.24f), captionShape)
                                    .drawBehind {
                                        val barW = 2.75.dp.toPx()
                                        drawRoundRect(
                                            color = accentBarColor,
                                            topLeft = Offset(0f, 8.dp.toPx()),
                                            size = Size(barW, (size.height - 16.dp.toPx()).coerceAtLeast(0f)),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }
                                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accentBarColor)
                                    )
                                    Text(
                                        text = if (suspended || !canControl) liveLabel else (if (russian) "В эфире" else "Live"),
                                        color = accentBarColor,
                                        style = VantaType.monoBadge
                                    )
                                }
                                Text(
                                    text = if (suspended || state.isFinishing) revealed else buildAnnotatedString {
                                        append(revealed)
                                        appendInlineContent("live_cursor", alternateText = "​")
                                    },
                                    inlineContent = liveCursorContent,
                                    style = transcriptStyle
                                )
                            }
                        }
                    }
                }
            }

        }

        LiveRecordingModals(
            confirmLiveAi = confirmLiveAi,
            liveAiModel = liveAiModel,
            onSelectLiveAiModel = { liveAiModel = it },
            onDismissConfirmLiveAi = { confirmLiveAi = false },
            onEnableLiveAi = { model -> onSetLiveAiEnabled(true, model) },
            reviewBlock = reviewBlock,
            onDismissReviewBlock = { reviewBlock = null },
            state = state,
            russian = russian,
            hasCloudKey = hasCloudKey,
            reviewModelId = reviewModelId,
            onSelectReviewModel = onSelectReviewModel,
            onOpenGroqSettings = onOpenGroqSettings,
            onRecognizeBlock = onRecognizeBlock,
            onApplyBlock = onApplyBlock,
            showLangSheet = showLangSheet,
            onDismissLangSheet = { showLangSheet = false },
            modelManager = modelManager,
            onSwitchLanguagePreset = onSwitchLanguagePreset,
            missingModelIdPrompt = missingModelIdPrompt,
            onMissingModelPrompt = { missingModelIdPrompt = it },
            onOpenModelManager = onOpenModelManager,
            showBookmarkDialog = showBookmarkDialog,
            bookmarkNote = bookmarkNote,
            onBookmarkNoteChange = { bookmarkNote = it },
            onDismissBookmarkDialog = { showBookmarkDialog = false },
            onAddBookmark = onAddBookmark
        )
    }
}
