import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

class ComicCreator extends StatelessWidget {
  const ComicCreator({
    super.key,
    required this.creator,
    required this.updatedAt,
  });

  final Creator? creator;

  final String? updatedAt;

  @override
  Widget build(BuildContext context) {
    final String time = updatedAt == null
        ? ''
        : DateTime.parse(updatedAt!).toString().split(' ')[0];
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: 16,
      feedbackType: MiuixPressFeedbackType.sink,
      onPressed: () => showCreator(context, creator),
      insideMargin: const EdgeInsets.symmetric(vertical: 10, horizontal: 12),
      child: Row(
        spacing: 10,
        children: [
          UiAvatar(source: creator?.avatar, size: 40),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              spacing: 4,
              children: [
                MiuixText(
                  creator?.name ?? '',
                  style: text.headline2.copyWith(fontWeight: FontWeight.w600),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
                MiuixText(
                  time,
                  style: text.footnote1.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
