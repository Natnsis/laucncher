import 'package:flutter/material.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class ComposeScreen extends StatelessWidget {
  final AppState state;
  const ComposeScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 110),
      children: [
        Row(children: [
          BackChip(onTap: state.goExplore),
          const SizedBox(width: 14),
          Text('Your reveal', style: serif(size: 25, height: 1)),
        ]),
        const SizedBox(height: 18),
        Text(
          'Two photos and your own words. We never attach names — what you tell is up to you.',
          style: sans(size: 13.5, height: 1.6, color: TColor.inkA(.55)),
        ),
        const SizedBox(height: 18),
        Row(children: [
          Expanded(child: SizedBox(height: 164, child: ImageSlotBox(background: TColor.peach, label: 'Gift you gave', radius: 20))),
          const SizedBox(width: 12),
          Expanded(child: SizedBox(height: 164, child: ImageSlotBox(background: TColor.mint, label: 'Gift you got', radius: 20))),
        ]),
        const SizedBox(height: 16),
        SoftCard(
          radius: 20,
          padding: const EdgeInsets.all(16),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('YOUR STORY', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
            const SizedBox(height: 8),
            SyncedField(
              value: state.caption,
              onChanged: state.setCaption,
              hint: 'How did it go? What made you pick it?',
              maxLines: 4,
              style: sans(size: 14.5, height: 1.6),
            ),
            Align(
              alignment: Alignment.centerRight,
              child: Text('${state.caption.length}/240', style: sans(size: 11.5, weight: FontWeight.w600, color: TColor.inkA(.35))),
            ),
          ]),
        ),
        const SizedBox(height: 16),
        TinselButton(label: 'Post to Explore', onTap: state.publish),
      ],
    );
  }
}
