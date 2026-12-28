import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comments/comment_icon.dart';
import 'package:haka_comic/views/comments/comment_list_footer.dart';
import 'package:haka_comic/views/comments/thumb_up.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';
import 'package:material_ui/material_ui.dart' show Icons;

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

const kBottomBoxHeight = 40.0;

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

  /// 页面顶栏与系统栏占用的内边距，由 [MiuixScaffold] 的 content 回调传入。
  final EdgeInsets padding;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Column(
      children: [
        Padding(
          padding: EdgeInsets.only(top: padding.top),
          child: topBuilder?.call(context) ?? const SizedBox.shrink(),
        ),
        Expanded(
          child: ListView.separated(
            padding: EdgeInsets.only(
              bottom: onBottomBoxTap == null ? padding.bottom : 0,
            ),
            controller: scrollController,
            separatorBuilder: (context, index) => const SizedBox(height: 5),
            itemBuilder: (context, index) {
              if (index >= data.length) {
                return CommentListFooter(loading: loading);
              }

              final item = data[index];
              final time = getFormattedTime(item.createdAt);

              return Padding(
                padding: const EdgeInsets.symmetric(
                  vertical: 8,
                  horizontal: 15,
                ),
                child: Row(
                  spacing: 8,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Align(
                      alignment: Alignment.topCenter,
                      child: MiuixPressable(
                        onPressed: () => showCreator(context, item.user),
                        borderRadius: BorderRadius.circular(8),
                        child: UiAvatar(source: item.user.avatar, size: 40),
                      ),
                    ),
                    Expanded(
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        crossAxisAlignment: CrossAxisAlignment.start,
                        spacing: 5,
                        children: [
                          MiuixText(
                            item.user.name,
                            style: text.headline1.copyWith(
                              fontWeight: FontWeight.bold,
                              color: colors.onSurface,
                            ),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                          MiuixText(
                            time,
                            style: text.footnote1.copyWith(
                              color: colors.onSurfaceVariantSummary,
                            ),
                          ),
                          MiuixText(
                            item.content,
                            style: text.body1.copyWith(color: colors.onSurface),
                          ),
                          Row(
                            spacing: 8,
                            mainAxisAlignment: MainAxisAlignment.end,
                            children: [
                              ThumbUp(
                                isLiked: item.isLiked,
                                likesCount: item.likesCount,
                                id: item.id,
                              ),
                              if (onCommentIconTap != null)
                                CommentIcon(
                                  onTap: () => onCommentIconTap!.call(index),
                                  icon: Icon(
                                    Icons.comment_outlined,
                                    size: 16,
                                    color: colors.onSurfaceVariantSummary,
                                  ),
                                  count: item.commentsCount,
                                ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              );
            },
            itemCount: data.length + 1,
          ),
        ),
        if (onBottomBoxTap != null)
          Container(
            padding: EdgeInsets.fromLTRB(12, 8, 12, 8 + padding.bottom),
            decoration: BoxDecoration(
              color: colors.surface,
              border: Border(
                top: BorderSide(color: colors.dividerLine, width: 0.5),
              ),
            ),
            child: MiuixPressable(
              onPressed: onBottomBoxTap,
              borderRadius: BorderRadius.circular(99),
              child: Container(
                height: kBottomBoxHeight,
                padding: const EdgeInsets.symmetric(
                  horizontal: 14,
                  vertical: 8,
                ),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(99),
                  color: colors.surfaceContainerHighest,
                ),
                child: Row(
                  children: [
                    MiuixText(
                      '评论',
                      style: text.footnote1.copyWith(
                        color: colors.onSurfaceVariantSummary,
                      ),
                    ),
                    const Spacer(),
                    Icon(
                      Icons.send,
                      size: 16,
                      color: colors.onSurfaceVariantSummary,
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
