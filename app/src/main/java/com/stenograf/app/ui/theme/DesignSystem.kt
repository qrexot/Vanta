package com.stenograf.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

object Spacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object Radius {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 18.dp
    val xl = 24.dp
    val pill = 999.dp
}

object Motion {
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    private val ScreenEasing = CubicBezierEasing(0.18f, 0.9f, 0.25f, 1f)

    fun <T> fastTween() = tween<T>(durationMillis = 150, easing = StandardEasing)
    fun <T> mediumTween() = tween<T>(durationMillis = 240, easing = StandardEasing)
    fun <T> screenTween() = tween<T>(durationMillis = 280, easing = ScreenEasing)
    fun <T> exitTween() = tween<T>(durationMillis = 190, easing = EmphasizedAccelerate)

    fun tabSpring() = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 420f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    fun <T> tactileSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 580f
    )
}

/**
 * Zero-recomposition, GPU-composited tactile press scale feedback implemented via Modifier.Node.
 * Replaces Modifier.composed to eliminate subcomposition overhead across lists and buttons.
 */
fun Modifier.pressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f
): Modifier = if (!enabled) this else this.then(PressScaleElement(pressedScale))

private data class PressScaleElement(
    val pressedScale: Float
) : ModifierNodeElement<PressScaleNode>() {
    override fun create(): PressScaleNode = PressScaleNode(pressedScale)

    override fun update(node: PressScaleNode) {
        node.pressedScale = pressedScale
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class PressScaleNode(
    var pressedScale: Float
) : Modifier.Node(), PointerInputModifierNode, LayoutModifierNode {

    private val scale = Animatable(1f)
    private var animJob: Job? = null
    private var isPressed = false

    private fun animateTo(target: Float) {
        if (!isAttached) return
        animJob?.cancel()
        animJob = coroutineScope.launch {
            scale.animateTo(
                targetValue = target,
                animationSpec = if (target < 1f) {
                    spring(dampingRatio = 0.92f, stiffness = 750f)
                } else {
                    spring(dampingRatio = 0.76f, stiffness = 480f)
                }
            )
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Main) return
        when (pointerEvent.type) {
            PointerEventType.Press -> {
                if (!isPressed) {
                    isPressed = true
                    animateTo(pressedScale)
                }
            }
            PointerEventType.Move -> {
                if (isPressed) {
                    val anyActiveInside = pointerEvent.changes.any { change ->
                        change.pressed &&
                            change.position.x >= -12f && change.position.x <= bounds.width + 12f &&
                            change.position.y >= -12f && change.position.y <= bounds.height + 12f
                    }
                    if (!anyActiveInside) {
                        isPressed = false
                        animateTo(1f)
                    }
                }
            }
            PointerEventType.Release, PointerEventType.Exit -> {
                if (isPressed) {
                    isPressed = false
                    animateTo(1f)
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        if (isPressed) {
            isPressed = false
            animateTo(1f)
        }
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
        isPressed = false
        super.onDetach()
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
        }
    }
}

/**
 * Architectural tonal surface card with subtle top-lit rim border in dark mode
 * and crisp hairline definition in light mode.
 */
fun Modifier.vantaSurfaceCard(
    colors: StenografColors,
    radius: Dp = Radius.lg,
    elevated: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(radius)
    val bg = if (elevated) colors.surfaceElevated else colors.surface
    return if (colors.isDark) {
        val rimBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (elevated) 0.11f else 0.08f),
                colors.borderStrong.copy(alpha = 0.24f)
            )
        )
        this
            .clip(shape)
            .background(bg)
            .border(0.75.dp, rimBrush, shape)
    } else {
        this
            .clip(shape)
            .background(bg)
            .border(0.75.dp, colors.border, shape)
    }
}
