import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

/// A single choice shown in a Miuix action sheet / selection menu.
class MiuixMenuOption<T> {
  const MiuixMenuOption({
    required this.value,
    required this.label,
    this.summary,
    this.icon,
    this.vectorIcon,
    this.enabled = true,
  });

  final T value;
  final String label;
  final String? summary;

  /// Legacy Material icon data kept for source compatibility. Miuix callers
  /// should prefer [vectorIcon] so the menu uses thin Miuix glyphs.
  final IconData? icon;

  /// Miuix vector glyph shown before the label (takes precedence over [icon]).
  final MiuixVectorIcon? vectorIcon;
  final bool enabled;
}

Widget? _menuOptionStart<T>(
  MiuixMenuOption<T> option, {
  double size = 22,
  Color? color,
}) {
  final vector = option.vectorIcon;
  if (vector != null) {
    return MiuixIcon(vector: vector, size: size, tint: color);
  }
  final icon = option.icon;
  if (icon != null) {
    return Icon(icon, size: size, color: color);
  }
  return null;
}

/// Shows a Miuix-styled dialog using the root navigator overlay.
///
/// The [builder] receives the dialog route context. Pop with a result through
/// `Navigator.of(context).pop(result)` (or `context.pop(result)`).
Future<T?> showMiuixDialog<T>({
  required BuildContext context,
  required WidgetBuilder builder,
  bool barrierDismissible = true,
  double maxWidth = 440,
}) {
  final colors = context.miuixColors;
  return showGeneralDialog<T>(
    context: context,
    barrierDismissible: barrierDismissible,
    barrierLabel: '关闭对话框',
    barrierColor: colors.windowDimming,
    transitionDuration: const Duration(milliseconds: 220),
    pageBuilder: (dialogContext, animation, secondaryAnimation) {
      final keyboard = MediaQuery.viewInsetsOf(dialogContext).bottom;
      return SafeArea(
        child: AnimatedPadding(
          duration: const Duration(milliseconds: 120),
          curve: Curves.easeOut,
          padding: EdgeInsets.fromLTRB(24, 32, 24, 32 + keyboard),
          child: Center(
            child: ConstrainedBox(
              constraints: BoxConstraints(maxWidth: maxWidth),
              child: Builder(builder: builder),
            ),
          ),
        ),
      );
    },
    transitionBuilder: (context, animation, secondaryAnimation, child) {
      final curved = CurvedAnimation(
        parent: animation,
        curve: Curves.easeOutCubic,
        reverseCurve: Curves.easeInCubic,
      );
      return FadeTransition(
        opacity: curved,
        child: ScaleTransition(
          scale: Tween<double>(begin: 0.94, end: 1).animate(curved),
          child: child,
        ),
      );
    },
  );
}

/// Rounded Miuix dialog surface. Use it as the root of `showMiuixDialog`.
class MiuixDialogCard extends StatelessWidget {
  const MiuixDialogCard({
    super.key,
    this.title,
    this.message,
    this.content,
    this.actions,
    this.padding = const EdgeInsets.all(24),
  }) : assert(content == null || message == null);

  final String? title;
  final String? message;
  final Widget? content;
  final Widget? actions;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixSurface(
      color: colors.surfaceContainer,
      contentColor: colors.onSurfaceContainer,
      cornerRadius: 28,
      shadowElevation: 18,
      child: Padding(
        padding: padding,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            if (title != null)
              MiuixText(
                title!,
                textAlign: TextAlign.center,
                style: text.title3.copyWith(
                  color: colors.onSurfaceContainer,
                  fontWeight: FontWeight.w600,
                ),
              ),
            if (title != null && (message != null || content != null))
              const SizedBox(height: 12),
            if (message != null)
              MiuixText(
                message!,
                textAlign: TextAlign.center,
                style: text.body1.copyWith(
                  color: colors.onSurfaceVariantSummary,
                  height: 1.4,
                ),
              ),
            ?content,
            if (actions != null) ...[const SizedBox(height: 24), actions!],
          ],
        ),
      ),
    );
  }
}

