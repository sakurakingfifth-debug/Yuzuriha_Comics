import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/categories/categories.dart';
import 'package:haka_comic/views/home/navigation.dart';
import 'package:haka_comic/views/mine/mine.dart';
import 'package:haka_comic/views/search/search.dart';

/// The Miuix v0.9.5 showcase-style home shell.
///
/// * expanding glass top app bar driven by the active tab's scroll position
/// * floating glass navigation capsule on phones, glass rail on wide screens
/// * three tabs: Comics, Search, Mine — all content scrolls underneath the
///   translucent chrome so the blur has something to sample.
class Home extends StatefulWidget {
  const Home({super.key});

  @override
  State<Home> createState() => _HomeState();
}

class _HomeState extends State<Home> {
  static const _titles = ['漫画', '搜索', '我的'];
  static const _largeTitles = ['Yuzuriha  Comics', '搜索', '我的'];
  static const _subtitles = ['发现喜欢的作品', '查找漫画、作者与标签', '账号与阅读记录'];

  int _selectedIndex = 0;

  /// Lazily built tabs. Keeping only visited pages alive avoids loading the
  /// search hot words or the user profile before their tab has been opened,
  /// while still preserving state when switching back and forth.
  final Set<int> _visited = {0};

  final _contentBackdrop = MiuixLayerBackdrop();
  final _behaviors = List.generate(3, (_) => HakaScrollBehavior());

  HakaScrollBehavior get _behavior => _behaviors[_selectedIndex];

  @override
  void dispose() {
    for (final behavior in _behaviors) {
      behavior.state.dispose();
    }
    _contentBackdrop.dispose();
    super.dispose();
  }

  void _selectTab(int index) {
    if (index == _selectedIndex) return;
    setState(() {
      _selectedIndex = index;
      _visited.add(index);
    });
  }

  List<Widget> _actions(BuildContext context) {
    return switch (_selectedIndex) {
      0 => [
        MiuixTopBarAction(
          icon: AppIcons.search,
          tooltip: '搜索',
          onPressed: () => _selectTab(1),
        ),
        MiuixTopBarAction(
          icon: AppIcons.settings,
          tooltip: '设置',
          onPressed: () => context.push('/settings'),
        ),
      ],
      1 => [
        MiuixTopBarAction(
          icon: AppIcons.settings,
          tooltip: '设置',
          onPressed: () => context.push('/settings'),
        ),
      ],
      _ => [
        MiuixTopBarAction(
          icon: AppIcons.notifications,
          tooltip: '通知',
          onPressed: () => context.push('/notifications'),
        ),
        MiuixTopBarAction(
          icon: AppIcons.settings,
          tooltip: '设置',
          onPressed: () => context.push('/settings'),
        ),
      ],
    };
  }

  Widget _buildPages(EdgeInsets padding) {
    final tabPadding = EdgeInsets.fromLTRB(
      padding.left,
      padding.top,
      padding.right,
      padding.bottom,
    );
    final pages = IndexedStack(
      index: _selectedIndex,
      children: [
        Categories(
          embedded: true,
          padding: tabPadding,
          onOpenSearch: () => _selectTab(1),
        ),
        if (_visited.contains(1))
          Search(embedded: true, padding: tabPadding)
        else
          const SizedBox.shrink(),
        if (_visited.contains(2))
          Mine(embedded: true, padding: tabPadding)
        else
          const SizedBox.shrink(),
      ],
    );
    // Desktop/tablet windows should not stretch cards across the whole screen.
    // Phones are narrower than this cap, so they stay edge to edge.
    return Align(
      alignment: Alignment.topCenter,
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 840),
        child: pages,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final isWide = MediaQuery.sizeOf(context).width >= 840;
    final title = _titles[_selectedIndex];
    final largeTitle = _largeTitles[_selectedIndex];
    final subtitle = _subtitles[_selectedIndex];
    return MiuixScaffold(
      topBar: MiuixGlassTopAppBar(
        title: title,
        largeTitle: largeTitle,
        subtitle: subtitle,
        backdrop: _contentBackdrop,
        progressiveBlur: true,
        bandBrush: hakaTopBarBandBrush(context),
        scrollBehavior: _behavior,
        actions: _actions(context),
      ),
      bottomBar: isWide
          ? null
          : MiuixHomeNavigationBar(
              selectedIndex: _selectedIndex,
              onSelected: _selectTab,
              backdrop: _contentBackdrop,
            ),
      content: (padding) => MiuixLayerBackdropCapture(
        backdrop: _contentBackdrop,
        child: ColoredBox(
          color: colors.surface,
          child: MiuixScrollBehaviorListener(
            behavior: _behavior,
            child: isWide
                ? Row(
                    children: [
                      Padding(
                        padding: EdgeInsets.only(top: padding.top),
                        child: MiuixHomeNavigationRail(
                          selectedIndex: _selectedIndex,
                          onSelected: _selectTab,
                        ),
                      ),
                      Expanded(child: _buildPages(padding)),
                    ],
                  )
                : _buildPages(padding),
          ),
        ),
      ),
    );
  }
}
