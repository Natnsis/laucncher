import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../theme.dart';

class ProfileScreen extends StatelessWidget {
  final AppState state;
  const ProfileScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 110),
      children: [
        Padding(
          padding: const EdgeInsets.symmetric(vertical: 22),
          child: Column(children: [
            Container(
              width: 92,
              height: 92,
              margin: const EdgeInsets.only(bottom: 14),
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: TColor.tan,
                boxShadow: const [BoxShadow(color: Colors.white, blurRadius: 0, spreadRadius: 4), BoxShadow(color: TColor.mint, blurRadius: 0, spreadRadius: 6)],
              ),
              child: ClipOval(
                child: Stack(alignment: Alignment.center, children: [
                  Positioned(left: 0, right: 0, top: 0, height: 28, child: Container(color: TColor.red)),
                  Positioned(left: 0, right: 0, top: 24, height: 9, child: Container(color: Colors.white)),
                  Padding(padding: const EdgeInsets.only(bottom: 9), child: Text('M', style: sans(size: 30, weight: FontWeight.w800, color: TColor.green))),
                ]),
              ),
            ),
            Text('Maya Bekele', style: serif(size: 26, height: 1)),
            const SizedBox(height: 7),
            Text('2 circles · 3 reveals posted', style: sans(size: 13, color: TColor.inkA(.5))),
          ]),
        ),
        Container(
          decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(22), boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 20, offset: const Offset(0, 8))]),
          child: Column(children: [
            _Row(label: 'Wishlist hints', trailing: '3 added'),
            _Row(label: 'Reveal reminders', trailing: 'On', trailingColor: TColor.green),
            _ActionRow(label: 'Start a circle', trailing: 'New key', onTap: state.goCreate),
            _ActionRow(label: 'Join a circle', trailing: 'Enter key', onTap: state.goJoin, last: true),
          ]),
        ),
        const SizedBox(height: 16),
        Material(
          color: Colors.white,
          borderRadius: BorderRadius.circular(22),
          child: InkWell(
            borderRadius: BorderRadius.circular(22),
            onTap: state.signOut,
            child: Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
              decoration: BoxDecoration(borderRadius: BorderRadius.circular(22), boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 20, offset: const Offset(0, 8))]),
              child: Text('Sign out', style: sans(size: 14, weight: FontWeight.w600)),
            ),
          ),
        ),
        const SizedBox(height: 16),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 18),
          decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(20)),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('WHY YOU CAN TRUST THIS', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.green, letterSpacing: 1.6)),
            const SizedBox(height: 8),
            Text(
              'There is no admin screen, no export, and no support tool that can show the full circle. The assignment is only ever looked up for the person asking.',
              style: sans(size: 13, height: 1.65, color: TColor.inkA(.68)),
            ),
          ]),
        ),
      ],
    );
  }
}

class _Row extends StatelessWidget {
  final String label;
  final String trailing;
  final Color? trailingColor;
  const _Row({required this.label, required this.trailing, this.trailingColor});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
      decoration: const BoxDecoration(border: Border(bottom: BorderSide(color: Color(0x0F14261F)))),
      child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
        Text(label, style: sans(size: 14, weight: FontWeight.w600)),
        Text(trailing, style: sans(size: 14, weight: FontWeight.w600, color: trailingColor ?? TColor.inkA(.4))),
      ]),
    );
  }
}

class _ActionRow extends StatelessWidget {
  final String label;
  final String trailing;
  final VoidCallback onTap;
  final bool last;
  const _ActionRow({required this.label, required this.trailing, required this.onTap, this.last = false});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
          decoration: BoxDecoration(border: last ? null : const Border(bottom: BorderSide(color: Color(0x0F14261F)))),
          child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
            Text(label, style: sans(size: 14, weight: FontWeight.w600)),
            Row(children: [
              Text(trailing, style: sans(size: 13, weight: FontWeight.w700, color: TColor.green)),
              const SizedBox(width: 3),
              Icon(PhosphorIconsRegular.caretRight, size: 12, color: TColor.green),
            ]),
          ]),
        ),
      ),
    );
  }
}
