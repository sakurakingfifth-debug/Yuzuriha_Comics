import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comments/comment_input.dart';
import 'package:haka_comic/views/comments/comment_list.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

class SubCommentsPage extends StatefulWidget {
  const SubCommentsPage({super.key, required this.comment});

  final Comment comment;

  @override
  State<SubCommentsPage> createState() => _SubCommentsPageState();
}

class _SubCommentsPageState extends State<SubCommentsPage>
    with RequestMixin, PaginationMixin {
  int _page = 1;
  late final handler = fetchSubComments.useRequest(
    defaultParams: SubCommentsPayload(id: widget.comment.id, page: _page),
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
    await handler.run(SubCommentsPayload(id: widget.comment.id, page: ++_page));
  }

  void _refresh() {
    _page = 1;
    handler.mutate(SubCommentsResponse.empty);
    handler.run(SubCommentsPayload(id: widget.comment.id, page: 1));
  }

  @override
  Widget build(BuildContext context) {
    return MiuixPageScaffold(
      title: '子评论',
      subtitle: widget.comment.user.name,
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
                      commentsCount: e.totalComments,
                    ),
                  )
                  .toList(),
              loading: handler.state.loading,
              onBottomBoxTap: _showCommentInput,
              topBuilder: _buildTop,
            ),
            Error(:final error) => MiuixStatusView(
              title: '加载失败',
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

  Widget _buildTop(BuildContext context) {
    final comment = widget.comment;
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Row(
          spacing: 10,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Align(
              alignment: Alignment.topCenter,
              child: MiuixPressable(
                onPressed: () => showCreator(context, comment.user),
                borderRadius: BorderRadius.circular(99),
                child: UiAvatar(size: 40, source: comment.user.avatar),
              ),
            ),
            Expanded(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                spacing: 6,
                children: [
                  MiuixText(
                    comment.user.name,
                    style: text.headline1.copyWith(fontWeight: FontWeight.w600),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  MiuixText(
                    getFormattedTime(comment.created_at),
                    style: text.footnote2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                  MiuixText(
                    comment.content,
                    style: text.body2.copyWith(
                      color: colors.onSurface,
                      height: 1.45,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _showCommentInput() {
    showMiuixBottomSheet<void>(
      context: context,
      builder: (sheetContext) => CommentInput(
        id: widget.comment.id,
        handler: sendReply.useRequest(
          manual: true,
          onSuccess: (data, _) {
            Log.i('Send reply success', 'reply');
            if (mounted) _refresh();
          },
          onError: (e, _) {
            Log.e('Send reply error', error: e);
            Toast.show(message: '回复失败');
          },
        ),
      ),
    );
  }
}
