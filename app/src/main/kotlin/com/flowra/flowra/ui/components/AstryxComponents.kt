package com.flowra.flowra.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import com.flowra.flowra.ui.motion.GsapEase
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.flowra.flowra.ui.theme.isReducedMotionEnabled

enum class AstryxCardVariant {
    DEFAULT_CARD,
    MUTED,
    TRANSPARENT,
    TINTED,
}

@Composable
fun AstryxCard(
    modifier: Modifier = Modifier,
    variant: AstryxCardVariant = AstryxCardVariant.DEFAULT_CARD,
    elevation: AstryxElevation = AstryxElevation.NONE,
    tone: AstryxTone? = null,
    cornerRadius: Dp = AstryxRadius.container,
    customBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(AstryxSpacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val reduceMotion = isReducedMotionEnabled()
    val shape: Shape = RoundedCornerShape(cornerRadius)

    val (bg, borderColor) = when (variant) {
        AstryxCardVariant.DEFAULT_CARD -> ax.bgCard to (customBorderColor ?: ax.bezelBorder(elevation))
        AstryxCardVariant.MUTED -> ax.bgMuted to (customBorderColor ?: ax.border)
        AstryxCardVariant.TRANSPARENT -> Color.Transparent to customBorderColor
        AstryxCardVariant.TINTED -> {
            val tc = ax.tone(tone ?: AstryxTone.ACCENT)
            tc.muted to (customBorderColor ?: tc.border)
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && !reduceMotion) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "astryxCardScale",
    )

    val shadowDp = if (variant == AstryxCardVariant.TRANSPARENT) 0.dp else ax.shadowElevationDp(elevation)
    val shadowMod = if (shadowDp > 0.dp) Modifier.shadow(shadowDp, shape, clip = false) else Modifier

    Surface(
        modifier = modifier
            .scale(pressScale)
            .then(shadowMod)
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = bg,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

enum class AstryxButtonVariant {
    PRIMARY,
    SECONDARY,
    GHOST,
    DESTRUCTIVE,
}

enum class AstryxButtonSize(
    val minHeight: Dp,
    val fontSizeSp: Float,
    val padding: PaddingValues,
    val iconSize: Dp,
) {
    SM(34.dp, 13f, PaddingValues(horizontal = 12.dp, vertical = 6.dp), 16.dp),
    MD(42.dp, 14.5f, PaddingValues(horizontal = 16.dp, vertical = 10.dp), 18.dp),
    LG(48.dp, 15.5f, PaddingValues(horizontal = 20.dp, vertical = 12.dp), 18.dp),
}

@Composable
fun AstryxButton(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    variant: AstryxButtonVariant = AstryxButtonVariant.PRIMARY,
    size: AstryxButtonSize = AstryxButtonSize.MD,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    fillMaxWidth: Boolean = false,
    customColor: Color? = null,
) {
    val ax = LocalAstryxTheme.current
    val reduceMotion = isReducedMotionEnabled()
    val errorTone = ax.tone(AstryxTone.ERROR)
    val enabled = onClick != null && !isLoading
    val shape = RoundedCornerShape(AstryxRadius.element)

    val (bg, fg, border) = when (variant) {
        AstryxButtonVariant.PRIMARY -> Triple(
            customColor ?: ax.accent,
            if (customColor != null) Color.White else ax.onAccent,
            null,
        )

        AstryxButtonVariant.SECONDARY -> Triple(
            Color.Transparent,
            customColor ?: ax.textPrimary,
            BorderStroke(
                1.5.dp,
                customColor?.copy(alpha = 0.45f) ?: ax.borderEmphasized,
            ),
        )

        AstryxButtonVariant.GHOST -> Triple(
            Color.Transparent,
            customColor ?: ax.textPrimary,
            null,
        )

        AstryxButtonVariant.DESTRUCTIVE -> Triple(
            errorTone.muted,
            errorTone.onMuted,
            BorderStroke(1.dp, errorTone.border),
        )
    }

    val effectiveBg = if (!enabled && variant == AstryxButtonVariant.PRIMARY) {
        bg.copy(alpha = 0.5f)
    } else {
        bg
    }
    val effectiveFg = if (!enabled) fg.copy(alpha = 0.65f) else fg

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) 0.95f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "astryxButtonScale",
    )

    Surface(
        modifier = modifier
            .scale(pressScale)
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minHeight = size.minHeight)
            .clip(shape)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = effectiveBg,
        border = border,
    ) {
        Box(
            modifier = Modifier.padding(size.padding),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = effectiveFg,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = effectiveFg,
                            modifier = Modifier.size(size.iconSize),
                        )
                        Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                    }
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = effectiveFg,
                        fontSize = size.fontSizeSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.1).sp,
                    )
                }
            }
        }
    }
}

