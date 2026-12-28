package com.flowra.flowra.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.isReducedMotionEnabled
import kotlin.math.pow

/** Easing curves ported from GSAP (gsap-core.js): power3.out, expo.out, back.out(1.7). */
object GsapEase {
    val power3Out = Easing { p -> 1f - (1f - p).pow(4) }
    val expoOut = Easing { p -> 1f - (2f.pow(-10f * p) * (1f - p) + (1f - p).pow(6) * p) }
    val backOut = Easing { p -> (p - 1f).let { q -> q * q * (2.70158f * q + 1.70158f) + 1f } }
}

/**
 * GSAP-style stagger: a fade and 12 dp rise that plays once per item, then stays put.
 * The delay is capped so a long list never keeps anyone waiting.
 */
@Composable
fun Modifier.entrance(index: Int): Modifier {
    if (isReducedMotionEnabled()) return this
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            tween(AstryxMotion.MEDIUM_MS, delayMillis = index.coerceIn(0, 7) * 55, easing = GsapEase.power3Out),
        )
        played = true
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 12.dp.toPx()
    }
}

/** Pops in with a small overshoot, for one-off moments such as empty states. */
@Composable
fun Modifier.popIn(): Modifier {
    if (isReducedMotionEnabled()) return this
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, tween(AstryxMotion.MEDIUM_MS, easing = GsapEase.backOut)) }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Reveals content from left to right once. The text stays a single node for screen readers. */
@Composable
fun Modifier.wipeReveal(): Modifier {
    if (isReducedMotionEnabled()) return this
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        shown.animateTo(1f, tween(AstryxMotion.SLOW_MS, delayMillis = 100, easing = GsapEase.expoOut))
    }
    return drawWithContent {
        clipRect(right = size.width * shown.value) { this@drawWithContent.drawContent() }
    }
}

/** Counts from the previous value (0 at first) to [target], like React Bits' CountUp. */
@Composable
fun countUp(target: Double): Double {
    if (isReducedMotionEnabled()) return target
    var goal by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(target) { goal = target }
    val shown by animateFloatAsState(
        targetValue = goal.toFloat(),
        animationSpec = tween(AstryxMotion.SLOW_MS, easing = GsapEase.expoOut),
        label = "countUp",
    )
    return if (goal == target && shown == goal.toFloat()) target else shown.toDouble()
}
