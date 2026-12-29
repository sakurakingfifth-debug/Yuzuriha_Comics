import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/providers/user_provider.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comments/comment_list_footer.dart';
import 'package:haka_comic/views/comments/comment_icon.dart';
import 'package:haka_comic/views/comments/thumb_up.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

final MiuixVectorIcon _kMessageIcon = MiuixIcons.extended.byName('messages')!;

class Comments extends StatefulWidget {
  const Comments({super.key});

  @override
  State<Comments> createState() => _CommentsState();
}

class _CommentsState extends State<Comments>
    with RequestMixin, PaginationMixin {
  int page = 1;
  late final _handler = fetchPersonalComments.useRequest(
    defaultParams: page,
    onSuccess: (data, _) {
      Log.i('Fetch personal comments success', data.toString());
    },
    onError: (e, _) {
      Log.e('Fetch personal comments error', error: e);
    },
    reducer: (prev, current) {
      if (prev == null) return current;
      return current.copyWith.comments(
        docs: [...prev.comments.docs, ...current.comments.docs],
      );
    },
  );

  @override
  bool get pagination => false;

  @override
  Future<void> loadMore() async {
    final pages = _handler.state.data?.comments.pages ?? 1;
    if (page >= pages) return;
    await _handler.run(++page);
  }

  void _onRetry() {
    page = 1;
    _handler.mutate(PersonalCommentsResponse.empty);
    _handler.run(1);
  }

  @override
  Widget build(BuildContext context) {
    final user = context.userSelector((p) => p.userHandler.state.data!.user);
    final canPopRoot = Navigator.of(context, rootNavigator: true).canPop();
    return MiuixPageScaffold(
      title: '我的评论',
      automaticallyImplyLeading: false,
      // This page is pushed inside a side-sheet shell route; keep popping the
      // root navigator like the previous back button did.
      leadingOverride: canPopRoot
          ? MiuixGlassIconButton(
              onPressed: () =>
                  Navigator.of(context, rootNavigator: true).maybePop(),
              tooltip: '返回',
              semanticLabel: '返回',
              child: MiuixIcon(vector: AppIcons.back, size: 24),
            )
          : null,
      content: (context, padding) {
        final listPadding = EdgeInsets.fromLTRB(
          padding.left + HkLayout.pageHorizontal,
          padding.top + 8,
          padding.right + HkLayout.pageHorizontal,
          padding.bottom + 24,
        );
        final state = _handler.state;
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 840),
            child: switch (state) {
              RequestState(:final data) when data != null => _buildList(
                user,
                data.comments.docs,
                listPadding,
              ),
              Error(:final error) => ListView(
                padding: listPadding,
                children: [
                  SizedBox(
                    height: 300,
                    child: MiuixStatusView(
                      title: '加载失败',
                      message: error.toString(),
                      icon: AppIcons.reply,
                      actionLabel: '重新加载',
                      onAction: _onRetry,
                    ),
                  ),
                ],
              ),
              _ => ListView(
                padding: listPadding,
                children: const [
                  SizedBox(height: 300, child: MiuixLoadingView()),
                ],
              ),
            },
          ),
        );
      },
    );
  }

  Widget _buildList(
    User user,
    List<PersonalComment> comments,
    EdgeInsets listPadding,
  ) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    if (comments.isEmpty && !_handler.state.loading) {
      return ListView(
        padding: listPadding,
        children: [
          SizedBox(
            height: 300,
            child: MiuixStatusView(message: '还没有发表过评论', icon: AppIcons.reply),
          ),
        ],
      );
    }
    return ListView.separated(
      controller: scrollController,
      padding: listPadding,
      itemCount: comments.length + 1,
      separatorBuilder: (_, _) => const SizedBox(height: 10),
      itemBuilder: (_, index) {
        if (index >= comments.length) {
          return CommentListFooter(loading: _handler.state.loading);
        }

        final item = comments[index];
        final time = getFormattedTime(item.created_at);

        return MiuixCard(
          cornerRadius: 16,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(16),
            child: MiuixPressable(
              onPressed: () {
                if (item.comic == null) {
                  Toast.show(message: "暂不支持跳转游戏");
                  return;
                }
                context.push('/details/${item.comic!.id}');
              },
              borderRadius: BorderRadius.circular(16),
              child: Padding(
                padding: const EdgeInsets.all(14),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  spacing: 10,
                  children: [
                    UiAvatar(source: user.avatar, size: 44),
                    Expanded(
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        crossAxisAlignment: CrossAxisAlignment.start,
                        spacing: 6,
                        children: [
                          Row(
                            children: [
                              Expanded(
                                child: MiuixText(
                                  user.name,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: text.headline1.copyWith(
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 8),
                              MiuixText(
                                time,
                                style: text.footnote2.copyWith(
                                  color: colors.onSurfaceVariantSummary,
                                ),
                              ),
                            ],
                          ),
                          MiuixText(
                            item.content,
                            style: text.body1.copyWith(
                              color: colors.onSurfaceSecondary,
                              height: 1.35,
                            ),
                          ),
                          MiuixText(
                            '>> ${item.comic?.title ?? item.game?.title ?? ''}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: text.footnote1.copyWith(
                              color: colors.primary,
                              fontWeight: FontWeight.w500,
                            ),
                          ),
                          Row(
                            spacing: 8,
                            children: [
                              const Spacer(),
                              ThumbUp(
                                id: item.uid,
                                likesCount: item.likesCount,
                                isLiked: item.isLiked,
                              ),
                              CommentIcon(
                                onTap: () => context.push(
                                  '/personal_comments/sub_comments',
                                  extra: item.toComment(user),
                                ),
                                icon: MiuixIcon(
                                  vector: _kMessageIcon,
                                  size: 17,
                                  tint: colors.onSurfaceVariantSummary,
                                ),
                                count: item.totalComments ?? item.commentsCount,
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        );
      },
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler];
}
