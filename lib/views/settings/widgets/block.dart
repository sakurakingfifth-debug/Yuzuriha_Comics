import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

/// A Miuix grouped settings card with an optional small section title.
class Block extends StatelessWidget {
  const Block({
    super.key,
    required this.children,
    this.title,
    this.showDividers = true,
  });

  final List<Widget> children;
  final String? title;
  final bool showDividers;

  @override
  Widget build(BuildContext context) {
    final items = <Widget>[];
    for (var i = 0; i < children.length; i++) {
      if (showDividers && i > 0) {
        items.add(
          Padding(
            padding: const EdgeInsets.only(left: 16),
            child: MiuixHorizontalDivider(
              color: context.miuixColors.dividerLine,
            ),
          ),
        );
      }
      items.add(children[i]);
    }
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        if (title != null)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
            child: MiuixSmallTitle(title!, insideMargin: EdgeInsets.zero),
          ),
        MiuixCard(
          cornerRadius: 20,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: items,
            ),
          ),
        ),
      ],
    );
  }
}
