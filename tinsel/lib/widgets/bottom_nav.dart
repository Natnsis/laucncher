import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../theme.dart';

class TinselBottomNav extends StatelessWidget {
  final AppState state;
  const TinselBottomNav({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.fromLTRB(14, 6, 14, 12),
      decoration: const BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Color(0x00F7F3EC), TColor.bg],
          stops: [0, 0.42],
        ),
      ),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(30),
          boxShadow: [BoxShadow(color: TColor.inkA(.12), blurRadius: 26, offset: const Offset(0, 10))],
        ),
        child: Row(
          children: [
            _NavItem(
              icon: PhosphorIconsRegular.houseSimple,
              filledIcon: PhosphorIconsFill.houseSimple,
              label: 'Home',
              active: state.navActive(Screen.home),
              onTap: state.backHome,
            ),
            _NavItem(
              icon: PhosphorIconsRegular.compass,
              filledIcon: PhosphorIconsFill.compass,
              label: 'Explore',
              active: state.navActive(Screen.explore),
              onTap: state.goExplore,
            ),
            _NavItem(
              icon: PhosphorIconsRegular.usersThree,
              filledIcon: PhosphorIconsFill.usersThree,
              label: 'Join',
              active: state.navActive(Screen.join),
              onTap: state.goJoin,
            ),
            _NavItem(
              icon: PhosphorIconsRegular.bell,
              filledIcon: PhosphorIconsFill.bell,
              label: 'Alerts',
              active: state.navActive(Screen.alerts),
              onTap: state.goAlerts,
              dot: true,
            ),
            _NavItem(
              icon: PhosphorIconsRegular.user,
              filledIcon: PhosphorIconsFill.user,
              label: 'You',
              active: state.navActive(Screen.profile),
              onTap: state.goProfile,
            ),
          ],
        ),
      ),
    );
  }
}

class _NavItem extends StatelessWidget {
  final IconData icon;
  final IconData filledIcon;
  final String label;
  final bool active;
  final VoidCallback onTap;
  final bool dot;
  const _NavItem({required this.icon, required this.filledIcon, required this.label, required this.active, required this.onTap, this.dot = false});

  @override
  Widget build(BuildContext context) {
    final color = active ? TColor.green : const Color(0xFF5E6B63);
    return Expanded(
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          borderRadius: BorderRadius.circular(18),
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.symmetric(vertical: 8),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Stack(
                  clipBehavior: Clip.none,
                  children: [
                    Icon(active ? filledIcon : icon, size: 22, color: color),
                    if (dot)
                      Positioned(
                        right: -1,
                        top: -1,
                        child: Container(
                          width: 7,
                          height: 7,
                          decoration: const BoxDecoration(color: TColor.red, shape: BoxShape.circle),
                        ),
                      ),
                  ],
                ),
                const SizedBox(height: 5),
                Text(label, style: sans(size: 11, weight: FontWeight.w700, color: color)),
                const SizedBox(height: 5),
                AnimatedContainer(
                  duration: const Duration(milliseconds: 250),
                  width: 16,
                  height: 2.5,
                  decoration: BoxDecoration(color: active ? TColor.green : Colors.transparent, borderRadius: BorderRadius.circular(2)),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
