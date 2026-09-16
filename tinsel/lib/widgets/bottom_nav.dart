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
              icon: PhosphorIconsRegular.compass,
              filledIcon: PhosphorIconsFill.compass,
              label: 'Explore',
              active: state.navActive(Screen.explore),
              onTap: state.goExplore,
            ),
            _NavItem(
              icon: PhosphorIconsRegular.houseSimple,
              filledIcon: PhosphorIconsFill.houseSimple,
              label: 'Home',
              active: state.navActive(Screen.home),
              onTap: state.backHome,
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
  const _NavItem({required this.icon, required this.filledIcon, required this.label, required this.active, required this.onTap});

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
                Icon(active ? filledIcon : icon, size: active ? 27 : 22, color: color),
                const SizedBox(height: 5),
                Text(label, style: sans(size: 11, weight: active ? FontWeight.w800 : FontWeight.w700, color: color)),
                const SizedBox(height: 5),
                AnimatedContainer(
                  duration: const Duration(milliseconds: 250),
                  width: active ? 20 : 16,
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
