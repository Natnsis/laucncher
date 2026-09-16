import 'package:flutter/material.dart';
import 'models.dart';

const List<Member> kMembers = [
  Member('Selam Tesfaye', 'Loves ceramics, terrible at secrets', '2d ago', Color(0xFFF2ECE2), 'ST'),
  Member('Dawit Alemu', 'Wishlist: anything with espresso', '2d ago', Color(0xFFE3EFE8), 'DA'),
  Member('Hanna Girma', 'Reading three books at once', '1d ago', Color(0xFFF7E2DC), 'HG'),
  Member('Yonas Kebede', 'Runner, always cold', '1d ago', Color(0xFFF4EBD8), 'YK'),
  Member('Liya Mengistu', 'Plant person, no more plants', '22h ago', Color(0xFFE3EFE8), 'LM'),
  Member('Abel Tadesse', 'Vinyl, socks, hot sauce', '14h ago', Color(0xFFF2ECE2), 'AT'),
  Member('Ruth Haile', 'Baking through a whole cookbook', '6h ago', Color(0xFFF7E2DC), 'RH'),
  Member('Nahom Fikru', 'Board games, the long ones', '3h ago', Color(0xFFF4EBD8), 'NF'),
  Member('Bethel Assefa', 'Collects postcards', '2h ago', Color(0xFFE3EFE8), 'BA'),
  Member('Kaleb Mekonnen', 'Cyclist with opinions', '1h ago', Color(0xFFF2ECE2), 'KM'),
  Member('Tsion Worku', 'Film camera, always out of film', '40m ago', Color(0xFFF7E2DC), 'TW'),
];

final List<Post> kSeedPosts = [
  Post(
    id: 1,
    author: 'Hanna Girma',
    group: 'Mistletoe Circle',
    when: 'Dec 26',
    initials: 'HG',
    tint: const Color(0xFFF7E2DC),
    gaveTint: const Color(0xFFF2ECE2),
    gotTint: const Color(0xFFE3EFE8),
    likes: 34,
    caption: 'I gave a hand-thrown mug and got a film camera I did not expect. Whoever you are — you paid attention all year.',
  ),
  Post(
    id: 2,
    author: 'Yonas Kebede',
    group: 'Advent Circle',
    when: 'Dec 26',
    initials: 'YK',
    tint: const Color(0xFFF4EBD8),
    gaveTint: const Color(0xFFF7E2DC),
    gotTint: const Color(0xFFF4EBD8),
    likes: 18,
    caption: 'Wrapped a recipe book for someone who cooks better than me. Got gloves. Finally warm.',
  ),
  Post(
    id: 3,
    author: 'Bethel Assefa',
    group: 'Mistletoe Circle',
    when: 'Dec 25',
    initials: 'BA',
    tint: const Color(0xFFE3EFE8),
    gaveTint: const Color(0xFFE3EFE8),
    gotTint: const Color(0xFFF2ECE2),
    likes: 52,
    caption: 'Three years in this circle and still no idea who has me. Keeping it that way.',
  ),
];

const List<CircleData> kSeedCircles = [
  CircleData(
    id: 'mis',
    name: 'Mistletoe Circle',
    key: 'MIS-1225',
    count: 12,
    status: CircleStatus.lobby,
    reveal: 'Dec 25',
    role: 'You started this circle',
    tint: Color(0xFFE3EFE8),
    badge: 'MC',
  ),
  CircleData(
    id: 'adv',
    name: 'Advent Circle',
    key: 'ADV-0312',
    count: 8,
    status: CircleStatus.drawn,
    reveal: 'Dec 25',
    role: 'Member since 2023',
    tint: Color(0xFFF7E2DC),
    badge: 'AC',
  ),
  CircleData(
    id: 'snow',
    name: 'Office Snowdrift',
    key: 'SNW-1108',
    count: 16,
    status: CircleStatus.revealed,
    reveal: 'Dec 24',
    role: 'Member',
    tint: Color(0xFFF4EBD8),
    badge: 'OS',
  ),
];

const List<AlertItem> kAlerts = [
  AlertItem('Your name is ready', 'The draw ran in Advent Circle. Open it to see who you give to.', '2 hours ago', Color(0xFFF7E2DC)),
  AlertItem('Mistletoe Circle is nearly full', '12 members are in. You can run the draw whenever you’re ready.', 'Yesterday', Color(0xFFE3EFE8)),
  AlertItem('Reveal day is set', 'Office Snowdrift unlocks posting on Dec 24.', '3 days ago', Color(0xFFF4EBD8)),
];

const List<Color> kAvatarTints = [Color(0xFF0E4D3A), Color(0xFFC2362F), Color(0xFFB98A2E), Color(0xFF1B4A36)];
