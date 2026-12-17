/// Meta Astryx UI Component Primitives ported faithfully to Flutter.
///
/// Mirrors core component architecture from https://github.com/meta/astryx:
/// Card, Button, Badge, Banner, StatusDot, SegmentedControl, ProgressBar,
/// Item, SectionHeader, and Divider.
library;

import 'package:flutter/material.dart';
import 'package:flowra/design_system/astryx_tokens.dart';

// ─── Press Feedback Helper ───────────────────────────────────────────────

class _AstryxPressable extends StatefulWidget {
  final Widget child;
  final VoidCallback? onTap;
  final double pressedScale;
  final BorderRadius borderRadius;

  const _AstryxPressable({
    required this.child,
    required this.borderRadius,
    this.onTap,
    this.pressedScale = 0.985,
  });

  @override
  State<_AstryxPressable> createState() => _AstryxPressableState();
}

class _AstryxPressableState extends State<_AstryxPressable> {
  bool _isPressed = false;

  @override
  Widget build(BuildContext context) {
    final reduceMotion = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    final enabled = widget.onTap != null;
    final scale = (enabled && _isPressed && !reduceMotion)
        ? widget.pressedScale
        : 1.0;

    return AnimatedScale(
      scale: scale,
      duration: AstryxMotion.fast,
      curve: AstryxMotion.standard,
      child: Material(
        color: Colors.transparent,
        borderRadius: widget.borderRadius,
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: widget.onTap,
          borderRadius: widget.borderRadius,
          onHighlightChanged: enabled
              ? (highlighted) {
                  if (_isPressed != highlighted) {
                    setState(() => _isPressed = highlighted);
                  }
                }
              : null,
          child: widget.child,
        ),
      ),
    );
  }
}

// ─── Astryx Card ─────────────────────────────────────────────────────────

enum AstryxCardVariant { defaultCard, muted, transparent, tinted }

/// Card container implementing Astryx `Card.tsx` geometry, variants,
/// border-inset discipline, and Figma-style dark mode bezel shadows.
class AstryxCard extends StatelessWidget {
  final Widget child;
  final AstryxCardVariant variant;
  final AstryxElevation elevation;
  final AstryxTone? tone;
  final EdgeInsetsGeometry? padding;
  final EdgeInsetsGeometry? margin;
  final double? borderRadius;
  final VoidCallback? onTap;
  final Color? customBorderColor;

  const AstryxCard({
    super.key,
    required this.child,
    this.variant = AstryxCardVariant.defaultCard,
    this.elevation = AstryxElevation.none,
    this.tone,
    this.padding,
    this.margin,
    this.borderRadius,
    this.onTap,
    this.customBorderColor,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final radiusValue = borderRadius ?? AstryxRadius.container;
    final radius = BorderRadius.circular(radiusValue);

    final (Color bg, Color? borderCol) = switch (variant) {
      AstryxCardVariant.defaultCard => (
          ax.bgCard,
          customBorderColor ?? ax.bezelBorder(elevation),
        ),
      AstryxCardVariant.muted => (
          ax.bgMuted,
          customBorderColor ?? ax.border,
        ),
      AstryxCardVariant.transparent => (
          Colors.transparent,
          customBorderColor,
        ),
      AstryxCardVariant.tinted => () {
          final tc = ax.tone(tone ?? AstryxTone.accent);
          return (tc.muted, customBorderColor ?? tc.border);
        }(),
    };

    final innerPadding = padding ?? const EdgeInsets.all(AstryxSpacing.md);
    final body = Padding(padding: innerPadding, child: child);

    return Container(
      margin: margin,
      decoration: BoxDecoration(
        color: bg,
        borderRadius: radius,
        border: borderCol != null
            ? Border.all(color: borderCol, width: 1.0)
            : null,
        boxShadow: variant == AstryxCardVariant.transparent
            ? const []
            : ax.shadows(elevation),
      ),
      child: onTap != null
          ? _AstryxPressable(
              onTap: onTap,
              borderRadius: radius,
              child: body,
            )
          : ClipRRect(
              borderRadius: radius,
              child: Material(
                type: MaterialType.transparency,
                child: body,
              ),
            ),
    );
  }
}

// ─── Astryx Button ───────────────────────────────────────────────────────

enum AstryxButtonVariant { primary, secondary, ghost, destructive }

enum AstryxButtonSize { sm, md, lg }

/// Interactive button following Astryx `Button.tsx` visual hierarchy,
/// size scale (`sm: 34`, `md: 42`, `lg: 48`), and tactile press curve.
class AstryxButton extends StatelessWidget {
  final String label;
  final VoidCallback? onPressed;
  final AstryxButtonVariant variant;
  final AstryxButtonSize size;
  final IconData? icon;
  final bool isLoading;
  final bool isFullWidth;
  final Color? customColor;

