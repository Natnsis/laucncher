import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../mock_data.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class AlertsScreen extends StatelessWidget {
  final AppState state;
  const AlertsScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 40),
      children: [
        Row(children: [
          BackChip(onTap: state.backHome),
          const SizedBox(width: 14),
          Icon(PhosphorIconsRegular.snowflake, size: 16, color: TColor.green),
          const SizedBox(width: 9),
          Text('Alerts', style: serif(size: 30, height: 1)),
        ]),
        const SizedBox(height: 6),
        Text('Draws, reveal days, and gentle nudges.', style: sans(size: 13.5, height: 1.6, color: TColor.inkA(.5))),
        const SizedBox(height: 20),
        for (final a in kAlerts) ...[
          Container(
            padding: const EdgeInsets.all(15),
            decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(20), boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 20, offset: const Offset(0, 8))]),
            child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Container(width: 40, height: 40, decoration: BoxDecoration(color: a.tint, borderRadius: BorderRadius.circular(14))),
              const SizedBox(width: 13),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text(a.title, style: sans(size: 14.5, weight: FontWeight.w700)),
                  const SizedBox(height: 3),
                  Text(a.body, style: sans(size: 13, height: 1.55, color: TColor.inkA(.58))),
                  const SizedBox(height: 7),
                  Text(a.when, style: sans(size: 11, weight: FontWeight.w700, color: TColor.inkA(.38))),
                ]),
              ),
            ]),
          ),
          const SizedBox(height: 12),
        ],
      ],
    );
  }
}
