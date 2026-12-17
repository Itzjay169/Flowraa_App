package com.flowra.flowra.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.flowra.flowra.ui.theme.isReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angle: Double,
    val speed: Float,
    val colorIndex: Int,
    val size: Float,
)

private val confettiParticles: List<ConfettiParticle> by lazy {
    val rng = Random(42)
    List(40) {
        ConfettiParticle(
            angle = rng.nextDouble() * 2 * PI,
            speed = (120 + rng.nextDouble() * 160).toFloat(),
            colorIndex = rng.nextInt(6),
            size = (4.0 + rng.nextDouble() * 5.0).toFloat(),
        )
    }
}

@Composable
fun CelebrationDialog(
    title: String,
    subtitle: String,
    durationMinutes: Int? = null,
    blockedAttempts: Int? = null,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
) {
    val ax = LocalAstryxTheme.current
    val successTone = ax.tone(AstryxTone.SUCCESS)
    val accentTone = ax.tone(AstryxTone.ACCENT)
    val warnTone = ax.tone(AstryxTone.WARNING)
    val reduceMotion = isReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!reduceMotion) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1400, easing = LinearEasing),
            )
        }
    }

    val palette = listOf(
        ax.accent,
        successTone.solid,
        warnTone.solid,
        ax.tone(AstryxTone.PINK).solid,
        ax.tone(AstryxTone.YELLOW).solid,
        ax.tone(AstryxTone.CYAN).solid,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (!reduceMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pVal = progress.value
                    if (pVal < 1f) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val alpha = (1f - pVal).coerceIn(0f, 1f)
                        for (particle in confettiParticles) {
                            val dist = particle.speed * density * pVal
                            val x = center.x + (cos(particle.angle) * dist).toFloat()
                            val y = center.y + (sin(particle.angle) * dist).toFloat() + (pVal * pVal * 80f * density)
                            drawCircle(
                                color = palette[particle.colorIndex].copy(alpha = alpha),
                                radius = particle.size * density * (1f - pVal * 0.5f),
                                center = Offset(x, y),
                            )
                        }
                    }
                }
            }

            AstryxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                elevation = AstryxElevation.HIGH,
                cornerRadius = AstryxRadius.page,
                customBorderColor = if (ax.isDark) {
                    Color.White.copy(alpha = 0.14f)
                } else {
                    accentTone.border
                },
                contentPadding = PaddingValues(28.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AstryxBadge(
                        label = "SESSION COMPLETE",
                        tone = AstryxTone.SUCCESS,
                        isCompact = true,
                        showStatusDot = true,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(successTone.muted, CircleShape)
                            .border(1.5.dp, successTone.border, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = successTone.solid,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = title,
                        color = ax.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        color = ax.textSecondary,
                        fontSize = 14.sp,
                        lineHeight = 19.5.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    if (durationMinutes != null || blockedAttempts != null) {
                        AstryxCard(
                            modifier = Modifier.fillMaxWidth(),
                            variant = AstryxCardVariant.TINTED,
                            tone = AstryxTone.ACCENT,
                            cornerRadius = AstryxRadius.container,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                            ) {
                                if (durationMinutes != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${durationMinutes}m",
                                            color = accentTone.solid,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Focused Time",
                                            color = ax.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                                if (blockedAttempts != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$blockedAttempts",
                                            color = warnTone.solid,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Distractions Blocked",
                                            color = ax.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    AstryxButton(
                        label = "Awesome!",
                        fillMaxWidth = true,
                        size = AstryxButtonSize.LG,
                        onClick = {
                            onConfirm?.invoke()
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}