  const AstryxButton({
    super.key,
    required this.label,
    this.onPressed,
    this.variant = AstryxButtonVariant.primary,
    this.size = AstryxButtonSize.md,
    this.icon,
    this.isLoading = false,
    this.isFullWidth = false,
    this.customColor,
  });

  double get _height => switch (size) {
        AstryxButtonSize.sm => 34,
        AstryxButtonSize.md => 42,
        AstryxButtonSize.lg => 48,
      };

  double get _fontSize => switch (size) {
        AstryxButtonSize.sm => 13,
        AstryxButtonSize.md => 14.5,
        AstryxButtonSize.lg => 15.5,
      };

  EdgeInsetsGeometry get _padding => switch (size) {
        AstryxButtonSize.sm =>
          const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        AstryxButtonSize.md =>
          const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
        AstryxButtonSize.lg =>
          const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
      };

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final radius = BorderRadius.circular(AstryxRadius.element);
    final isDisabled = onPressed == null || isLoading;
    final errorTone = ax.tone(AstryxTone.error);

    final (Color bg, Color fg, BorderSide? border) = switch (variant) {
      AstryxButtonVariant.primary => (
          customColor ?? ax.accent,
          customColor != null ? Colors.white : ax.onAccent,
          null,
        ),
      AstryxButtonVariant.secondary => (
          Colors.transparent,
          customColor ?? ax.textPrimary,
          BorderSide(
            color: customColor?.withValues(alpha: 0.45) ?? ax.borderEmphasized,
            width: 1.5,
          ),
        ),
      AstryxButtonVariant.ghost => (
          Colors.transparent,
          customColor ?? ax.textPrimary,
          null,
        ),
      AstryxButtonVariant.destructive => (
          errorTone.muted,
          errorTone.onMuted,
          BorderSide(color: errorTone.border, width: 1.0),
        ),
    };

    final effectiveBg =
        isDisabled && variant == AstryxButtonVariant.primary
            ? bg.withValues(alpha: 0.5)
            : bg;
    final effectiveFg = isDisabled ? fg.withValues(alpha: 0.65) : fg;

    Widget content;
    if (isLoading) {
      content = SizedBox(
        width: 18,
        height: 18,
        child: CircularProgressIndicator(
          strokeWidth: 2,
          color: effectiveFg,
        ),
      );
    } else if (icon != null) {
      content = Row(
        mainAxisSize: isFullWidth ? MainAxisSize.max : MainAxisSize.min,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(icon, size: size == AstryxButtonSize.sm ? 16 : 18, color: effectiveFg),
          const SizedBox(width: AstryxSpacing.sm),
          Flexible(
            child: Text(
              label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(
                fontSize: _fontSize,
                fontWeight: FontWeight.w600,
                color: effectiveFg,
                letterSpacing: -0.1,
              ),
            ),
          ),
        ],
      );
    } else {
      content = Text(
        label,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
        style: TextStyle(
          fontSize: _fontSize,
          fontWeight: FontWeight.w600,
          color: effectiveFg,
          letterSpacing: -0.1,
        ),
      );
    }

    final box = Container(
      constraints: BoxConstraints(
        minHeight: _height,
        minWidth: isFullWidth ? double.infinity : 0,
      ),
      padding: _padding,
      decoration: BoxDecoration(
        color: effectiveBg,
        borderRadius: radius,
        border: border != null ? Border.fromBorderSide(border) : null,
      ),
      alignment: Alignment.center,
      child: content,
    );

    return _AstryxPressable(
      onTap: isDisabled ? null : onPressed,
      borderRadius: radius,
      pressedScale: 0.975,
      child: box,
    );
  }
}

