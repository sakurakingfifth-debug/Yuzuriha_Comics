import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/list_state_provider.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';
import 'package:haka_comic/views/reader/widgets/reader_controls.dart';
import 'package:haka_comic/views/settings/widgets/block.dart';

/// 阅读设置面板。
///
/// 采用 showcase 风格：纯色 Miuix surface 背景 + 17sp w600 顶栏标题、分组圆角
/// 卡片（无分隔线，蓝灰分组标题）、`MiuixSwitchPreference` / `MiuixSliderPreference`。
/// 所有选项、文案、持久化与副作用逻辑保持不变。
class ReaderSettings extends StatefulWidget {
  const ReaderSettings({super.key});

  @override
  State<ReaderSettings> createState() => _ReaderSettingsState();
}

class _ReaderSettingsState extends State<ReaderSettings> {
  final slipFactor = ValueNotifier(AppConf().slipFactor);
  final enableGesture = ValueNotifier(AppConf().enableGesture);
  final enablePageAnimation = ValueNotifier(AppConf().enablePageAnimation);
  final enableVolume = ValueNotifier(AppConf().enableVolume);
  final verticalCenterFraction = ValueNotifier(
    AppConf().verticalCenterFraction,
  );
  final horizontalCenterFraction = ValueNotifier(
    AppConf().horizontalCenterFraction,
  );
  final preloadImageCount = ValueNotifier(AppConf().preloadImageCount);

