import 'package:flutter/material.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/snow.dart';
import '../widgets/deco.dart';

class CreatedScreen extends StatelessWidget {
  final AppState state;
  const CreatedScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final name = state.createdName.isEmpty ? 'Mistletoe Circle' : state.createdName;
    final key = state.createdKey.isEmpty ? 'MIS-1225' : state.createdKey;
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 30, vertical: 34),
      child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
        Text('CIRCLE CREATED', style: sans(size: 11, weight: FontWeight.w700, color: TColor.inkA(.45), letterSpacing: 2.4)),
        const SizedBox(height: 12),
        Text(name, style: serif(size: 30, height: 1.15), textAlign: TextAlign.center),
        const SizedBox(height: 22),
        ClipRRect(
          borderRadius: BorderRadius.circular(26),
          child: Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 26),
            decoration: const BoxDecoration(gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [TColor.greenDeep, TColor.greenBright])),
            child: Stack(children: [
              const Positioned.fill(child: SnowOverlay(flakes: 3, stars: 0)),
              Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text('JOIN KEY', style: sans(size: 10.5, weight: FontWeight.w700, color: Colors.white.withValues(alpha: .7), letterSpacing: 1.8)),
                const SizedBox(height: 10),
                Text(key, style: sans(size: 34, weight: FontWeight.w800, color: Colors.white, letterSpacing: 3)),
                const SizedBox(height: 4),
                Text('Reveals ${state.revealDate}', style: sans(size: 13, color: Colors.white.withValues(alpha: .75))),
              ]),
            ]),
          ),
        ),
        const SizedBox(height: 18),
        TinselButton(label: state.copied ? 'Copied' : 'Share key', onTap: state.copyKey, bg: TColor.ink),
        TextButton(
          onPressed: state.backHome,
          child: Padding(
            padding: const EdgeInsets.symmetric(vertical: 12),
            child: Text('Go to the lobby', style: sans(size: 13.5, weight: FontWeight.w700, color: TColor.inkA(.5))),
          ),
        ),
        const SizedBox(height: 6),
        Text('Anyone with this key can join until you run the draw.', style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.42)), textAlign: TextAlign.center),
      ]),
    );
  }
}
