import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

class ReadStatusBar extends StatelessWidget {
  const ReadStatusBar({super.key, required this.readRecord});

  final ComicReadRecord? readRecord;

  @override
  Widget build(BuildContext context) {
    if (readRecord == null) return const SizedBox.shrink();

    final colors = context.miuixColors;
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      child: Row(
        spacing: 10,
        children: [
          MiuixIcon(
            vector: MiuixIcons.os4.book,
            size: 20,
            tint: colors.primary,
          ),
          Expanded(
            child: MiuixText(
              '上次阅读到${readRecord!.chapterTitle} P${readRecord!.pageNo + 1}',
              style: context.miuixText.body2.copyWith(
                color: colors.onSurfaceContainer,
                fontWeight: FontWeight.w500,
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
