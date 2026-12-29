import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

/// Miuix-style empty placeholder.
///
/// The default rendering uses a thin Miuix vector glyph inside a soft rounded
/// tile instead of the old illustration, matching the v0.9.5 showcase. A
/// custom [imageUrl] still falls back to the legacy asset so existing callers
/// keep their behaviour and the public constructor stays compatible.
class Empty extends StatelessWidget {
  const Empty({
    super.key,
    this.width = double.infinity,
    this.height = 200,
    this.imageWidth = 120,
    this.imageUrl = 'assets/images/icon_empty.png',
  });

  final double height;
  final double width;
  final double imageWidth;
  final String imageUrl;

  static const _defaultImage = 'assets/images/icon_empty.png';

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final compact = height.isFinite && height < 170;
    final placeholderSize = compact ? 48.0 : imageWidth.clamp(56.0, 72.0);
    final illustration = imageUrl == _defaultImage
        ? Container(
            width: placeholderSize,
            height: placeholderSize,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              color: colors.surfaceContainerHigh,
              borderRadius: BorderRadius.circular(placeholderSize * 0.32),
            ),
            child: MiuixIcon(
              vector: AppIcons.folder,
              size: placeholderSize * 0.46,
              tint: colors.onSurfaceVariantSummary,
            ),
          )
        : Image.asset(imageUrl, width: imageWidth);
    return SizedBox(
      height: height,
      width: width,
      child: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          mainAxisSize: MainAxisSize.min,
          spacing: 12,
          children: [
            illustration,
            MiuixText(
              '没有数据哦~',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                color: colors.onSurfaceVariantSummary,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