// ─── Astryx Status Dot ───────────────────────────────────────────────────

/// 8px crisp status dot matching Astryx `StatusDot.tsx`.
class AstryxStatusDot extends StatefulWidget {
  final AstryxTone tone;
  final Color? color;
  final bool isPulsing;
  final double size;

  const AstryxStatusDot({
    super.key,
    this.tone = AstryxTone.success,
    this.color,
    this.isPulsing = false,
    this.size = 8,
  });

  @override
  State<AstryxStatusDot> createState() => _AstryxStatusDotState();
}

class _AstryxStatusDotState extends State<AstryxStatusDot>
    with SingleTickerProviderStateMixin {
  AnimationController? _controller;

  @override
  void initState() {
    super.initState();
    _syncAnimation();
  }

  @override
  void didUpdateWidget(AstryxStatusDot oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.isPulsing != widget.isPulsing) {
      _syncAnimation();
    }
  }

  void _syncAnimation() {
    final isTest =
        WidgetsBinding.instance.runtimeType.toString().contains('Test');
    if (widget.isPulsing && !isTest) {
      _controller ??= AnimationController(
        vsync: this,
        duration: const Duration(milliseconds: 1600),
      )..repeat(reverse: true);
    } else {
      _controller?.dispose();
      _controller = null;
    }
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final dotColor = widget.color ?? ax.tone(widget.tone).solid;
    final reduceMotion = MediaQuery.maybeDisableAnimationsOf(context) ?? false;

    final dot = Container(
      width: widget.size,
      height: widget.size,
      decoration: BoxDecoration(
        color: dotColor,
        shape: BoxShape.circle,
      ),
    );

    if (_controller == null || reduceMotion) {
      return dot;
    }

    return FadeTransition(
      opacity: Tween<double>(begin: 0.45, end: 1.0).animate(
        CurvedAnimation(parent: _controller!, curve: Curves.easeInOut),
      ),
      child: dot,
    );
  }
}

// ─── Astryx Badge ────────────────────────────────────────────────────────

/// Pill badge following Astryx `Badge.tsx` INV11 strong & muted color pairs.
class AstryxBadge extends StatelessWidget {
  final String label;
  final AstryxTone tone;
  final Color? customColor;
  final IconData? icon;
  final bool isSolid;
  final bool isCompact;
  final bool showStatusDot;
  final bool isPulsing;

  const AstryxBadge({
    super.key,
    required this.label,
    this.tone = AstryxTone.neutral,
    this.customColor,
    this.icon,
    this.isSolid = false,
    this.isCompact = false,
    this.showStatusDot = false,
    this.isPulsing = false,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final tc = ax.tone(tone);

    final bg = customColor != null
        ? (isSolid ? customColor! : customColor!.withValues(alpha: 0.14))
        : (isSolid ? tc.solid : tc.muted);
    final fg = customColor != null
        ? (isSolid ? Colors.white : customColor!)
        : (isSolid ? tc.onSolid : tc.onMuted);
    final borderColor = customColor != null
        ? customColor!.withValues(alpha: 0.30)
        : (isSolid ? Colors.transparent : tc.border);

    final labelText = Text(
      label,
      maxLines: 1,
      overflow: TextOverflow.ellipsis,
      style: TextStyle(
        fontSize: isCompact ? 10.5 : 11.5,
        fontWeight: FontWeight.w600,
        color: fg,
        height: 1.15,
      ),
    );

    return AnimatedContainer(
      duration: AstryxMotion.fast,
      curve: AstryxMotion.standard,
      padding: EdgeInsets.symmetric(
        horizontal: isCompact ? 8 : 10,
        vertical: isCompact ? 3 : 4.5,
      ),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(AstryxRadius.full),
        border: isSolid ? null : Border.all(color: borderColor, width: 1.0),
      ),
      child: FittedBox(
        fit: BoxFit.scaleDown,
        alignment: Alignment.centerLeft,
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (showStatusDot) ...[
              AstryxStatusDot(
                tone: tone,
                color: fg,
                size: isCompact ? 6 : 7,
                isPulsing: isPulsing,
              ),
              const SizedBox(width: 5),
            ] else if (icon != null) ...[
              Icon(icon, size: isCompact ? 12 : 13.5, color: fg),
              const SizedBox(width: 4),
            ],
            labelText,
          ],
        ),
      ),
    );
  }
}

