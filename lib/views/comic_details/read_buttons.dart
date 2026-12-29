import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/views/comic_details/types.dart';

class ComicReadButtons extends StatelessWidget {
  const ComicReadButtons({
    super.key,
    required this.readRecord,
    required this.onStartRead,
  });

  final ComicReadRecord? readRecord;
  final ReadCallback onStartRead;

  @override
  Widget build(BuildContext context) {
    final record = readRecord;
    if (record == null) {
      return MiuixPrimaryButton(
        onPressed: () => onStartRead(),
        child: const Text('开始阅读'),
      );
    }

    return Row(
      spacing: 12,
      children: [
        Expanded(
          child: MiuixButton(
            onPressed: () => onStartRead(),
            cornerRadius: 16,
            minHeight: 52,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 15,
            ),
            child: const Text('从头开始'),
          ),
        ),
        Expanded(
          child: MiuixPrimaryButton(
            onPressed: () =>
                onStartRead(chapterId: record.chapterId, pageNo: record.pageNo),
            child: const Text('继续阅读'),
          ),
        ),
      ],
    );
  }
}
