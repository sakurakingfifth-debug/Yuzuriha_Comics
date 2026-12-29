import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/reader/providers/list_state_provider.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/widgets/app_bar.dart';
import 'package:haka_comic/views/reader/widgets/bottom.dart';
import 'package:haka_comic/views/reader/widgets/chapter_drawer.dart';
import 'package:haka_comic/views/reader/widgets/horizontal_list/horizontal_list.dart';
import 'package:haka_comic/views/reader/widgets/menu_lock.dart';
import 'package:haka_comic/views/reader/widgets/next_chapter.dart';
import 'package:haka_comic/views/reader/widgets/page_no_tag.dart';
import 'package:haka_comic/views/reader/widgets/reader_keyboard_listener.dart';
import 'package:haka_comic/views/reader/widgets/vertical_list/vertical_list.dart';
import 'package:haka_comic/widgets/error_page.dart';

class Reader extends StatefulWidget {
  const Reader({super.key});

  @override
  State<Reader> createState() => _ReaderState();
}

class _ReaderState extends State<Reader> {
  static const _collapseMenuLockThreshold = 30.0;
  static const _drawerEdgeWidth = 20.0;
  static const _drawerOpenThreshold = 24.0;
  double _menuLockScrollDistance = 0;
  double _drawerDragDistance = 0;
  bool _showChapterDrawer = false;
  LocalHistoryEntry? _chapterDrawerHistoryEntry;

  bool _onReaderScroll(ScrollNotification notification) {
    // 进度条跳页也会触发滚动通知，这里只收起展开的菜单锁。
    if (notification is ScrollEndNotification ||
        !context.reader.menuLockExpanded ||
        !context.stateReader.lockMenu) {
      _menuLockScrollDistance = 0;
    } else if (notification is ScrollUpdateNotification) {
      _menuLockScrollDistance += (notification.scrollDelta ?? 0).abs();
      if (_menuLockScrollDistance >= _collapseMenuLockThreshold) {
        _menuLockScrollDistance = 0;
        context.reader.collapseMenuLock();
      }
    }
    return false;
  }

  @override
  void initState() {
    super.initState();

    context.reader.initPreloadController(context);

    // 设置沉浸式阅读模式
    SystemChrome.setEnabledSystemUIMode(SystemUiMode.immersive);

    if (AppConf().enableVolume) {
      context.reader.volumeController.startListening(
        volumeUpAction: context.reader.volumeUpAction,
        volumeDownAction: context.reader.volumeDownAction,
      );
    }
  }

  @override
  void dispose() {
    _chapterDrawerHistoryEntry = null;
    // 恢复系统UI模式
    SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
    super.dispose();
  }

  /// 展开章节列表，并注册一个本地历史记录，让返回键 / `context.pop()`
  /// 优先关闭章节列表（与原侧边抽屉的行为保持一致）。
  void _openChapterDrawer() {
    if (_showChapterDrawer) return;
    setState(() => _showChapterDrawer = true);

    final route = ModalRoute.of(context);
    if (route == null) return;
    final entry = LocalHistoryEntry(onRemove: _onChapterDrawerHistoryRemoved);
    _chapterDrawerHistoryEntry = entry;
    route.addLocalHistoryEntry(entry);
  }

  void _onChapterDrawerHistoryRemoved() {
    _chapterDrawerHistoryEntry = null;
    if (!mounted || !_showChapterDrawer) return;
    setState(() => _showChapterDrawer = false);
  }

  void _closeChapterDrawer() {
    if (!_showChapterDrawer) return;
    final entry = _chapterDrawerHistoryEntry;
    _chapterDrawerHistoryEntry = null;
    if (entry != null) {
      // 移除本地历史记录会同步触发 onRemove，由它收起章节列表。
      entry.remove();
    } else if (mounted) {
      setState(() => _showChapterDrawer = false);
    }
  }

  /// 从屏幕左边缘向右拖动展开章节列表（对应原侧边抽屉的边缘手势）。
  Widget _buildChapterDrawerEdge(BuildContext context) {
    return Positioned(
      left: 0,
      top: 0,
      bottom: 0,
      width: _drawerEdgeWidth + context.left,
      child: GestureDetector(
        behavior: HitTestBehavior.translucent,
        onHorizontalDragStart: (_) => _drawerDragDistance = 0,
        onHorizontalDragUpdate: (details) =>
            _drawerDragDistance += details.primaryDelta ?? 0,
        onHorizontalDragEnd: (_) {
          final shouldOpen = _drawerDragDistance > _drawerOpenThreshold;
          _drawerDragDistance = 0;
          if (shouldOpen) _openChapterDrawer();
        },
        onHorizontalDragCancel: () => _drawerDragDistance = 0,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final readMode = context.selector((state) => state.readMode);

    final chapterIndex = context.selector((state) => state.chapterIndex);

    final state = context.selector((state) => state.handler.state);

    final showPageNumbers = context.stateSelector((p) => p.showPageNumbers);
    final dimPagesInDarkMode = context.stateSelector(
      (p) => p.dimPagesInDarkMode,
    );

    final prev = context.reader.prev;
    final next = context.reader.next;

    final chapters = context.selector((state) => state.chapters);

    final listWidget = NotificationListener<ScrollNotification>(
      onNotification: _onReaderScroll,
      child: readMode.isVertical
          ? const VerticalList()
          : const HorizontalList(),
    );

    final colors = context.miuixColors;
    final isDark = context.miuix.brightness == Brightness.dark;
    // 与迁移前 surfaceContainerLowest 的映射保持一致：浅色用 surface，
    // 深色用 background（Miuix 的 surface 在深色下是纯黑）。
    final background = isDark ? colors.background : colors.surface;

    return ReaderChapterDrawerScope(
      openDrawer: _openChapterDrawer,
      child: MiuixScaffold(
        containerColor: background,
        content: (_) => SizedBox.expand(
          child: Stack(
            children: [
              Positioned.fill(
                child: switch (state) {
                  Success() => ReaderKeyboardListener(
                    handlers: {
                      LogicalKeyboardKey.arrowLeft: prev,
                      LogicalKeyboardKey.arrowRight: next,
                      LogicalKeyboardKey.arrowUp: prev,
                      LogicalKeyboardKey.arrowDown: next,
                      LogicalKeyboardKey.pageUp: prev,
                      LogicalKeyboardKey.pageDown: next,
                      LogicalKeyboardKey.keyA: prev,
                      LogicalKeyboardKey.keyD: next,
                      LogicalKeyboardKey.audioVolumeUp: prev,
                      LogicalKeyboardKey.audioVolumeDown: next,
                    },
                    child: listWidget,
                  ),
                  Error(:final error) => ErrorPage(
                    errorMessage: error.toString(),
                    onRetry: context.reader.handler.refresh,
                    canPop: true,
                  ),
                  _ => const Center(child: MiuixCircularProgressIndicator()),
                },
              ),

              if (showPageNumbers) const ReaderPageNoTag(),

              if (state is Success && dimPagesInDarkMode && isDark)
                const Positioned.fill(
                  child: IgnorePointer(
                    child: ColoredBox(color: Color(0x66000000)),
                  ),
                ),

              const ReaderNextChapter(),

              // 章节列表边缘手势位于工具栏之下，避免遮挡菜单锁/按钮的点击。
              if (!_showChapterDrawer) _buildChapterDrawerEdge(context),

              const MenuLock(),

              const ReaderAppBar(),

              const ReaderBottom(),

              ReaderChapterDrawer(
                visible: _showChapterDrawer,
                chapters: chapters,
                chapterIndex: chapterIndex,
                onClose: _closeChapterDrawer,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