  @override
  void dispose() {
    slipFactor.dispose();
    enableGesture.dispose();
    enablePageAnimation.dispose();
    enableVolume.dispose();
    verticalCenterFraction.dispose();
    horizontalCenterFraction.dispose();
    preloadImageCount.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final showPageNumbers = context.stateSelector((p) => p.showPageNumbers);
    final dimPagesInDarkMode = context.stateSelector(
      (p) => p.dimPagesInDarkMode,
    );

    final widthRatio = context.stateSelector((p) => p.verticalListWidthRatio);

    final volumeController = context.reader.volumeController;
    final volumeUpAction = context.reader.volumeUpAction;
    final volumeDownAction = context.reader.volumeDownAction;

    final colors = context.miuixColors;
    final text = context.miuixText;

    return MiuixScaffold(
      containerColor: colors.surface,
      content: (padding) => Column(
        children: [
          SizedBox(height: padding.top),
          Padding(
            padding: const EdgeInsets.fromLTRB(8, 4, 8, 4),
            child: Row(
              children: [
                ReaderIconButton(
                  vector: ReaderIcons.back,
                  tooltip: '返回',
                  onPressed: () => Navigator.of(context).maybePop(),
                ),
                Expanded(
                  child: MiuixText(
                    '阅读设置',
                    textAlign: TextAlign.center,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: text.headline1.copyWith(
                      fontWeight: FontWeight.w500,
                      color: colors.onSurface,
                    ),
                  ),
                ),
                const SizedBox(width: 40),
              ],
            ),
          ),
          Expanded(
            child: ListView(
              padding: EdgeInsets.fromLTRB(12, 8, 12, padding.bottom + 24),
              children: [
                Block(
                  title: '显示',
                  children: [
                    MiuixSwitchPreference(
                      title: '显示页码',
                      value: showPageNumbers,
                      onChanged: (_) {
                        context.stateReader.toggleShowPageNumbers();
                      },
                    ),
                    MiuixSwitchPreference(
                      title: '深色模式下调暗漫画',
                      value: dimPagesInDarkMode,
                      onChanged: (value) =>
                          context.stateReader.dimPagesInDarkMode = value,
                    ),
                  ],
                ),
                const SizedBox(height: 20),
                Block(
                  title: '翻页',
                  children: [
                    ValueListenableBuilder<double>(
                      valueListenable: slipFactor,
                      builder: (context, value, child) {
                        return MiuixSliderPreference(
                          title: '滑动距离',
                          summary: '用于调整阅读时翻页的滑动距离。仅在“连续从上到下”阅读模式下生效。',
                          valueText: '$value * 屏高',
                          value: value * 10,
                          min: 3,
                          max: 10,
                          steps: 6,
                          onValueChange: (value) {
                            slipFactor.value = value / 10;
                            AppConf().slipFactor = value / 10;
                          },
                        );
                      },
                    ),
                    MiuixSliderPreference(
                      title: '漫画宽度',
                      summary:
                          '用于调整阅读时漫画的宽度，对于大屏阅读韩漫等类似漫画时可能有帮助。仅在“连续从上到下”阅读模式下生效。',
                      valueText: '$widthRatio * 屏宽',
                      value: widthRatio * 10,
                      min: 2,
                      max: 10,
                      steps: 7,
                      onValueChange: (double v) {
                        context.stateReader.verticalListWidthRatio = v / 10;
                      },
                    ),
                    ValueListenableBuilder<bool>(
                      valueListenable: enableGesture,
                      builder: (context, value, child) {
                        return MiuixSwitchPreference(
                          title: '点击翻页',
                          summary: '启用时，点击屏幕特定区域可以翻页。',
                          value: value,
                          onChanged: (value) {
                            AppConf().enableGesture = value;
                            enableGesture.value = value;
                          },
                        );
                      },
                    ),
                    ValueListenableBuilder<double>(
                      valueListenable: verticalCenterFraction,
                      builder: (context, value, child) {
                        return MiuixSliderPreference(
                          title: '条漫菜单呼出占比',
                          summary: '设置条漫模式下，屏幕中心有多少比例的区域可以呼出菜单，剩余区域用于翻页。当“点击翻页”启用时生效。',
                          valueText: '$value * 屏高',
                          value: value * 10,
                          min: 1,
                          max: 8,
                          steps: 6,
                          onValueChange: (value) {
                            verticalCenterFraction.value = value / 10;
                            AppConf().verticalCenterFraction = value / 10;
                          },
                        );
                      },
                    ),
                    ValueListenableBuilder<double>(
                      valueListenable: horizontalCenterFraction,
                      builder: (context, value, child) {
                        return MiuixSliderPreference(
                          title: '页漫菜单呼出占比',
                          summary: '效果与“条漫菜单呼出占比”相同，但用于横向阅读模式。',
                          valueText: '$value * 屏宽',
                          value: value * 10,
                          min: 1,
                          max: 8,
                          steps: 6,
                          onValueChange: (value) {
                            horizontalCenterFraction.value = value / 10;
                            AppConf().horizontalCenterFraction = value / 10;
                          },
                        );
                      },
                    ),
                    ValueListenableBuilder<bool>(
                      valueListenable: enablePageAnimation,
                      builder: (context, value, child) {
                        return MiuixSwitchPreference(
                          title: '翻页动画',
                          summary: '关闭后，点击翻页时不会有过渡动画。有助于改善墨水屏设备的阅读体验。',
                          value: value,
                          onChanged: (value) {
                            AppConf().enablePageAnimation = value;
                            enablePageAnimation.value = value;
                          },
                        );
                      },
                    ),
                  ],
                ),
                const SizedBox(height: 20),
                Block(
                  title: '其他',
                  children: [
                    ValueListenableBuilder<bool>(
                      valueListenable: enableVolume,
                      builder: (context, value, child) {
                        return MiuixSwitchPreference(
                          title: '音量键翻页',
                          summary: '启用时，可以使用音量键翻页。',
                          value: value,
                          onChanged: (value) {
                            AppConf().enableVolume = value;
                            enableVolume.value = value;
                            if (value) {
                              volumeController.startListening(
                                volumeUpAction: volumeUpAction,
                                volumeDownAction: volumeDownAction,
                              );
                            } else {
                              volumeController.stopListening();
                            }
                          },
                        );
                      },
                    ),
                    ValueListenableBuilder<int>(
                      valueListenable: preloadImageCount,
                      builder: (context, value, child) {
                        return MiuixSliderPreference(
                          title: '预加载图片数量',
                          summary: '网络较差时可以适当调大，但可能有一定性能负担。',
                          valueText: '$value张',
                          value: value.toDouble(),
                          min: 2,
                          max: 8,
                          steps: 5,
                          onValueChange: (value) {
                            final count = value.round();
                            preloadImageCount.value = count;
                            AppConf().preloadImageCount = count;
                            context.reader.preloadController.maxPreloadCount =
                                count;
                          },
                        );
                      },
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