/// Standard two-button Miuix confirmation dialog.
Future<bool> showMiuixConfirmDialog({
  required BuildContext context,
  required String title,
  String? message,
  String confirmText = '确定',
  String cancelText = '取消',
  bool destructive = false,
}) async {
  final result = await showMiuixDialog<bool>(
    context: context,
    builder: (dialogContext) {
      final colors = dialogContext.miuixColors;
      return MiuixDialogCard(
        title: title,
        message: message,
        actions: Row(
          children: [
            Expanded(
              child: MiuixTextButton(
                cancelText,
                onPressed: () => Navigator.of(dialogContext).pop(false),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: MiuixButton(
                onPressed: () => Navigator.of(dialogContext).pop(true),
                colors: destructive
                    ? MiuixButtonColors(
                        color: colors.error,
                        disabledColor: colors.disabledSecondaryVariant,
                        contentColor: colors.onError,
                        disabledContentColor: colors.disabledOnSecondaryVariant,
                      )
                    : MiuixButtonDefaults.buttonColorsPrimary(dialogContext),
                child: Text(confirmText),
              ),
            ),
          ],
        ),
      );
    },
  );
  return result ?? false;
}

/// Convenience one-button information dialog.
Future<void> showMiuixMessageDialog({
  required BuildContext context,
  required String title,
  String? message,
  Widget? content,
  String buttonText = '知道了',
}) async {
  await showMiuixDialog<void>(
    context: context,
    builder: (dialogContext) {
      return MiuixDialogCard(
        title: title,
        message: message,
        content: content,
        actions: MiuixButton(
          onPressed: () => Navigator.of(dialogContext).pop(),
          colors: MiuixButtonDefaults.buttonColorsPrimary(dialogContext),
          child: Text(buttonText),
        ),
      );
    },
  );
}

/// Generic Miuix bottom sheet with a drag handle, title and scroll-safe body.
Future<T?> showMiuixBottomSheet<T>({
  required BuildContext context,
  required WidgetBuilder builder,
  String? title,
  bool isDismissible = true,
  double maxWidth = 640,
}) {
  final colors = context.miuixColors;
  return showGeneralDialog<T>(
    context: context,
    barrierDismissible: isDismissible,
    barrierLabel: '关闭底部弹窗',
    barrierColor: colors.windowDimming,
    transitionDuration: const Duration(milliseconds: 260),
    pageBuilder: (sheetContext, animation, secondaryAnimation) {
      final keyboard = MediaQuery.viewInsetsOf(sheetContext).bottom;
      // Resolve theme tokens from the route context so an open sheet (notably
      // the theme-mode sheet) re-colours itself immediately when the user
      // switches between light and dark mode.
      final colors = sheetContext.miuixColors;
      final text = sheetContext.miuixText;
      return Align(
        alignment: Alignment.bottomCenter,
        child: Padding(
          padding: EdgeInsets.fromLTRB(
            8,
            32,
            8,
            keyboard > 0
                ? keyboard + 8
                : MediaQuery.paddingOf(sheetContext).bottom + 8,
          ),
          child: ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: maxWidth,
              maxHeight: MediaQuery.sizeOf(sheetContext).height * 0.88,
            ),
            child: MiuixSurface(
              color: colors.surfaceContainer,
              contentColor: colors.onSurfaceContainer,
              cornerRadius: 28,
              shadowElevation: 20,
              child: SafeArea(
                top: false,
                bottom: false,
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    const SizedBox(height: 8),
                    Center(
                      child: Container(
                        width: 36,
                        height: 4,
                        decoration: BoxDecoration(
                          color: colors.outline,
                          borderRadius: BorderRadius.circular(99),
                        ),
                      ),
                    ),
                    if (title != null)
                      Padding(
                        padding: const EdgeInsets.fromLTRB(24, 18, 24, 6),
                        child: MiuixText(
                          title,
                          textAlign: TextAlign.center,
                          style: text.title4.copyWith(
                            fontWeight: FontWeight.w600,
                            color: colors.onSurfaceContainer,
                          ),
                        ),
                      ),
                    Flexible(child: Builder(builder: builder)),
                  ],
                ),
              ),
            ),
          ),
        ),
      );
    },
    transitionBuilder: (context, animation, secondaryAnimation, child) {
      final curved = CurvedAnimation(
        parent: animation,
        curve: Curves.easeOutCubic,
        reverseCurve: Curves.easeInCubic,
      );
      return FadeTransition(
        opacity: curved,
        child: SlideTransition(
          position: Tween<Offset>(
            begin: const Offset(0, 0.18),
            end: Offset.zero,
          ).animate(curved),
          child: child,
        ),
      );
    },
  );
}

