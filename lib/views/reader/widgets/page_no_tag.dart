import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/reader/providers/reader_provider.dart';

/// 页码
class ReaderPageNoTag extends StatelessWidget {
  const ReaderPageNoTag({super.key});

  @override
  Widget build(BuildContext context) {
    final title = context.selector((p) => p.chapter.title);
    final pageNo = context.selector((p) => p.pageNo);
    final total = context.selector((p) => p.pageCount);

    return Positioned(
      left: context.left + 12,
      bottom: context.bottom + 12,
      width: context.width / 2,
      child: RepaintBoundary(
        child: Row(
          spacing: 5,
          children: [
            Flexible(child: _ShadowText(title)),
            _ShadowText('${pageNo + 1} / $total'),
          ],
        ),
      ),
    );
  }
}

/// 直接叠加在漫画上的描边文字：黑字 + 白描边，保证在任意明暗图片上都可读。
class _ShadowText extends StatelessWidget {
  const _ShadowText(this.text);

  final String text;

  static const _style = TextStyle(
    color: Color(0xFF000000),
    fontSize: 14,
    shadows: [
      // 添加8个方向的阴影（偏移1像素）
      Shadow(offset: Offset(-1, -1), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(1, -1), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(-1, 1), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(1, 1), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(-1, 0), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(1, 0), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(0, -1), color: Color(0xFFFFFFFF), blurRadius: 0),
      Shadow(offset: Offset(0, 1), color: Color(0xFFFFFFFF), blurRadius: 0),
    ],
  );

  @override
  Widget build(BuildContext context) {
    return MiuixText(
      text,
      maxLines: 1,
      overflow: TextOverflow.ellipsis,
      style: _style,
    );
  }
}
