/// Celebratory completion dialog with particle animation and session summary.
library;

import 'dart:math';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flowra/design_system/astryx.dart';

/// Shows a celebratory success dialog when a task or focus/study session completes.
Future<void> showCelebrationDialog({
  required BuildContext context,
  required String title,
  required String subtitle,
  int? durationMinutes,
  int? blockedAttempts,
  VoidCallback? onConfirm,
}) {
  HapticFeedback.heavyImpact();
  return showDialog(
    context: context,
    barrierDismissible: true,
    builder: (ctx) => _CelebrationDialog(
      title: title,
      subtitle: subtitle,
      durationMinutes: durationMinutes,
      blockedAttempts: blockedAttempts,
      onConfirm: onConfirm,
    ),
  );
}

class _CelebrationDialog extends StatefulWidget {
  final String title;
  final String subtitle;
  final int? durationMinutes;
  final int? blockedAttempts;
  final VoidCallback? onConfirm;

  const _CelebrationDialog({
    required this.title,
    required this.subtitle,
    this.durationMinutes,
    this.blockedAttempts,
    this.onConfirm,
  });

  @override
  State<_CelebrationDialog> createState() => _CelebrationDialogState();
}

class _CelebrationDialogState extends State<_CelebrationDialog>
    with SingleTickerProviderStateMixin {
  late AnimationController _controller;

  @override
  void initState() {
    super.initState();
    _controller = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1400),
    )..forward();
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final reduceMotion = MediaQuery.disableAnimationsOf(context);
    final ax = AstryxThemeData.of(context);
    final successTone = ax.tone(AstryxTone.success);
    final accentTone = ax.tone(AstryxTone.accent);
    final warnTone = ax.tone(AstryxTone.warning);

    return Dialog(
      backgroundColor: Colors.transparent,
      elevation: 0,
      insetPadding: const EdgeInsets.symmetric(horizontal: 24, vertical: 24),
      child: Stack(
        alignment: Alignment.center,
        children: [
          // Particle effect canvas
          if (!reduceMotion)
            Positioned.fill(
              child: AnimatedBuilder(
                animation: _controller,
                builder: (context, _) => CustomPaint(
                  painter: _ConfettiPainter(_controller.value, ax),
                ),
              ),
            ),
          // Main Card
          AstryxCard(
            elevation: AstryxElevation.high,
            borderRadius: AstryxRadius.page,
            customBorderColor: ax.isDark
                ? Colors.white.withValues(alpha: 0.14)
                : accentTone.border,
            padding: const EdgeInsets.all(28),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const AstryxBadge(
                  label: 'SESSION COMPLETE',
                  tone: AstryxTone.success,
                  isCompact: true,
                  showStatusDot: true,
                ),
                const SizedBox(height: 16),
                // Success Trophy / Icon
                Container(
                  width: 76,
                  height: 76,
                  decoration: BoxDecoration(
                    color: successTone.muted,
                    shape: BoxShape.circle,
                    border: Border.all(color: successTone.border, width: 1.5),
                  ),
                  child: Icon(
                    Icons.emoji_events_rounded,
                    color: successTone.solid,
                    size: 42,
                  ),
                ),
                const SizedBox(height: 16),
                Text(
                  widget.title,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontSize: 22,
                    fontWeight: FontWeight.w800,
                    color: ax.textPrimary,
                    letterSpacing: -0.3,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  widget.subtitle,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontSize: 14,
                    color: ax.textSecondary,
                    height: 1.4,
                  ),
                ),
                const SizedBox(height: 20),
                // Metrics Summary Row
                if (widget.durationMinutes != null ||
                    widget.blockedAttempts != null)
                  AstryxCard(
                    variant: AstryxCardVariant.tinted,
                    tone: AstryxTone.accent,
                    borderRadius: AstryxRadius.container,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 14,
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceAround,
                      children: [
                        if (widget.durationMinutes != null)
                          Column(
                            children: [
                              Text(
                                '${widget.durationMinutes}m',
                                style: TextStyle(
                                  fontSize: 20,
                                  fontWeight: FontWeight.w800,
                                  color: accentTone.solid,
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                'Focused Time',
                                style: TextStyle(
                                  fontSize: 11.5,
                                  fontWeight: FontWeight.w500,
                                  color: ax.textSecondary,
                                ),
                              ),
                            ],
                          ),
                        if (widget.blockedAttempts != null)
                          Column(
                            children: [
                              Text(
                                '${widget.blockedAttempts}',
                                style: TextStyle(
                                  fontSize: 20,
                                  fontWeight: FontWeight.w800,
                                  color: warnTone.solid,
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                'Distractions Blocked',
                                style: TextStyle(
                                  fontSize: 11.5,
                                  fontWeight: FontWeight.w500,
                                  color: ax.textSecondary,
                                ),
                              ),
                            ],
                          ),
                      ],
                    ),
                  ),
                const SizedBox(height: 24),
                // Primary Action Button
                AstryxButton(
                  label: 'Awesome!',
                  isFullWidth: true,
                  size: AstryxButtonSize.lg,
                  onPressed: () {
                    widget.onConfirm?.call();
                    Navigator.pop(context);
                  },
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _ConfettiPainter extends CustomPainter {
  final double progress;
  final AstryxThemeData ax;
  static final Random _rng = Random(42);

  _ConfettiPainter(this.progress, this.ax);

  List<Color> get _palette => [
        ax.accent,
        ax.tone(AstryxTone.success).solid,
        ax.tone(AstryxTone.warning).solid,
        ax.tone(AstryxTone.pink).solid,
        ax.tone(AstryxTone.yellow).solid,
        ax.tone(AstryxTone.cyan).solid,
      ];

  static final List<_Particle> _particles = List.generate(40, (i) {
    final angle = _rng.nextDouble() * 2 * pi;
    final speed = 120 + _rng.nextDouble() * 160;
    final colorIndex = _rng.nextInt(6);
    final size = 4.0 + _rng.nextDouble() * 5.0;
    return _Particle(
      angle: angle,
      speed: speed,
      colorIndex: colorIndex,
      size: size,
    );
  });

  @override
  void paint(Canvas canvas, Size size) {
    if (progress >= 1.0) return;

    final center = Offset(size.width / 2, size.height / 2);
    final paint = Paint()..style = PaintingStyle.fill;
    final palette = _palette;

    for (final p in _particles) {
      final distance = p.speed * progress;
      final x = center.dx + cos(p.angle) * distance;
      final y = center.dy + sin(p.angle) * distance + (progress * progress * 80);
      final alpha = ((1.0 - progress) * 255).toInt().clamp(0, 255);

      paint.color = palette[p.colorIndex].withAlpha(alpha);
      canvas.drawCircle(Offset(x, y), p.size * (1.0 - (progress * 0.5)), paint);
    }
  }

  @override
  bool shouldRepaint(covariant _ConfettiPainter oldDelegate) =>
      oldDelegate.progress != progress;
}

class _Particle {
  final double angle;
  final double speed;
  final int colorIndex;
  final double size;

  const _Particle({
    required this.angle,
    required this.speed,
    required this.colorIndex,
    required this.size,
  });
}