@Composable
fun AstryxStatusDot(
    modifier: Modifier = Modifier,
    tone: AstryxTone = AstryxTone.SUCCESS,
    color: Color? = null,
    isPulsing: Boolean = false,
    size: Dp = 8.dp,
) {
    val ax = LocalAstryxTheme.current
    val dotColor = color ?: ax.tone(tone).solid
    val reduceMotion = isReducedMotionEnabled()

    val alphaState = if (isPulsing && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "statusDotPulse")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "statusDotAlpha",
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = alphaState?.value ?: 1.0f
            }
            .background(dotColor, CircleShape),
    )
}

@Composable
fun AstryxBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: AstryxTone = AstryxTone.NEUTRAL,
    customColor: Color? = null,
    icon: ImageVector? = null,
    isSolid: Boolean = false,
    isCompact: Boolean = false,
    showStatusDot: Boolean = false,
    isPulsing: Boolean = false,
) {
    val ax = LocalAstryxTheme.current
    val tc = ax.tone(tone)

    val bg = when {
        customColor != null -> if (isSolid) customColor else customColor.copy(alpha = 0.14f)
        isSolid -> tc.solid
        else -> tc.muted
    }
    val fg = when {
        customColor != null -> if (isSolid) Color.White else customColor
        isSolid -> tc.onSolid
        else -> tc.onMuted
    }
    val borderColor = when {
        customColor != null -> customColor.copy(alpha = 0.30f)
        isSolid -> Color.Transparent
        else -> tc.border
    }

    val animatedBg by animateColorAsState(
        targetValue = bg,
        animationSpec = tween(durationMillis = AstryxMotion.FAST_MS),
        label = "badgeBg",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(AstryxRadius.full),
        color = animatedBg,
        border = if (isSolid) null else BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 8.dp else 10.dp,
                vertical = if (isCompact) 3.dp else 4.5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (showStatusDot) {
                AstryxStatusDot(
                    tone = tone,
                    color = fg,
                    size = if (isCompact) 6.dp else 7.dp,
                    isPulsing = isPulsing,
                )
                Spacer(modifier = Modifier.width(5.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(if (isCompact) 12.dp else 13.5.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color = fg,
                fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                lineHeight = (if (isCompact) 12.sp else 13.sp),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun AstryxBanner(
    tone: AstryxTone,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
    body: (@Composable () -> Unit)? = null,
    isCollapsible: Boolean = false,
    initiallyExpanded: Boolean = false,
) {
    val ax = LocalAstryxTheme.current
    val tc = ax.tone(tone)
    val shape = RoundedCornerShape(AstryxRadius.container)
    val canExpand = isCollapsible && body != null
    var expanded by rememberSaveable(title, isCollapsible, initiallyExpanded) {
        mutableStateOf(!isCollapsible || initiallyExpanded)
    }

    val defaultIcon = when (tone) {
        AstryxTone.SUCCESS -> Icons.Rounded.CheckCircle
        AstryxTone.WARNING -> Icons.Rounded.WarningAmber
        AstryxTone.ERROR -> Icons.Rounded.Error
        else -> Icons.Rounded.Info
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = AstryxMotion.FAST_MS, easing = AstryxMotion.standardEasing),
        label = "bannerChevron",
    )

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = ax.bgCard,
        border = BorderStroke(1.dp, tc.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tc.muted)
                    .then(
                        if (canExpand) {
                            Modifier.clickable { expanded = !expanded }
                        } else {
                            Modifier
                        },
                    )
                    .padding(AstryxSpacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = icon ?: defaultIcon,
                    contentDescription = null,
                    tint = tc.icon,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(19.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = tc.onMuted,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 17.sp,
                    )
                    if (!description.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = description,
                            color = ax.textPrimary.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                        )
                    }
                }
                if (action != null) {
                    Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                    action()
                }
                if (canExpand) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = tc.icon,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation),
                    )
                }
            }
            if (body != null) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(AstryxMotion.FAST_MS)) + expandVertically(tween(AstryxMotion.FAST_MS)),
                    exit = fadeOut(tween(AstryxMotion.FAST_MS)) + shrinkVertically(tween(AstryxMotion.FAST_MS)),
                ) {
                    Box(modifier = Modifier.padding(AstryxSpacing.md)) {
                        body()
                    }
                }
            }
        }
    }
}

