import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';

/// 页码标签：左下角的半透明圆角胶囊，章节标题为灰色、页码为主色（亮蓝）。
class ReaderPageNoTag extends StatelessWidget {
  const ReaderPageNoTag({super.key});

  @override
  Widget build(BuildContext context) {
    final title = context.selector((p) => p.chapter.title);
    final pageNo = context.selector((p) => p.pageNo);
    final total = context.selector((p) => p.pageCount);
    final colors = context.miuixColors;
    final text = context.miuixText;

    return Positioned(
      left: context.left + 12,
      bottom: context.bottom + 12,
      child: RepaintBoundary(
        child: ConstrainedBox(
          constraints: BoxConstraints(maxWidth: context.width / 2),
          child: MiuixSurface(
            color: colors.surfaceContainer.withValues(alpha: 0.78),
            contentColor: colors.onSurfaceContainer,
            cornerRadius: 14,
            shadowElevation: 8,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Flexible(
                    child: MiuixText(
                      title,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: text.footnote1.copyWith(
                        color: colors.onSurfaceVariantSummary,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  MiuixText(
                    '${pageNo + 1} / $total',
                    style: text.footnote1.copyWith(
                      color: colors.primary,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
