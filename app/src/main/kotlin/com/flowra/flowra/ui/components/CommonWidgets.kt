package com.flowra.flowra.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.flowra.flowra.ui.motion.clickSpark
import com.flowra.flowra.ui.motion.liveBorder
import com.flowra.flowra.ui.motion.popIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.flowra.flowra.ui.theme.isReducedMotionEnabled
import java.time.LocalDateTime
import java.util.Locale

private fun taskStatusTone(status: String): AstryxTone = when (status) {
    "Completed" -> AstryxTone.SUCCESS
    "Running" -> AstryxTone.INFO
    "Missed" -> AstryxTone.ERROR
    "Skipped" -> AstryxTone.NEUTRAL
    else -> AstryxTone.ACCENT
}

private fun taskPriorityTone(priority: String): AstryxTone = when (priority) {
    "Critical" -> AstryxTone.ERROR
    "Important" -> AstryxTone.WARNING
    else -> AstryxTone.ACCENT
}

private fun taskStatusIcon(status: String): ImageVector = when (status) {
    "Completed" -> Icons.Rounded.CheckCircle
    "Running" -> Icons.Rounded.PlayCircle
    "Missed" -> Icons.Rounded.Cancel
    "Skipped" -> Icons.Rounded.SkipNext
    else -> Icons.Rounded.Schedule
}

