import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/ui_image.dart';

const extraMenus = [
  {"title": "排行榜", "path": "/rank", "icon": "assets/images/leaderboard.jpg"},
  {
    "title": "留言板",
    "path": "/comments/5822a6e3ad7ede654696e482",
    "icon": "assets/images/forum.jpg",
  },
  {"title": "最近更新", "path": "/comics", "icon": "assets/images/latest.jpg"},
  {"title": "随机本子", "path": "/random", "icon": "assets/images/random.jpg"},
];

final _shortcutMeta = <String, ({MiuixVectorIcon icon, String summary})>{
  '排行榜': (icon: MiuixIcons.os4.starred, summary: '本周热门作品与阅读排行'),
  '留言板': (
    icon: MiuixIcons.extended.byName('messages')!,
    summary: '查看站点公告与大家的讨论',
  ),
  '最近更新': (icon: MiuixIcons.extended.byName('recent')!, summary: '按最新上架顺序浏览漫画'),
  '随机本子': (
    icon: MiuixIcons.extended.byName('album')!,
    summary: '试试手气，发现一部没看过的作品',
  ),
};

/// The comics tab, rewritten in the Miuix v0.9.5 showcase style.
///
/// It always renders a search pill, a text-first grouped card for shortcuts and
/// a grid of rounded cover cards. When [embedded] is true it skips its own
/// scaffold and accepts the [padding] supplied by the home shell so the list
/// can scroll underneath the translucent glass top bar and navigation capsule.
class Categories extends StatefulWidget {
  const Categories({
    super.key,
    this.embedded = false,
    this.padding = EdgeInsets.zero,
    this.onOpenSearch,
  });

  final bool embedded;
  final EdgeInsets padding;
  final VoidCallback? onOpenSearch;

  @override
  State<Categories> createState() => _CategoriesState();
}

class _CategoriesState extends State<Categories> with RequestMixin {
  final handler = fetchCategories.useRequest(
    onSuccess: (data) {
      Log.i('Fetch categories success', data);
    },
    onError: (e) {
      Log.e('Fetch categories failed', error: e);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [handler];

  @override
  Widget build(BuildContext context) {
    if (widget.embedded) {
      return _buildBody(context, widget.padding);
    }
    return MiuixPageScaffold(
      title: '漫画',
      subtitle: '发现喜欢的作品',
      actions: [
        MiuixTopBarAction(
          icon: AppIcons.search,
          tooltip: '搜索',
          onPressed: widget.onOpenSearch ?? () => context.push('/search'),
        ),
      ],
      content: (context, scaffoldPadding) => _buildBody(
        context,
        EdgeInsets.fromLTRB(
          scaffoldPadding.left + widget.padding.left,
          scaffoldPadding.top + widget.padding.top,
          scaffoldPadding.right + widget.padding.right,
          scaffoldPadding.bottom + widget.padding.bottom,
        ),
      ),
    );
  }

  List<Map<String, String>> _visibleMenus() {
    final menus = List<Map<String, String>>.of(extraMenus);
    if (AppConf().visibleCategories.isNotEmpty) {
      menus.removeWhere(
        (item) => !AppConf().visibleCategories.contains(item['title']),
      );
    }
    return menus;
  }

  List<Category> _visibleCategories(List<Category> categories) {
    final visible = List<Category>.of(categories);
    if (AppConf().visibleCategories.isNotEmpty) {
      visible.removeWhere(
        (item) => !AppConf().visibleCategories.contains(item.title),
      );
    }
    return visible;
  }

  Widget _buildBody(BuildContext context, EdgeInsets padding) {
    final menus = _visibleMenus();
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 840),
        child: ListView(
          key: const PageStorageKey('categories-list'),
          padding: EdgeInsets.fromLTRB(
            padding.left + HkLayout.pageHorizontal,
            padding.top + 4,
            padding.right + HkLayout.pageHorizontal,
            padding.bottom + 28,
          ),
          children: [
            const MiuixSectionTitle('搜索'),
            MiuixSearchEntry(
              hint: '搜索漫画、作者或标签',
              onTap: widget.onOpenSearch ?? () => context.push('/search'),
            ),
            const SizedBox(height: 6),
            if (menus.isNotEmpty) ...[
              const MiuixSectionTitle('快捷入口'),
              _ShortcutCard(menus: menus),
              const SizedBox(height: 10),
            ],
            const MiuixSectionTitle('分类'),
            switch (handler.state) {
              Success(:final data) => _CategoryGrid(
                categories: _visibleCategories(data.categories),
              ),
              Error(:final error) => _StatusCard(
                title: '分类加载失败',
                message: error.toString(),
                actionLabel: '重新加载',
                onAction: handler.refresh,
              ),
              _ => const _LoadingCard(),
            },
          ],
        ),
      ),
    );
  }
}

