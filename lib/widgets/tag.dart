import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

enum TagSize { small, medium, large }

class Tag extends StatelessWidget {
  const Tag({
    super.key,
    required this.tag,
    this.size = TagSize.small,
    this.color,
    this.onPressed,
  });

  final String tag;
  final TagSize size;
  final Color? color;
  final Function()? onPressed;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final textStyle = switch (size) {
      TagSize.small => context.miuixText.footnote1,
      TagSize.medium => context.miuixText.body2,
      TagSize.large => context.miuixText.body1,
    };

    final padding = switch (size) {
      TagSize.small => const EdgeInsets.symmetric(horizontal: 5, vertical: 2),
      TagSize.medium => const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      TagSize.large => const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
    };

    final background = color ?? colors.tertiaryContainer;
    final foreground = color == null
        ? colors.onTertiaryContainer
        : colors.onSurface;
    final chip = Container(
      padding: padding,
      decoration: BoxDecoration(
        borderRadius: const BorderRadius.all(Radius.circular(10)),
        color: background,
      ),
      child: Text(
        tag,
        style: textStyle.copyWith(
          color: foreground,
          fontWeight: FontWeight.w500,
        ),
      ),
    );
    if (onPressed == null) return chip;
    return MiuixPressable(
      onPressed: onPressed,
      borderRadius: const BorderRadius.all(Radius.circular(10)),
      child: chip,
    );
  }
}
