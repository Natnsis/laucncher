import 'package:flutter/material.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class JoinedScreen extends StatelessWidget {
  final AppState state;
  const JoinedScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(30, 10, 30, 34),
      children: [
        Align(
          alignment: Alignment.topLeft,
          child: BackChip(onTap: state.backHome),
        ),
        const SizedBox(height: 10),
        Center(
          child: Column(children: [
            Container(
              width: 112,
              height: 112,
              margin: const EdgeInsets.only(bottom: 24),
              decoration: BoxDecoration(
                gradient: const LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [TColor.greenDeep, TColor.greenBright]),
                borderRadius: BorderRadius.circular(36),
              ),
              alignment: Alignment.bottomCenter,
              child: ClipRRect(
                borderRadius: BorderRadius.circular(36),
                child: Stack(alignment: Alignment.center, children: [
                  Positioned(left: 0, right: 0, bottom: 0, child: Container(height: 22, color: TColor.snow)),
                  Padding(
                    padding: const EdgeInsets.only(bottom: 16),
                    child: Stack(alignment: Alignment.center, children: [
                      CustomPaint(size: const Size(38, 34), painter: _Tri(TColor.mint)),
                      Positioned(top: -9, child: Container(width: 9, height: 9, decoration: BoxDecoration(color: TColor.gold, shape: BoxShape.circle, boxShadow: [BoxShadow(color: TColor.gold.withValues(alpha: .9), blurRadius: 10)]))),
                    ]),
                  ),
                ]),
              ),
            ),
            Text("You're in the circle", style: serif(size: 31, height: 1.15), textAlign: TextAlign.center),
            const SizedBox(height: 10),
            ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 290),
              child: RichText(
                textAlign: TextAlign.center,
                text: TextSpan(style: sans(size: 14.5, height: 1.65, color: TColor.inkA(.58)), children: [
                  const TextSpan(text: "You're member 12 of "),
                  TextSpan(text: 'Mistletoe Circle', style: sans(size: 14.5, weight: FontWeight.w700, color: TColor.ink)),
                  const TextSpan(text: ". You'll be notified the moment the draw runs."),
                ]),
              ),
            ),
            Container(
              margin: const EdgeInsets.symmetric(vertical: 18),
              constraints: const BoxConstraints(maxWidth: 300),
              padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 15),
              decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(18)),
              child: Text(
                "Add a wishlist hint now — it's the only thing your secret giver will see about you.",
                style: sans(size: 13, height: 1.65, color: TColor.inkA(.68)),
              ),
            ),
            ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 300),
              child: TinselButton(label: 'Go to the lobby', onTap: state.backCircle, bg: TColor.ink),
            ),
            const SizedBox(height: 10),
            TextButton(
              onPressed: state.goProfile,
              child: Text('Add a wishlist hint', style: sans(size: 13.5, weight: FontWeight.w700, color: TColor.inkA(.5))),
            ),
          ]),
        ),
      ],
    );
  }
}

class _Tri extends CustomPainter {
  final Color color;
  _Tri(this.color);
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
  bool shouldRepaint(covariant _Tri oldDelegate) => oldDelegate.color != color;
}
