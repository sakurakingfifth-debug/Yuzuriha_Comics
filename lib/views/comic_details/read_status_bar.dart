import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:material_ui/material_ui.dart' show Icons;

class ReadStatusBar extends StatelessWidget {
  const ReadStatusBar({super.key, required this.readRecord});

  final ComicReadRecord? readRecord;

  @override
  Widget build(BuildContext context) {
    if (readRecord == null) return const SizedBox.shrink();

    final colors = context.miuixColors;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      decoration: BoxDecoration(
        borderRadius: const BorderRadius.all(Radius.circular(12)),
        color: colors.tertiaryContainer,
      ),
      child: Row(
        spacing: 8,
        children: [
          Icon(Icons.bookmark, color: colors.onTertiaryContainer, size: 18),
          Expanded(
            child: MiuixText(
              '上次阅读到${readRecord!.chapterTitle} P${readRecord!.pageNo + 1}',
              style: context.miuixText.footnote1.copyWith(
                color: colors.onTertiaryContainer,
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
      ),
    );
  }
}
