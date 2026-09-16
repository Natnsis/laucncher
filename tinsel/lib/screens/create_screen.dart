import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class CreateScreen extends StatelessWidget {
  final AppState state;
  const CreateScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 34),
      children: [
        Row(children: [
          BackChip(onTap: state.backHome),
          const SizedBox(width: 14),
          Text('START A CIRCLE', style: sans(size: 12, weight: FontWeight.w700, color: TColor.inkA(.5), letterSpacing: 2.4)),
        ]),
        const SizedBox(height: 22),
        Row(children: [
          Icon(PhosphorIconsRegular.sparkle, size: 28, color: TColor.gold),
          const SizedBox(width: 8),
          Text('Name it, then share the key', style: serif(size: 30, height: 1.14)),
        ]),
        const SizedBox(height: 10),
        Text(
          "You'll get a key to pass around. Everyone who has it lands in your lobby — you run the draw when they're all in.",
          style: sans(size: 14, height: 1.6, color: TColor.inkA(.55)),
        ),
        const SizedBox(height: 24),
        SoftCard(
          padding: const EdgeInsets.all(18),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('CIRCLE NAME', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
            const SizedBox(height: 9),
            SyncedField(value: state.createName, onChanged: state.setCreateName, hint: 'Mistletoe Circle', style: sans(size: 18, weight: FontWeight.w600)),
          ]),
        ),
        const SizedBox(height: 12),
        SoftCard(
          padding: const EdgeInsets.all(18),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('REVEAL DAY', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
            const SizedBox(height: 12),
            Row(children: [
              for (final d in const ['Dec 24', 'Dec 25', 'Jan 7']) ...[
                Expanded(child: _DayChip(label: d, active: state.revealDate == d, onTap: () => state.pickRevealDate(d))),
                if (d != 'Jan 7') const SizedBox(width: 8),
              ],
            ]),
            const SizedBox(height: 12),
            Text('Posting unlocks for everyone on this day. You can change it until the draw.', style: sans(size: 12.5, height: 1.55, color: TColor.inkA(.45))),
          ]),
        ),
        if (state.createError) ...[
          const SizedBox(height: 10),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 13),
            decoration: BoxDecoration(color: TColor.peach, borderRadius: BorderRadius.circular(16)),
            child: Text('Give your circle a name of at least 3 characters.', style: sans(size: 13, weight: FontWeight.w600, height: 1.55)),
          ),
        ],
        const SizedBox(height: 28),
        TinselButton(label: 'Create circle', onTap: state.submitCreate),
        const SizedBox(height: 12),
        Text(
          "Creating doesn't make you an admin. After the draw you'll see one name, like everyone else.",
          style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.45)),
          textAlign: TextAlign.center,
        ),
      ],
    );
  }
}

class _DayChip extends StatelessWidget {
  final String label;
  final bool active;
  final VoidCallback onTap;
  const _DayChip({required this.label, required this.active, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: active ? TColor.green : TColor.tan,
      borderRadius: BorderRadius.circular(14),
      child: InkWell(
        borderRadius: BorderRadius.circular(14),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 14),
          child: Text(label, textAlign: TextAlign.center, style: sans(size: 13, weight: FontWeight.w700, color: active ? Colors.white : TColor.inkA(.6))),
        ),
      ),
    );
  }
}
