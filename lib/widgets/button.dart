import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';

enum ButtonType { filled, text }

class Button extends StatefulWidget {
  final ButtonType type;

  final Widget child;

  final void Function()? onPressed;

  final bool isLoading;

  const Button({
    super.key,
    required this.type,
    required this.child,
    this.onPressed,
    this.isLoading = false,
  });

  const Button.filled({
    super.key,
    required this.child,
    this.onPressed,
    this.isLoading = false,
  }) : type = ButtonType.filled;

  const Button.text({
    super.key,
    required this.child,
    this.onPressed,
    this.isLoading = false,
  }) : type = ButtonType.text;

  @override
  State<Button> createState() => _ButtonState();
}

class _ButtonState extends State<Button> {
  Widget _loadingIndicator(BuildContext context, Color color) {
    final size = widget.type == ButtonType.filled ? 20.0 : 16.0;
    return SizedBox.square(
      dimension: size,
      child: MiuixCircularProgressIndicator(
        size: size,
        strokeWidth: 2,
        colors: MiuixProgressIndicatorColors(
          foregroundColor: color,
          disabledForegroundColor: color,
          backgroundColor: color.withValues(alpha: 0.18),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = MiuixTheme.of(context);
    final c = theme.colors;
    final enabled = widget.onPressed != null && !widget.isLoading;
    final isFilled = widget.type == ButtonType.filled;
    final colors = isFilled
        ? MiuixButtonDefaults.buttonColorsPrimary(context)
        : MiuixButtonColors(
            color: const Color(0x00000000),
            disabledColor: const Color(0x00000000),
            contentColor: c.primary,
            disabledContentColor: c.disabledOnSurface,
          );
    final contentColor = enabled
        ? colors.contentColor
        : colors.disabledContentColor;
    return MiuixButton(
      onPressed: enabled ? widget.onPressed : null,
      enabled: enabled,
      colors: colors,
      cornerRadius: 16,
      minHeight: isFilled ? 52 : 44,
      insideMargin: isFilled
          ? const EdgeInsets.symmetric(horizontal: 20, vertical: 15)
          : const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
      child: widget.isLoading
          ? _loadingIndicator(context, contentColor)
          : DefaultTextStyle.merge(
              style: TextStyle(
                fontSize: isFilled ? 17 : 15,
                fontWeight: FontWeight.w600,
                color: contentColor,
              ),
              child: widget.child,
            ),
    );
  }
}
