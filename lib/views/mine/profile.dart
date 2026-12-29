import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';
import 'package:haka_comic/widgets/ui_image.dart';

/// Clean Miuix profile card shown at the top of the Mine page.
///
/// Replaces the old blurred wallpaper header with a single showcase-style
/// white card: 72dp avatar, name, level/exp, signature and an edit action.
class ProFile extends StatelessWidget {
  const ProFile({super.key, required this.user});

  final User user;

  Widget _buildAvatar() {
    final avatar = user.avatar;
    if (avatar == null) return const UiAvatar(source: null, size: 72);
    return ClipOval(
      child: UiImage(
        url: avatar.url,
        cacheKey: avatar.cacheKey,
        width: 72,
        height: 72,
        shape: .circle,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixCard(
      cornerRadius: 16,
      child: ClipRRect(
        borderRadius: BorderRadius.circular(16),
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 16, 6, 16),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _buildAvatar(),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    MiuixText(
                      user.name,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: text.title3.copyWith(fontWeight: FontWeight.w700),
                    ),
                    const SizedBox(height: 2),
                    MiuixText(
                      'Lv.${user.level}  Exp: ${user.exp}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: text.footnote1.copyWith(
                        color: colors.onSurfaceVariantSummary,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                    const SizedBox(height: 8),
                    MiuixText(
                      user.slogan,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: text.body2.copyWith(
                        color: colors.onSurfaceSecondary,
                        height: 1.35,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 2),
              Semantics(
                label: '编辑资料',
                button: true,
                child: MiuixIconButton(
                  onPressed: () => context.push('/personal_editor'),
                  child: MiuixIcon(
                    vector: AppIcons.edit,
                    size: 22,
                    tint: colors.onSurfaceVariantSummary,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
