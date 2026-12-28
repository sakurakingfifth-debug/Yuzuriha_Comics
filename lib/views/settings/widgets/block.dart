import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

/// A grouped Miuix card in the style of the v0.9.5 showcase.
///
/// * 12dp outer page padding (provided by the page list) + 16dp card radius.
/// * Blue-grey bold section titles (`MiuixSmallTitle`) aligned to the page's
///   28dp title grid.
/// * Rows form one continuous white surface; the showcase does not draw
///   dividers inside preference groups, so dividers are opt-in.
class Block extends StatelessWidget {
  const Block({
    super.key,
    required this.children,
    this.title,
    this.showDividers = false,
    this.cornerRadius = 16,
  });

  final List<Widget> children;
  final String? title;
  final bool showDividers;
  final double cornerRadius;

  @override
  Widget build(BuildContext context) {
    final items = <Widget>[];
    for (var i = 0; i < children.length; i++) {
      if (showDividers && i > 0) {
        items.add(
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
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
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        if (title != null)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 6, 16, 8),
            child: MiuixSmallTitle(title!, insideMargin: EdgeInsets.zero),
          ),
        MiuixCard(
          cornerRadius: cornerRadius,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(cornerRadius),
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
