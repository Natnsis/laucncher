import 'package:flutter/material.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/snow.dart';
import '../widgets/deco.dart';

class DrawScreen extends StatelessWidget {
  final AppState state;
  const DrawScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return Container(
      constraints: const BoxConstraints(minHeight: 600),
      padding: const EdgeInsets.fromLTRB(30, 34, 30, 40),
      decoration: const BoxDecoration(
        gradient: LinearGradient(begin: Alignment.topCenter, end: Alignment.bottomCenter, colors: [Color(0xFF08201B), TColor.greenMid, TColor.greenDeep]),
      ),
      child: Stack(children: [
        const Positioned.fill(child: SnowOverlay(flakes: 5, stars: 0)),
        Positioned(
          top: 4,
          left: 4,
          child: BackChip(onTap: state.backCircle),
        ),
        Center(
          child: AnimatedSwitcher(
            duration: const Duration(milliseconds: 400),
            transitionBuilder: (child, anim) => ScaleTransition(
              scale: Tween<double>(begin: .9, end: 1).animate(CurvedAnimation(parent: anim, curve: Curves.easeOutBack)),
              child: FadeTransition(opacity: anim, child: child),
            ),
            child: state.drawOpen ? _RevealOpen(key: const ValueKey('open'), state: state) : _RevealSealed(key: const ValueKey('sealed'), state: state),
          ),
        ),
      ]),
    );
  }
}

class _RevealSealed extends StatelessWidget {
  final AppState state;
  const _RevealSealed({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return Column(mainAxisSize: MainAxisSize.min, children: [
      Text('THE DRAW IS DONE', style: sans(size: 11, weight: FontWeight.w700, color: Colors.white.withValues(alpha: .5), letterSpacing: 2.6)),
      const SizedBox(height: 14),
      Text('One name is waiting for you', style: serif(size: 32, height: 1.15, color: Colors.white), textAlign: TextAlign.center),
      const SizedBox(height: 8),
      Text("Tap to open it. You'll be the only person who ever sees this.", style: sans(size: 14, height: 1.6, color: Colors.white.withValues(alpha: .55)), textAlign: TextAlign.center),
      const SizedBox(height: 30),
      Material(
        color: TColor.red,
        borderRadius: BorderRadius.circular(30),
        child: InkWell(
          borderRadius: BorderRadius.circular(30),
          onTap: state.reveal,
          child: Container(
            width: 220,
            height: 280,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(30),
              boxShadow: [BoxShadow(color: TColor.red.withValues(alpha: .35), blurRadius: 60, offset: const Offset(0, 26))],
            ),
            child: Stack(alignment: Alignment.center, children: [
              Container(width: 112, height: 112, decoration: BoxDecoration(color: Colors.white.withValues(alpha: .95), borderRadius: BorderRadius.circular(32))),
              Container(width: 112, height: 3, color: TColor.red),
              Container(width: 3, height: 112, color: TColor.red),
              Positioned(
                bottom: 20,
                left: 0,
                right: 0,
                child: Text('OPEN MY LINK', textAlign: TextAlign.center, style: sans(size: 12, weight: FontWeight.w800, color: Colors.white, letterSpacing: 2)),
              ),
            ]),
          ),
        ),
      ),
    ]);
  }
}

class _RevealOpen extends StatelessWidget {
  final AppState state;
  const _RevealOpen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return Column(mainAxisSize: MainAxisSize.min, children: [
      Text('YOU GIVE A GIFT TO', style: sans(size: 11, weight: FontWeight.w700, color: Colors.white.withValues(alpha: .5), letterSpacing: 2.6)),
      const SizedBox(height: 26),
      Container(
        width: 110,
        height: 110,
        alignment: Alignment.center,
        decoration: BoxDecoration(color: TColor.red, borderRadius: BorderRadius.circular(36)),
        child: Text('LM', style: sans(size: 34, weight: FontWeight.w800, color: Colors.white)),
      ),
      const SizedBox(height: 20),
      Text('Liya Mengistu', style: serif(size: 38, height: 1.1, color: Colors.white), textAlign: TextAlign.center),
      const SizedBox(height: 10),
      ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 280),
        child: Text('Joined 22 hours ago · in your circle since 2023', style: sans(size: 14.5, height: 1.6, color: Colors.white.withValues(alpha: .6)), textAlign: TextAlign.center),
      ),
      const SizedBox(height: 26),
      Container(
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
        decoration: BoxDecoration(color: Colors.white.withValues(alpha: .08), borderRadius: BorderRadius.circular(18)),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text('THEIR WISHLIST HINTS', style: sans(size: 10.5, weight: FontWeight.w700, color: Colors.white.withValues(alpha: .45), letterSpacing: 1.6)),
          const SizedBox(height: 6),
          Text('"Plant person, no more plants." Ceramics, a good notebook, anything for a small balcony.',
              style: sans(size: 13.5, height: 1.7, color: Colors.white.withValues(alpha: .8))),
        ]),
      ),
      const SizedBox(height: 22),
      SizedBox(
        width: double.infinity,
        child: Material(
          color: Colors.white,
          borderRadius: BorderRadius.circular(18),
          child: InkWell(
            borderRadius: BorderRadius.circular(18),
            onTap: state.backCircle,
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 18),
              child: Text('Keep it secret', textAlign: TextAlign.center, style: sans(size: 15, weight: FontWeight.w800)),
            ),
          ),
        ),
      ),
    ]);
  }
}
