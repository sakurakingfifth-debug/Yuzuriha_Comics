import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comic_details/title_box.dart';
import 'package:haka_comic/views/comic_details/types.dart';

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
          child: MiuixIcon(
            vector: AppIcons.sort,
            size: 20,
            tint: colors.onSurfaceVariantSummary,
            contentDescription: '切换章节排序',
          ),
        ),
      ],
      builder: (context) {
        if (widget.chapters.isEmpty) {
          return const SizedBox(height: 160, child: MiuixLoadingView());
        }

        return _buildChapterList(context);
      },
    );
  }

  Widget _buildChapterList(BuildContext context) {
    final chapters = expand ? sortedChapters : sortedChapters.take(40).toList();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        GridView.builder(
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          padding: EdgeInsets.zero,
          gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
            maxCrossAxisExtent: 220,
            mainAxisSpacing: 8,
            crossAxisSpacing: 8,
            childAspectRatio: 4.2,
          ),
          itemCount: chapters.length,
          itemBuilder: (context, index) {
            final chapter = chapters[index];
            return MiuixCard(
              cornerRadius: HkLayout.cardRadius,
              onPressed: () => widget.startRead(chapterId: chapter.id),
              feedbackType: MiuixPressFeedbackType.sink,
              insideMargin: const EdgeInsets.symmetric(horizontal: 10),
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
          const SizedBox(height: 10),
          SizedBox(
            width: double.infinity,
            child: MiuixButton(
              onPressed: () {
                setState(() {
                  expand = !expand;
                });
              },
              cornerRadius: 16,
              minHeight: 52,
              insideMargin: const EdgeInsets.symmetric(
                horizontal: 16,
                vertical: 15,
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  MiuixIcon(
                    vector: expand ? AppIcons.expandLess : AppIcons.expandMore,
                    size: 20,
                  ),
                  const SizedBox(width: 6),
                  Text(expand ? '收起' : '展开'),
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }
}
