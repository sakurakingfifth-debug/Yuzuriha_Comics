import 'package:flutter/foundation.dart' show clampDouble;
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/widgets/chapter_drawer.dart';
import 'package:haka_comic/views/reader/widgets/reader_tooltip.dart';
import 'package:haka_comic/widgets/deferred_blur.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:provider/provider.dart';

const kBottomBarHeight = 105.0;
const kBottomBarBottom = 15.0;

enum _SliderVisibility { hidden, visible }

/// 底部工具栏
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
    final shownBottom = isM1 ? 0.0 : kBottomBarBottom;
    final hiddenBottom = -(inset + kBottomBarHeight + shownBottom);
    final bar = DeferredBlur(
      active: showToolbar,
      borderRadius: isM1 ? BorderRadius.zero : BorderRadius.circular(32),
      child: SizedBox(
        width: isM1 ? null : 550,
        child: MiuixSurface(
          color: colors.surfaceContainer.withValues(alpha: 0.66),
          contentColor: colors.onSurfaceContainer,
          cornerRadius: isM1 ? 0 : 32,
          child: Padding(
            padding: isM1
                ? EdgeInsets.fromLTRB(12, 8, 12, inset)
                : const EdgeInsets.symmetric(horizontal: 35, vertical: 8),
            child: _buildContent(context),
          ),
        ),
      ),
    );
    return TweenAnimationBuilder<double>(
      tween: Tween(end: showToolbar ? shownBottom : hiddenBottom),
      duration: const Duration(milliseconds: 250),
      child: isM1 ? bar : RepaintBoundary(child: Center(child: bar)),
      builder: (context, bottom, child) => Positioned(
        bottom: bottom,
        left: 0,
        right: 0,
        height: kBottomBarHeight + (isM1 ? inset : 0),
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
            MiuixIconButton(
              onPressed: previousAction,
              backgroundColor: colors.secondaryContainer,
              child: Icon(
                Icons.skip_previous,
                color: previousAction == null
                    ? colors.disabledOnSurface
                    : colors.onSurface,
              ),
            ),
            Expanded(child: _slider(const PageSlider())),
            MiuixIconButton(
              onPressed: nextAction,
              backgroundColor: colors.secondaryContainer,
              child: Icon(
                Icons.skip_next,
                color: nextAction == null
                    ? colors.disabledOnSurface
                    : colors.onSurface,
              ),
            ),
          ],
        ),
        Expanded(
          child: Row(
            spacing: 5,
            children: [
              ReaderTooltip(
                message: '章节',
                child: MiuixIconButton(
                  onPressed: () {
                    ReaderChapterDrawerScope.open(context);
                    context.reader.openOrCloseToolbar();
                  },
                  child: const Icon(Icons.menu_outlined),
                ),
              ),
              ReaderTooltip(
                message: '定时翻页',
                child: MiuixIconButton(
                  onPressed: () {
                    context.reader.startPageTurn();
                    context.reader.openOrCloseToolbar();
                  },
                  child: const Icon(Icons.timer_outlined),
                ),
              ),
              if (context.selector((p) => p.readMode.isVertical))
                ReaderTooltip(
                  message: '平滑滚动',
                  child: MiuixIconButton(
                    onPressed: () {
                      context.reader.startSmoothScroll(this);
                      context.reader.openOrCloseToolbar();
                    },
                    child: const Icon(Icons.keyboard_double_arrow_down),
                  ),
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
    final text = context.miuixText;
    return Column(
      key: const ValueKey('page_turn_toolbar'),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            MiuixText('间隔', style: text.body2),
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
            MiuixText('$interval s', style: text.body2),
          ],
        ),
        Expanded(
          child: Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              MiuixTextButton(
                '关闭自动翻页',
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
    final text = context.miuixText;
    return Column(
      key: const ValueKey('smooth_scroll_toolbar'),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            MiuixText('速度', style: text.body2),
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
            MiuixText('${speed.toStringAsFixed(1)}px', style: text.body2),
          ],
        ),
        Expanded(
          child: Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              MiuixTextButton(
                '关闭平滑滚动',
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

class _ReadingPosition extends StatelessWidget {
  const _ReadingPosition();

  @override
  Widget build(BuildContext context) {
    final chapter = context.selector((p) => p.chapter.order);
    final page = context.selector((p) => p.pageNo) + 1;
    final colors = context.miuixColors;

    return Padding(
      padding: const EdgeInsets.only(right: 4),
      child: FittedBox(
        fit: BoxFit.scaleDown,
        alignment: Alignment.centerRight,
        child: Semantics(
          label: '第$chapter章，第$page页',
          excludeSemantics: true,
          child: MiuixSurface(
            color: colors.primary,
            contentColor: colors.onPrimary,
            cornerRadius: 99,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              child: MiuixText(
                'Ep.$chapter p.$page',
                style: context.miuixText.subtitle.copyWith(
                  fontWeight: FontWeight.bold,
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
