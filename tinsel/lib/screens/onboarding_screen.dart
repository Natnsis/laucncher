import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/snow.dart';
import '../widgets/deco.dart';

class OnboardingScreen extends StatelessWidget {
  final AppState state;
  const OnboardingScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final pages = [
      _ObPage(
        gradient: const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [TColor.greenDeep, TColor.greenMid, TColor.greenSoft],
        ),
        illustration: _GiftStack(),
        title: 'One circle, one secret each',
        body: 'Everyone gives to one person, everyone gets from one person. A single unbroken loop.',
      ),
      _ObPage(
        gradient: const LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0xFF0E3A2C), TColor.greenBright],
        ),
        illustration: const _WreathAvatars(),
        title: 'Nobody sees the whole list',
        body: 'Not the group creator. Not us. The only thing the app will ever tell you is your own person.',
      ),
      _ObPage(
        gradient: const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [TColor.red, TColor.redDeep],
        ),
        illustration: const _PolaroidPair(),
        title: 'Then tell the story yourself',
        body: "After Christmas, post what you gave and what you got. Your caption, your reveal.",
        hill: true,
      ),
    ];

    return Column(
      children: [
        const SizedBox(height: 10),
        Expanded(
          child: AnimatedSwitcher(
            duration: const Duration(milliseconds: 350),
            transitionBuilder: (child, anim) => FadeTransition(
              opacity: anim,
              child: SlideTransition(
                position: Tween<Offset>(begin: const Offset(.06, 0), end: Offset.zero).animate(anim),
                child: child,
              ),
            ),
            child: KeyedSubtree(key: ValueKey(state.ob), child: pages[state.ob]),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(34, 18, 34, 26),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Row(
                children: List.generate(3, (i) {
                  final active = state.ob == i;
                  return AnimatedContainer(
                    duration: const Duration(milliseconds: 250),
                    margin: const EdgeInsets.only(right: 7),
                    width: 7,
                    height: 7,
                    decoration: BoxDecoration(
                      color: active ? TColor.ink : TColor.inkA(.2),
                      shape: BoxShape.circle,
                    ),
                  );
                }),
              ),
              Row(
                children: [
                  TextButton(
                    onPressed: state.skipOnboard,
                    child: Text('Skip', style: sans(size: 13.5, weight: FontWeight.w600, color: TColor.inkA(.45))),
                  ),
                  const SizedBox(width: 6),
                  Material(
                    color: Colors.white,
                    shape: const CircleBorder(side: BorderSide(color: TColor.ink, width: 2)),
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: state.nextOnboard,
                      child: const SizedBox(
                        width: 58,
                        height: 58,
                        child: Icon(PhosphorIconsRegular.arrowRight, size: 20, color: TColor.ink),
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _ObPage extends StatelessWidget {
  final Gradient gradient;
  final Widget illustration;
  final String title;
  final String body;
  final bool hill;
  const _ObPage({required this.gradient, required this.illustration, required this.title, required this.body, this.hill = false});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 34),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          ClipRRect(
            borderRadius: BorderRadius.circular(30),
            child: Container(
              width: double.infinity,
              height: 340,
              decoration: BoxDecoration(gradient: gradient),
              child: Stack(
                alignment: Alignment.bottomCenter,
                clipBehavior: Clip.none,
                children: [
                  const Positioned.fill(child: SnowOverlay(flakes: 4, stars: 3)),
                  if (hill) const SnowHill(),
                  Padding(padding: const EdgeInsets.only(bottom: 26), child: illustration),
                ],
              ),
            ),
          ),
          Padding(
            padding: const EdgeInsets.only(top: 26),
            child: Text(title, style: serif(size: 27, height: 1.2)),
          ),
          const SizedBox(height: 10),
          Text(body, style: sans(size: 14.5, height: 1.6, color: TColor.inkA(.6))),
        ],
      ),
    );
  }
}

class _GiftStack extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return FloatWrap(
      child: SizedBox(
        width: 200,
        height: 200,
        child: Stack(children: [
          Positioned(left: 14, top: 96, child: _giftBox(86, 86, TColor.green, 10, ribbon: TColor.gold)),
          Positioned(left: 96, top: 60, child: _giftBox(92, 92, TColor.red, 10, ribbon: TColor.snow)),
          Positioned(left: 44, top: 24, child: _giftBox(72, 72, TColor.gold, 10, ribbon: TColor.green)),
        ]),
      ),
    );
  }

  Widget _giftBox(double w, double h, Color color, double radius, {required Color ribbon}) {
    return Container(
      width: w,
      height: h,
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(radius)),
      child: Stack(children: [
        Positioned(left: w * .42, top: 0, bottom: 0, width: w * .12, child: Container(color: ribbon)),
        Positioned(left: 0, right: 0, top: h * .42, height: h * .12, child: Container(color: ribbon)),
      ]),
    );
  }
}

