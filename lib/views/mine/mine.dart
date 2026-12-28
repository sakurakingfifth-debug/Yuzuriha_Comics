import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/history_helper.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/user_provider.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/mine/comic_preview_section.dart';
import 'package:haka_comic/views/mine/profile.dart';

/// The account tab ("我的").
///
/// When [embedded] is true the page is rendered inside the home shell without
/// its own scaffold; [padding] then carries the shell's top/bottom insets and
/// is applied to the scroll list. Otherwise a full [MiuixPageScaffold] with the
/// glass large-title "我的" bar is used.
class Mine extends StatefulWidget {
  const Mine({
    super.key,
    this.embedded = false,
    this.padding = EdgeInsets.zero,
  });

  final bool embedded;
  final EdgeInsets padding;

  @override
  State<Mine> createState() => _MineState();
}

class _MineState extends State<Mine> {
  @override
  void initState() {
    super.initState();
    context.userReader.userHandler.run();
  }

  Widget _buildContent(BuildContext context, EdgeInsets padding) {
    final state = context.userSelector((p) => p.userHandler.state);
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 840),
        child: ListView(
          padding: EdgeInsets.fromLTRB(
            padding.left + HkLayout.pageHorizontal,
            padding.top + 8,
            padding.right + HkLayout.pageHorizontal,
            padding.bottom + 24,
          ),
          children: [
            _ProfileHeader(state: state),
            const SizedBox(height: HkLayout.cardGap),
            const HistoryComics(),
            const SizedBox(height: HkLayout.cardGap),
            const Favorites(),
            const SizedBox(height: HkLayout.cardGap),
            const _MineMenu(),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (widget.embedded) {
      return _buildContent(context, widget.padding);
    }
    return MiuixPageScaffold(
      title: '我的',
      subtitle: '账号、收藏与浏览记录',
      content: _buildContent,
    );
  }
}

class _ProfileHeader extends StatelessWidget {
  const _ProfileHeader({required this.state});

  final RequestState<UserProfileResponse> state;

  @override
  Widget build(BuildContext context) {
    return switch (state) {
      Success(:final data) => ProFile(user: data.user),
      Error() => MiuixCard(
        cornerRadius: 16,
        child: MiuixStatusView(
          compact: true,
          title: '加载失败',
          message: '无法获取账号信息，请稍后重试',
          icon: AppIcons.contacts,
          actionLabel: '重新加载',
          onAction: context.userReader.userHandler.refresh,
        ),
      ),
      _ => const MiuixCard(
        cornerRadius: 16,
        child: SizedBox(height: 104, child: MiuixLoadingView()),
      ),
    };
  }
}

class _MineMenu extends StatelessWidget {
  const _MineMenu();

  @override
  Widget build(BuildContext context) {
    return const Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        MiuixSectionTitle('更多'),
        MiuixCard(
          cornerRadius: 16,
          child: ClipRRect(
            borderRadius: BorderRadius.all(Radius.circular(16)),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                _MenuRow(title: '我的下载', route: '/downloads'),
                _MenuRow(title: '我的评论', route: '/personal_comments'),
                _MenuRow(title: '本地收藏夹', route: '/local_favorites'),
                _MenuRow(title: '通知', route: '/notifications'),
                _MenuRow(title: '设置', route: '/settings'),
                _MenuRow(title: '关于', route: '/about'),
              ],
            ),
          ),
        ),
      ],
    );
  }
}

class _MenuRow extends StatelessWidget {
  const _MenuRow({required this.title, required this.route});

  final String title;
  final String route;

  @override
  Widget build(BuildContext context) {
    return MiuixArrowPreference(
      title: title,
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      onClick: () => context.push(route),
    );
  }
}

class HistoryComics extends StatefulWidget {
  const HistoryComics({super.key});

  @override
  State<HistoryComics> createState() => _HistoryComicsState();
}

class _HistoryComicsState extends State<HistoryComics> {
  final _helper = HistoryHelper();
  List<HistoryDoc> _comics = [];
  int? _comicsCount;

  Future<void> _getHistory() async {
    final comics = await _helper.query(1);
    final count = await _helper.count();
    setState(() {
      _comics = comics;
      _comicsCount = count;
    });
  }

  @override
  void initState() {
    super.initState();
    _getHistory();
    _helper.addListener(_getHistory);
  }

  @override
  void dispose() {
    _helper.removeListener(_getHistory);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ComicSection(
      title: '最近浏览',
      route: '/history',
      isEmpty: _comics.isEmpty,
      itemCount: _comics.length,
      onRetry: () {},
      count: _comicsCount,
      itemBuilder: (context, index) {
        final item = _comics[index];
        return ComicItem(
          url: item.thumb.url,
          cacheKey: item.thumb.cacheKey,
          uid: item.uid,
        );
      },
    );
  }
}

class Favorites extends StatefulWidget {
  const Favorites({super.key});

  @override
  State<Favorites> createState() => _FavoritesState();
}

class _FavoritesState extends State<Favorites> with RequestMixin {
  late final _handler = fetchFavoriteComics.useRequest(
    defaultParams: UserFavoritePayload(page: 1, sort: ComicSortType.dd),
    onSuccess: (data, _) =>
        Log.i('Fetch favorite comics success', data.toString()),
    onError: (e, _) => Log.e('Fetch favorite comics error', error: e),
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Widget build(BuildContext context) {
    final comics = _handler.state.data?.comics.docs ?? [];
    return ComicSection(
      title: '收藏漫画',
      route: '/favorites',
      isEmpty: comics.isEmpty,
      isLoading: _handler.state.loading,
      error: _handler.state.error,
      onRetry: _handler.refresh,
      itemCount: comics.length,
      count: _handler.state.data?.comics.total,
      itemBuilder: (context, index) {
        final item = comics[index];
        return ComicItem(
          url: item.thumb.url,
          cacheKey: item.thumb.cacheKey,
          uid: item.uid,
        );
      },
    );
  }
}
