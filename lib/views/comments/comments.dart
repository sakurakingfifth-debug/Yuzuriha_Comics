import 'package:flutter/widgets.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comments/comment_input.dart';
import 'package:haka_comic/views/comments/comment_list.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

class CommentsPage extends StatefulWidget {
  const CommentsPage({super.key, required this.id});

  final String id;

  @override
  State<CommentsPage> createState() => _CommentsPageState();
}

class _CommentsPageState extends State<CommentsPage>
    with RequestMixin, PaginationMixin {
  int _page = 1;

  late final handler = fetchComicComments.useRequest(
    defaultParams: CommentsPayload(id: widget.id, page: _page),
    onSuccess: (data, _) {
      Log.i('Fetch comic comments success', data.toString());
    },
    onError: (e, _) {
      Log.e('Fetch comic comments error', error: e);
    },
    reducer: (prev, current) {
      if (prev == null) return current;
      return current.copyWith.comments(
        docs: [...prev.comments.docs, ...current.comments.docs],
      );
    },
  );

  @override
  List<RequestHandler> registerHandler() => [handler];

  @override
  bool get pagination => false;

  @override
  Future<void> loadMore() async {
    final pages = handler.state.data?.comments.pages ?? 1;
    if (_page >= pages) return;
    await handler.run(CommentsPayload(id: widget.id, page: ++_page));
  }

  void _refresh() {
    _page = 1;
    handler.mutate(CommentsResponse.empty);
    handler.run(CommentsPayload(id: widget.id, page: 1));
  }

  @override
  Widget build(BuildContext context) {
    final stateData = handler.state.data;
    final subtitle = stateData == null
        ? ''
        : '共 ${stateData.comments.total} 条评论';

    return MiuixPageScaffold(
      title: '评论',
      subtitle: subtitle,
      content: (context, padding) => Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 840),
          child: switch (handler.state) {
            RequestState(:final data) when data != null => CommentList(
              padding: padding,
              scrollController: scrollController,
              data: data.comments.docs
                  .map(
                    (e) => SourceItem(
                      createdAt: e.created_at,
                      content: e.content,
                      user: e.user,
                      id: e.uid,
                      isLiked: e.isLiked,
                      likesCount: e.likesCount,
                      commentsCount: e.totalComments ?? e.commentsCount,
                    ),
                  )
                  .toList(),
              loading: handler.state.loading,
              onBottomBoxTap: _showCommentInput,
              onCommentIconTap: (index) => context.push(
                '/comments/${widget.id}/sub_comments',
                extra: data.comments.docs[index],
              ),
            ),
            Error(:final error) => MiuixStatusView(
              title: '评论加载失败',
              message: error.toString(),
              actionLabel: '重新加载',
              onAction: _refresh,
            ),
            _ => const MiuixLoadingView(),
          },
        ),
      ),
    );
  }

  void _showCommentInput() {
    showMiuixBottomSheet<void>(
      context: context,
      builder: (sheetContext) => CommentInput(
        id: widget.id,
        handler: sendComment.useRequest(
          manual: true,
          onSuccess: (data, _) {
            Log.i('Send comment success', 'comment');
            if (mounted) _refresh();
          },
          onError: (e, _) {
            Log.e('Send comment error', error: e);
            Toast.show(message: '评论失败');
          },
        ),
      ),
    );
  }
}
