import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/widgets/reader_controls.dart';
import 'package:scrollable_positioned_list/scrollable_positioned_list.dart';

/// 让底部工具栏能够请求阅读器展开章节列表。
///
/// 原先依赖旧式侧边抽屉的打开方式已移除，改为由阅读器页面持有展开状态、
/// [ReaderChapterDrawer] 负责绘制。
class ReaderChapterDrawerScope extends InheritedWidget {
  const ReaderChapterDrawerScope({
    super.key,
    required this.openDrawer,
    required super.child,
  });

  final VoidCallback openDrawer;

  static void open(BuildContext context) {
    context
        .getInheritedWidgetOfExactType<ReaderChapterDrawerScope>()
        ?.openDrawer();
  }

  @override
  bool updateShouldNotify(ReaderChapterDrawerScope oldWidget) =>
      openDrawer != oldWidget.openDrawer;
}

/// 章节列表侧边面板，替代原来的侧边抽屉。
///
/// Showcase 风格的浮动圆角卡片：从左侧滑入，顶部是 17sp w600 标题与关闭按钮，
/// 当前章节用主色标示。保持原有行为：点击遮罩关闭、返回键/`context.pop()`
/// 先关闭面板（由 [Reader] 注册的 [LocalHistoryEntry] 完成）、点击章节切换并关闭。
class ReaderChapterDrawer extends StatelessWidget {
  const ReaderChapterDrawer({
    super.key,
    required this.visible,
    required this.chapters,
    required this.chapterIndex,
    required this.onClose,
  });

  static const double _panelWidth = 312;

  static const Duration _duration = Duration(milliseconds: 240);

  final bool visible;
  final List<Chapter> chapters;
  final int chapterIndex;
  final VoidCallback onClose;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Positioned.fill(
      child: IgnorePointer(
        ignoring: !visible,
        child: ExcludeSemantics(
          excluding: !visible,
          child: Stack(
            children: [
              Positioned.fill(
                child: AnimatedOpacity(
                  opacity: visible ? 1 : 0,
                  duration: _duration,
                  child: GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onTap: onClose,
                    child: ColoredBox(color: colors.windowDimming),
                  ),
                ),
              ),
              Align(
                alignment: Alignment.centerLeft,
                child: AnimatedSlide(
                  offset: visible ? Offset.zero : const Offset(-1, 0),
                  duration: _duration,
                  curve: Curves.easeOutCubic,
                  child: Padding(
                    padding: EdgeInsets.fromLTRB(
                      8,
                      context.top + 8,
                      0,
                      context.bottom + 8,
                    ),
                    child: SizedBox(
                      width: _panelWidth,
                      child: MiuixSurface(
                        color: colors.surfaceContainer,
                        contentColor: colors.onSurfaceContainer,
                        cornerRadius: 28,
                        shadowElevation: 20,
                        child: Column(
                          children: [
                            Padding(
                              padding: const EdgeInsets.fromLTRB(20, 12, 8, 4),
                              child: Row(
                                children: [
                                  Expanded(
                                    child: MiuixText(
                                      '章节列表',
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: text.headline1.copyWith(
                                        fontWeight: FontWeight.w500,
                                        color: colors.onSurfaceContainer,
                                      ),
                                    ),
                                  ),
                                  ReaderIconButton(
                                    vector: ReaderIcons.close,
                                    tooltip: '关闭',
                                    onPressed: onClose,
                                  ),
                                ],
                              ),
                            ),
                            Expanded(
                              child: ScrollablePositionedList.builder(
                                initialScrollIndex: chapterIndex,
                                itemCount: chapters.length,
                                itemBuilder: (context, index) {
                                  final chapter = chapters[index];
                                  final enabled = index != chapterIndex;
                                  return MiuixBasicComponent(
                                    title: chapter.title,
                                    enabled: enabled,
                                    titleColor: index == chapterIndex
                                        ? MiuixBasicComponentColors(
                                            color: colors.primary,
                                            disabledColor: colors.primary,
                                          )
                                        : null,
                                    insideMargin: const EdgeInsets.symmetric(
                                      horizontal: 20,
                                      vertical: 14,
                                    ),
                                    onClick: enabled
                                        ? () {
                                            context.pop();
                                            context.reader.go(chapter);
                                          }
                                        : null,
                                  );
                                },
                              ),
                            ),
                            const SizedBox(height: HkLayout.cardGap),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