/// Action sheet with a list of Miuix choices and a separate cancel button.
Future<T?> showMiuixActionSheet<T>({
  required BuildContext context,
  required List<MiuixMenuOption<T>> options,
  T? selected,
  String? title,
  String cancelText = '取消',
}) {
  return showMiuixBottomSheet<T>(
    context: context,
    title: title,
    builder: (sheetContext) {
      return SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            MiuixCard(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  for (var i = 0; i < options.length; i++) ...[
                    MiuixBasicComponent(
                      title: options[i].label,
                      summary: options[i].summary,
                      enabled: options[i].enabled,
                      startAction: _menuOptionStart(options[i]),
                      endActions: [
                        if (selected == options[i].value)
                          MiuixIcon(
                            vector: AppIcons.check,
                            size: 20,
                            tint: sheetContext.miuixColors.primary,
                          ),
                      ],
                      insideMargin: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 12,
                      ),
                      onClick: options[i].enabled
                          ? () =>
                                Navigator.of(sheetContext).pop(options[i].value)
                          : null,
                    ),
                  ],
                ],
              ),
            ),
            const SizedBox(height: 10),
            MiuixButton(
              onPressed: () => Navigator.of(sheetContext).pop(),
              minWidth: double.infinity,
              insideMargin: const EdgeInsets.symmetric(vertical: 13),
              child: Text(cancelText),
            ),
          ],
        ),
      );
    },
  );
}

/// A Miuix-styled desktop context menu anchored at a global pointer position.
///
/// Replaces the third-party `flutter_context_menu` with a Miuix surface and
/// `MiuixBasicComponent` rows while keeping right-click interactions local to
/// the pointer. Tapping outside dismisses it.
Future<T?> showMiuixContextMenu<T>({
  required BuildContext context,
  required Offset globalPosition,
  required List<MiuixMenuOption<T>> options,
  double width = 220,
}) {
  final overlayBox =
      Overlay.of(context).context.findRenderObject() as RenderBox?;
  final screen = overlayBox?.size ?? MediaQuery.sizeOf(context);
  final padding = MediaQuery.paddingOf(context);
  final estimatedHeight = options.length * 46.0 + 12.0;
  final left = globalPosition.dx
      .clamp(padding.left + 8, screen.width - width - padding.right - 8)
      .toDouble();
  final top = globalPosition.dy
      .clamp(
        padding.top + 8,
        (screen.height - padding.bottom - estimatedHeight - 8).clamp(
          padding.top + 8,
          double.infinity,
        ),
      )
      .toDouble();
  return showGeneralDialog<T>(
    context: context,
    barrierDismissible: true,
    barrierLabel: '关闭菜单',
    barrierColor: const Color(0x00000000),
    transitionDuration: const Duration(milliseconds: 140),
    pageBuilder: (menuContext, animation, secondaryAnimation) {
      final colors = menuContext.miuixColors;
      return Stack(
        children: [
          Positioned(
            left: left,
            top: top,
            width: width,
            child: ConstrainedBox(
              constraints: BoxConstraints(
                maxHeight: screen.height - padding.top - padding.bottom - 16,
              ),
              child: MiuixSurface(
                color: colors.surfaceContainer,
                contentColor: colors.onSurfaceContainer,
                cornerRadius: 16,
                shadowElevation: 16,
                child: SingleChildScrollView(
                  padding: const EdgeInsets.symmetric(vertical: 6),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      for (var i = 0; i < options.length; i++) ...[
                        MiuixBasicComponent(
                          title: options[i].label,
                          summary: options[i].summary,
                          enabled: options[i].enabled,
                          startAction: _menuOptionStart(
                            options[i],
                            size: 20,
                            color: colors.onSurface,
                          ),
                          insideMargin: const EdgeInsets.symmetric(
                            horizontal: 14,
                            vertical: 10,
                          ),
                          onClick: options[i].enabled
                              ? () =>
                                    Navigator.of(menuContext)
                                        .pop(options[i].value)
                              : null,
                        ),
                      ],
                    ],
                  ),
                ),
              ),
            ),
          ),
        ],
      );
    },
    transitionBuilder: (context, animation, secondaryAnimation, child) {
      final curved = CurvedAnimation(
        parent: animation,
        curve: Curves.easeOutCubic,
        reverseCurve: Curves.easeInCubic,
      );
      return FadeTransition(
        opacity: curved,
        child: ScaleTransition(
          alignment: Alignment.topLeft,
          scale: Tween<double>(begin: 0.96, end: 1).animate(curved),
          child: child,
        ),
      );
    },
  );
}
