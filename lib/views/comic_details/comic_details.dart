import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/history_helper.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/network/comic_likes.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/router/aware_page_wrapper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/comic_details/chapters_list.dart';
import 'package:haka_comic/views/comic_details/comic_actions.dart';
import 'package:haka_comic/views/comic_details/creator.dart';
import 'package:haka_comic/views/comic_details/description_box.dart';
import 'package:haka_comic/views/comic_details/header_info.dart';
import 'package:haka_comic/views/comic_details/local_folders.dart';
import 'package:haka_comic/views/comic_details/read_buttons.dart';
import 'package:haka_comic/views/comic_details/read_status_bar.dart';
import 'package:haka_comic/views/comic_details/recommendation.dart';
import 'package:haka_comic/views/comic_details/tag_group.dart';
import 'package:haka_comic/views/comic_details/title_box.dart';
import 'package:haka_comic/views/reader/state/comic_state.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

class ComicDetails extends StatefulWidget {
  const ComicDetails({super.key, required this.id});

  final String id;

  @override
  State<ComicDetails> createState() => _ComicDetailsState();
}

class _ComicDetailsState extends State<ComicDetails> with RequestMixin {
  final _hisHelper = HistoryHelper();

  /// 漫画详情
  late final handler = fetchComicDetails.useRequest(
    defaultParams: widget.id,
    onSuccess: (data, _) {
      Log.i('Fetch comic details', data);
      _hisHelper.insert(data.comic);
      ComicLikes.set(data.comic.id, data.comic.totalLikes);
    },
    onError: (e, _) {
      Log.e('Fetch comic details error', error: e);
    },
  );

  /// 漫画章节
  late final chaptersHandler = fetchChapters.useRequest(
    defaultParams: widget.id,
    onSuccess: (data, _) {
      Log.i('Fetch chapters success', data);
      // 哔咔最新的排在最前面
      _chapters = data.reversed.toList();
    },
    onError: (e, _) {
      Log.e('Fetch chapters error', error: e);
    },
  );

  late final postTrackHandler = postReadTrack.useRequest(
    manual: true,
    onSuccess: (_, p) {
      Log.i('Post read track success', p);
    },
    onError: (e, _) {
      Log.e('Post read track error', error: e);
    },
  );

