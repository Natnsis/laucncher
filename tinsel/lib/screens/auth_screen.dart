import 'package:flutter/material.dart';
import '../app_state.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class AuthScreen extends StatelessWidget {
  final AppState state;
  const AuthScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    final isRegister = state.authMode == AuthMode.register;
    return ListView(
      padding: const EdgeInsets.fromLTRB(30, 8, 30, 34),
      children: [
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 26),
            child: Column(children: [
              Container(
                width: 62,
                height: 62,
                margin: const EdgeInsets.only(bottom: 18),
                decoration: BoxDecoration(
                  gradient: const LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [TColor.greenMid, TColor.greenDeep]),
                  borderRadius: BorderRadius.circular(22),
                ),
                child: Stack(alignment: Alignment.center, children: [
                  Padding(
                    padding: const EdgeInsets.only(top: 6),
                    child: CustomPaint(size: const Size(30, 30), painter: _TreePainter()),
                  ),
                  Positioned(
                    top: 9,
                    child: Container(
                      width: 8,
                      height: 8,
                      decoration: BoxDecoration(color: TColor.gold, shape: BoxShape.circle, boxShadow: [BoxShadow(color: TColor.gold.withValues(alpha: .9), blurRadius: 8)]),
                    ),
                  ),
                ]),
              ),
              Text(isRegister ? 'Pick a username' : 'Welcome back', style: serif(size: 30, height: 1.12), textAlign: TextAlign.center),
              const SizedBox(height: 8),
              Text(
                isRegister ? "That's the whole sign-up. Two fields." : 'Sign in to see your circle.',
                style: sans(size: 14, height: 1.6, color: TColor.inkA(.55)),
                textAlign: TextAlign.center,
              ),
            ]),
          ),
          Container(
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(22),
              boxShadow: [BoxShadow(color: TColor.inkA(.05), blurRadius: 22, offset: const Offset(0, 8))],
            ),
            child: Column(children: [
              Container(
                padding: const EdgeInsets.fromLTRB(18, 16, 18, 16),
                decoration: const BoxDecoration(border: Border(bottom: BorderSide(color: Color(0x1214261F)))),
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text('USERNAME', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
                  const SizedBox(height: 8),
                  SyncedField(value: state.authUser, onChanged: state.setAuthUser, hint: 'maya'),
                ]),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(18, 16, 18, 16),
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text('PASSWORD', style: sans(size: 10.5, weight: FontWeight.w700, color: TColor.inkA(.42), letterSpacing: 1.6)),
                  const SizedBox(height: 8),
                  Row(children: [
                    Expanded(
                      child: SyncedField(
                        value: state.authPass,
                        onChanged: state.setAuthPass,
                        obscure: !state.showPass,
                        hint: 'at least 6 characters',
                      ),
                    ),
                    TextButton(
                      onPressed: state.togglePass,
                      child: Text(state.showPass ? 'Hide' : 'Show', style: sans(size: 12, weight: FontWeight.w700, color: TColor.green, letterSpacing: 1)),
                    ),
                  ]),
                ]),
              ),
            ]),
          ),
          if (state.authError.isNotEmpty) ...[
            const SizedBox(height: 10),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 13),
              decoration: BoxDecoration(color: TColor.peach, borderRadius: BorderRadius.circular(16)),
              child: Text(state.authError, style: sans(size: 13, weight: FontWeight.w600, height: 1.55)),
            ),
          ],
          const SizedBox(height: 10),
          TinselButton(label: isRegister ? 'Create account' : 'Sign in', onTap: state.submitAuth),
          TextButton(
            onPressed: state.swapAuth,
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 8),
              child: Text(
                isRegister ? 'I already have an account' : 'Create an account instead',
                style: sans(size: 13.5, weight: FontWeight.w700, color: TColor.inkA(.55)),
              ),
            ),
          ),
          const SizedBox(height: 28),
          Text(
            'No email, no phone number. A username is all anyone in your circle needs to find you.',
            style: sans(size: 12.5, height: 1.6, color: TColor.inkA(.42)),
            textAlign: TextAlign.center,
          ),
      ],
    );
  }
}

class _TreePainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final path = Path()
      ..moveTo(size.width / 2, 0)
      ..lineTo(size.width, size.height)
      ..lineTo(0, size.height)
      ..close();
    canvas.drawPath(path, Paint()..color = TColor.snow);
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
