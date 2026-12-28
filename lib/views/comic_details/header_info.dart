import 'package:flutter/gestures.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comic_details/icon_text.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show Icons, SelectionArea;

class ComicHeaderInfo extends StatelessWidget {
  const ComicHeaderInfo({super.key, required this.data});

  final Comic data;

  @override
  Widget build(BuildContext context) {
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: 20,
      insideMargin: const EdgeInsets.all(14),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 12,
        children: [
          UiImage(
            borderRadius: BorderRadius.circular(14.0),
            shape: BoxShape.rectangle,
            url: data.thumb.url,
            cacheKey: data.thumb.cacheKey,
            height: 170,
            width: 115,
            cacheWidth: 115,
            filterQuality: FilterQuality.medium,
          ),
          Expanded(
            child: Column(
              spacing: 8,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SelectionArea(
                  child: MiuixText(
                    data.title,
                    style: text.title4.copyWith(fontWeight: FontWeight.w600),
                    maxLines: 4,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                if (data.author?.isNotEmpty == true)
                  _InfoRow(
                    onTap: () => context.push('/comics?a=${data.author}'),
                    data: data.author,
                    icon: Icons.person,
                  ),
                if (data.chineseTeam.isNotEmpty == true)
                  _InfoRow(
                    onTap: () => context.push('/comics?ct=${data.chineseTeam}'),
                    data: data.chineseTeam,
                    icon: Icons.translate,
                  ),
                Wrap(
                  spacing: 10,
                  runSpacing: 4,
                  children: [
                    IconText(
                      icon: const Icon(
                        Icons.favorite,
                        size: 16,
                        color: Color(0xFFFF5252),
                      ),
                      text: formatNumber(data.totalLikes),
                    ),
                    IconText(
                      icon: const Icon(
                        Icons.visibility,
                        size: 16,
                        color: Color(0xFFFFC107),
                      ),
                      text: formatNumber(data.totalViews),
                    ),
                    IconText(
                      icon: const Icon(
                        Icons.image,
                        size: 16,
                        color: Color(0xFF4CAF50),
                      ),
                      text: formatNumber(data.pagesCount),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _InfoRow extends StatefulWidget {
  const _InfoRow({required this.data, this.onTap, required this.icon});

  final String? data;
  final VoidCallback? onTap;
  final IconData icon;

  @override
  State<_InfoRow> createState() => _InfoRowState();
}

class _InfoRowState extends State<_InfoRow> {
  late final TapGestureRecognizer _tapRecognizer;

  @override
  void initState() {
    super.initState();
    _tapRecognizer = TapGestureRecognizer()..onTap = widget.onTap;
  }

  @override
  void didUpdateWidget(covariant _InfoRow oldWidget) {
    super.didUpdateWidget(oldWidget);
    _tapRecognizer.onTap = widget.onTap;
  }

  @override
  void dispose() {
    _tapRecognizer.dispose();
    super.dispose();
  }

  Future<void> _copyData() async {
    await Clipboard.setData(ClipboardData(text: widget.data ?? ''));
    Toast.show(message: '已复制');
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Text.rich(
      TextSpan(
        children: [
          WidgetSpan(
            alignment: PlaceholderAlignment.middle,
            child: Padding(
              padding: const EdgeInsets.only(right: 5),
              child: Icon(widget.icon, size: 15, color: colors.primary),
            ),
          ),
          TextSpan(text: widget.data ?? '', recognizer: _tapRecognizer),
          const WidgetSpan(child: SizedBox(width: 6)),
          WidgetSpan(
            alignment: PlaceholderAlignment.middle,
            child: GestureDetector(
              behavior: HitTestBehavior.opaque,
              onTap: _copyData,
              child: Icon(Icons.copy_rounded, size: 14, color: colors.primary),
            ),
          ),
        ],
      ),
      style: TextStyle(color: colors.primary, fontSize: 13),
      maxLines: 1,
      overflow: TextOverflow.ellipsis,
    );
  }
}
