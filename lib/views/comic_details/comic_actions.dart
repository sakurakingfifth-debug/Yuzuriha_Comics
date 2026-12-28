import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/comic_details/collect_action.dart';
import 'package:haka_comic/views/comic_details/liked_action.dart';
import 'package:haka_comic/views/comic_details/types.dart';
import 'package:haka_comic/views/download/background_downloader.dart';
import 'package:material_ui/material_ui.dart' show Icons;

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
    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(
        spacing: 10,
        children: [
          if (UiMode.notM1(context)) ...[
            _ActionButton(
              icon: Icons.menu_book,
              label: '从头开始',
              onPressed: () => onStartRead(),
            ),
            if (record != null)
              _ActionButton(
                icon: Icons.bookmark,
                label: '继续阅读',
                onPressed: () => onStartRead(
                  chapterId: record.chapterId,
                  pageNo: record.pageNo,
                ),
              ),
          ],
          LikedAction(isLiked: data.isLiked, id: comicId),
          CollectAction(isFavorite: data.isFavourite, id: comicId),
          _ActionButton(
            icon: Icons.comment,
            label: '${data.commentsCount}',
            onPressed: data.allowComment
                ? () {
                    context.push('/comments/$comicId');
                  }
                : null,
          ),
          _ActionButton(
            icon: Icons.download,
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
        ],
      ),
    );
  }
}

class _ActionButton extends StatelessWidget {
  const _ActionButton({
    required this.icon,
    required this.label,
    required this.onPressed,
  });

  final IconData icon;
  final String label;
  final VoidCallback? onPressed;

  @override
  Widget build(BuildContext context) {
    final colors = MiuixButtonDefaults.buttonColors(context);
    final foreground = onPressed == null
        ? colors.disabledContentColor
        : colors.contentColor;
    return MiuixButton(
      onPressed: onPressed,
      colors: colors,
      minHeight: 36,
      cornerRadius: 16,
      insideMargin: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 18, color: foreground),
          const SizedBox(width: 5),
          Text(
            label,
            style: context.miuixText.body2.copyWith(
              color: foreground,
              fontWeight: FontWeight.w500,
            ),
          ),
        ],
      ),
    );
  }
}
