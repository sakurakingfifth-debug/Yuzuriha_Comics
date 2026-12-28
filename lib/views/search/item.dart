import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

class Item extends StatelessWidget {
  const Item({super.key, required this.title, this.onTap, this.color});

  final String title;
  final VoidCallback? onTap;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(10),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        decoration: BoxDecoration(
          color: color ?? colors.surfaceContainerHigh,
          borderRadius: BorderRadius.circular(10),
        ),
        child: MiuixText(
          title,
          style: context.miuixText.body2.copyWith(color: colors.onSurface),
        ),
      ),
    );
  }
}