  late final _firstIdHandler = _hisHelper.getFirstId.useRequest(
    onSuccess: (id) {
      Log.i('Query first comic id success', id);
      if (id == null || id == widget.id) return;
      postTrackHandler.run(ReadTrackPayload(fromId: id, toId: widget.id));
    },
    onError: (e) {
      Log.e('Query first comic id error', error: e);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [
    handler,
    chaptersHandler,
    _firstIdHandler,
    postTrackHandler,
  ];

  final _helper = ReadRecordHelper();

  // 阅读记录
  final ValueNotifier<ComicReadRecord?> _readRecordNotifier = ValueNotifier(
    null,
  );

  List<Chapter> _chapters = [];

  Future<void> _updateReadRecord() async {
    _readRecordNotifier.value = await _helper.query(widget.id);
  }

  @override
  void initState() {
    super.initState();

    _updateReadRecord();

    _helper.addListener(_updateReadRecord);
  }

  @override
  void dispose() {
    _helper.removeListener(_updateReadRecord);
    _readRecordNotifier.dispose();

    super.dispose();
  }

  /// 进入阅读
  void _startRead({String? chapterId, int? pageNo}) {
    final data = handler.state.data!.comic;
    // 如果没有章节，直接返回
    if (_chapters.isEmpty) return;

    final chapter = _chapters.firstWhere(
      (element) => element.id == chapterId,
      orElse: () => _chapters.first,
    );
    context.push(
      '/reader',
      extra: ComicState(
        id: widget.id,
        title: data.title,
        chapters: _chapters,
        chapter: chapter,
        pageNo: pageNo ?? 0,
      ),
    );
  }

  Future<void> _showMoreMenu() async {
    final data = handler.state.data?.comic;
    final selected = await showMiuixActionSheet<String>(
      context: context,
      options: [
        const MiuixMenuOption(value: 'copy', label: '复制标题'),
        if (data != null)
          const MiuixMenuOption(value: 'favorites', label: '放入收藏夹'),
      ],
    );
    if (selected == null || !mounted) return;

    if (selected == 'copy') {
      await Clipboard.setData(ClipboardData(text: data?.title ?? ''));
      Toast.show(message: '已复制');
    } else if (selected == 'favorites' && data != null) {
      _showLocalFolders(data);
    }
  }

  void _showLocalFolders(Comic comic) {
    showMiuixBottomSheet<void>(
      context: context,
      builder: (sheetContext) =>
          SizedBox(height: 520, child: LocalFolders(comic: comic)),
    );
  }

  @override
  Widget build(BuildContext context) {
    final data = handler.state.data?.comic;

    return RouteAwarePageWrapper(
      builder: (context, completed) {
        return MiuixPageScaffold(
          title: '详情',
          subtitle: data?.title ?? '',
          actions: [
            MiuixTopBarAction(
              icon: AppIcons.more,
              tooltip: '更多',
              semanticLabel: '更多',
              onPressed: _showMoreMenu,
            ),
          ],
          content: (context, padding) {
            if (!completed) {
              return _loading(padding);
            }

            if (handler.state case Error(:final error)) {
              return _error(padding, error);
            }

            if (chaptersHandler.state case Error(:final error)) {
              return _error(padding, error);
            }

            return switch ((handler.state, chaptersHandler.state)) {
              (Success(:final data), Success(data: final chapters)) =>
                _buildContent(context, padding, data.comic, chapters),
              _ => _loading(padding),
            };
          },
        );
      },
    );
  }

  Widget _loading(EdgeInsets padding) {
    return Padding(
      padding: EdgeInsets.only(top: padding.top),
      child: const MiuixLoadingView(),
    );
  }

  Widget _error(EdgeInsets padding, Object error) {
    return Padding(
      padding: EdgeInsets.only(top: padding.top),
      child: MiuixStatusView(
        title: '加载失败',
        message: error.toString(),
        actionLabel: '重新加载',
        onAction: () {
          handler.refresh();
          chaptersHandler.refresh();
        },
      ),
    );
  }

  Widget _buildContent(
    BuildContext context,
    EdgeInsets padding,
    Comic comic,
    List<Chapter> chapters,
  ) {
    final hasTags = comic.categories.isNotEmpty || comic.tags.isNotEmpty;

    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 840),
        child: SingleChildScrollView(
          padding: EdgeInsets.fromLTRB(
            padding.left + HkLayout.pageHorizontal,
            padding.top + 8,
            padding.right + HkLayout.pageHorizontal,
            padding.bottom + 28,
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              ComicHeaderInfo(data: comic),
              const SizedBox(height: 12),
              ValueListenableBuilder(
                valueListenable: _readRecordNotifier,
                builder: (context, value, child) {
                  return ComicActionBar(
                    comicId: widget.id,
                    data: comic,
                    readRecord: value,
                    onStartRead: _startRead,
                    chapters: chapters,
                  );
                },
              ),
              if (UiMode.m1(context))
                Padding(
                  padding: const EdgeInsets.only(top: 12),
                  child: ValueListenableBuilder(
                    valueListenable: _readRecordNotifier,
                    builder: (context, value, child) {
                      return ComicReadButtons(
                        readRecord: value,
                        onStartRead: _startRead,
                      );
                    },
                  ),
                ),
              ValueListenableBuilder(
                valueListenable: _readRecordNotifier,
                builder: (context, value, child) {
                  if (value == null) return const SizedBox.shrink();
                  return Padding(
                    padding: const EdgeInsets.only(top: 12),
                    child: ReadStatusBar(readRecord: value),
                  );
                },
              ),
              if (hasTags) ...[
                const SizedBox(height: 12),
                MiuixCard(
                  cornerRadius: HkLayout.cardRadius,
                  insideMargin: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    spacing: 14,
                    children: [
                      if (comic.categories.isNotEmpty)
                        ComicTagGroup(data: comic, type: '分类'),
                      if (comic.tags.isNotEmpty)
                        ComicTagGroup(data: comic, type: '标签'),
                    ],
                  ),
                ),
              ],
              const SizedBox(height: 12),
              ComicCreator(creator: comic.creator, updatedAt: comic.updated_at),
              const SizedBox(height: 8),
              ChaptersList(chapters: chapters, startRead: _startRead),
              const SizedBox(height: 8),
              DescriptionBox(description: comic.description),
              const SizedBox(height: 8),
              TitleBox(
                title: '相关推荐',
                builder: (context) {
                  return Recommendation(id: widget.id);
                },
              ),
            ],
          ),
        ),
      ),
    );
  }
}