@Composable
fun TaskCard(
    task: Task,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    onComplete: (() -> Unit)? = null,
    onStart: (() -> Unit)? = null,
    onFocus: (() -> Unit)? = null,
) {
    val ax = LocalAstryxTheme.current
    val statusTone = taskStatusTone(task.status)
    val statusColors = ax.tone(statusTone)
    var sparks by remember { mutableIntStateOf(0) }

    AstryxCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = 5.dp)
            .liveBorder(task.isRunning, statusColors.solid),
        contentPadding = PaddingValues(14.dp),
        elevation = if (task.isRunning) AstryxElevation.LOW else AstryxElevation.NONE,
        customBorderColor = if (task.isRunning) statusColors.border else null,
        onClick = onTap,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(50.dp)
                    .background(statusColors.solid, RoundedCornerShape(AstryxRadius.full)),
            )
            Spacer(modifier = Modifier.width(AstryxSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.isRunning) {
                        AstryxStatusDot(
                            tone = statusTone,
                            color = statusColors.solid,
                            isPulsing = true,
                            size = 7.dp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = task.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                        color = if (task.isCompleted || task.isMissed) ax.textSecondary else ax.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (task.priority != "Normal") {
                        Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                        AstryxBadge(
                            label = task.priority,
                            tone = taskPriorityTone(task.priority),
                            isCompact = true,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(AstryxSpacing.s6))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = null,
                        tint = ax.iconSecondary,
                        modifier = Modifier.size(13.5.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${task.startTime} – ${task.endTime}",
                        color = ax.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (!task.subject.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                        AstryxBadge(
                            label = task.subject,
                            tone = AstryxTone.ACCENT,
                            isCompact = true,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(AstryxSpacing.xs))

            if (onFocus != null && !task.isCompleted) {
                IconButton(onClick = onFocus) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Focus Mode",
                        tint = ax.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Box(modifier = Modifier.clickSpark(sparks, ax.tone(AstryxTone.SUCCESS).solid)) {
                when {
                    task.isUpcoming && onStart != null -> {
                        IconButton(onClick = onStart) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Start Now",
                                tint = ax.tone(AstryxTone.INFO).solid,
                            )
                        }
                    }

                    task.isRunning && onComplete != null -> {
                        IconButton(
                            onClick = {
                                sparks++
                                onComplete()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Mark Complete",
                                tint = ax.tone(AstryxTone.SUCCESS).solid,
                            )
                        }
                    }

                    else -> {
                        Icon(
                            imageVector = taskStatusIcon(task.status),
                            contentDescription = task.status,
                            tint = statusColors.solid,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun expenseCategoryIcon(category: String): ImageVector = when (category) {
    "Food" -> Icons.Rounded.Restaurant
    "Travel" -> Icons.Rounded.DirectionsCar
    "College", "Education", "Books / Supplies" -> Icons.Rounded.School
    "Recharge / Internet" -> Icons.Rounded.Wifi
    "Shopping" -> Icons.Rounded.ShoppingBag
    "Entertainment" -> Icons.Rounded.Movie
    "Health" -> Icons.Rounded.MedicalServices
    else -> Icons.Rounded.ReceiptLong
}

fun expenseCategoryTone(category: String): AstryxTone = when (category) {
    "Food" -> AstryxTone.ORANGE
    "Travel" -> AstryxTone.BLUE
    "College", "Education", "Books / Supplies" -> AstryxTone.PURPLE
    "Recharge / Internet" -> AstryxTone.TEAL
    "Shopping" -> AstryxTone.PINK
    "Entertainment" -> AstryxTone.CYAN
    "Health" -> AstryxTone.RED
    else -> AstryxTone.NEUTRAL
}

private fun formatExpenseDateTime(expense: Expense): String {
    return runCatching {
        val date = DateTimeHelper.parseDateFromDb(expense.date)
        if (!expense.time.isNullOrEmpty()) {
            return DateTimeHelper.formatDateTime(date, expense.time)
        }
        val created = runCatching { LocalDateTime.parse(expense.createdAt) }.getOrNull()
        if (created != null) {
            val combined = date.atTime(created.hour, created.minute)
            return DateTimeHelper.formatDateTime(combined)
        }
        DateTimeHelper.formatDate(date)
    }.getOrElse { expense.date }
}

@Composable
fun ExpenseCard(
    expense: Expense,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₹",
    onTap: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val ax = LocalAstryxTheme.current
    val catColors = ax.tone(expenseCategoryTone(expense.category))
    val errColors = ax.tone(AstryxTone.ERROR)

    AstryxCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.xs),
        contentPadding = PaddingValues(14.dp),
        onClick = onTap,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(catColors.muted, RoundedCornerShape(AstryxRadius.element))
                    .border(BorderStroke(1.dp, catColors.border), RoundedCornerShape(AstryxRadius.element)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = expenseCategoryIcon(expense.category),
                    contentDescription = null,
                    tint = catColors.icon,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.category,
                    color = ax.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!expense.note.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = expense.note,
                        color = ax.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatExpenseDateTime(expense),
                    color = ax.textSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$currencySymbol${String.format(Locale.US, "%.2f", expense.amount)}",
                    color = errColors.solid,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (!expense.paymentMethod.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = expense.paymentMethod,
                        color = ax.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (onDelete != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete Expense",
                        tint = ax.iconSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color? = null,
    subtitle: String? = null,
    onTap: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val ax = LocalAstryxTheme.current
    val cardColor = color ?: ax.accent

    AstryxCard(
        modifier = modifier.padding(AstryxSpacing.xs),
        contentPadding = PaddingValues(AstryxSpacing.base),
        elevation = AstryxElevation.LOW,
        onClick = onTap,
    ) {
        if (leading != null) {
            leading()
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        cardColor.copy(alpha = if (ax.isDark) 0.18f else 0.12f),
                        RoundedCornerShape(AstryxRadius.element),
                    )
                    .border(
                        1.dp,
                        cardColor.copy(alpha = 0.25f),
                        RoundedCornerShape(AstryxRadius.element),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cardColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.md))
        Text(
            text = value,
            color = ax.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            color = ax.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                color = cardColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ChartCard(
    title: String,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
    trailing: (@Composable () -> Unit)? = null,
    chart: @Composable ColumnScope.() -> Unit,
) {
    val ax = LocalAstryxTheme.current

    AstryxCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.sm),
        contentPadding = PaddingValues(AstryxSpacing.base),
        elevation = AstryxElevation.LOW,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = ax.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
            )
            if (trailing != null) trailing()
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.base))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            content = chart,
        )
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onPressed: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    color: Color? = null,
    isOutlined: Boolean = false,
    fillMaxWidth: Boolean = false,
) {
    AstryxButton(
        label = label,
        onClick = onPressed,
        modifier = modifier,
        icon = icon,
        isLoading = isLoading,
        customColor = color,
        fillMaxWidth = fillMaxWidth,
        variant = if (isOutlined) AstryxButtonVariant.SECONDARY else AstryxButtonVariant.PRIMARY,
        size = AstryxButtonSize.MD,
    )
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Inbox,
    buttonLabel: String? = null,
    onAction: (() -> Unit)? = null,
    verticalPadding: Dp = AstryxSpacing.xxl,
) {
    val ax = LocalAstryxTheme.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.xl, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 340.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .popIn()
                    .size(68.dp)
                    .background(ax.neutralFill, RoundedCornerShape(AstryxRadius.container))
                    .border(1.dp, ax.border, RoundedCornerShape(AstryxRadius.container)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ax.iconSecondary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(modifier = Modifier.height(AstryxSpacing.base))
            Text(
                text = title,
                color = ax.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = ax.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )
            if (buttonLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(AstryxSpacing.lg))
                PrimaryButton(label = buttonLabel, onPressed = onAction)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(start = 16.dp, top = 22.dp, end = 16.dp, bottom = 8.dp),
) {
    val ax = LocalAstryxTheme.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = ax.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    color = ax.accent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun PermissionBanner(
    modifier: Modifier = Modifier,
    showNotificationWarning: Boolean = false,
    showExactAlarmWarning: Boolean = false,
    onFixNotification: (() -> Unit)? = null,
    onFixAlarm: (() -> Unit)? = null,
) {
    if (!showNotificationWarning && !showExactAlarmWarning) return

    Column(modifier = modifier.fillMaxWidth()) {
        if (showNotificationWarning) {
            AstryxBanner(
                tone = AstryxTone.WARNING,
                icon = Icons.Rounded.NotificationsOff,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                title = "Notifications Disabled",
                description = "You won't receive scheduled task reminders.",
                action = if (onFixNotification != null) {
                    {
                        TextButton(onClick = onFixNotification) {
                            Text("Enable", fontWeight = FontWeight.Bold)
                        }
                    }
                } else null,
            )
        }
        if (showExactAlarmWarning) {
            AstryxBanner(
                tone = AstryxTone.WARNING,
                icon = Icons.Rounded.AlarmOff,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                title = "Exact Alarms Disabled",
                description = "Reminders may be delayed by OS battery optimization.",
                action = if (onFixAlarm != null) {
                    {
                        TextButton(onClick = onFixAlarm) {
                            Text("Fix", fontWeight = FontWeight.Bold)
                        }
                    }
                } else null,
            )
        }
    }
}

@Composable
fun BudgetProgressBar(
    label: String,
    spent: Double,
    limit: Double,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₹",
) {
    val ax = LocalAstryxTheme.current
    val percentage = if (limit > 0.0) (spent / limit).coerceIn(0.0, 1.0).toFloat() else 0f
    val isOver = spent > limit
    val tone = when {
        isOver -> AstryxTone.ERROR
        percentage > 0.8f -> AstryxTone.WARNING
        else -> AstryxTone.SUCCESS
    }

    AstryxCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
        contentPadding = PaddingValues(AstryxSpacing.base),
        elevation = AstryxElevation.LOW,
    ) {
        AstryxProgressBar(
            value = percentage,
            label = label,
            valueLabel = "$currencySymbol${String.format(Locale.US, "%.0f", spent)} / $currencySymbol${String.format(Locale.US, "%.0f", limit)}",
            tone = tone,
            height = 7.dp,
            marks = listOf(
                AstryxProgressMark(position = 0.8f, tooltip = "80% budget warning threshold"),
            ),
        )
        Spacer(modifier = Modifier.height(AstryxSpacing.s6))
        Text(
            text = if (isOver) {
                "Over budget by $currencySymbol${String.format(Locale.US, "%.0f", spent - limit)}"
            } else {
                "${String.format(Locale.US, "%.0f", percentage * 100)}% used — $currencySymbol${String.format(Locale.US, "%.0f", limit - spent)} remaining"
            },
            color = ax.textSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AnimatedStatusBadge(
    status: String,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val (tone, icon) = when (status) {
        "Completed" -> AstryxTone.SUCCESS to Icons.Rounded.CheckCircle
        "Running" -> AstryxTone.INFO to Icons.Rounded.PlayCircle
        "Missed" -> AstryxTone.ERROR to Icons.Rounded.Cancel
        "Skipped" -> AstryxTone.NEUTRAL to Icons.Rounded.SkipNext
        else -> AstryxTone.ACCENT to Icons.Rounded.Schedule
    }

    AstryxBadge(
        label = status,
        modifier = modifier,
        tone = tone,
        icon = icon,
        isCompact = isCompact,
    )
}

@Composable
fun ScrollingButtonLabel(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    maxWidth: Dp = 100.dp,
    autoScroll: Boolean = true,
) {
    val reduceMotion = isReducedMotionEnabled()
    val scrollMod = if (autoScroll && !reduceMotion) {
        Modifier.basicMarquee(initialDelayMillis = 1800)
    } else {
        Modifier.horizontalScroll(rememberScrollState())
    }

    Box(
        modifier = modifier
            .widthIn(max = maxWidth)
            .semantics { contentDescription = text }
            .then(scrollMod),
    ) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
        )
    }
}
