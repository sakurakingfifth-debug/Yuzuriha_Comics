import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/download_task_helper.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/download/background_downloader.dart';
import 'package:haka_comic/widgets/toast.dart';

class Downloader extends StatefulWidget {
  const Downloader({
    super.key,
    required this.chapters,
    required this.downloadComic,
  });

  final List<Chapter> chapters;
  final DownloadComic downloadComic;

  @override
  State<Downloader> createState() => _DownloaderState();
}

class _DownloaderState extends State<Downloader> {
  bool _submitted = false;

  /// 选中的章节
  List<Chapter> selectedChapters = [];

  /// 已下载的章节Id
  Set<String> downloadedChapterIds = {};

  Future<void> initDownloadedChapters() async {
    final downloadTaskHelper = DownloadTaskHelper();
    await downloadTaskHelper.initialize();
    final downloadChapters = await downloadTaskHelper.getDownloadChapters(
      widget.downloadComic.id,
    );
    if (!mounted) return;
    setState(() {
      downloadedChapterIds = downloadChapters
          .map((chapter) => chapter.id)
          .toSet();
    });
  }

  void startDownload(List<Chapter> chapters) {
    if (_submitted || chapters.isEmpty) return;
    _submitted = true;
    BackgroundDownloader.addTask(
      ComicDownloadTask(
        comic: widget.downloadComic,
        chapters: chapters
            .map(
              (chapter) => DownloadChapter(
                id: chapter.uid,
                title: chapter.title,
                order: chapter.order,
              ),
            )
            .toList(),
      ),
    );
    context.pop();
    Toast.show(message: "已添加到下载队列");
  }

  @override
  void initState() {
    super.initState();
    initDownloadedChapters();
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final canDownloadChapters = widget.chapters
        .where((chapter) => !downloadedChapterIds.contains(chapter.uid))
        .toList();

    return MiuixPageScaffold(
      title: '下载',
      subtitle: widget.downloadComic.title,
      bottomBar: ColoredBox(
        color: colors.surface,
        child: SafeArea(
          top: false,
          child: Padding(
            padding: const EdgeInsets.fromLTRB(
              HkLayout.pageHorizontal,
              8,
              HkLayout.pageHorizontal,
              12,
            ),
            child: Row(
              spacing: 12,
              children: [
                Expanded(
                  child: MiuixButton(
                    onPressed: canDownloadChapters.isNotEmpty
                        ? () {
                            startDownload(canDownloadChapters);
                          }
                        : null,
                    cornerRadius: 16,
                    minHeight: 52,
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 15,
                    ),
                    child: const Text('下载全部'),
                  ),
                ),
                Expanded(
                  child: MiuixPrimaryButton(
                    onPressed: selectedChapters.isNotEmpty
                        ? () {
                            startDownload(selectedChapters);
                          }
                        : null,
                    child: const Text('下载所选'),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
      content: (context, padding) => Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 840),
          child: ListView.separated(
            padding: EdgeInsets.fromLTRB(
              padding.left + HkLayout.pageHorizontal,
              padding.top + 8,
              padding.right + HkLayout.pageHorizontal,
              padding.bottom + 20,
            ),
            itemCount: widget.chapters.length,
            separatorBuilder: (context, index) => const SizedBox(height: 8),
            itemBuilder: (context, index) {
              final chapter = widget.chapters[index];
              final isDownloaded = downloadedChapterIds.contains(chapter.uid);
              final selected = selectedChapters.contains(chapter);
              return MiuixCard(
                cornerRadius: HkLayout.cardRadius,
                child: MiuixCheckboxPreference(
                  title: chapter.title,
                  value: selected || isDownloaded,
                  enabled: !isDownloaded,
                  checkboxLocation: MiuixCheckboxLocation.end,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 14,
                  ),
                  onChanged: isDownloaded
                      ? null
                      : (value) {
                          setState(() {
                            if (value) {
                              selectedChapters.add(chapter);
                            } else {
                              selectedChapters.remove(chapter);
                            }
                          });
                        },
                ),
              );
            },
          ),
        ),
      ),
    );
  }
}
