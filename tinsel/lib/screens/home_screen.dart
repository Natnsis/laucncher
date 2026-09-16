import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../models.dart';
import '../mock_data.dart';
import '../theme.dart';
import '../widgets/snow.dart';
import '../widgets/deco.dart';

class HomeScreen extends StatelessWidget {
  final AppState state;
  const HomeScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final days = state.daysToChristmas();
    final lobbyCount = state.lobbyCount;
    final drawnCount = state.drawnCount;
    final userName = state.authUser.isEmpty ? 'Maya' : state.authUser;
    final userInitial = userName.substring(0, 1).toUpperCase();
    final today = _formatToday();

    final headlineStat = lobbyCount > 0
        ? (lobbyCount == 1 ? '1 circle waiting on the draw' : '$lobbyCount circles waiting on the draw')
        : (drawnCount > 0 ? (drawnCount == 1 ? '1 secret name assigned' : '$drawnCount secret names assigned') : 'No circles running yet');
    final headlineSub = lobbyCount > 0
        ? 'Members can still join with the key'
        : (drawnCount > 0 ? 'Open a circle to see who you give to' : 'Start one, or join with a key');
    final heroLine = lobbyCount > 0 ? 'Share the key while the lobby is open.' : 'Keep the secret, keep the surprise.';

    return ListView(
      padding: const EdgeInsets.only(bottom: 110),
      children: [
        _Hero(
          days: days,
          today: today,
          userName: userName,
          userInitial: userInitial,
          heroLine: heroLine,
          onAlerts: state.goAlerts,
        ),
        Transform.translate(
          offset: const Offset(0, -44),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 22),
            child: SoftCard(
              padding: const EdgeInsets.all(16),
              radius: 24,
              child: Row(children: [
                Container(
                  width: 66,
                  height: 66,
                  decoration: BoxDecoration(color: TColor.mint, shape: BoxShape.circle, border: Border.all(color: TColor.tan, width: 3)),
                  alignment: Alignment.center,
                  child: Column(mainAxisSize: MainAxisSize.min, children: [
                    Text('$days', style: sans(size: 21, weight: FontWeight.w800, color: TColor.green, height: 1)),
                    const SizedBox(height: 2),
                    Text('DAYS', style: sans(size: 8.5, weight: FontWeight.w700, color: TColor.green.withValues(alpha: .6), letterSpacing: 1)),
                  ]),
                ),
                const SizedBox(width: 15),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(headlineStat, style: sans(size: 15.5, weight: FontWeight.w700)),
                    const SizedBox(height: 4),
                    Text(headlineSub, style: sans(size: 12.5, color: TColor.inkA(.55), height: 1.5)),
                  ]),
                ),
                Icon(PhosphorIconsRegular.caretRight, size: 17, color: TColor.inkA(.25)),
              ]),
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(22, 0, 22, 0),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Row(children: [
              Icon(PhosphorIconsRegular.sparkle, size: 14, color: TColor.gold),
              const SizedBox(width: 8),
              Text('Quick actions', style: sans(size: 15, weight: FontWeight.w800)),
            ]),
            const SizedBox(height: 12),
            Row(children: [
              Expanded(
                child: _QuickAction(
                  bg: TColor.peach,
                  fg: TColor.red,
                  icon: PhosphorIconsRegular.plus,
                  title: 'Start a circle',
                  subtitle: 'Get a key to share',
                  onTap: state.goCreate,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: _QuickAction(
                  bg: TColor.mint,
                  fg: TColor.green,
                  icon: PhosphorIconsRegular.arrowRight,
                  title: 'Join a circle',
                  subtitle: 'Enter a key',
                  onTap: state.goJoin,
                ),
              ),
            ]),
            const SizedBox(height: 26),
            Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
              Row(children: [
                Icon(PhosphorIconsRegular.snowflake, size: 14, color: TColor.green),
                const SizedBox(width: 8),
                Text('Your circles', style: sans(size: 15, weight: FontWeight.w800)),
              ]),
              TextButton(
                onPressed: state.goJoin,
                child: Row(children: [
                  Text('${state.circles.length} ${state.circles.length == 1 ? 'circle' : 'circles'}', style: sans(size: 12.5, weight: FontWeight.w700, color: TColor.green)),
                  const SizedBox(width: 4),
                  Icon(PhosphorIconsRegular.caretRight, size: 16, color: TColor.green),
                ]),
              ),
            ]),
            const SizedBox(height: 4),
            if (state.circles.isEmpty)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.symmetric(vertical: 26, horizontal: 22),
                decoration: BoxDecoration(color: TColor.tan, borderRadius: BorderRadius.circular(20)),
                child: Column(children: [
                  Text('No circles yet', style: serif(size: 19, height: 1.3)),
                  const SizedBox(height: 8),
                  Text('Start one and share the key, or join with a key someone sent you.', style: sans(size: 13, height: 1.6, color: TColor.inkA(.55)), textAlign: TextAlign.center),
                ]),
              )
            else
              Column(
                children: [
                  for (int i = 0; i < state.circles.length; i++) ...[
                    _CircleRow(circle: state.circles[i], tint: kAvatarTints[i % kAvatarTints.length], onTap: () => state.openCircle(state.circles[i].id)),
                    if (i != state.circles.length - 1) const SizedBox(height: 12),
                  ],
                ],
              ),
          ]),
        ),
      ],
    );
  }

  String _formatToday() {
    const wd = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
    const mo = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    final now = DateTime.now();
    return '${wd[now.weekday - 1]}, ${mo[now.month - 1]} ${now.day}';
  }
}

