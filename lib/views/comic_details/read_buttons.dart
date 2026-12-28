import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/read_record_helper.dart';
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
      return SizedBox(
        width: double.infinity,
        child: MiuixButton(
          onPressed: () => onStartRead(),
          colors: MiuixButtonDefaults.buttonColorsPrimary(context),
          minHeight: 44,
          insideMargin: const EdgeInsets.symmetric(
            horizontal: 20,
            vertical: 11,
          ),
          child: const Text('开始阅读'),
        ),
      );
    }

    return Row(
      spacing: 10,
      children: [
        Expanded(
          child: MiuixButton(
            onPressed: () => onStartRead(),
            minHeight: 44,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 11,
            ),
            child: const Text('从头开始'),
          ),
        ),
        Expanded(
          child: MiuixButton(
            onPressed: () =>
                onStartRead(chapterId: record.chapterId, pageNo: record.pageNo),
            colors: MiuixButtonDefaults.buttonColorsPrimary(context),
            minHeight: 44,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 11,
            ),
            child: const Text('继续阅读'),
          ),
        ),
      ],
    );
  }
}
