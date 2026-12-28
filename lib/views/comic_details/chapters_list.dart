import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comic_details/title_box.dart';
import 'package:haka_comic/views/comic_details/types.dart';
import 'package:material_ui/material_ui.dart' show Icons;

class ChaptersList extends StatefulWidget {
  const ChaptersList({
    super.key,
    required this.chapters,
    required this.startRead,
  });

  final List<Chapter> chapters;

  final ReadCallback startRead;

  @override
  State<ChaptersList> createState() => _ChaptersListState();
}

class _ChaptersListState extends State<ChaptersList> {
  bool expand = false;
  bool isLatestToOldest = true;

  List<Chapter> get sortedChapters =>
      isLatestToOldest ? widget.chapters : widget.chapters.reversed.toList();

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return TitleBox(
      title: '目录',
      actions: [
        MiuixIconButton(
          onPressed: () {
            setState(() {
              isLatestToOldest = !isLatestToOldest;
            });
          },
          child: Icon(
            isLatestToOldest
                ? Icons.vertical_align_top
                : Icons.vertical_align_bottom,
            size: 22,
            color: colors.onSurface,
            semanticLabel: '切换章节排序',
          ),
        ),
      ],
      builder: (context) {
        if (widget.chapters.isEmpty) {
          return const SizedBox(
            height: 200,
            width: double.infinity,
            child: Center(
              child: MiuixCircularProgressIndicator(size: 26, strokeWidth: 3),
            ),
          );
        }

        return _buildChapterList(context);
      },
    );
  }

  Widget _buildChapterList(BuildContext context) {
    final chapters = expand ? sortedChapters : sortedChapters.take(40).toList();
    final buttonColors = MiuixButtonDefaults.buttonColors(context);

    return CustomScrollView(
      shrinkWrap: true,
      physics: const NeverScrollableScrollPhysics(),
      slivers: [
        SliverGrid.builder(
          gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
            maxCrossAxisExtent: 200,
            mainAxisSpacing: 6,
            crossAxisSpacing: 6,
            childAspectRatio: 4,
          ),
          itemCount: chapters.length,
          itemBuilder: (context, index) {
            final chapter = chapters[index];
            return MiuixCard(
              cornerRadius: 12,
              onPressed: () => widget.startRead(chapterId: chapter.id),
              feedbackType: MiuixPressFeedbackType.sink,
              insideMargin: const EdgeInsets.symmetric(horizontal: 8),
              child: Center(
                child: MiuixText(
                  chapter.title,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: context.miuixText.footnote1.copyWith(
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ),
            );
          },
        ),
        if (widget.chapters.length > 40) ...[
          const SliverToBoxAdapter(child: SizedBox(height: 10)),
          SliverToBoxAdapter(
            child: Center(
              child: MiuixButton(
                onPressed: () {
                  setState(() {
                    expand = !expand;
                  });
                },
                colors: buttonColors,
                minHeight: 36,
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 8,
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(
                      expand ? Icons.expand_less : Icons.expand_more,
                      size: 18,
                      color: buttonColors.contentColor,
                    ),
                    const SizedBox(width: 4),
                    Text(expand ? '收起' : '展开'),
                  ],
                ),
              ),
            ),
          ),
        ],
      ],
    );
  }
}
