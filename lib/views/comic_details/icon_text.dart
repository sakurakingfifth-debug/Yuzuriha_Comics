import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

class IconText extends StatelessWidget {
  const IconText({
    super.key,
    required this.icon,
    required this.text,
    this.spacing = 4,
    this.color,
  });

  final MiuixVectorIcon icon;
  final String text;
  final double spacing;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final tint = color ?? context.miuixColors.onSurfaceVariantSummary;
    return Row(
      mainAxisSize: MainAxisSize.min,
      spacing: spacing,
      children: [
        MiuixIcon(vector: icon, size: 16, tint: tint),
        MiuixText(
          text,
          style: context.miuixText.footnote1.copyWith(
            color: tint,
            fontWeight: FontWeight.w500,
          ),
        ),
      ],
    );
  }
}
