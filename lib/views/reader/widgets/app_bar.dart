import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/list_state_provider.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/state/read_mode.dart';
import 'package:haka_comic/views/reader/widgets/reader_controls.dart';
import 'package:haka_comic/views/reader/widgets/reader_settings.dart';
import 'package:haka_comic/widgets/deferred_blur.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:provider/provider.dart';

/// 顶部工具栏
///
/// 悬浮的圆角玻璃胶囊：返回、17sp w600 标题、设置与阅读模式动作。仍然由
/// [AnimatedPositioned] 跟随 `showToolbar` 滑入/滑出，保持原有的沉浸式自动隐藏。
class ReaderAppBar extends StatelessWidget {
  const ReaderAppBar({super.key});

  static const double _capsuleHeight = 48;
  static const double _topGap = 8;
  static const double _bottomGap = 6;

  void _openSettings(BuildContext cx) {
    showMiuixDialog<void>(
      context: cx,
      builder: (_) => MultiProvider(
        providers: [
          ChangeNotifierProvider.value(value: cx.reader),
          ChangeNotifierProvider.value(value: cx.stateReader),
        ],
        child: ClipRRect(
          borderRadius: BorderRadius.circular(28),
          child: const ReaderSettings(),
        ),
      ),
    );
  }

  Future<void> _selectReadMode(BuildContext context, ReadMode readMode) async {
    final selected = await showMiuixActionSheet<ReadMode>(
      context: context,
      title: '阅读模式',
      selected: readMode,
      options: [
        for (final mode in ReadMode.values)
          MiuixMenuOption(value: mode, label: mode.displayName),
      ],
    );
    if (selected == null || !context.mounted) return;
    context.reader.readMode = selected;
    context.reader.openOrCloseToolbar();
  }

  @override
  Widget build(BuildContext context) {
    final showToolbar = context.selector((p) => p.showToolbar);

    final readMode = context.selector((p) => p.readMode);

    final title = context.selector((p) => p.title);

    final isSmoothScroll = context.selector((p) => p.isSmoothScroll);

    final top = context.top;

    final colors = context.miuixColors;

    final capsuleTop = top + _topGap;
    final height = capsuleTop + _capsuleHeight + _bottomGap;

    return AnimatedPositioned(
      duration: const Duration(milliseconds: 250),
      curve: Curves.easeOutCubic,
      top: showToolbar ? 0 : -height,
      left: 0,
      right: 0,
      height: height,
      child: RepaintBoundary(
        child: Padding(
          padding: EdgeInsets.fromLTRB(12, capsuleTop, 12, _bottomGap),
          child: Center(
            heightFactor: 1,
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 720),
              child: DeferredBlur(
                active: showToolbar,
                borderRadius: BorderRadius.circular(24),
                child: DecoratedBox(
                  position: DecorationPosition.foreground,
                  decoration: BoxDecoration(
                    borderRadius: BorderRadius.circular(24),
                    border: Border.all(
                      color: colors.onSurface.withValues(alpha: 0.08),
                    ),
                  ),
                  child: MiuixSurface(
                    color: colors.surfaceContainer.withValues(alpha: 0.72),
                    contentColor: colors.onSurface,
                    cornerRadius: 24,
                    child: Padding(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 4,
                        vertical: 4,
                      ),
                      child: Row(
                        children: [
                          ReaderIconButton(
                            vector: ReaderIcons.back,
                            tooltip: '返回',
                            onPressed: () => context.pop(),
                          ),
                          const SizedBox(width: 2),
                          Expanded(
                            child: MiuixText(
                              title,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: context.miuixText.headline1.copyWith(
                                fontWeight: FontWeight.w500,
                                color: colors.onSurface,
                              ),
                            ),
                          ),
                          if (!isSmoothScroll) ...[
                            ReaderIconButton(
                              vector: ReaderIcons.tune,
                              tooltip: '设置',
                              onPressed: () => _openSettings(context),
                            ),
                            ReaderIconButton(
                              vector: ReaderIcons.book,
                              tooltip: '阅读模式',
                              onPressed: () =>
                                  _selectReadMode(context, readMode),
                            ),
                          ] else
                            const SizedBox(width: 8),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