class _Hero extends StatelessWidget {
  final int days;
  final String today;
  final String userName;
  final String userInitial;
  final String heroLine;
  final VoidCallback onAlerts;
  const _Hero({required this.days, required this.today, required this.userName, required this.userInitial, required this.heroLine, required this.onAlerts});

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: const BorderRadius.vertical(bottom: Radius.circular(34)),
      child: Container(
        padding: const EdgeInsets.fromLTRB(24, 18, 24, 66),
        decoration: const BoxDecoration(
          gradient: LinearGradient(begin: Alignment.topCenter, end: Alignment.bottomCenter, colors: [TColor.greenDeep, TColor.greenMid, TColor.greenSoft]),
        ),
        child: Stack(children: [
          Positioned.fill(
            child: DecoratedBox(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [TColor.greenDeep.withValues(alpha: .72), TColor.greenDeep.withValues(alpha: .45), TColor.greenDeep.withValues(alpha: .8)],
                ),
              ),
            ),
          ),
          const Positioned.fill(child: SnowOverlay(flakes: 10, stars: 5)),
          Positioned(
            right: -16,
            bottom: -6,
            child: SizedBox(
              width: 150,
              height: 110,
              child: Stack(children: [
                Positioned(right: 24, bottom: 0, child: _tri(60, 64, const Color(0xFF0F3A2B))),
                Positioned(right: 34, bottom: 34, child: _tri(40, 44, const Color(0xFF14472F))),
                Positioned(right: 96, bottom: 0, child: _tri(40, 46, const Color(0xFF0C3125))),
                Positioned(
                  right: 52,
                  bottom: 70,
                  child: Container(width: 9, height: 9, decoration: BoxDecoration(color: TColor.gold, shape: BoxShape.circle, boxShadow: [BoxShadow(color: TColor.gold.withValues(alpha: .9), blurRadius: 10)])),
                ),
              ]),
            ),
          ),
          Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  Text(today, style: sans(size: 12.5, weight: FontWeight.w600, color: Colors.white.withValues(alpha: .75))),
                  const SizedBox(width: 9),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
                    decoration: BoxDecoration(color: TColor.gold, borderRadius: BorderRadius.circular(999)),
                    child: Text('${days}d to go', style: sans(size: 11, weight: FontWeight.w800, color: TColor.ink)),
                  ),
                ]),
                const SizedBox(height: 9),
                Text('Hello, $userName', style: serif(size: 28, height: 1.12, color: Colors.white)),
                const SizedBox(height: 6),
                ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 220),
                  child: Text(heroLine, style: sans(size: 13, height: 1.5, color: Colors.white.withValues(alpha: .68))),
                ),
              ]),
            ),
            Material(
              color: Colors.white.withValues(alpha: .14),
              shape: const CircleBorder(),
              child: InkWell(
                customBorder: const CircleBorder(),
                onTap: onAlerts,
                child: SizedBox(
                  width: 44,
                  height: 44,
                  child: Stack(
                    clipBehavior: Clip.none,
                    children: [
                      const Center(child: Icon(PhosphorIconsRegular.bell, size: 20, color: Colors.white)),
                      Positioned(
                        right: 1,
                        top: 1,
                        child: Container(
                          width: 9,
                          height: 9,
                          decoration: BoxDecoration(
                            color: TColor.red,
                            shape: BoxShape.circle,
                            border: Border.all(color: Colors.white, width: 1.5),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
            const SizedBox(width: 10),
            Container(
              width: 48,
              height: 48,
              decoration: BoxDecoration(shape: BoxShape.circle, border: Border.all(color: Colors.white.withValues(alpha: .6), width: 2.5)),
              child: ClipOval(
                child: Container(
                  color: TColor.tan,
                  alignment: Alignment.bottomCenter,
                  child: Stack(alignment: Alignment.center, children: [
                    Positioned(left: 0, right: 0, top: 0, height: 17, child: Container(color: TColor.red)),
                    Positioned(left: 0, right: 0, top: 14, height: 6, child: Container(color: Colors.white)),
                    Padding(padding: const EdgeInsets.only(bottom: 6), child: Text(userInitial, style: sans(size: 16, weight: FontWeight.w800, color: TColor.green))),
                  ]),
                ),
              ),
            ),
          ]),
        ]),
      ),
    );
  }

  Widget _tri(double w, double h, Color c) => CustomPaint(size: Size(w, h), painter: _Tri(c));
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

class _QuickAction extends StatelessWidget {
  final Color bg;
  final Color fg;
  final IconData icon;
  final String title;
  final String subtitle;
  final VoidCallback onTap;
  const _QuickAction({required this.bg, required this.fg, required this.icon, required this.title, required this.subtitle, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.white,
      borderRadius: BorderRadius.circular(20),
      child: InkWell(
        borderRadius: BorderRadius.circular(20),
        onTap: onTap,
        child: Container(
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            boxShadow: [BoxShadow(color: TColor.inkA(.06), blurRadius: 20, offset: const Offset(0, 8))],
          ),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Container(
              width: 34,
              height: 34,
              margin: const EdgeInsets.only(bottom: 11),
              decoration: BoxDecoration(color: bg, borderRadius: BorderRadius.circular(12)),
              alignment: Alignment.center,
              child: Icon(icon, size: 18, color: fg),
            ),
            Text(title, style: sans(size: 14, weight: FontWeight.w800)),
            const SizedBox(height: 3),
            Text(subtitle, style: sans(size: 11.5, color: TColor.inkA(.5))),
          ]),
        ),
      ),
    );
  }
}

