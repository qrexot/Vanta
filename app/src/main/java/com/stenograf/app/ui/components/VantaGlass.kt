package com.stenograf.app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Spacing
import com.stenograf.app.ui.theme.VantaType
import com.stenograf.app.ui.theme.pressScale
import com.stenograf.app.ui.theme.rememberVantaHaptics
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

@Composable
internal fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        containerColor = LocalStenografColors.current.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = topBar,
        bottomBar = bottomBar,
        content = content
    )
}

@Composable
internal fun Modifier.vantaGlass(
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier {
    val colors = LocalStenografColors.current
    val glassBg = remember(colors.isDark) {
        if (colors.isDark) Color(0xEC1B2531) else Color(0xF5FFFFFF)
    }
    val rimBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.92f), Color(0x180F172A))
            )
        }
    }
    return this
        .shadow(
            elevation = if (colors.isDark) 8.dp else 6.dp,
            shape = shape,
            clip = false,
            ambientColor = if (colors.isDark) Color.Black.copy(alpha = 0.42f) else Color(0x140F172A),
            spotColor = if (colors.isDark) Color.Black.copy(alpha = 0.50f) else Color(0x1E0F172A)
        )
        .clip(shape)
        .background(glassBg)
        .border(0.65.dp, rimBrush, shape)
}

@Immutable
internal data class LiquidGlassTab(
    val label: String,
    val icon: ImageVector
)

/**
 * High-framerate Liquid Glass floating navigation dock.
 * - Pre-caches BlurEffect & Brushes outside drawBehind to eliminate per-frame GPU/GC churn.
 * - Drives elastic droplet inertia and tab crossfade purely in draw/graphicsLayer phases
 *   so horizontal pager swiping stays locked at 60/120 FPS with zero tab recompositions.
 */
