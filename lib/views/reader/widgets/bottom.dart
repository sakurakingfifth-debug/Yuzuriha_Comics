import 'package:flutter/foundation.dart' show clampDouble;
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/widgets/chapter_drawer.dart';
import 'package:haka_comic/views/reader/widgets/reader_controls.dart';
import 'package:haka_comic/views/reader/widgets/reader_tooltip.dart';
import 'package:haka_comic/widgets/deferred_blur.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:provider/provider.dart';

const kBottomBarHeight = 105.0;
const kBottomBarBottom = 15.0;

enum _SliderVisibility { hidden, visible }

/// 底部工具栏
///
/// 悬浮的圆角玻璃胶囊（桌面居中 550dp，移动端贴安全区上方）。第一行是上一章 /
/// 页码滑块 / 下一章，第二行是章节入口胶囊、定时翻页、平滑滚动与阅读进度胶囊。
/// 自动隐藏、滑块挂载时机与所有业务回调保持不变。
class ReaderBottom extends StatefulWidget {
  const ReaderBottom({super.key});

  @override
  State<ReaderBottom> createState() => _ReaderBottomState();
}

class _ReaderBottomState extends State<ReaderBottom>
    with TickerProviderStateMixin {
  @override
  Widget build(BuildContext context) {
    final inset = context.bottom;
    final isM1 = UiMode.m1(context);
    final showToolbar = context.selector((p) => p.showToolbar);
    final colors = context.miuixColors;
    // 悬浮胶囊：移动端浮在系统导航栏上方，桌面端保持居中浮动。
    final shownBottom = isM1 ? inset + 8.0 : kBottomBarBottom;
    final hiddenBottom = -(kBottomBarHeight + shownBottom);
    final bar = RepaintBoundary(
      child: Padding(
        padding: EdgeInsets.symmetric(horizontal: isM1 ? 12 : 0),
        child: Center(
          heightFactor: 1,
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 550),
            child: DeferredBlur(
              active: showToolbar,
              borderRadius: BorderRadius.circular(32),
              child: DecoratedBox(
                position: DecorationPosition.foreground,
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(32),
                  border: Border.all(
                    color: colors.onSurface.withValues(alpha: 0.08),
                  ),
                ),
                child: MiuixSurface(
                  color: colors.surfaceContainer.withValues(alpha: 0.72),
                  contentColor: colors.onSurfaceContainer,
                  cornerRadius: 32,
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(14, 8, 14, 8),
                    child: _buildContent(context),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
    return TweenAnimationBuilder<double>(
      tween: Tween(end: showToolbar ? shownBottom : hiddenBottom),
      duration: const Duration(milliseconds: 250),
      child: bar,
      builder: (context, bottom, child) => Positioned(
        bottom: bottom,
        left: 0,
        right: 0,
        height: kBottomBarHeight,
        // 只在工具栏完全展开时挂载滑块，避免工具栏收起后滑块仍被挂载、
        // 仍暴露在无障碍树中（以及避免不可见控件占用焦点/语义）。
        child: Provider<_SliderVisibility>.value(
          value: showToolbar && bottom == shownBottom
              ? _SliderVisibility.visible
              : _SliderVisibility.hidden,
          child: child!,
        ),
      ),
    );
  }

  Widget _slider(Widget child) => Consumer<_SliderVisibility>(
    builder: (_, visibility, slider) => visibility == _SliderVisibility.visible
        ? slider!
        : const SizedBox(height: MiuixSliderDefaults.minHeight),
    child: child,
  );

  Widget _buildContent(BuildContext context) {
    final isPageTurning = context.selector((p) => p.isPageTurning);
    return AnimatedSwitcher(
      duration: const Duration(milliseconds: 250),
      child: isPageTurning
          ? _buildPageTurnContent(context)
          : _buildCommonContent(context),
    );
  }

  Widget _buildCommonContent(BuildContext context) {
    final isFirstChapter = context.selector((p) => p.isFirstChapter);
    final isLastChapter = context.selector((p) => p.isLastChapter);
    final colors = context.miuixColors;

    final previousAction = isFirstChapter
        ? null
        : () {
            context.reader.goPrevious();
            context.reader.openOrCloseToolbar();
          };

    final nextAction = isLastChapter
        ? null
        : () {
            context.reader.goNext();
            context.reader.openOrCloseToolbar();
          };

    return Column(
      key: const ValueKey('common_toolbar'),
      children: [
        Row(
          children: [
            ReaderIconButton(
              vector: ReaderIcons.previous,
              iconSize: 20,
              tooltip: '上一章',
              onPressed: previousAction,
              backgroundColor: colors.secondaryContainer,
            ),
            Expanded(child: _slider(const PageSlider())),
            ReaderIconButton(
              vector: ReaderIcons.next,
              iconSize: 20,
              tooltip: '下一章',
              onPressed: nextAction,
              backgroundColor: colors.secondaryContainer,
            ),
          ],
        ),
        Expanded(
          child: Row(
            spacing: 4,
            children: [
              _ChapterEntry(
                onPressed: () {
                  ReaderChapterDrawerScope.open(context);
                  context.reader.openOrCloseToolbar();
                },
              ),
              ReaderIconButton(
                vector: ReaderIcons.timer,
                tooltip: '定时翻页',
                onPressed: () {
                  context.reader.startPageTurn();
                  context.reader.openOrCloseToolbar();
                },
              ),
              if (context.selector((p) => p.readMode.isVertical))
                ReaderIconButton(
                  // 保持原 Material 字形（测试按 Icons.keyboard_double_arrow_down 定位
                  // 进度胶囊与按钮的相对布局），由 MiuixIcon 以细线尺寸/主题色着色。
                  icon: Icons.keyboard_double_arrow_down,
                  tooltip: '平滑滚动',
                  onPressed: () {
                    context.reader.startSmoothScroll(this);
                    context.reader.openOrCloseToolbar();
                  },
                ),
              if (context.selector((p) => p.showToolbar))
                const Expanded(child: _ReadingPosition()),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildPageTurnContent(BuildContext context) {
    final isSmoothScroll = context.selector((p) => p.isSmoothScroll);
    return isSmoothScroll
        ? _buildSmoothScrollContent(context)
        : _buildTimerContent(context);
  }

  Widget _buildTimerContent(BuildContext context) {
    final interval = context.selector((p) => p.interval);
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Column(
      key: const ValueKey('page_turn_toolbar'),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            MiuixText(
              '间隔',
              style: text.footnote1.copyWith(
                color: colors.onSurfaceVariantSummary,
                fontWeight: FontWeight.w500,
              ),
            ),
            Expanded(
              child: _slider(
                MiuixSlider(
                  value: interval.toDouble(),
                  min: 2,
                  max: 60,
                  steps: 57,
                  onValueChanged: (v) =>
                      context.reader.updateInterval(v.round()),
                ),
              ),
            ),
            MiuixText(
              '$interval s',
              style: text.footnote1.copyWith(
                color: colors.primary,
                fontWeight: FontWeight.w500,
              ),
            ),
          ],
        ),
        Expanded(
          child: Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              MiuixTextButton(
                '关闭自动翻页',
                cornerRadius: 16,
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 9,
                ),
                onPressed: () {
                  context.reader.stopPageTurn();
                  context.reader.openOrCloseToolbar();
                },
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildSmoothScrollContent(BuildContext context) {
    final speed = context.selector((p) => p.scrollSpeed);
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Column(
      key: const ValueKey('smooth_scroll_toolbar'),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            MiuixText(
              '速度',
              style: text.footnote1.copyWith(
                color: colors.onSurfaceVariantSummary,
                fontWeight: FontWeight.w500,
              ),
            ),
            Expanded(
              child: _slider(
                MiuixSlider(
                  value: speed,
                  min: 0.5,
                  max: 10.0,
                  steps: 18,
                  onValueChanged: (v) => context.reader.updateScrollSpeed(v),
                ),
              ),
            ),
            MiuixText(
              '${speed.toStringAsFixed(1)}px',
              style: text.footnote1.copyWith(
                color: colors.primary,
                fontWeight: FontWeight.w500,
              ),
            ),
          ],
        ),
        Expanded(
          child: Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              MiuixTextButton(
                '关闭平滑滚动',
                cornerRadius: 16,
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 9,
                ),
                onPressed: () {
                  context.reader.stopPageTurn();
                  context.reader.openOrCloseToolbar();
                },
              ),
            ],
          ),
        ),
      ],
    );
  }
}

/// 底栏里的章节入口：柔蓝胶囊 + 章节列表图标，呼应示例的选中态。
class _ChapterEntry extends StatelessWidget {
  const _ChapterEntry({required this.onPressed});

  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return ReaderTooltip(
      message: '章节',
      child: MiuixPressable(
        onPressed: onPressed,
        borderRadius: BorderRadius.circular(18),
        semanticLabel: '章节',
        child: Container(
          height: 36,
          padding: const EdgeInsets.symmetric(horizontal: 12),
          decoration: BoxDecoration(
            color: colors.tertiaryContainer,
            borderRadius: BorderRadius.circular(18),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              MiuixIcon(
                vector: ReaderIcons.chapters,
                size: 18,
                tint: colors.onTertiaryContainer,
              ),
              const SizedBox(width: 6),
              MiuixText(
                '章节',
                style: context.miuixText.body2.copyWith(
                  color: colors.onTertiaryContainer,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ReadingPosition extends StatelessWidget {
  const _ReadingPosition();

  @override
  Widget build(BuildContext context) {
    final chapter = context.selector((p) => p.chapter.order);
    final page = context.selector((p) => p.pageNo) + 1;
    final colors = context.miuixColors;

    return Padding(
      padding: const EdgeInsets.only(right: 2),
      child: FittedBox(
        fit: BoxFit.scaleDown,
        alignment: Alignment.centerRight,
        child: Semantics(
          label: '第$chapter章，第$page页',
          excludeSemantics: true,
          child: MiuixSurface(
            color: colors.primary,
            contentColor: colors.onPrimary,
            cornerRadius: 18,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              child: MiuixText(
                'Ep.$chapter p.$page',
                style: context.miuixText.footnote1.copyWith(
                  fontWeight: FontWeight.w500,
                  color: colors.onPrimary,
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// Slider
class PageSlider extends StatelessWidget {
  const PageSlider({super.key});

  @override
  Widget build(BuildContext context) {
    final value = context.selector((p) => p.pageNo);

    final total = context.selector((p) => p.pageCount);

    if (total <= 1) return const SizedBox.shrink();
    return Focus(
      canRequestFocus: false,
      descendantsAreFocusable: false,
      child: MiuixSlider(
        value: clampDouble(value.toDouble(), 0, (total - 1).toDouble()),
        min: 0,
        max: (total - 1).toDouble(),
        steps: total - 2,
        onValueChanged: (value) =>
            context.reader.onSliderChanged(value.round()),
      ),
    );
  }
}
