import 'package:flutter/material.dart';
import 'app_state.dart';
import 'theme.dart';
import 'widgets/bottom_nav.dart';
import 'screens/onboarding_screen.dart';
import 'screens/auth_screen.dart';
import 'screens/home_screen.dart';
import 'screens/circle_screen.dart';
import 'screens/draw_screen.dart';
import 'screens/explore_screen.dart';
import 'screens/compose_screen.dart';
import 'screens/create_screen.dart';
import 'screens/created_screen.dart';
import 'screens/join_screen.dart';
import 'screens/joined_screen.dart';
import 'screens/alerts_screen.dart';
import 'screens/profile_screen.dart';

const _navScreens = {
  Screen.home,
  Screen.circle,
  Screen.explore,
  Screen.compose,
  Screen.profile,
  Screen.alerts,
  Screen.join,
};

class RootShell extends StatefulWidget {
  const RootShell({super.key});

  @override
  State<RootShell> createState() => _RootShellState();
}

class _RootShellState extends State<RootShell> {
  final AppState state = AppState();

  @override
  void initState() {
    super.initState();
    state.addListener(_onChange);
  }

  void _onChange() => setState(() {});

  @override
  void dispose() {
    state.removeListener(_onChange);
    state.dispose();
    super.dispose();
  }

  Widget _screenFor(Screen s) {
    switch (s) {
      case Screen.onboard:
        return OnboardingScreen(state: state);
      case Screen.auth:
        return AuthScreen(state: state);
      case Screen.home:
        return HomeScreen(state: state);
      case Screen.circle:
        return CircleScreen(state: state);
      case Screen.draw:
        return DrawScreen(state: state);
      case Screen.explore:
        return ExploreScreen(state: state);
      case Screen.compose:
        return ComposeScreen(state: state);
      case Screen.create:
        return CreateScreen(state: state);
      case Screen.created:
        return CreatedScreen(state: state);
      case Screen.join:
        return JoinScreen(state: state);
      case Screen.joined:
        return JoinedScreen(state: state);
      case Screen.alerts:
        return AlertsScreen(state: state);
      case Screen.profile:
        return ProfileScreen(state: state);
    }
  }

  @override
  Widget build(BuildContext context) {
    final showNav = _navScreens.contains(state.screen);
    return Scaffold(
      backgroundColor: TColor.bg,
      body: SafeArea(
        child: Stack(
          children: [
            Positioned.fill(
              child: AnimatedSwitcher(
                duration: const Duration(milliseconds: 260),
                switchInCurve: Curves.easeOut,
                switchOutCurve: Curves.easeIn,
                transitionBuilder: (child, anim) => FadeTransition(opacity: anim, child: child),
                child: KeyedSubtree(key: ValueKey(state.screen), child: _screenFor(state.screen)),
              ),
            ),
            if (showNav)
              Positioned(
                left: 0,
                right: 0,
                bottom: 0,
                child: TinselBottomNav(state: state),
              ),
          ],
        ),
      ),
    );
  }
}
