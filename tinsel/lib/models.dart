import 'package:flutter/material.dart';

enum CircleStatus { lobby, drawn, revealed }

class PillInfo {
  final String label;
  final Color bg;
  final Color fg;
  const PillInfo(this.label, this.bg, this.fg);
}

const Map<CircleStatus, PillInfo> kPill = {
  CircleStatus.lobby: PillInfo('Lobby open', Color(0xFFF7E2DC), Color(0xFFC2362F)),
  CircleStatus.drawn: PillInfo('Drawn', Color(0xFFE3EFE8), Color(0xFF0E4D3A)),
  CircleStatus.revealed: PillInfo('Revealed', Color(0xFFF2ECE2), Color(0x990E4D3A)),
};

class Member {
  final String name;
  final String note;
  final String when;
  final Color tint;
  final String initials;
  const Member(this.name, this.note, this.when, this.tint, this.initials);
}

class CircleData {
  final String id;
  final String name;
  final String key;
  final int count;
  final CircleStatus status;
  final String reveal;
  final String role;
  final Color tint;
  final String badge;

  const CircleData({
    required this.id,
    required this.name,
    required this.key,
    required this.count,
    required this.status,
    required this.reveal,
    required this.role,
    required this.tint,
    required this.badge,
  });

  CircleData copyWith({CircleStatus? status}) => CircleData(
        id: id,
        name: name,
        key: key,
        count: count,
        status: status ?? this.status,
        reveal: reveal,
        role: role,
        tint: tint,
        badge: badge,
      );
}

class Post {
  final int id;
  final String author;
  final String group;
  final String when;
  final String initials;
  final Color tint;
  final Color gaveTint;
  final Color gotTint;
  final int likes;
  final String caption;

  const Post({
    required this.id,
    required this.author,
    required this.group,
    required this.when,
    required this.initials,
    required this.tint,
    required this.gaveTint,
    required this.gotTint,
    required this.likes,
    required this.caption,
  });
}

class AlertItem {
  final String title;
  final String body;
  final String when;
  final Color tint;
  const AlertItem(this.title, this.body, this.when, this.tint);
}