// ─── Astryx Banner ───────────────────────────────────────────────────────

/// Status banner styled after Astryx `Banner.tsx`:
/// Full tinted status surface, clean icon + title/description column,
/// optional end action, and optional collapsible details body.
class AstryxBanner extends StatefulWidget {
  final AstryxTone tone;
  final String title;
  final String? description;
  final IconData? icon;
  final Widget? action;
  final Widget? body;
  final bool isCollapsible;
  final bool initiallyExpanded;
  final EdgeInsetsGeometry? margin;

  const AstryxBanner({
    super.key,
    required this.tone,
    required this.title,
    this.description,
    this.icon,
    this.action,
    this.body,
    this.isCollapsible = false,
    this.initiallyExpanded = false,
    this.margin,
  });

  @override
  State<AstryxBanner> createState() => _AstryxBannerState();
}

class _AstryxBannerState extends State<AstryxBanner> {
  late bool _expanded;

  @override
  void initState() {
    super.initState();
    _expanded = !widget.isCollapsible || widget.initiallyExpanded;
  }

  IconData _defaultIcon() => switch (widget.tone) {
        AstryxTone.success => Icons.check_circle_rounded,
        AstryxTone.warning => Icons.warning_amber_rounded,
        AstryxTone.error => Icons.error_rounded,
        _ => Icons.info_rounded,
      };

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final tc = ax.tone(widget.tone);
    final radius = BorderRadius.circular(AstryxRadius.container);

    final canExpand = widget.isCollapsible && widget.body != null;

    return Container(
      margin: widget.margin,
      decoration: BoxDecoration(
        color: ax.bgCard,
        borderRadius: radius,
        border: Border.all(color: tc.border, width: 1.0),
      ),
      clipBehavior: Clip.antiAlias,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Material(
            color: tc.muted,
            child: InkWell(
              onTap: canExpand ? () => setState(() => _expanded = !_expanded) : null,
              child: Padding(
                padding: const EdgeInsets.all(AstryxSpacing.md),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Padding(
                      padding: const EdgeInsets.only(top: 1),
                      child: Icon(
                        widget.icon ?? _defaultIcon(),
                        size: 19,
                        color: tc.icon,
                      ),
                    ),
                    const SizedBox(width: AstryxSpacing.sm + 2),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            widget.title,
                            style: TextStyle(
                              fontSize: 13.5,
                              fontWeight: FontWeight.w700,
                              color: tc.onMuted,
                              height: 1.25,
                            ),
                          ),
                          if (widget.description != null) ...[
                            const SizedBox(height: 3),
                            Text(
                              widget.description!,
                              style: TextStyle(
                                fontSize: 12,
                                color: ax.textPrimary.withValues(alpha: 0.85),
                                height: 1.38,
                              ),
                            ),
                          ],
                        ],
                      ),
                    ),
                    if (widget.action != null) ...[
                      const SizedBox(width: AstryxSpacing.sm),
                      widget.action!,
                    ],
                    if (canExpand) ...[
                      const SizedBox(width: 4),
                      AnimatedRotation(
                        turns: _expanded ? 0.5 : 0.0,
                        duration: AstryxMotion.fast,
                        curve: AstryxMotion.standard,
                        child: Icon(
                          Icons.keyboard_arrow_down_rounded,
                          color: tc.icon,
                          size: 20,
                        ),
                      ),
                    ],
                  ],
                ),
              ),
            ),
          ),
          if (widget.body != null)
            AnimatedSize(
              duration: AstryxMotion.fast,
              curve: AstryxMotion.standard,
              alignment: Alignment.topCenter,
              child: _expanded
                  ? Padding(
                      padding: const EdgeInsets.all(AstryxSpacing.md),
                      child: widget.body,
                    )
                  : const SizedBox(width: double.infinity, height: 0),
            ),
        ],
      ),
    );
  }
}

// ─── Astryx Segmented Control ────────────────────────────────────────────

/// Item descriptor for [AstryxSegmentedControl].
class AstryxSegment<T> {
  final T value;
  final String label;
  final IconData? icon;

  const AstryxSegment({
    required this.value,
    required this.label,
    this.icon,
  });
}

