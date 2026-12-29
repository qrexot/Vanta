package com.stenograf.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import kotlin.math.abs
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.stenograf.app.ui.theme.*

@Composable
internal fun VantaScaffold(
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
internal fun Modifier.vantaPanel(shape: Shape = RoundedCornerShape(Radius.lg)): Modifier =
    clip(shape).background(LocalStenografColors.current.surface)

@Immutable
internal data class VantaTab(val label: String, val icon: ImageVector)

@Composable
internal fun VantaNavigationBar(
    tabs: List<VantaTab>,
    pagePositionProvider: () -> Float,
    settledIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val colors = LocalStenografColors.current
    val haptics = rememberVantaHaptics()
    Row(
        modifier = modifier
            .background(colors.surface)
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(68.dp)
            .selectableGroup()
            .drawBehind {
                drawLine(colors.border, Offset.Zero, Offset(size.width, 0f), 1f)
                // Read the pager in draw only. The highlight follows even a partial swipe.
                val slot = size.width / tabs.size
                val position = pagePositionProvider().coerceIn(0f, tabs.lastIndex.toFloat())
                val x = slot * (position + 0.5f)
                val center = if (layoutDirection == LayoutDirection.Ltr) x else size.width - x
                val half = minOf(slot * 0.32f, 31.dp.toPx())
                val radius = 16.dp.toPx()
                drawRoundRect(colors.accentSoft,
                    topLeft = Offset(center - half, 7.dp.toPx()),
                    size = Size(half * 2, radius * 2),
                    cornerRadius = CornerRadius(radius, radius))
            }
    ) {
        tabs.forEachIndexed { index, tab ->
            val active = index == settledIndex
            val tint by animateColorAsState(
                if (active) colors.accent else colors.textMuted,
                animationSpec = Motion.fastTween(), label = "tabTint"
            )
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .selectable(selected = active, role = Role.Tab) {
                        haptics.tick()
                        onSelect(index)
                    }
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                    Icon(tab.icon, contentDescription = null, tint = tint,
                        modifier = Modifier.size(23.dp).graphicsLayer {
                            val proximity = 1f - abs(pagePositionProvider() - index).coerceIn(0f, 1f)
                            scaleX = 0.94f + proximity * 0.09f
                            scaleY = scaleX
                        })
                }
                Text(tab.label, color = tint, style = VantaType.monoMetric.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
