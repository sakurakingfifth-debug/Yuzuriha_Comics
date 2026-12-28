import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/list_state_provider.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/state/read_mode.dart';
import 'package:haka_comic/views/reader/widgets/reader_settings.dart';
import 'package:haka_comic/views/reader/widgets/reader_tooltip.dart';
import 'package:haka_comic/widgets/deferred_blur.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:provider/provider.dart';

/// 顶部工具栏
class ReaderAppBar extends StatelessWidget {
  const ReaderAppBar({super.key});

  static const double _barHeight =
      MiuixTopAppBarDefaults.smallTopAppBarCenterHeight;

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

    return AnimatedPositioned(
      duration: const Duration(milliseconds: 250),
      top: showToolbar ? 0 : -(_barHeight + top),
      left: 0,
      right: 0,
      height: _barHeight + top,
      child: RepaintBoundary(
        child: DeferredBlur(
          active: showToolbar,
          child: MiuixSmallTopAppBar(
            title: title,
            color: colors.surfaceContainer.withValues(alpha: 0.66),
            titleColor: colors.onSurface,
            navigationIcon: ReaderTooltip(
              message: '返回',
              child: MiuixIconButton(
                onPressed: () => context.pop(),
                child: Icon(
                  (isIOS || isMacOS)
                      ? Icons.arrow_back_ios_new
                      : Icons.arrow_back,
                ),
              ),
            ),
            actions: isSmoothScroll
                ? null
                : [
                    ReaderTooltip(
                      message: '设置',
                      child: MiuixIconButton(
                        onPressed: () => _openSettings(context),
                        child: const Icon(Icons.tune),
                      ),
                    ),
                    ReaderTooltip(
                      message: '阅读模式',
                      child: MiuixIconButton(
                        onPressed: () => _selectReadMode(context, readMode),
                        child: const Icon(Icons.chrome_reader_mode_outlined),
                      ),
                    ),
                  ],
          ),
        ),
      ),
    );
  }
}