/// Text-first shortcut group card. Icons are plain Miuix line glyphs, not
/// coloured icon badges, and the group intentionally has no dividers — the
/// same continuous white surface used by the showcase's preference cards.
class _ShortcutCard extends StatelessWidget {
  const _ShortcutCard({required this.menus});

  final List<Map<String, String>> menus;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 2),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            for (final menu in menus)
              Builder(
                builder: (context) {
                  final meta = _shortcutMeta[menu['title']];
                  return MiuixArrowPreference(
                    key: ValueKey(menu['title']),
                    title: menu['title']!,
                    summary: meta?.summary,
                    startAction: meta == null
                        ? null
                        : Padding(
                            padding: const EdgeInsets.only(right: 12),
                            child: MiuixIcon(
                              vector: meta.icon,
                              size: 24,
                              tint: colors.onSurfaceVariantSummary,
                            ),
                          ),
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 11,
                    ),
                    onClick: () => context.push(menu['path']!),
                  );
                },
              ),
          ],
        ),
      ),
    );
  }
}

class _CategoryGrid extends StatelessWidget {
  const _CategoryGrid({required this.categories});

  final List<Category> categories;

  @override
  Widget build(BuildContext context) {
    if (categories.isEmpty) {
      return const _StatusCard(
        title: '暂无分类',
        message: '可在“设置 → 显示的分类”中调整首页展示的内容。',
      );
    }
    return LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth;
        final columns = width >= 720
            ? 5
            : width >= 520
            ? 4
            : 3;
        const gap = 10.0;
        final itemWidth = (width - gap * (columns - 1)) / columns;
        return Wrap(
          spacing: gap,
          runSpacing: gap,
          children: [
            for (final item in categories)
              SizedBox(
                width: itemWidth,
                child: _CategoryCard(item: item),
              ),
          ],
        );
      },
    );
  }
}

class _CategoryCard extends StatelessWidget {
  const _CategoryCard({required this.item});

  final Category item;

  @override
  Widget build(BuildContext context) {
    final isWeb = item.isWeb ?? false;
    return MiuixCard(
      key: ValueKey(item.title),
      cornerRadius: HkLayout.cardRadius,
      insideMargin: const EdgeInsets.all(6),
      onPressed: isWeb ? null : () => context.push('/comics?c=${item.title}'),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          AspectRatio(
            aspectRatio: 1,
            child: ClipRRect(
              borderRadius: BorderRadius.circular(11),
              child: UiImage(
                url: item.thumb.url,
                cacheKey: item.thumb.cacheKey,
                filterQuality: FilterQuality.medium,
                cacheWidth: 180,
              ),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(6, 8, 6, 4),
            child: MiuixText(
              item.title,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _LoadingCard extends StatelessWidget {
  const _LoadingCard();

  @override
  Widget build(BuildContext context) {
    return const MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: EdgeInsets.zero,
      child: SizedBox(height: 180, child: MiuixLoadingView(label: '正在加载分类')),
    );
  }
}

class _StatusCard extends StatelessWidget {
  const _StatusCard({
    required this.title,
    required this.message,
    this.actionLabel,
    this.onAction,
  });

  final String title;
  final String message;
  final String? actionLabel;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) {
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: EdgeInsets.zero,
      child: MiuixStatusView(
        compact: true,
        icon: AppIcons.infoCircle,
        title: title,
        message: message,
        actionLabel: actionLabel,
        onAction: onAction,
      ),
    );
  }
}