data class AstryxSegment<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
)

@Composable
fun <T> AstryxSegmentedControl(
    segments: List<AstryxSegment<T>>,
    value: T,
    onChanged: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (segments.isEmpty()) return
    val ax = LocalAstryxTheme.current
    val reduceMotion = isReducedMotionEnabled()
    val selectedIndex = segments.indexOfFirst { it.value == value }.coerceAtLeast(0)
    val trackShape = RoundedCornerShape(AstryxRadius.element)
    val lensShape = RoundedCornerShape(AstryxRadius.element - 2.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(ax.neutralFill, trackShape)
            .border(1.dp, ax.border, trackShape)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / segments.size
        val lensOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = tween(
                durationMillis = if (reduceMotion) 0 else AstryxMotion.MEDIUM_MS,
                easing = AstryxMotion.standardEasing,
            ),
            label = "segmentedLensOffset",
        )

        Box(
            modifier = Modifier
                .offset(x = lensOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(ax.shadowElevationDp(AstryxElevation.LOW), lensShape, clip = false)
                .background(ax.bgCard, lensShape)
                .border(
                    width = 1.dp,
                    color = if (ax.isDark) Color.White.copy(alpha = 0.10f) else ax.border,
                    shape = lensShape,
                ),
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            segments.forEach { seg ->
                val isSelected = seg.value == value
                val fg = if (isSelected) ax.textPrimary else ax.textSecondary
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(lensShape)
                        .clickable(role = Role.Tab) { onChanged(seg.value) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (seg.icon != null) {
                        Icon(
                            imageVector = seg.icon,
                            contentDescription = null,
                            tint = if (isSelected) ax.accent else fg,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = seg.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = fg,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

data class AstryxProgressMark(
    val position: Float,
    val tooltip: String? = null,
)

@Composable
fun AstryxProgressBar(
    value: Float,
    label: String,
    modifier: Modifier = Modifier,
    valueLabel: String? = null,
    tone: AstryxTone = AstryxTone.ACCENT,
    customColor: Color? = null,
    height: Dp = 8.dp,
    marks: List<AstryxProgressMark> = emptyList(),
) {
    val ax = LocalAstryxTheme.current
    val fillCol = customColor ?: ax.tone(tone).solid
    val clampedTarget = value.coerceIn(0f, 1f)
    val fill = remember { Animatable(0f) }
    LaunchedEffect(clampedTarget) { fill.animateTo(clampedTarget, tween(AstryxMotion.SLOW_MS, easing = GsapEase.expoOut)) }
    val animatedFill = fill.value

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ax.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (valueLabel != null) {
                Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                Text(
                    text = valueLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = fillCol,
                )
            }
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.sm))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(height + 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .background(ax.track, RoundedCornerShape(AstryxRadius.full)),
            )
            Box(
                modifier = Modifier
                    .width(maxWidth * animatedFill)
                    .height(height)
                    .background(fillCol, RoundedCornerShape(AstryxRadius.full)),
            )
            marks.forEach { mark ->
                val markX = (maxWidth * mark.position.coerceIn(0f, 1f)) - 1.dp
                Box(
                    modifier = Modifier
                        .offset(x = markX)
                        .width(2.dp)
                        .height(height + 4.dp)
                        .semantics {
                            if (!mark.tooltip.isNullOrEmpty()) {
                                contentDescription = mark.tooltip
                            }
                        }
                        .background(ax.textPrimary.copy(alpha = 0.45f), RoundedCornerShape(1.dp)),
                )
            }
        }
    }
}

@Composable
fun AstryxItem(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconColor: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    titleColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
) {
    val ax = LocalAstryxTheme.current
    val effectiveIconColor = iconColor ?: ax.accent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(AstryxSpacing.md))
        } else if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = effectiveIconColor.copy(alpha = if (ax.isDark) 0.16f else 0.10f),
                        shape = RoundedCornerShape(AstryxRadius.element - 1.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveIconColor,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.md))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor ?: ax.textPrimary,
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = ax.textSecondary,
                    lineHeight = 16.sp,
                )
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(AstryxSpacing.sm))
            trailing()
        } else if (onClick != null) {
            Spacer(modifier = Modifier.width(AstryxSpacing.sm))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ax.iconSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun AstryxDivider(
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = ax.border,
    )
}
