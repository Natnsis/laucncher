import 'package:flutter/material.dart';
import '../app_state.dart';
import '../models.dart';
import '../mock_data.dart';
import '../theme.dart';
import '../widgets/snow.dart';
import '../widgets/deco.dart';

class CircleScreen extends StatelessWidget {
  final AppState state;
  const CircleScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final cur = state.current();
    final pill = kPill[cur.status]!;

    return ListView(
      padding: const EdgeInsets.fromLTRB(0, 4, 0, 110),
      children: [
        ClipRRect(
          borderRadius: BorderRadius.circular(28),
          child: Container(
            padding: const EdgeInsets.fromLTRB(22, 16, 22, 20),
            decoration: const BoxDecoration(gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [TColor.greenDeep, TColor.greenBright])),
            child: Stack(children: [
              const Positioned.fill(child: SnowOverlay(flakes: 3, stars: 0)),
              Row(children: [
                BackChip(onTap: state.backHome),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(cur.name, style: serif(size: 21, height: 1.2, color: Colors.white)),
                    const SizedBox(height: 3),
                    Text('${cur.role} · reveals ${cur.reveal}', style: sans(size: 12, color: Colors.white.withValues(alpha: .66))),
                  ]),
                ),
              ]),
            ]),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(22, 18, 22, 0),
          child: Column(children: [
            SoftCard(
              radius: 28,
              padding: const EdgeInsets.fromLTRB(22, 26, 22, 20),
              child: Column(children: [
                Text('${cur.count}', style: sans(size: 30, weight: FontWeight.w700, height: 1, letterSpacing: -.6)),
                const SizedBox(height: 6),
                Text('friends in the circle', style: sans(size: 13.5, color: TColor.inkA(.5))),
                const SizedBox(height: 18),
                ClipRRect(
                  borderRadius: BorderRadius.circular(22),
                  child: Container(
                    width: double.infinity,
                    height: 150,
                    decoration: const BoxDecoration(gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [Color(0xFF0E3A2C), TColor.greenSoft])),
                    child: Stack(alignment: Alignment.center, children: [
                      const Positioned.fill(child: SnowOverlay(flakes: 3, stars: 0)),
                      const SnowHill(),
                      FloatWrap(
                        duration: const Duration(milliseconds: 4500),
                        child: Transform.rotate(
                          angle: -.14,
                          child: Container(width: 56, height: 56, decoration: BoxDecoration(color: TColor.red, borderRadius: BorderRadius.circular(14))),
                        ),
                      ),
                      Positioned(
                        top: 14,
                        right: 18,
                        child: Container(
                          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                          decoration: BoxDecoration(color: Colors.white.withValues(alpha: .9), borderRadius: BorderRadius.circular(999)),
                          child: Text(pill.label.toUpperCase(), style: sans(size: 11, weight: FontWeight.w700, color: pill.fg, letterSpacing: 1.2)),
                        ),
                      ),
                    ]),
                  ),
                ),
                const SizedBox(height: 12),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                  decoration: BoxDecoration(color: TColor.bg, borderRadius: BorderRadius.circular(16)),
                  child: Row(children: [
                    Expanded(
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text('JOIN KEY', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
                        const SizedBox(height: 3),
                        Text(cur.key, style: sans(size: 19, weight: FontWeight.w800, letterSpacing: 2)),
                      ]),
                    ),
                    Material(
                      color: TColor.ink,
                      borderRadius: BorderRadius.circular(999),
                      child: InkWell(
                        borderRadius: BorderRadius.circular(999),
                        onTap: state.copyKey,
                        child: Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 11),
                          child: Text(state.copied ? 'Copied' : 'Share key', style: sans(size: 12.5, weight: FontWeight.w700, color: Colors.white)),
                        ),
                      ),
                    ),
                  ]),
                ),
              ]),
            ),
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(4),
              decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(999)),
              child: Row(children: [
                Expanded(child: _Tab(label: 'Lobby', active: state.tab == CircleTab.lobby, onTap: state.showLobbyTab)),
                Expanded(child: _Tab(label: 'My link', active: state.tab == CircleTab.circle, onTap: state.showCircleTab)),
              ]),
            ),
            const SizedBox(height: 16),
            if (state.tab == CircleTab.lobby) _LobbyTab(state: state, cur: cur) else _MyLinkTab(state: state, cur: cur),
          ]),
        ),
      ],
    );
  }
}

class _Tab extends StatelessWidget {
  final String label;
  final bool active;
  final VoidCallback onTap;
  const _Tab({required this.label, required this.active, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.transparent,
      child: InkWell(
        borderRadius: BorderRadius.circular(999),
        onTap: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 220),
          padding: const EdgeInsets.symmetric(vertical: 13),
          alignment: Alignment.center,
          decoration: BoxDecoration(color: active ? TColor.green : Colors.transparent, borderRadius: BorderRadius.circular(999)),
          child: Text(label, style: sans(size: 14, weight: FontWeight.w700, color: active ? Colors.white : TColor.inkA(.55))),
        ),
      ),
    );
  }
}

class _LobbyTab extends StatelessWidget {
  final AppState state;
  final CircleData cur;
  const _LobbyTab({required this.state, required this.cur});