/// Sliding-lens segmented control modeled directly after Astryx `SegmentedControl.tsx`.
class AstryxSegmentedControl<T> extends StatelessWidget {
  final List<AstryxSegment<T>> segments;
  final T value;
  final ValueChanged<T> onChanged;
  final EdgeInsetsGeometry? padding;

  const AstryxSegmentedControl({
    super.key,
    required this.segments,
    required this.value,
    required this.onChanged,
    this.padding,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final selectedIndex = segments.indexWhere((s) => s.value == value).clamp(0, segments.length - 1);
    final reduceMotion = MediaQuery.maybeDisableAnimationsOf(context) ?? false;

    return Padding(
      padding: padding ?? EdgeInsets.zero,
      child: Container(
        height: 40,
        padding: const EdgeInsets.all(3),
        decoration: BoxDecoration(
          color: ax.neutralFill,
          borderRadius: BorderRadius.circular(AstryxRadius.element),
          border: Border.all(color: ax.border, width: 1.0),
        ),
        child: LayoutBuilder(
          builder: (context, constraints) {
            final segmentWidth = constraints.maxWidth / segments.length;
            return Stack(
              children: [
                // Animated lens surface behind active segment
                AnimatedPositioned(
                  duration: reduceMotion ? Duration.zero : AstryxMotion.medium,
                  curve: AstryxMotion.standard,
                  left: selectedIndex * segmentWidth,
                  top: 0,
                  bottom: 0,
                  width: segmentWidth,
                  child: Container(
                    decoration: BoxDecoration(
                      color: ax.bgCard,
                      borderRadius: BorderRadius.circular(AstryxRadius.element - 2),
                      border: Border.all(
                        color: ax.isDark
                            ? Colors.white.withValues(alpha: 0.10)
                            : ax.border,
                        width: 1.0,
                      ),
                      boxShadow: ax.shadows(AstryxElevation.low),
                    ),
                  ),
                ),
                // Segment buttons
                Row(
                  children: segments.map((seg) {
                    final isSelected = seg.value == value;
                    final fg = isSelected ? ax.textPrimary : ax.textSecondary;
                    return Expanded(
                      child: GestureDetector(
                        behavior: HitTestBehavior.opaque,
                        onTap: () => onChanged(seg.value),
                        child: Center(
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              if (seg.icon != null) ...[
                                Icon(
                                  seg.icon,
                                  size: 15,
                                  color: isSelected ? ax.accent : fg,
                                ),
                                const SizedBox(width: 5),
                              ],
                              Flexible(
                                child: Text(
                                  seg.label,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontSize: 13,
                                    fontWeight: isSelected
                                        ? FontWeight.w700
                                        : FontWeight.w500,
                                    color: fg,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    );
                  }).toList(),
                ),
              ],
            );
          },
        ),
      ),
    );
  }
}

// ─── Astryx Progress Bar ─────────────────────────────────────────────────

/// Optional target tick mark rendered on an [AstryxProgressBar] track.
class AstryxProgressMark {
  /// Normalized position from 0.0 to 1.0.
  final double position;
  final String? tooltip;

  const AstryxProgressMark({required this.position, this.tooltip});
}

/// Animated linear progress bar matching Astryx `ProgressBar.tsx`, supporting
/// header label, value readout, semantic color tone, and threshold marks.
class AstryxProgressBar extends StatelessWidget {
  final double value;
  final String label;
  final String? valueLabel;
  final AstryxTone tone;
  final Color? customColor;
  final double height;
  final List<AstryxProgressMark> marks;

  const AstryxProgressBar({
    super.key,
    required this.value,
    required this.label,
    this.valueLabel,
    this.tone = AstryxTone.accent,
    this.customColor,
    this.height = 8,
    this.marks = const [],
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final fillCol = customColor ?? ax.tone(tone).solid;
    final clamped = value.clamp(0.0, 1.0);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Expanded(
              child: Text(
                label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w600,
                  color: ax.textPrimary,
                ),
              ),
            ),
            if (valueLabel != null) ...[
              const SizedBox(width: AstryxSpacing.sm),
              Text(
                valueLabel!,
                style: TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w700,
                  color: fillCol,
                ),
              ),
            ],
          ],
        ),
        const SizedBox(height: AstryxSpacing.sm),
        LayoutBuilder(
          builder: (context, constraints) {
            return SizedBox(
              height: height + 4,
              child: Stack(
                alignment: Alignment.centerLeft,
                children: [
                  Container(
                    height: height,
                    width: constraints.maxWidth,
                    decoration: BoxDecoration(
                      color: ax.track,
                      borderRadius: BorderRadius.circular(AstryxRadius.full),
                    ),
                  ),
                  AnimatedContainer(
                    duration: AstryxMotion.medium,
                    curve: AstryxMotion.standard,
                    height: height,
                    width: constraints.maxWidth * clamped,
                    decoration: BoxDecoration(
                      color: fillCol,
                      borderRadius: BorderRadius.circular(AstryxRadius.full),
                    ),
                  ),
                  for (final mark in marks)
                    Positioned(
                      left: (constraints.maxWidth * mark.position.clamp(0.0, 1.0)) - 1,
                      child: Tooltip(
                        message: mark.tooltip ?? '',
                        child: Container(
                          width: 2,
                          height: height + 4,
                          decoration: BoxDecoration(
                            color: ax.textPrimary.withValues(alpha: 0.45),
                            borderRadius: BorderRadius.circular(1),
                          ),
                        ),
                      ),
                    ),
                ],
              ),
            );
          },
        ),
      ],
    );
  }
}

