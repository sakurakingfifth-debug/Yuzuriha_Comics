import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

/// Floating glass navigation bar used by the mobile/tablet home shell.
/// Mirrors the showcase's `GlassNavigationBar` capsule.
class MiuixHomeNavigationBar extends StatelessWidget {
  const MiuixHomeNavigationBar({
    super.key,
    required this.selectedIndex,
    required this.onSelected,
    required this.backdrop,
  });

  final int selectedIndex;
  final ValueChanged<int> onSelected;
  final MiuixBackdrop? backdrop;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 4, 16, 10),
        child: Center(
          heightFactor: 1,
          child: ConstrainedBox(
            constraints: const BoxConstraints(
              maxWidth: HkLayout.glassNavMaxWidth,
            ),
            child: MiuixGlassNavigationBar(
              backdrop: backdrop,
              selectedIndex: selectedIndex,
              onSelect: onSelected,
              items: [
                MiuixGlassNavigationItem(
                  icon: MiuixIcon(vector: AppIcons.book, size: 27),
                  label: '漫画',
                ),
                MiuixGlassNavigationItem(
                  icon: MiuixIcon(vector: AppIcons.search, size: 26),
                  label: '搜索',
                ),
                MiuixGlassNavigationItem(
                  icon: MiuixIcon(vector: AppIcons.contacts, size: 27),
                  label: '我的',
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// Desktop/wide-screen navigation rail (the showcase uses the same split-pane
/// pattern with a collapsible Miuix rail beside the glass pages).
class MiuixHomeNavigationRail extends StatefulWidget {
  const MiuixHomeNavigationRail({
    super.key,
    required this.selectedIndex,
    required this.onSelected,
  });

  final int selectedIndex;
  final ValueChanged<int> onSelected;

  @override
  State<MiuixHomeNavigationRail> createState() =>
      _MiuixHomeNavigationRailState();
}

class _MiuixHomeNavigationRailState extends State<MiuixHomeNavigationRail> {
  final MiuixNavigationRailState _railState = MiuixNavigationRailState(
    initialValue: MiuixNavigationRailValue.expanded,
  );

  @override
  void dispose() {
    _railState.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final selected = widget.selectedIndex;
    return MiuixNavigationRail(
      state: _railState,
      expandedWidth: 210,
      header: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
        child: FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerLeft,
          child: MiuixText(
            'Yuzuriha  Comics',
            maxLines: 1,
            style: context.miuixText.title3.copyWith(
              color: colors.primary,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
      ),
      children: [
        MiuixNavigationRailItem(
          selected: selected == 0,
          onPressed: () => widget.onSelected(0),
          icon: MiuixIcon(vector: AppIcons.book, size: 24),
          label: '漫画',
        ),
        MiuixNavigationRailItem(
          selected: selected == 1,
          onPressed: () => widget.onSelected(1),
          icon: MiuixIcon(vector: AppIcons.search, size: 24),
          label: '搜索',
        ),
        MiuixNavigationRailItem(
          selected: selected == 2,
          onPressed: () => widget.onSelected(2),
          icon: MiuixIcon(vector: AppIcons.contacts, size: 24),
          label: '我的',
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
          child: MiuixHorizontalDivider(color: colors.dividerLine),
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/notifications'),
          icon: MiuixIcon(vector: AppIcons.notifications, size: 24),
          label: '通知',
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/rank'),
          icon: MiuixIcon(vector: AppIcons.favorites, size: 24),
          label: '排行',
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/downloads'),
          icon: MiuixIcon(vector: AppIcons.download, size: 24),
          label: '下载',
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/settings'),
          icon: MiuixIcon(vector: AppIcons.settings, size: 24),
          label: '设置',
        ),
      ],
    );
  }
}
