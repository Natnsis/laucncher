import 'package:flutter/material.dart';
import 'models.dart';
import 'mock_data.dart';

enum Screen {
  onboard,
  auth,
  home,
  circle,
  draw,
  explore,
  compose,
  create,
  created,
  join,
  joined,
  alerts,
  profile,
}

enum CircleTab { lobby, circle }

enum AuthMode { register, login }

class AppState extends ChangeNotifier {
  Screen screen = Screen.onboard;
  int ob = 0;
  CircleTab tab = CircleTab.lobby;
  bool drawOpen = false;
  bool copied = false;
  String caption = '';
  final Set<int> liked = {};

  String joinKey = '';
  bool joinError = false;

  AuthMode authMode = AuthMode.register;
  String authUser = '';
  String authPass = '';
  String authError = '';
  bool showPass = false;

  String createName = '';
  String revealDate = 'Dec 25';
  bool createError = false;
  String createdName = '';
  String createdKey = '';

  List<CircleData> circles = List.of(kSeedCircles);
  String sel = 'mis';
  bool leaving = false;

  List<Post> posts = List.of(kSeedPosts);

  // ---- derived ----
  CircleData current() {
    final matches = circles.where((c) => c.id == sel);
    return matches.isNotEmpty ? matches.first : (circles.isNotEmpty ? circles.first : kSeedCircles.first);
  }

  int daysToChristmas() {
    final now = DateTime.now();
    var xmas = DateTime(now.year, 12, 25);
    if (now.isAfter(xmas)) xmas = DateTime(now.year + 1, 12, 25);
    return xmas.difference(now).inHours ~/ 24 + 1;
  }

  bool joinMatch() {
    final k = joinKey.trim().toUpperCase().replaceAll(RegExp(r'[^A-Z0-9]'), '');
    return k == 'MIS1225';
  }

  int get lobbyCount => circles.where((c) => c.status == CircleStatus.lobby).length;
  int get drawnCount => circles.where((c) => c.status == CircleStatus.drawn).length;

  bool navActive(Screen s) {
    if (s == Screen.home) return screen == Screen.home || screen == Screen.circle;
    return screen == s;
  }

  // ---- navigation ----
  void go(Screen s) {
    screen = s;
    notifyListeners();
  }

  void goOnboard() {
    screen = Screen.onboard;
    ob = 0;
    notifyListeners();
  }

  void nextOnboard() {
    if (ob < 2) {
      ob++;
    } else {
      screen = Screen.auth;
      authMode = AuthMode.register;
    }
    notifyListeners();
  }

  void skipOnboard() {
    screen = Screen.auth;
    authMode = AuthMode.login;
    notifyListeners();
  }

  void backHome() {
    screen = Screen.home;
    leaving = false;
    notifyListeners();
  }

  void backCircle() {
    screen = Screen.circle;
    notifyListeners();
  }

  void goProfile() => go(Screen.profile);
  void goExplore() => go(Screen.explore);
  void goCompose() => go(Screen.compose);
  void goAlerts() => go(Screen.alerts);

  // ---- auth ----
  void setAuthUser(String v) {
    authUser = v.replaceAll(RegExp(r'\s'), '').toLowerCase();
    if (authUser.length > 20) authUser = authUser.substring(0, 20);
    authError = '';
    notifyListeners();
  }

  void setAuthPass(String v) {
    authPass = v.length > 40 ? v.substring(0, 40) : v;
    authError = '';
    notifyListeners();
  }

  void togglePass() {
    showPass = !showPass;
    notifyListeners();
  }

  void swapAuth() {
    authMode = authMode == AuthMode.register ? AuthMode.login : AuthMode.register;
    authError = '';
    notifyListeners();
  }

  void goAuth() {
    screen = Screen.auth;
    authMode = AuthMode.register;
    authError = '';
    notifyListeners();
  }

  void submitAuth() {
    final u = authUser.trim();
    final p = authPass;
    if (u.length < 3) {
      authError = 'Usernames need at least 3 characters.';
      notifyListeners();
      return;
    }
    if (p.length < 6) {
      authError = 'Passwords need at least 6 characters.';
      notifyListeners();
      return;
    }
    screen = Screen.home;
    authError = '';
    authPass = '';
    notifyListeners();
  }

  void signOut() {
    screen = Screen.auth;
    authMode = AuthMode.login;
    authPass = '';
    authError = '';
    notifyListeners();
  }

