import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comments/comment_icon.dart';
import 'package:haka_comic/views/comments/comment_list_footer.dart';
import 'package:haka_comic/views/comments/thumb_up.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

class SourceItem {
  final String createdAt;

  final String content;

  final Creator user;

  final String id;

  final bool isLiked;

  final int likesCount;

  final int commentsCount;

  const SourceItem({
    required this.createdAt,
    required this.content,
    required this.user,
    required this.id,
    required this.isLiked,
    required this.likesCount,
    required this.commentsCount,
  });
}

const kBottomBoxHeight = 52.0;

class CommentList extends StatelessWidget {
  const CommentList({
    super.key,
    this.topBuilder,
    required this.scrollController,
    required this.data,
    required this.loading,
    this.onCommentIconTap,
    this.onBottomBoxTap,
    this.padding = EdgeInsets.zero,
  });

  final WidgetBuilder? topBuilder;

  final ScrollController scrollController;

  final List<SourceItem> data;

  final bool loading;

  final void Function(int)? onCommentIconTap;

  final VoidCallback? onBottomBoxTap;

  /// 页面顶栏与系统栏占用的内边距，由页面骨架的 content 回调传入。
  final EdgeInsets padding;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final hasTop = topBuilder != null;

    return Column(
      children: [
        if (hasTop)
          Padding(
            padding: EdgeInsets.fromLTRB(
              padding.left + HkLayout.pageHorizontal,
              padding.top + 8,
              padding.right + HkLayout.pageHorizontal,
              0,
            ),
            child: topBuilder!(context),
          ),
        Expanded(
          child: ListView.separated(
            padding: EdgeInsets.fromLTRB(
              padding.left + HkLayout.pageHorizontal,
              hasTop ? 12 : padding.top + 8,
              padding.right + HkLayout.pageHorizontal,
              onBottomBoxTap == null ? padding.bottom + 12 : 12,
            ),
            controller: scrollController,
            separatorBuilder: (context, index) => const SizedBox(height: 10),
            itemCount: data.length + 1,
            itemBuilder: (context, index) {
              if (index >= data.length) {
                return CommentListFooter(loading: loading);
              }

              final item = data[index];
              final time = getFormattedTime(item.createdAt);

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
                          onPressed: () => showCreator(context, item.user),
                          borderRadius: BorderRadius.circular(99),
                          child: UiAvatar(source: item.user.avatar, size: 40),
                        ),
                      ),
                      Expanded(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          crossAxisAlignment: CrossAxisAlignment.start,
                          spacing: 6,
                          children: [
                            Row(
                              spacing: 8,
                              children: [
                                Expanded(
                                  child: MiuixText(
                                    item.user.name,
                                    style: text.headline1.copyWith(
                                      fontWeight: FontWeight.w600,
                                    ),
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                  ),
                                ),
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
                              style: text.body2.copyWith(
                                color: colors.onSurface,
                                height: 1.45,
                              ),
                            ),
                            Row(
                              children: [
                                const Spacer(),
                                ThumbUp(
                                  isLiked: item.isLiked,
                                  likesCount: item.likesCount,
                                  id: item.id,
                                ),
                                if (onCommentIconTap != null) ...[
                                  const SizedBox(width: 4),
                                  CommentIcon(
                                    onTap: () => onCommentIconTap!.call(index),
                                    icon: MiuixIcon(
                                      vector: MiuixIcons.os4.messages,
                                      size: 17,
                                      tint: colors.onSurfaceVariantSummary,
                                    ),
                                    count: item.commentsCount,
                                  ),
                                ],
                              ],
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              );
            },
          ),
        ),
        if (onBottomBoxTap != null)
          Padding(
            padding: EdgeInsets.fromLTRB(
              padding.left + HkLayout.pageHorizontal,
              8,
              padding.right + HkLayout.pageHorizontal,
              padding.bottom + 8,
            ),
            child: MiuixPressable(
              onPressed: onBottomBoxTap,
              borderRadius: BorderRadius.circular(26),
              child: Container(
                height: kBottomBoxHeight,
                padding: const EdgeInsets.symmetric(horizontal: 20),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(26),
                  color: colors.surfaceContainerHigh,
                ),
                child: Row(
                  children: [
                    MiuixText(
                      '评论',
                      style: text.body1.copyWith(
                        color: colors.onSurfaceVariantSummary,
                      ),
                    ),
                    const Spacer(),
                    MiuixIcon(
                      vector: AppIcons.send,
                      size: 22,
                      tint: colors.onSurfaceVariantSummary,
                    ),
                  ],
                ),
              ),
            ),
          ),
      ],
    );
  }
}
