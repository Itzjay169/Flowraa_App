package com.flowra.flowra.ui.motion

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.flowra.flowra.ui.theme.isReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A soft sky behind the Home header whose colours follow the time of day
 * (idea from React Bits' SoftAurora). The light drifts into place once, then rests.
 */
@Composable
fun SkyBackdrop(hour: Int, modifier: Modifier = Modifier) {
    val ax = LocalAstryxTheme.current
    val (first, second) = when (hour) {
        in 5..11 -> Color(0xFFFFB457) to Color(0xFF5AB8FF) // sunrise
        in 12..16 -> Color(0xFF38A1FF) to Color(0xFF2EC4A6) // clear afternoon
        in 17..20 -> Color(0xFFFF7A59) to Color(0xFFFFB347) // sunset
        else -> Color(0xFF3D5AFE) to Color(0xFF00897B) // night
    }
    val reduce = isReducedMotionEnabled()
    val drift = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) { drift.animateTo(1f, tween(2400, easing = GsapEase.power3Out)) }
    val strength = if (ax.isDark) 0.30f else 0.24f

    val page = ax.bgBody

    Canvas(modifier.clipToBounds()) {
        if (size.width <= 0f) return@Canvas
        val t = drift.value
        fun glow(color: Color, center: Offset, radius: Float) = drawCircle(
            brush = Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
        glow(first, Offset(size.width * (-0.15f + 0.35f * t), size.height * 0.25f), size.width * 0.6f)
        glow(second, Offset(size.width * (1.2f - 0.35f * t), size.height * (0.9f - 0.55f * t)), size.width * 0.55f)
        // Fade into the page, so the sky ends softly at the header's edge
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, page), startY = size.height * 0.45f, endY = size.height))
    }
}

/**
 * Flowraa's signature ring: an accent-to-green arc with a lit head that breathes while a
 * session runs. It sweeps in when shown, then follows the timer smoothly.
 */
@Composable
fun FocusRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 9.dp,
    running: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val ax = LocalAstryxTheme.current
    val reduce = isReducedMotionEnabled()
    val target = progress.coerceIn(0f, 1f)
    val shown = remember { Animatable(if (reduce) target else 0f) }
    LaunchedEffect(target) {
        val tick = running && abs(target - shown.value) < 0.05f
        shown.animateTo(
            target,
            if (tick) tween(1000, easing = LinearEasing) else tween(AstryxMotion.SLOW_MS, easing = GsapEase.expoOut),
        )
    }
    val breath: State<Float> = if (running && !reduce) {
        rememberInfiniteTransition(label = "focusBreath").animateFloat(
            initialValue = 0.15f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
            label = "focusBreathAlpha",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }
    val track = ax.track
    val start = ax.accent
    val end = ax.tone(AstryxTone.SUCCESS).solid

    Box(
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            val fraction = shown.value.coerceIn(0f, 1f)
            if (fraction <= 0f) return@Canvas
            rotate(-90f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(start, end, start)),
                    startAngle = 0f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            val angle = (360f * fraction - 90f) * PI / 180
            val radius = arcSize.width / 2
            val head = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
            val headColor = if (fraction < 0.5f) lerp(start, end, fraction * 2) else lerp(end, start, fraction * 2 - 1)
            drawCircle(headColor.copy(alpha = breath.value), radius = stroke, center = head)
            drawCircle(Color.White, radius = stroke * 0.22f, center = head)
        }
        content()
    }
}

/** A light that runs round a card while something is live (idea from React Bits' BorderGlow). */
@Composable
fun Modifier.liveBorder(active: Boolean, color: Color, cornerRadius: Dp = AstryxRadius.container): Modifier {
    if (!active || isReducedMotionEnabled()) return this
    val travel = rememberInfiniteTransition(label = "liveBorder").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "liveBorderTravel",
    )
    return drawWithCache {
        val outline = Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(cornerRadius.toPx())))
        }
        val measure = PathMeasure().apply { setPath(outline, false) }
        val light = Path()
        onDrawWithContent {
            drawContent()
            val length = measure.length
            val tail = length * 0.22f
            val from = travel.value * length
            light.reset()
            measure.getSegment(from, from + tail, light, true)
            if (from + tail > length) measure.getSegment(0f, from + tail - length, light, true)
            drawPath(light, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Short rays burst outwards each time [trigger] goes up (idea from React Bits' ClickSpark). */
@Composable
fun Modifier.clickSpark(trigger: Int, color: Color): Modifier {
    val burst = remember { Animatable(1f) }
    val reduce = isReducedMotionEnabled()
    LaunchedEffect(trigger) {
        if (trigger > 0 && !reduce) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(AstryxMotion.MEDIUM_MS, easing = GsapEase.expoOut))
        }
    }
    return drawWithContent {
        drawContent()
        val p = burst.value
        if (p >= 1f) return@drawWithContent
        val inner = 10.dp.toPx() + 14.dp.toPx() * p
        val length = 8.dp.toPx() * (1f - p)
        repeat(8) { i ->
            val angle = i * PI / 4
            val ray = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            drawLine(color, center + ray * inner, center + ray * (inner + length), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