  // ---- create circle ----
  void setCreateName(String v) {
    createName = v.length > 28 ? v.substring(0, 28) : v;
    createError = false;
    notifyListeners();
  }

  void pickRevealDate(String d) {
    revealDate = d;
    notifyListeners();
  }

  void goCreate() {
    screen = Screen.create;
    createError = false;
    notifyListeners();
  }

  void submitCreate() {
    final n = createName.trim();
    if (n.length < 3) {
      createError = true;
      notifyListeners();
      return;
    }
    final letters = (n.replaceAll(RegExp(r'[^A-Za-z]'), '').toUpperCase());
    final prefix = letters.isEmpty ? 'TIN' : letters.substring(0, letters.length < 3 ? letters.length : 3);
    final num = (1000 + (DateTime.now().millisecondsSinceEpoch % 9000)).toString();
    final key = '$prefix-$num';
    final id = 'new$num';
    final badgeSrc = n.replaceAll(RegExp(r'[^A-Za-z]'), '');
    final badge = (badgeSrc.isEmpty ? 'TC' : badgeSrc.substring(0, badgeSrc.length < 2 ? badgeSrc.length : 2)).toUpperCase();
    circles = [
      CircleData(
        id: id,
        name: n,
        key: key,
        count: 1,
        status: CircleStatus.lobby,
        reveal: revealDate,
        role: 'You started this circle',
        tint: const Color(0xFFF2ECE2),
        badge: badge,
      ),
      ...circles,
    ];
    screen = Screen.created;
    createdName = n;
    createdKey = key;
    createError = false;
    createName = '';
    sel = id;
    notifyListeners();
  }

  // ---- join circle ----
  void setJoinKey(String v) {
    var k = v.toUpperCase();
    if (k.length > 9) k = k.substring(0, 9);
    joinKey = k;
    joinError = false;
    notifyListeners();
  }

  void goJoin() {
    screen = Screen.join;
    joinError = false;
    notifyListeners();
  }

  void submitJoin() {
    if (joinMatch()) {
      screen = Screen.joined;
      joinError = false;
    } else {
      joinError = true;
    }
    notifyListeners();
  }

  // ---- circle detail ----
  void openCircle(String id) {
    screen = Screen.circle;
    sel = id;
    tab = CircleTab.lobby;
    leaving = false;
    notifyListeners();
  }

  void showLobbyTab() {
    tab = CircleTab.lobby;
    notifyListeners();
  }

  void showCircleTab() {
    tab = CircleTab.circle;
    notifyListeners();
  }

  void askLeave() {
    leaving = true;
    notifyListeners();
  }

  void cancelLeave() {
    leaving = false;
    notifyListeners();
  }

  void confirmLeave() {
    circles = circles.where((c) => c.id != sel).toList();
    screen = Screen.home;
    leaving = false;
    notifyListeners();
  }

  void copyKey() {
    copied = true;
    notifyListeners();
    Future.delayed(const Duration(milliseconds: 1600), () {
      copied = false;
      notifyListeners();
    });
  }

  void startDraw() {
    circles = circles.map((c) => c.id == sel ? c.copyWith(status: CircleStatus.drawn) : c).toList();
    screen = Screen.draw;
    drawOpen = false;
    notifyListeners();
  }

  void openDraw() {
    screen = Screen.draw;
    drawOpen = current().status != CircleStatus.lobby;
    notifyListeners();
  }

  void reveal() {
    drawOpen = true;
    notifyListeners();
  }

  // ---- compose / explore ----
  void setCaption(String v) {
    caption = v.length > 240 ? v.substring(0, 240) : v;
    notifyListeners();
  }

  void toggleLike(int id) {
    if (!liked.add(id)) liked.remove(id);
    notifyListeners();
  }

  void publish() {
    posts = [
      Post(
        id: DateTime.now().millisecondsSinceEpoch,
        author: 'Maya Bekele',
        group: 'Mistletoe Circle',
        when: 'just now',
        initials: 'M',
        tint: const Color(0xFFE3EFE8),
        gaveTint: const Color(0xFFF2ECE2),
        gotTint: const Color(0xFFF7E2DC),
        likes: 0,
        caption: caption.trim().isEmpty
            ? "Gave something small and handmade. Got something I'd never have bought myself."
            : caption,
      ),
      ...posts,
    ];
    caption = '';
    screen = Screen.explore;
    notifyListeners();
  }
}
