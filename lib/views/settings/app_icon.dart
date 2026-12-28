import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:dynamic_app_icon_flutter_plus/dynamic_app_icon_flutter_plus.dart';

class AppIcon extends StatefulWidget {
  const AppIcon({super.key});

  @override
  State<AppIcon> createState() => _AppIconState();
}

class _AppIconState extends State<AppIcon> {
  static const _modernIconName = 'IconModern';

  String? _icon;

  @override
  void initState() {
    super.initState();
    if (isAndroid) {
      DynamicAppIconFlutterPlus.getAlternateIconName().then((currentIcon) {
        if (mounted) {
          setState(() => _icon = currentIcon);
        }
      });
    }
  }

  Future<void> _select(String? name) async {
    if (name == _icon) return;
    await DynamicAppIconFlutterPlus.setAlternateIconName(name);
    if (mounted) {
      setState(() => _icon = name);
    }
  }

  void _selectFromSheet(BuildContext sheetContext, String? name) {
    Navigator.of(sheetContext).pop();
    _select(name).wait();
  }

  @override
  Widget build(BuildContext context) {
    return MenuListTile.withAction(
      title: '应用图标',
      value: _icon == null ? '经典' : '现代',
      selection: true,
      onTap: () {
        showMiuixBottomSheet<void>(
          context: context,
          title: '选择应用图标',
          builder: (sheetContext) {
            final colors = sheetContext.miuixColors;
            return SingleChildScrollView(
              padding: const EdgeInsets.fromLTRB(24, 8, 24, 24),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  MiuixText(
                    '选择后将应用新的应用图标',
                    textAlign: TextAlign.center,
                    style: sheetContext.miuixText.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                  const SizedBox(height: 24),
                  Row(
                    spacing: 18,
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      _AppIconOption(
                        label: '经典',
                        asset: 'assets/icons/pc/linux_icon.png',
                        backgroundColor: const Color(0xFF2B2C30),
                        selected: _icon == null,
                        onTap: () => _selectFromSheet(sheetContext, null),
                      ),
                      _AppIconOption(
                        label: '现代',
                        asset: 'assets/images/foreground.png',
                        backgroundColor: const Color(0xFFFFE9F2),
                        selected: _icon == _modernIconName,
                        onTap: () =>
                            _selectFromSheet(sheetContext, _modernIconName),
                      ),
                    ],
                  ),
                ],
              ),
            );
          },
        );
      },
    );
  }
}

class _AppIconOption extends StatelessWidget {
  const _AppIconOption({
    required this.label,
    required this.asset,
    required this.backgroundColor,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final String asset;
  final Color backgroundColor;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;

    return Semantics(
      button: true,
      selected: selected,
      label: label,
      child: MiuixPressable(
        onPressed: onTap,
        borderRadius: BorderRadius.circular(16),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          curve: Curves.easeOut,
          width: 112,
          padding: const EdgeInsets.fromLTRB(10, 10, 10, 12),
          decoration: BoxDecoration(
            color: selected
                ? colors.primary.withValues(alpha: 0.08)
                : colors.surfaceContainerHigh,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: selected
                  ? colors.primary
                  : colors.outline.withValues(alpha: 0.7),
              width: selected ? 2 : 1,
            ),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Stack(
                clipBehavior: Clip.none,
                children: [
                  Container(
                    width: 72,
                    height: 72,
                    decoration: BoxDecoration(
                      color: backgroundColor,
                      borderRadius: BorderRadius.circular(16),
                      boxShadow: [
                        BoxShadow(
                          color: const Color(0xFF000000)
                              .withValues(alpha: 0.08),
                          blurRadius: 12,
                          offset: const Offset(0, 6),
                        ),
                      ],
                    ),
                    clipBehavior: Clip.antiAlias,
                    child: Image.asset(
                      asset,
                      width: 72,
                      height: 72,
                      fit: BoxFit.cover,
                    ),
                  ),
                  if (selected)
                    Positioned(
                      right: -5,
                      bottom: -5,
                      child: Container(
                        width: 22,
                        height: 22,
                        alignment: Alignment.center,
                        decoration: BoxDecoration(
                          color: colors.primary,
                          shape: BoxShape.circle,
                          border: Border.all(
                            color: colors.surfaceContainer,
                            width: 2,
                          ),
                        ),
                        child: MiuixIcon(
                          vector: AppIcons.check,
                          size: 14,
                          tint: colors.onPrimary,
                        ),
                      ),
                    ),
                ],
              ),
              const SizedBox(height: 10),
              MiuixText(
                label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: context.miuixText.body2.copyWith(
                  color: selected ? colors.primary : colors.onSurface,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
