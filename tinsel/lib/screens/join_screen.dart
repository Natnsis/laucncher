import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class JoinScreen extends StatelessWidget {
  final AppState state;
  const JoinScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final digits = state.joinKey.replaceAll(RegExp(r'[^A-Za-z0-9]'), '').length;
    final found = state.joinMatch();
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 40),
      children: [
        Row(children: [
          BackChip(onTap: state.backHome),
          const SizedBox(width: 14),
          Text('JOIN A CIRCLE', style: sans(size: 12, weight: FontWeight.w700, color: TColor.inkA(.5), letterSpacing: 2.4)),
        ]),
        const SizedBox(height: 22),
        Row(children: [
          Icon(PhosphorIconsRegular.snowflake, size: 28, color: TColor.green),
          const SizedBox(width: 8),
          Text('Got a key?', style: serif(size: 30, height: 1.14)),
        ]),
        const SizedBox(height: 10),
        Text(
          'One key is all it takes — it names the circle for you. Join any time before the draw, and leave freely until then.',
          style: sans(size: 14, height: 1.6, color: TColor.inkA(.55)),
        ),
        const SizedBox(height: 24),
        SoftCard(
          padding: const EdgeInsets.all(18),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('JOIN KEY', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
            const SizedBox(height: 9),
            SyncedField(
              value: state.joinKey,
              onChanged: state.setJoinKey,
              hint: 'MIS-0000',
              style: sans(size: 24, weight: FontWeight.w800, letterSpacing: 3),
            ),
            const SizedBox(height: 14),
            Row(children: [
              for (int i = 1; i <= 4; i++) ...[
                Expanded(
                  child: Container(
                    height: 4,
                    decoration: BoxDecoration(
                      color: digits > (i - 1) * 2 ? TColor.green : TColor.inkA(.1),
                      borderRadius: BorderRadius.circular(3),
                    ),
                  ),
                ),
                if (i != 4) const SizedBox(width: 6),
              ],
            ]),
          ]),
        ),
        if (state.joinError) ...[
          const SizedBox(height: 10),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 13),
            decoration: BoxDecoration(color: TColor.peach, borderRadius: BorderRadius.circular(16)),
            child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Container(width: 18, height: 18, margin: const EdgeInsets.only(top: 1), decoration: const BoxDecoration(color: TColor.red, shape: BoxShape.circle)),
              const SizedBox(width: 10),
              Expanded(
                child: RichText(
                  text: TextSpan(style: sans(size: 13, weight: FontWeight.w600, height: 1.55), children: [
                    const TextSpan(text: 'No circle uses that key. Keys look like '),
                    TextSpan(text: 'MIS-1225', style: sans(size: 13, weight: FontWeight.w800)),
                    const TextSpan(text: ' — check the letters too.'),
                  ]),
                ),
              ),
            ]),
          ),
        ],
        if (found) ...[
          const SizedBox(height: 10),
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(color: TColor.green, borderRadius: BorderRadius.circular(24)),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Row(children: [
                Container(
                  width: 46,
                  height: 46,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(color: Colors.white.withValues(alpha: .18), borderRadius: BorderRadius.circular(15)),
                  child: Text('MC', style: sans(size: 15, weight: FontWeight.w800, color: Colors.white)),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text('Mistletoe Circle', style: serif(size: 20, height: 1.15, color: Colors.white)),
                    const SizedBox(height: 3),
                    Text('11 members · lobby open · reveals Dec 25', style: sans(size: 12.5, color: Colors.white.withValues(alpha: .78))),
                  ]),
                ),
              ]),
              const SizedBox(height: 16),
              Row(children: [
                for (final c in const [TColor.tan, TColor.mint, TColor.peach, TColor.sand])
                  Padding(padding: const EdgeInsets.only(right: 7), child: Container(width: 30, height: 30, decoration: BoxDecoration(color: c, borderRadius: BorderRadius.circular(10)))),
                Container(
                  width: 30,
                  height: 30,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(color: Colors.white.withValues(alpha: .16), borderRadius: BorderRadius.circular(10)),
                  child: Text('+7', style: sans(size: 10.5, weight: FontWeight.w800, color: Colors.white)),
                ),
              ]),
            ]),
          ),
        ],
        const SizedBox(height: 14),
        TinselButton(label: found ? 'Join Mistletoe Circle' : 'Find this circle', onTap: state.submitJoin, bg: found ? TColor.green : TColor.red),
        const SizedBox(height: 12),
        Text(
          'Joining only adds your name to the lobby. Nothing is assigned until the creator runs the draw.',
          style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.45)),
          textAlign: TextAlign.center,
        ),
      ],
    );
  }
}