class _CircleRow extends StatelessWidget {
  final CircleData circle;
  final Color tint;
  final VoidCallback onTap;
  const _CircleRow({required this.circle, required this.tint, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final pill = kPill[circle.status]!;
    return Material(
      color: Colors.white,
      borderRadius: BorderRadius.circular(20),
      child: InkWell(
        borderRadius: BorderRadius.circular(20),
        onTap: onTap,
        child: Container(
          padding: const EdgeInsets.all(15),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 20, offset: const Offset(0, 8))],
          ),
          child: Row(children: [
            Container(
              width: 48,
              height: 48,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: tint,
                shape: BoxShape.circle,
                border: Border.all(color: Colors.white, width: 3),
                boxShadow: [BoxShadow(color: circle.tint, blurRadius: 0, spreadRadius: 1.5)],
              ),
              child: Text(circle.badge, style: sans(size: 14, weight: FontWeight.w800, color: Colors.white)),
            ),
            const SizedBox(width: 13),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(circle.name, style: sans(size: 15, weight: FontWeight.w700)),
                const SizedBox(height: 3),
                Text('${circle.count} members · ${circle.key}', style: sans(size: 12.5, color: TColor.inkA(.5))),
              ]),
            ),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              decoration: BoxDecoration(color: pill.bg, borderRadius: BorderRadius.circular(999)),
              child: Text(pill.label.toUpperCase(), style: sans(size: 10, weight: FontWeight.w700, color: pill.fg, letterSpacing: 1)),
            ),
            const SizedBox(width: 6),
            Icon(PhosphorIconsRegular.caretRight, size: 16, color: TColor.inkA(.28)),
          ]),
        ),
      ),
    );
  }
}
