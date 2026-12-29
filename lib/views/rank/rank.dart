import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/comic_likes.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/ui_image.dart';

class Rank extends StatefulWidget {
  const Rank({super.key});

  @override
  State<Rank> createState() => _RankState();
}

class _RankState extends State<Rank> {
  static const _tabs = ['日榜', '周榜', '月榜', '骑士榜'];

  final PageController _pageController = PageController();
  int _tabIndex = 0;

  @override
  void dispose() {
    _pageController.dispose();
    super.dispose();
  }

  void _onTabSelected(int index) {
    if (index == _tabIndex) return;
    setState(() => _tabIndex = index);
    _pageController.animateToPage(
      index,
      duration: const Duration(milliseconds: 280),
      curve: Curves.easeOutCubic,
    );
  }

  void _onPageChanged(int index) {
    if (index == _tabIndex) return;
    setState(() => _tabIndex = index);
  }

  @override
  Widget build(BuildContext context) {
    return RouteAwarePageWrapper(
      builder: (context, completed) {
        return MiuixPageScaffold(
          title: '排行榜',
          subtitle: '日榜 / 周榜 / 月榜 / 骑士榜',
          bottomContent: Padding(
            padding: const EdgeInsets.fromLTRB(
              HkLayout.pageHorizontal,
              0,
              HkLayout.pageHorizontal,
              10,
            ),
            child: MiuixTabRow(
              tabs: _tabs,
              selectedTabIndex: _tabIndex,
              onTabSelected: _onTabSelected,
              colors: MiuixTabRowColors(
                backgroundColor: const Color(0x00000000),
                contentColor: context.miuixColors.onSurfaceVariantSummary,
                selectedBackgroundColor: context.miuixColors.surfaceContainer,
                selectedContentColor: context.miuixColors.onBackground,
              ),
            ),
          ),
          content: (context, padding) => PageView(
            controller: _pageController,
            onPageChanged: _onPageChanged,
            children: [
              ComicRank(
                type: ComicRankType.H24,
                isRouteAnimationCompleted: completed,
                padding: padding,
              ),
              ComicRank(
                type: ComicRankType.D7,
                isRouteAnimationCompleted: completed,
                padding: padding,
              ),
              ComicRank(
                type: ComicRankType.D30,
                isRouteAnimationCompleted: completed,
                padding: padding,
              ),
              KnightRank(padding: padding),
            ],
          ),
        );
      },
    );
  }
}

EdgeInsets _rankListPadding(EdgeInsets padding) {
  return EdgeInsets.fromLTRB(
    padding.left + HkLayout.pageHorizontal,
    padding.top + 8,
    padding.right + HkLayout.pageHorizontal,
    padding.bottom + 24,
  );
}

class ComicRank extends StatefulWidget {
  const ComicRank({
    super.key,
    required this.type,
    required this.isRouteAnimationCompleted,
    this.padding = EdgeInsets.zero,
  });

  final ComicRankType type;

  final bool isRouteAnimationCompleted;

  /// Insets supplied by [MiuixPageScaffold].
  final EdgeInsets padding;

  @override
  State<ComicRank> createState() => _ComicRankState();
}

