import 'package:flutter/material.dart';
import 'theme.dart';
import 'root_shell.dart';

void main() {
  runApp(const TinselApp());
}

class TinselApp extends StatelessWidget {
  const TinselApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Tinsel',
      debugShowCheckedModeBanner: false,
      theme: buildTinselTheme(),
      home: const RootShell(),
    );
  }
}