@Composable
internal fun VantaLiquidGlassDock(
    tabs: List<LiquidGlassTab>,
    pagePositionProvider: () -> Float,
    settledIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginProvider: () -> Offset = { Offset.Zero }
) {
    if (tabs.isEmpty()) return
    val colors = LocalStenografColors.current
    val density = LocalDensity.current
    val haptics = rememberVantaHaptics()
    val capsuleShape = remember { RoundedCornerShape(28.dp) }
    val maxIdx = (tabs.size - 1).toFloat().coerceAtLeast(0f)

    val leadPos = remember { mutableFloatStateOf(settledIndex.toFloat().coerceIn(0f, maxIdx)) }
    val trailPos = remember { mutableFloatStateOf(settledIndex.toFloat().coerceIn(0f, maxIdx)) }

    LaunchedEffect(pagePositionProvider, maxIdx) {
        snapshotFlow { pagePositionProvider().coerceIn(0f, maxIdx) }.collectLatest { target ->
            leadPos.floatValue = target
            if (abs(trailPos.floatValue - target) < 0.0008f) {
                trailPos.floatValue = target
                return@collectLatest
            }
            var lastNanos = 0L
            while (abs(trailPos.floatValue - leadPos.floatValue) >= 0.0008f) {
                withFrameNanos { now ->
                    val dt = if (lastNanos == 0L) 0.016f
                    else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                    lastNanos = now
                    val alpha = 1f - exp(-dt * 26f)
                    trailPos.floatValue += (leadPos.floatValue - trailPos.floatValue) * alpha
                }
            }
            trailPos.floatValue = leadPos.floatValue
        }
    }

    val canBlurBackdrop = backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurLayer = if (canBlurBackdrop) rememberGraphicsLayer() else null
    val cachedBlurEffect = remember(density, canBlurBackdrop) {
        if (canBlurBackdrop) {
            val px = with(density) { 14.dp.toPx() }
            BlurEffect(px, px, TileMode.Clamp)
        } else null
    }
    var dockOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val dockFrostFill = remember(colors.isDark, canBlurBackdrop) {
        when {
            canBlurBackdrop && colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xC81B2531), Color(0xD2131B24))
            )
            canBlurBackdrop && !colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xD4FFFFFF), Color(0xCCF3F6FA))
            )
            colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xEE1D2835), Color(0xE8151E28))
            )
            else -> Brush.verticalGradient(
                listOf(Color(0xF6FFFFFF), Color(0xEEF4F7FB))
            )
        }
    }
    val dockRim = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.035f))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.95f), Color(0x180F172A))
            )
        }
    }
    val dropletFillColor = remember(colors.isDark, colors.accent) {
        if (colors.isDark) Color.White.copy(alpha = 0.105f) else Color.White.copy(alpha = 0.92f)
    }
    val dropletBorderColor = remember(colors.isDark) {
        if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color(0x1A0F172A)
    }
    val dropletHighlightColor = remember(colors.isDark, colors.accent) {
        if (colors.isDark) colors.accent.copy(alpha = 0.10f) else colors.accent.copy(alpha = 0.07f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.xl, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .onGloballyPositioned { coords ->
                    dockOriginInRoot = coords.positionInRoot()
                }
                .shadow(
                    elevation = if (colors.isDark) 12.dp else 8.dp,
                    shape = capsuleShape,
                    clip = false,
                    ambientColor = if (colors.isDark) Color.Black.copy(alpha = 0.42f) else Color(0x140F172A),
                    spotColor = if (colors.isDark) Color.Black.copy(alpha = 0.50f) else Color(0x1C0F172A)
                )
                .clip(capsuleShape)
                .drawBehind {
                    // 1. Hardware-accelerated blurred backdrop slice (Android 12+) with cached RenderEffect
                    if (blurLayer != null && cachedBlurEffect != null && backdropLayer != null &&
                        backdropLayer.size.width > 0 && backdropLayer.size.height > 0
                    ) {
                        val w = size.width.roundToInt()
                        val h = size.height.roundToInt()
                        if (w > 0 && h > 0) {
                            val rel = dockOriginInRoot - backdropOriginProvider()
                            blurLayer.clip = true
                            blurLayer.renderEffect = cachedBlurEffect
                            blurLayer.record(size = IntSize(w, h)) {
                                translate(-rel.x, -rel.y) {
                                    drawLayer(backdropLayer)
                                }
                            }
                            drawLayer(blurLayer)
                        }
                    }

                    // 2. Frosted glass surface tint
                    drawRect(brush = dockFrostFill)

                    // 3. Fluid two-edge elastic droplet indicator (zero per-frame allocations)
                    val count = tabs.size
                    val innerPad = 4.dp.toPx()
                    val trackWidth = (size.width - innerPad * 2f).coerceAtLeast(1f)
                    val slotWidth = trackWidth / count
                    val baseW = (slotWidth - 4.dp.toPx()).coerceAtLeast(24.dp.toPx())
                    val baseH = (size.height - 8.dp.toPx()).coerceAtLeast(24.dp.toPx())

                    val lead = leadPos.floatValue.coerceIn(0f, maxIdx)
                    val trail = (lead + (trailPos.floatValue - lead).coerceIn(-0.32f, 0.32f))
                        .coerceIn(0f, maxIdx)
                    val minP = minOf(lead, trail)
                    val maxP = maxOf(lead, trail)

                    val rawLeft = innerPad + (minP + 0.5f) * slotWidth - baseW / 2f
                    val rawRight = innerPad + (maxP + 0.5f) * slotWidth + baseW / 2f
                    val pillLeft = rawLeft.coerceIn(innerPad, (size.width - innerPad - baseW).coerceAtLeast(innerPad))
                    val pillRight = rawRight.coerceIn(pillLeft + baseW, (size.width - innerPad).coerceAtLeast(pillLeft + baseW))
                    val pillW = pillRight - pillLeft
                    val stretch = ((pillW / baseW) - 1f).coerceIn(0f, 0.42f)
                    val pillH = baseH * (1f - 0.07f * stretch)
                    val pillTop = (size.height - pillH) / 2f
                    val pillRadius = CornerRadius(pillH / 2f, pillH / 2f)

                    if (!colors.isDark) {
                        drawRoundRect(
                            color = Color(0x0F0F172A),
                            topLeft = Offset(pillLeft, pillTop + 1.dp.toPx()),
                            size = Size(pillW, pillH),
                            cornerRadius = pillRadius
                        )
                    }

                    drawRoundRect(
                        color = dropletFillColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = pillRadius
                    )
                    drawRoundRect(
                        color = dropletHighlightColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = pillRadius
                    )
                    drawRoundRect(
                        color = dropletBorderColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = pillRadius,
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }
                .border(0.6.dp, dockRim, capsuleShape)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEachIndexed { index, tab ->
                val interactionSource = remember { MutableInteractionSource() }
                val isSelected = settledIndex == index

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(pressedScale = 0.93f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                haptics.tick()
                                onSelect(index)
                            }
                        )
                        .semantics { this.selected = isSelected },
                    contentAlignment = Alignment.Center
                ) {
                    // Inactive layer (fades out smoothly in GPU layer without recomposition)
                    DockTabContent(
                        tab = tab,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.graphicsLayer {
                            val f = (1f - abs(leadPos.floatValue - index)).coerceIn(0f, 1f)
                            alpha = 1f - f
                            val sc = 0.96f + 0.04f * (1f - f)
                            scaleX = sc
                            scaleY = sc
                        }
                    )
                    // Active accent layer (fades & scales in smoothly in GPU layer without recomposition)
                    DockTabContent(
                        tab = tab,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.graphicsLayer {
                            val f = (1f - abs(leadPos.floatValue - index)).coerceIn(0f, 1f)
                            alpha = f
                            val sc = 0.96f + 0.08f * f
                            scaleX = sc
                            scaleY = sc
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTabContent(
    tab: LiquidGlassTab,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            color = color,
            style = VantaType.monoBadge.copy(fontWeight = fontWeight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