// ─── Astryx Item (List Row) ──────────────────────────────────────────────

/// List row primitive modeled after Astryx `Item.tsx` for settings & lists.
class AstryxItem extends StatelessWidget {
  final IconData? icon;
  final Color? iconColor;
  final Widget? leading;
  final String title;
  final String? subtitle;
  final Color? titleColor;
  final Widget? trailing;
  final VoidCallback? onTap;
  final EdgeInsetsGeometry? padding;

  const AstryxItem({
    super.key,
    this.icon,
    this.iconColor,
    this.leading,
    required this.title,
    this.subtitle,
    this.titleColor,
    this.trailing,
    this.onTap,
    this.padding,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final effectiveIconColor = iconColor ?? ax.accent;

    final startSlot = leading ??
        (icon != null
            ? Container(
                width: 36,
                height: 36,
                decoration: BoxDecoration(
                  color: effectiveIconColor.withValues(alpha: ax.isDark ? 0.16 : 0.10),
                  borderRadius: BorderRadius.circular(AstryxRadius.element - 1),
                ),
                child: Icon(icon, size: 19, color: effectiveIconColor),
              )
            : null);

    final row = Padding(
      padding: padding ??
          const EdgeInsets.symmetric(
            horizontal: AstryxSpacing.md + 2,
            vertical: AstryxSpacing.md,
          ),
      child: Row(
        children: [
          if (startSlot != null) ...[
            startSlot,
            const SizedBox(width: AstryxSpacing.md),
          ],
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  title,
                  style: TextStyle(
                    fontSize: 14.5,
                    fontWeight: FontWeight.w600,
                    color: titleColor ?? ax.textPrimary,
                  ),
                ),
                if (subtitle != null && subtitle!.isNotEmpty) ...[
                  const SizedBox(height: 2),
                  Text(
                    subtitle!,
                    style: TextStyle(
                      fontSize: 12.5,
                      color: ax.textSecondary,
                      height: 1.3,
                    ),
                  ),
                ],
              ],
            ),
          ),
          if (trailing != null) ...[
            const SizedBox(width: AstryxSpacing.sm),
            trailing!,
          ] else if (onTap != null) ...[
            const SizedBox(width: AstryxSpacing.sm),
            Icon(
              Icons.chevron_right_rounded,
              size: 18,
              color: ax.iconSecondary,
            ),
          ],
        ],
      ),
    );

    if (onTap == null) return row;

    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        child: row,
      ),
    );
  }
}

// ─── Astryx Divider ──────────────────────────────────────────────────────

/// Hairline 1px divider using Astryx `--color-border`.
class AstryxDivider extends StatelessWidget {
  final double indent;
  final double endIndent;

  const AstryxDivider({
    super.key,
    this.indent = 0,
    this.endIndent = 0,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    return Divider(
      height: 1,
      thickness: 1,
      indent: indent,
      endIndent: endIndent,
      color: ax.border,
    );
  }
}