class _ComicRankState extends State<ComicRank>
    with AutomaticKeepAliveClientMixin, RequestMixin {
  late final _handler = fetchComicRank.useRequest(
    defaultParams: ComicRankPayload(type: widget.type),
    onSuccess: (data, _) {
      Log.i('Fetch comic rank success', data.toString());
      unawaited(_resolveLikes(data.comics));
    },
    onError: (e, _) {
      Log.e('Fetch comic rank error', error: e);
    },
  );

  Future<void> _resolveLikes(List<Doc> comics) async {
    final uids = <String>{
      for (final comic in comics)
        if (ComicLikes.get(comic.uid) == null) comic.uid,
    }.toList();
    if (uids.isEmpty) return;

    const concurrency = 4;
    var next = 0;

    Future<void> worker() async {
      while (mounted && next < uids.length) {
        final uid = uids[next++];
        try {
          await ComicLikes.fetch(uid);
          if (!mounted) return;
          setState(() {});
        } catch (e) {
          Log.w('Fetch rank comic likes error', error: e);
        }
      }
    }

    await Future.wait(List.generate(concurrency, (_) => worker()));
  }

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Widget build(BuildContext context) {
    super.build(context);

    final listPadding = _rankListPadding(widget.padding);
    return switch (_handler.state) {
      Success(:final data) => CommonTMIList(
        safeArea: false,
        padding: listPadding,
        comics: context.filtered(data.comics).map((comic) {
          final likes = ComicLikes.get(comic.uid);
          return likes == null ? comic : comic.copyWith(totalLikes: likes);
        }).toList(),
      ),
      Error(:final error) => ListView(
        padding: listPadding,
        children: [
          SizedBox(
            height: 280,
            child: ErrorPage(
              errorMessage: error.toString(),
              onRetry: _handler.refresh,
            ),
          ),
        ],
      ),
      _ => ListView(
        padding: listPadding,
        children: const [SizedBox(height: 280, child: MiuixLoadingView())],
      ),
    };
  }

  @override
  bool get wantKeepAlive => true;
}

class KnightRank extends StatefulWidget {
  const KnightRank({super.key, this.padding = EdgeInsets.zero});

  /// Insets supplied by [MiuixPageScaffold].
  final EdgeInsets padding;

  @override
  State<KnightRank> createState() => _KnightRankState();
}

class _KnightRankState extends State<KnightRank> with RequestMixin {
  final _handler = fetchKnightRank.useRequest(
    onSuccess: (data) {
      Log.i('Fetch knight rank success', data.toString());
    },
    onError: (e) {
      Log.e('Fetch knight rank error', error: e);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Widget build(BuildContext context) {
    final listPadding = _rankListPadding(widget.padding);
    return switch (_handler.state) {
      Success(:final data) => ListView.separated(
        padding: listPadding,
        itemBuilder: (context, index) {
          final user = data.users[index];
          return _KnightRankCard(
            key: ValueKey(user.id),
            user: user,
            onTap: () => context.push('/comics?ca=${user.id}'),
          );
        },
        separatorBuilder: (_, _) => const SizedBox(height: 10),
        itemCount: data.users.length,
      ),
      Error(:final error) => ListView(
        padding: listPadding,
        children: [
          SizedBox(
            height: 280,
            child: ErrorPage(
              errorMessage: error.toString(),
              onRetry: _handler.refresh,
            ),
          ),
        ],
      ),
      _ => ListView(
        padding: listPadding,
        children: const [SizedBox(height: 280, child: MiuixLoadingView())],
      ),
    };
  }
}

class _KnightRankCard extends StatelessWidget {
  const _KnightRankCard({super.key, required this.user, required this.onTap});

  final User user;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      feedbackType: MiuixPressFeedbackType.sink,
      onPressed: onTap,
      insideMargin: const EdgeInsets.all(12),
      child: Row(
        spacing: 12,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          _KnightAvatar(source: user.avatar, size: 48),
          Expanded(
            child: Column(
              spacing: 3,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: MiuixText(
                        user.name,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: text.headline1.copyWith(
                          fontWeight: FontWeight.w600,
                          color: colors.onSurface,
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    MiuixText(
                      '${user.comicsUploaded}本',
                      style: text.footnote1.copyWith(
                        fontWeight: FontWeight.w600,
                        color: colors.primary,
                      ),
                    ),
                  ],
                ),
                MiuixText(
                  'Lv.${user.level} (${user.title})',
                  style: text.footnote1.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                ),
                MiuixText(
                  user.slogan,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: text.footnote1.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _KnightAvatar extends StatelessWidget {
  const _KnightAvatar({required this.source, required this.size});

  final ImageDetail? source;
  final double size;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    if (source == null) {
      return ClipOval(
        child: Container(
          width: size,
          height: size,
          padding: const EdgeInsets.all(8),
          color: colors.surfaceContainerHigh,
          child: Image.asset('assets/images/user.png'),
        ),
      );
    }
    return UiImage(
      url: source!.url,
      cacheKey: source!.cacheKey,
      width: size,
      height: size,
      shape: .circle,
    );
  }
}
