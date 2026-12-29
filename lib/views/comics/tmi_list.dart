import 'package:flutter/widgets.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/views/settings/browse_mode.dart';

class TMIList extends StatelessWidget {
  const TMIList({
    super.key,
    this.controller,
    this.itemCount,
    required this.itemBuilder,
    this.pageSelectorBuilder,
    this.footerBuilder,
    this.header,
    this.padding = EdgeInsets.zero,
    this.safeArea = true,
  });

  /// 滑动控制器
  final ScrollController? controller;

  final int? itemCount;

  final NullableIndexedWidgetBuilder itemBuilder;

  final Widget Function(BuildContext)? pageSelectorBuilder;

  final Widget Function(BuildContext)? footerBuilder;

  /// Optional box header rendered as the first sliver (search capsules etc.).
  final Widget? header;

  /// Scroll padding supplied by [MiuixPageScaffold] pages: top bar height plus
  /// the page's own insets. Ignored by legacy callers that keep [safeArea].
  final EdgeInsetsGeometry padding;

  /// Whether to wrap the scroll view in a [SafeArea]. Standalone callers that
  /// are not using [MiuixPageScaffold] (and the widget tests) keep `true`.
  final bool safeArea;

  /// 简洁模式？
  bool get isSimpleMode => AppConf().comicBlockMode == ComicBlockMode.simple;

  double get scale => AppConf().scale;

  @override
  Widget build(BuildContext context) {
    final scrollView = LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth;
        final gridDelegate = isSimpleMode
            ? SliverGridDelegateWithMaxCrossAxisExtent(
                maxCrossAxisExtent:
                    (width <= 600
                        ? 130
                        : width > 600 && width <= 950
                        ? 135
                        : 140) *
                    scale,
                mainAxisSpacing: 10,
                crossAxisSpacing: 10,
                childAspectRatio: 1 / 1.66,
              )
            : SliverGridDelegateWithMaxCrossAxisExtent(
                maxCrossAxisExtent: width <= 600
                    ? width
                    : width > 600 && width <= 950
                    ? width / 2
                    : width / 3,
                mainAxisSpacing: HkLayout.cardGap,
                crossAxisSpacing: HkLayout.cardGap,
                childAspectRatio: 2.2,
              );

        return CustomScrollView(
          controller: controller,
          slivers: [
            SliverPadding(
              padding: padding,
              sliver: SliverMainAxisGroup(
                slivers: [
                  if (header != null) SliverToBoxAdapter(child: header),
                  if (pageSelectorBuilder != null)
                    pageSelectorBuilder!(context),
                  SliverGrid.builder(
                    gridDelegate: gridDelegate,
                    itemBuilder: itemBuilder,
                    itemCount: itemCount,
                  ),
                  if (pageSelectorBuilder != null)
                    pageSelectorBuilder!(context),
                  if (footerBuilder != null) footerBuilder!(context),
                ],
              ),
            ),
          ],
        );
      },
    );
    if (!safeArea) return scrollView;
    return SafeArea(child: scrollView);
  }
}
