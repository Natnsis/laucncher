import 'dart:math';
import 'package:flutter/material.dart';

/// Falling snow + twinkling stars, matching the sc-snow / sc-twinkle
/// keyframes from the design mock. Purely decorative, ignores hit testing.
class SnowOverlay extends StatefulWidget {
  final int flakes;
  final int stars;
  final double opacity;
  const SnowOverlay({super.key, this.flakes = 10, this.stars = 5, this.opacity = 0.85});

  @override
  State<SnowOverlay> createState() => _SnowOverlayState();
}

class _SnowOverlayState extends State<SnowOverlay> with SingleTickerProviderStateMixin {
  late final AnimationController _c;
  late final List<_Flake> _flakeData;
  late final List<_Star> _starData;

  @override
  void initState() {
    super.initState();
    final rnd = Random(7);
    _flakeData = List.generate(widget.flakes, (i) {
      return _Flake(
        left: rnd.nextDouble(),
        size: 2 + rnd.nextDouble() * 2,
        duration: 7 + rnd.nextDouble() * 8,
        delay: rnd.nextDouble() * 6,
      );
    });
    _starData = List.generate(widget.stars, (i) {
      return _Star(
        left: rnd.nextDouble(),
        top: 10 + rnd.nextDouble() * 40,
        duration: 3 + rnd.nextDouble() * 1.2,
        delay: rnd.nextDouble() * 2,
      );
    });
    _c = AnimationController(vsync: this, duration: const Duration(seconds: 20))..repeat();
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: ClipRect(
        child: AnimatedBuilder(
          animation: _c,
          builder: (context, _) {
            final t = _c.value * 20; // seconds elapsed within loop
            return LayoutBuilder(builder: (context, box) {
              final h = box.maxHeight.isFinite ? box.maxHeight : 300.0;
              final w = box.maxWidth.isFinite ? box.maxWidth : 300.0;
              return Stack(
                children: [
                  for (final s in _starData)
                    Positioned(
                      left: s.left * w,
                      top: s.top,
                      child: Opacity(
                        opacity: _twinkle(t, s.duration, s.delay),
                        child: Container(
                          width: 2,
                          height: 2,
                          decoration: const BoxDecoration(color: Colors.white, shape: BoxShape.circle),
                        ),
                      ),
                    ),
                  for (final f in _flakeData)
                    Builder(builder: (context) {
                      final progress = ((t - f.delay) % f.duration) / f.duration;
                      if (progress < 0) return const SizedBox.shrink();
                      final y = -12 + progress * (h + 24);
                      final op = progress < 0.12 ? (progress / 0.12) * widget.opacity : widget.opacity * (1 - progress);
                      return Positioned(
                        left: f.left * w,
                        top: y,
                        child: Opacity(
                          opacity: op.clamp(0, 1),
                          child: Container(
                            width: f.size,
                            height: f.size,
                            decoration: const BoxDecoration(color: Colors.white, shape: BoxShape.circle),
                          ),
                        ),
                      );
                    }),
                ],
              );
            });
          },
        ),
      ),
    );
  }

  double _twinkle(double t, double duration, double delay) {
    final phase = ((t - delay) % duration) / duration * pi * 2;
    return 0.25 + 0.65 * ((sin(phase) + 1) / 2);
  }
}

class _Flake {
  final double left;
  final double size;
  final double duration;
  final double delay;
  _Flake({required this.left, required this.size, required this.duration, required this.delay});
}

class _Star {
  final double left;
  final double top;
  final double duration;
  final double delay;
  _Star({required this.left, required this.top, required this.duration, required this.delay});
}

/// Gentle up/down float, matching @keyframes sc-float.
class FloatWrap extends StatefulWidget {
  final Widget child;
  final Duration duration;
  const FloatWrap({super.key, required this.child, this.duration = const Duration(milliseconds: 5000)});

  @override
  State<FloatWrap> createState() => _FloatWrapState();
}

class _FloatWrapState extends State<FloatWrap> with SingleTickerProviderStateMixin {
  late final AnimationController _c;

  @override
  void initState() {
    super.initState();
    _c = AnimationController(vsync: this, duration: widget.duration)..repeat(reverse: true);
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _c,
      builder: (context, child) {
        final dy = -7 * Curves.easeInOut.transform(_c.value);
        return Transform.translate(offset: Offset(0, dy), child: child);
      },
      child: widget.child,
    );
  }
}
