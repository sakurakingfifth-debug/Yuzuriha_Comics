import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/comic_details/collect_action.dart';
import 'package:haka_comic/views/comic_details/liked_action.dart';
import 'package:haka_comic/views/comic_details/types.dart';
import 'package:haka_comic/views/download/background_downloader.dart';

class ComicActionBar extends StatelessWidget {
  const ComicActionBar({
    super.key,
    required this.comicId,
    required this.data,
    required this.readRecord,
    required this.onStartRead,
    required this.chapters,
  });

  final String comicId;
  final Comic data;
  final ComicReadRecord? readRecord;
  final ReadCallback onStartRead;
  final List<Chapter> chapters;

  @override
  Widget build(BuildContext context) {
    final record = readRecord;
    final compact = UiMode.m1(context);

    final actions = <Widget>[
      if (!compact) ...[
        _ActionButton(
          icon: MiuixIcons.os4.book,
          label: '从头开始',
          onPressed: () => onStartRead(),
        ),
        if (record != null)
          _ActionButton(
            icon: AppIcons.recent,
            label: '继续阅读',
            onPressed: () =>
                onStartRead(chapterId: record.chapterId, pageNo: record.pageNo),
          ),
      ],
      LikedAction(isLiked: data.isLiked, id: comicId),
      CollectAction(isFavorite: data.isFavourite, id: comicId),
      _ActionButton(
        icon: MiuixIcons.os4.messages,
        label: '${data.commentsCount}',
        onPressed: data.allowComment
            ? () {
                context.push('/comments/$comicId');
              }
            : null,
      ),
      _ActionButton(
        icon: AppIcons.download,
        label: '下载',
        onPressed: () {
          context.push(
            '/downloader',
            extra: {
              'chapters': chapters,
              'downloadComic': DownloadComic(
                id: comicId,
                title: data.title,
                cover: data.thumb.url,
                image: data.thumb,
              ),
            },
          );
        },
      ),
    ];

    if (compact) {
      return Row(
        spacing: 8,
        children: [for (final action in actions) Expanded(child: action)],
      );
    }

    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(spacing: 10, children: actions),
    );
  }
}

class _ActionButton extends StatelessWidget {
  const _ActionButton({
    required this.icon,
    required this.label,
    required this.onPressed,
  });

  final MiuixVectorIcon icon;
  final String label;
  final VoidCallback? onPressed;

  @override
  Widget build(BuildContext context) {
    return MiuixButton(
      onPressed: onPressed,
      minHeight: 52,
      cornerRadius: 16,
      insideMargin: const EdgeInsets.symmetric(horizontal: 8, vertical: 12),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          MiuixIcon(vector: icon, size: 19),
          const SizedBox(width: 5),
          Flexible(
            child: MiuixText(
              label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
