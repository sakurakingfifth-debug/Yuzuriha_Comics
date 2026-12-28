import 'package:flutter/widgets.dart';
import 'package:haka_comic/utils/extension.dart';

class TitleBox extends StatelessWidget {
  const TitleBox({
    super.key,
    required this.title,
    required this.builder,
    this.actions = const [],
  });

  final String title;
  final WidgetBuilder builder;
  final List<Widget> actions;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Column(
      spacing: 8,
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Row(
          children: [
            Text(
              title,
              style: context.miuixText.title4.copyWith(
                color: colors.onSurface,
                fontWeight: FontWeight.w600,
              ),
            ),
            const Spacer(),
            ...actions,
          ],
        ),
        Builder(builder: builder),
      ],
    );
  }
}
