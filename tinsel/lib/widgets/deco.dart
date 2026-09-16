import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../theme.dart';

/// Small pine tree silhouette used in the corner of hero panels.
class PineTree extends StatelessWidget {
  final double scale;
  const PineTree({super.key, this.scale = 1});

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: SizedBox(
        width: 150 * scale,
        height: 110 * scale,
        child: Stack(
          clipBehavior: Clip.none,
          children: [
            Positioned(
              right: 24 * scale,
              bottom: 0,
              child: _Triangle(width: 60 * scale, height: 64 * scale, color: const Color(0xFF0F3A2B)),
            ),
            Positioned(
              right: 34 * scale,
              bottom: 34 * scale,
              child: _Triangle(width: 40 * scale, height: 44 * scale, color: const Color(0xFF14472F)),
            ),
            Positioned(
              right: 96 * scale,
              bottom: 0,
              child: _Triangle(width: 40 * scale, height: 46 * scale, color: const Color(0xFF0C3125)),
            ),
            Positioned(
              right: 52 * scale,
              bottom: 70 * scale,
              child: Container(
                width: 9 * scale,
                height: 9 * scale,
                decoration: BoxDecoration(
                  color: TColor.gold,
                  shape: BoxShape.circle,
                  boxShadow: [BoxShadow(color: TColor.gold.withValues(alpha: .9), blurRadius: 10 * scale)],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Triangle extends StatelessWidget {
  final double width;
  final double height;
  final Color color;
  const _Triangle({required this.width, required this.height, required this.color});

  @override
  Widget build(BuildContext context) {
    return CustomPaint(size: Size(width, height), painter: _TrianglePainter(color));
  }
}

class _TrianglePainter extends CustomPainter {
  final Color color;
  _TrianglePainter(this.color);

  @override
  void paint(Canvas canvas, Size size) {
    final path = Path()
      ..moveTo(size.width / 2, 0)
      ..lineTo(size.width, size.height)
      ..lineTo(0, size.height)
      ..close();
    canvas.drawPath(path, Paint()..color = color);
  }

  @override
  bool shouldRepaint(covariant _TrianglePainter oldDelegate) => oldDelegate.color != color;
}

/// The rounded "hill" that grounds a hero illustration panel.
class SnowHill extends StatelessWidget {
  final Color color;
  const SnowHill({super.key, this.color = TColor.snow});

  @override
  Widget build(BuildContext context) {
    return Positioned(
      left: -20,
      right: -20,
      bottom: -40,
      child: IgnorePointer(
        child: Container(
          height: 110,
          decoration: BoxDecoration(color: color, borderRadius: const BorderRadius.vertical(top: Radius.circular(400))),
        ),
      ),
    );
  }
}

/// Primary red CTA button used throughout Tinsel.
class TinselButton extends StatelessWidget {
  final String label;
  final VoidCallback? onTap;
  final Color bg;
  final Color fg;
  final double radius;
  const TinselButton({super.key, required this.label, required this.onTap, this.bg = TColor.red, this.fg = Colors.white, this.radius = 20});

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: double.infinity,
      child: Material(
        color: bg,
        borderRadius: BorderRadius.circular(radius),
        child: InkWell(
          borderRadius: BorderRadius.circular(radius),
          onTap: onTap,
          child: Container(
            padding: const EdgeInsets.symmetric(vertical: 19),
            alignment: Alignment.center,
            child: Text(label, style: sans(size: 15, weight: FontWeight.w800, color: fg)),
          ),
        ),
      ),
    );
  }
}

/// Round back-arrow chip used atop several screens.
class BackChip extends StatelessWidget {
  final VoidCallback onTap;
  const BackChip({super.key, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.white,
      shape: const CircleBorder(),
      elevation: 0,
      child: InkWell(
        customBorder: const CircleBorder(),
        onTap: onTap,
        child: Container(
          width: 44,
          height: 44,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            boxShadow: [BoxShadow(color: TColor.inkA(.08), blurRadius: 12, offset: const Offset(0, 4))],
          ),
          child: const Icon(PhosphorIconsRegular.arrowLeft, size: 19, color: TColor.ink),
        ),
      ),
    );
  }
}

class SoftCard extends StatelessWidget {
  final Widget child;
  final EdgeInsets padding;
  final double radius;
  final Color color;
  const SoftCard({super.key, required this.child, this.padding = const EdgeInsets.all(18), this.radius = 22, this.color = Colors.white});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: padding,
      decoration: BoxDecoration(
        color: color,
        borderRadius: BorderRadius.circular(radius),
        boxShadow: [BoxShadow(color: TColor.inkA(.06), blurRadius: 20, offset: const Offset(0, 8))],
      ),
      child: child,
    );
  }
}

/// A [TextField] that owns a persistent [TextEditingController] but stays
/// mirrored to an externally-owned string (e.g. AppState), so programmatic
/// transforms (uppercasing, trimming) show up without fighting the caret
/// on every keystroke.
class SyncedField extends StatefulWidget {
  final String value;
  final ValueChanged<String> onChanged;
  final String? hint;
  final TextStyle? style;
  final bool obscure;
  final TextInputType? keyboardType;
  final int? maxLines;
  final TextAlign textAlign;

  const SyncedField({
    super.key,
    required this.value,
    required this.onChanged,
    this.hint,
    this.style,
    this.obscure = false,
    this.keyboardType,
    this.maxLines = 1,
    this.textAlign = TextAlign.start,
  });

  @override
  State<SyncedField> createState() => _SyncedFieldState();
}

class _SyncedFieldState extends State<SyncedField> {
  late final TextEditingController _controller = TextEditingController(text: widget.value);

  @override
  void didUpdateWidget(covariant SyncedField old) {
    super.didUpdateWidget(old);
    if (widget.value != _controller.text) {
      _controller.value = TextEditingValue(
        text: widget.value,
        selection: TextSelection.collapsed(offset: widget.value.length),
      );
    }
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return TextField(
      controller: _controller,
      onChanged: widget.onChanged,
      obscureText: widget.obscure,
      keyboardType: widget.keyboardType,
      maxLines: widget.obscure ? 1 : widget.maxLines,
      textAlign: widget.textAlign,
      style: widget.style ?? sans(size: 17, weight: FontWeight.w600),
      decoration: InputDecoration(
        border: InputBorder.none,
        isDense: true,
        hintText: widget.hint,
        hintStyle: (widget.style ?? sans(size: 17, weight: FontWeight.w600)).copyWith(color: TColor.inkA(.3)),
      ),
    );
  }
}

class ImageSlotBox extends StatelessWidget {
  final Color background;
  final String label;
  final double radius;
  const ImageSlotBox({super.key, required this.background, required this.label, this.radius = 16});

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(radius),
      child: Container(
        color: background,
        child: Stack(
          children: [
            Center(
              child: Icon(PhosphorIconsRegular.image, color: TColor.inkA(.28), size: 28),
            ),
            Positioned(
              left: 10,
              bottom: 9,
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                decoration: BoxDecoration(color: Colors.white.withValues(alpha: .9), borderRadius: BorderRadius.circular(999)),
                child: Text(
                  label,
                  style: sans(size: 10, weight: FontWeight.w700, color: TColor.ink, letterSpacing: 1.2),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
