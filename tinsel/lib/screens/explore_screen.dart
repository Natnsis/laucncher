import 'package:flutter/material.dart';
import 'package:phosphor_icons/phosphor_icons.dart';
import '../app_state.dart';
import '../models.dart';
import '../theme.dart';
import '../widgets/deco.dart';

class ExploreScreen extends StatelessWidget {
  final AppState state;
  const ExploreScreen({super.key, required this.state});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(22, 6, 22, 110),
      children: [
        Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
          Row(children: [
            const Text('✦', style: TextStyle(color: TColor.gold, fontSize: 18)),
            const SizedBox(width: 9),
            Text('Explore', style: serif(size: 30, height: 1)),
          ]),
          Material(
            color: TColor.green,
            borderRadius: BorderRadius.circular(999),
            child: InkWell(
              borderRadius: BorderRadius.circular(999),
              onTap: state.goCompose,
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
                child: Text('Post yours', style: sans(size: 12.5, weight: FontWeight.w700, color: Colors.white)),
              ),
            ),
          ),
        ]),
        const SizedBox(height: 6),
        Text('Reveals from circles that finished their exchange.', style: sans(size: 13.5, height: 1.6, color: TColor.inkA(.5))),
        const SizedBox(height: 18),
        for (final p in state.posts) ...[
          _PostCard(post: p, state: state),
          const SizedBox(height: 16),
        ],
      ],
    );
  }
}

class _PostCard extends StatelessWidget {
  final Post post;
  final AppState state;
  const _PostCard({required this.post, required this.state});

  @override
  Widget build(BuildContext context) {
    final liked = state.liked.contains(post.id);
    final likeCount = post.likes + (liked ? 1 : 0);
    return SoftCard(
      radius: 24,
      padding: const EdgeInsets.all(16),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(children: [
          Container(
            width: 40,
            height: 40,
            alignment: Alignment.center,
            decoration: BoxDecoration(color: post.tint, borderRadius: BorderRadius.circular(13)),
            child: Text(post.initials, style: sans(size: 13, weight: FontWeight.w800)),
          ),
          const SizedBox(width: 11),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(post.author, style: sans(size: 14, weight: FontWeight.w700)),
              const SizedBox(height: 2),
              Text('${post.group} · ${post.when}', style: sans(size: 12, color: TColor.inkA(.45))),
            ]),
          ),
        ]),
        const SizedBox(height: 14),
        Row(children: [
          Expanded(child: SizedBox(height: 132, child: ImageSlotBox(background: post.gaveTint, label: 'GAVE'))),
          const SizedBox(width: 10),
          Expanded(child: SizedBox(height: 132, child: ImageSlotBox(background: post.gotTint, label: 'GOT'))),
        ]),
        const SizedBox(height: 13),
        Text(post.caption, style: sans(size: 14, height: 1.6, color: TColor.inkA(.75))),
        const SizedBox(height: 12),
        OutlinedButton(
          onPressed: () => state.toggleLike(post.id),
          style: OutlinedButton.styleFrom(
            side: BorderSide(color: liked ? TColor.red.withValues(alpha: .5) : TColor.inkA(.12), width: 1.5),
            padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 9),
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(999)),
          ),
          child: Row(mainAxisSize: MainAxisSize.min, children: [
            Icon(liked ? PhosphorIconsFill.heart : PhosphorIconsRegular.heart, size: 15, color: liked ? TColor.red : TColor.inkA(.6)),
            const SizedBox(width: 7),
            Text('$likeCount', style: sans(size: 12.5, weight: FontWeight.w700, color: liked ? TColor.red : TColor.inkA(.6))),
          ]),
        ),
      ]),
    );
  }
}
