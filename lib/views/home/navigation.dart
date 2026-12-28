import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:material_ui/material_ui.dart' show Icon, IconData, Icons;

class AppNavigationBar extends StatefulWidget {
  const AppNavigationBar({
    super.key,
    required this.selectedIndex,
    required this.onDestinationSelected,
  });

  final int selectedIndex;
  final ValueChanged<int> onDestinationSelected;

  @override
  State<AppNavigationBar> createState() => _AppNavigationBarState();
}

class _AppNavigationBarState extends State<AppNavigationBar> {
  final MiuixNavigationRailState _railState = MiuixNavigationRailState(
    initialValue: MiuixNavigationRailValue.expanded,
  );

  @override
  void dispose() {
    _railState.dispose();
    super.dispose();
  }

  IconData _icon(bool selected, IconData active, IconData inactive) =>
      selected ? active : inactive;

  Widget _buildMobileNavigationBar() {
    final selectedIndex = widget.selectedIndex;
    return MiuixNavigationBar(
      showDivider: true,
      mode: MiuixNavigationBarDisplayMode.iconWithSelectedLabel,
      children: [
        MiuixNavigationBarItem(
          selected: selectedIndex == 0,
          onPressed: () => widget.onDestinationSelected(0),
          icon: Icon(
            _icon(selectedIndex == 0, Icons.category, Icons.category_outlined),
          ),
          label: '分类',
        ),
        MiuixNavigationBarItem(
          selected: selectedIndex == 1,
          onPressed: () => widget.onDestinationSelected(1),
          icon: Icon(
            _icon(selectedIndex == 1, Icons.person, Icons.person_outline),
          ),
          label: '我的',
        ),
      ],
    );
  }

  Widget _buildDesktopNavigationMenu(BuildContext context) {
    final colors = context.miuixColors;
    final selectedIndex = widget.selectedIndex;
    return MiuixNavigationRail(
      state: _railState,
      expandedWidth: 200,
      header: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 12),
        child: FittedBox(
          fit: BoxFit.scaleDown,
          child: Text(
            'HaKa Comic',
            maxLines: 1,
            style: TextStyle(
              color: colors.primary,
              fontSize: 20,
              fontWeight: FontWeight.bold,
            ),
          ),
        ),
      ),
      children: [
        MiuixNavigationRailItem(
          selected: selectedIndex == 0,
          onPressed: () => widget.onDestinationSelected(0),
          icon: Icon(
            _icon(selectedIndex == 0, Icons.category, Icons.category_outlined),
          ),
          label: '分类',
        ),
        MiuixNavigationRailItem(
          selected: selectedIndex == 1,
          onPressed: () => widget.onDestinationSelected(1),
          icon: Icon(
            _icon(selectedIndex == 1, Icons.person, Icons.person_outline),
          ),
          label: '我的',
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
          child: MiuixHorizontalDivider(color: colors.dividerLine),
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/search'),
          icon: const Icon(Icons.search),
          label: '搜索',
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/notifications'),
          icon: const Icon(Icons.notifications),
          label: '通知',
        ),
        MiuixNavigationRailItem(
          selected: false,
          onPressed: () => context.push('/settings'),
          icon: const Icon(Icons.settings),
          label: '设置',
        ),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    return UiMode.m1(context)
        ? _buildMobileNavigationBar()
        : _buildDesktopNavigationMenu(context);
  }
}

class AppHeaderBar extends StatelessWidget {
  const AppHeaderBar({super.key, required this.selectedIndex});

  final int selectedIndex;

  @override
  Widget build(BuildContext context) {
    final title = ['分类', '我的'][selectedIndex];
    final isCategory = selectedIndex == 0;
    return MiuixSmallTopAppBar(
      title: title,
      color: isCategory ? null : const Color(0x00000000),
      actions: [
        _HeaderAction(
          icon: Icons.search,
          label: '搜索',
          onPressed: () => context.push('/search'),
        ),
        _HeaderAction(
          icon: Icons.notifications,
          label: '通知',
          onPressed: () => context.push('/notifications'),
        ),
        _HeaderAction(
          icon: Icons.settings,
          label: '设置',
          onPressed: () => context.push('/settings'),
        ),
      ],
    );
  }
}

class _HeaderAction extends StatelessWidget {
  const _HeaderAction({
    required this.icon,
    required this.label,
    required this.onPressed,
  });

  final IconData icon;
  final String label;
  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      label: label,
      button: true,
      child: MiuixIconButton(onPressed: onPressed, child: Icon(icon, size: 22)),
    );
  }
}