  @override
  Widget build(BuildContext context) {
    final members = kMembers.take(cur.count - 1 < 3 ? 3 : cur.count - 1).toList();
    final isLobby = cur.status == CircleStatus.lobby;
    return Column(children: [
      for (final m in members) ...[
        _MemberRow(m: m),
        const SizedBox(height: 10),
      ],
      TinselButton(
        label: isLobby ? 'Run the draw · ${cur.count} in' : 'Circle locked — drawn Dec 12',
        onTap: isLobby ? state.startDraw : null,
        bg: isLobby ? TColor.red : TColor.inkA(.2),
      ),
      const SizedBox(height: 4),
      Text(
        'Once you draw, the lobby locks and the circle can never be redrawn.',
        style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.45)),
        textAlign: TextAlign.center,
      ),
      if (isLobby) ...[
        const SizedBox(height: 12),
        if (!state.leaving)
          SizedBox(
            width: double.infinity,
            child: OutlinedButton(
              onPressed: state.askLeave,
              style: OutlinedButton.styleFrom(
                side: BorderSide(color: TColor.inkA(.12), width: 1.5),
                padding: const EdgeInsets.symmetric(vertical: 16),
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
              ),
              child: Text('Leave this circle', style: sans(size: 13.5, weight: FontWeight.w700, color: TColor.inkA(.55))),
            ),
          )
        else
          Container(
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(color: TColor.peach, borderRadius: BorderRadius.circular(20)),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text('Leave ${cur.name}?', style: sans(size: 14.5, weight: FontWeight.w700)),
              const SizedBox(height: 7),
              Text(
                'The lobby is still open, so leaving is clean — no one gets a broken link. You can rejoin with the key.',
                style: sans(size: 13, height: 1.6, color: TColor.inkA(.65)),
              ),
              const SizedBox(height: 14),
              Row(children: [
                Expanded(
                  child: TinselButton(label: 'Stay', onTap: state.cancelLeave, bg: Colors.white, fg: TColor.ink, radius: 14),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: TinselButton(label: 'Leave', onTap: state.confirmLeave, radius: 14),
                ),
              ]),
            ]),
          ),
      ] else ...[
        const SizedBox(height: 12),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 17, vertical: 15),
          decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(18)),
          child: Text(
            'The draw has run, so membership is frozen — leaving now would break someone’s link.',
            style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.6)),
          ),
        ),
      ],
    ]);
  }
}

class _MemberRow extends StatelessWidget {
  final Member m;
  const _MemberRow({required this.m});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 13),
      decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(18), boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 16, offset: const Offset(0, 6))]),
      child: Row(children: [
        Container(
          width: 42,
          height: 42,
          alignment: Alignment.center,
          decoration: BoxDecoration(color: m.tint, borderRadius: BorderRadius.circular(14)),
          child: Text(m.initials, style: sans(size: 14, weight: FontWeight.w800)),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(m.name, style: sans(size: 14.5, weight: FontWeight.w700)),
            const SizedBox(height: 2),
            Text(m.note, style: sans(size: 12.5, color: TColor.inkA(.5))),
          ]),
        ),
        Text(m.when, style: sans(size: 11, weight: FontWeight.w700, color: TColor.green)),
      ]),
    );
  }
}

class _MyLinkTab extends StatelessWidget {
  final AppState state;
  final CircleData cur;
  const _MyLinkTab({required this.state, required this.cur});

  @override
  Widget build(BuildContext context) {
    final drawn = cur.status != CircleStatus.lobby;
    return Column(children: [
      if (drawn)
        Container(
          width: double.infinity,
          padding: const EdgeInsets.all(24),
          margin: const EdgeInsets.only(bottom: 14),
          decoration: BoxDecoration(color: TColor.green, borderRadius: BorderRadius.circular(24)),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('YOU GIVE TO', style: sans(size: 10.5, weight: FontWeight.w700, color: Colors.white.withValues(alpha: .7), letterSpacing: 1.8)),
            const SizedBox(height: 10),
            Text('Liya Mengistu', style: serif(size: 30, height: 1.1, color: Colors.white)),
            const SizedBox(height: 4),
            Text('Joined 22 hours ago · in your circle since 2023', style: sans(size: 13.5, height: 1.6, color: Colors.white.withValues(alpha: .82))),
            const SizedBox(height: 18),
            OutlinedButton(
              onPressed: state.openDraw,
              style: OutlinedButton.styleFrom(
                side: BorderSide(color: Colors.white.withValues(alpha: .5), width: 1.5),
                padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(999)),
              ),
              child: Text('See the reveal again', style: sans(size: 12.5, weight: FontWeight.w700, color: Colors.white)),
            ),
          ]),
        )
      else
        Container(
          width: double.infinity,
          padding: const EdgeInsets.symmetric(vertical: 26, horizontal: 22),
          margin: const EdgeInsets.only(bottom: 14),
          decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(24), boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 20, offset: const Offset(0, 8))]),
          child: Column(children: [
            Container(
              width: 64,
              height: 64,
              decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(22)),
              alignment: Alignment.center,
              child: Container(width: 26, height: 20, decoration: BoxDecoration(border: Border.all(color: TColor.ink, width: 2.5), borderRadius: BorderRadius.circular(4))),
            ),
            const SizedBox(height: 16),
            Text('Your link appears after the draw', style: serif(size: 21, height: 1.25), textAlign: TextAlign.center),
            const SizedBox(height: 8),
            Text('Nothing is assigned yet — the circle is still filling up.', style: sans(size: 13.5, height: 1.6, color: TColor.inkA(.55)), textAlign: TextAlign.center),
          ]),
        ),
      Container(
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 18),
        decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(20)),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text('PRIVACY', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.green, letterSpacing: 1.8)),
          const SizedBox(height: 8),
          Text(
            'This screen is the only place the circle is ever revealed, and it only ever holds one name — yours to give to. Even the person who created this group sees just their own.',
            style: sans(size: 13, height: 1.65, color: TColor.inkA(.68)),
          ),
        ]),
      ),
    ]);
  }
}
