import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';

/// Blue-grey bold section heading in the showcase's `SmallTitle` rhythm
/// (16dp/8dp inside padding), with optional trailing actions.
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
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        if (actions.isEmpty)
          MiuixSectionTitle(title)
        else
          Row(
            children: [
              Expanded(
                child: MiuixSmallTitle(
                  title,
                  insideMargin: const EdgeInsets.fromLTRB(16, 8, 8, 8),
                ),
              ),
              ...actions,
              const SizedBox(width: 12),
            ],
          ),
        Builder(builder: builder),
      ],
    );
  }
}
