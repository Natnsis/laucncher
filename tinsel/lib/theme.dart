import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

/// Tinsel palette — pulled 1:1 from the Claude Design mock (Tinsel.dc.html).
class TColor {
  static const cream = Color(0xFFE9E1D6);
  static const bg = Color(0xFFF7F3EC);
  static const ink = Color(0xFF14261F);
  static const green = Color(0xFF0E4D3A);
  static const greenDeep = Color(0xFF0A2620);
  static const greenMid = Color(0xFF123A2D);
  static const greenSoft = Color(0xFF1B4A36);
  static const greenBright = Color(0xFF16523C);
  static const red = Color(0xFFC2362F);
  static const redDeep = Color(0xFF98241F);
  static const redPress = Color(0xFFA82C26);
  static const gold = Color(0xFFD9A544);
  static const snow = Color(0xFFF4F8F5);
  static const tan = Color(0xFFF2ECE2);
  static const mint = Color(0xFFE3EFE8);
  static const peach = Color(0xFFF7E2DC);
  static const sand = Color(0xFFF4EBD8);

  static Color inkA(double a) => ink.withValues(alpha: a);
}

TextStyle serif({double size = 22, FontWeight weight = FontWeight.w500, Color? color, double? height, double letterSpacing = 0}) {
  return GoogleFonts.newsreader(
    fontSize: size,
    fontWeight: weight,
    color: color ?? TColor.ink,
    height: height,
    letterSpacing: letterSpacing,
  );
}

TextStyle sans({double size = 14, FontWeight weight = FontWeight.w400, Color? color, double? height, double letterSpacing = 0}) {
  return GoogleFonts.mulish(
    fontSize: size,
    fontWeight: weight,
    color: color ?? TColor.ink,
    height: height,
    letterSpacing: letterSpacing,
  );
}

ThemeData buildTinselTheme() {
  final base = ThemeData.light(useMaterial3: true);
  return base.copyWith(
    scaffoldBackgroundColor: TColor.bg,
    colorScheme: base.colorScheme.copyWith(
      primary: TColor.green,
      secondary: TColor.red,
      surface: TColor.bg,
    ),
    textTheme: GoogleFonts.mulishTextTheme(base.textTheme),
    splashFactory: NoSplash.splashFactory,
    highlightColor: Colors.transparent,
  );
}