class _WreathAvatars extends StatefulWidget {
  const _WreathAvatars();
  @override
  State<_WreathAvatars> createState() => _WreathAvatarsState();
}

class _WreathAvatarsState extends State<_WreathAvatars> with SingleTickerProviderStateMixin {
  late final AnimationController _c;
  @override
  void initState() {
    super.initState();
    _c = AnimationController(vsync: this, duration: const Duration(seconds: 34))..repeat();
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 210,
      height: 210,
      child: Stack(alignment: Alignment.center, children: [
        AnimatedBuilder(
          animation: _c,
          builder: (context, child) => Transform.rotate(angle: _c.value * 6.28319, child: child),
          child: Container(
            margin: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              border: Border.all(color: Colors.white.withValues(alpha: .35), width: 3),
            ),
          ),
        ),
        Container(
          width: 96,
          height: 96,
          decoration: BoxDecoration(
            color: TColor.snow,
            borderRadius: BorderRadius.circular(28),
            boxShadow: [BoxShadow(color: const Color(0xFF08201B).withValues(alpha: .4), blurRadius: 28, offset: const Offset(0, 12))],
          ),
          child: Stack(alignment: Alignment.center, children: [
            Container(
              width: 40,
              height: 30,
              decoration: BoxDecoration(border: Border.all(color: TColor.green, width: 2.5), borderRadius: BorderRadius.circular(5)),
            ),
            Positioned(right: -7, bottom: -7, child: Container(width: 26, height: 26, decoration: const BoxDecoration(color: TColor.red, shape: BoxShape.circle))),
          ]),
        ),
        const Positioned(left: 6, top: 24, child: _RingAvatar(letter: 'S', bg: TColor.snow, fg: TColor.green)),
        const Positioned(right: 0, top: 74, child: _RingAvatar(letter: 'D', bg: TColor.red, fg: Colors.white)),
        const Positioned(left: 50, bottom: 0, child: _RingAvatar(letter: 'H', bg: TColor.gold, fg: TColor.ink)),
      ]),
    );
  }
}

class _RingAvatar extends StatelessWidget {
  final String letter;
  final Color bg;
  final Color fg;
  const _RingAvatar({required this.letter, required this.bg, required this.fg});
  @override
  Widget build(BuildContext context) {
    return Container(
      width: 42,
      height: 42,
      alignment: Alignment.center,
      decoration: BoxDecoration(color: bg, shape: BoxShape.circle),
      child: Text(letter, style: sans(size: 13, weight: FontWeight.w800, color: fg)),
    );
  }
}

class _PolaroidPair extends StatelessWidget {
  const _PolaroidPair();
  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 200,
      height: 190,
      child: Stack(children: [
        Positioned(
          left: 0,
          top: 14,
          child: _polaroid(86, 112, TColor.green),
        ),
        Positioned(
          right: 0,
          top: 56,
          child: _polaroid(86, 112, TColor.gold),
        ),
      ]),
    );
  }

  Widget _polaroid(double w, double h, Color photoColor) {
    return Container(
      width: w,
      height: h,
      padding: const EdgeInsets.fromLTRB(0, 0, 0, 0),
      decoration: BoxDecoration(color: Colors.white.withValues(alpha: .95), borderRadius: BorderRadius.circular(12)),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(children: [
          Expanded(child: Container(decoration: BoxDecoration(color: photoColor, borderRadius: BorderRadius.circular(6)))),
          const SizedBox(height: 8),
          Container(height: 7, width: 44, decoration: BoxDecoration(color: TColor.cream, borderRadius: BorderRadius.circular(4))),
        ]),
      ),
    );
  }
}
