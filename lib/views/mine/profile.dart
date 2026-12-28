import 'dart:ui';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class ProFile extends StatelessWidget {
  const ProFile({super.key, required this.user});

  final User user;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return SizedBox(
      height: 200 + context.top,
      child: Stack(
        fit: StackFit.expand,
        children: [
          Positioned.fill(
            child: ClipRect(
              child: ImageFiltered(
                imageFilter: ImageFilter.blur(
                  sigmaX: 8,
                  sigmaY: 8,
                  tileMode: TileMode.mirror,
                ),
                child: ShaderMask(
                  shaderCallback: (Rect bounds) {
                    return LinearGradient(
                      begin: Alignment.bottomCenter,
                      end: Alignment.topCenter,
                      colors: [
                        const Color(0x00000000),
                        colors.surface,
                        colors.surface.withValues(alpha: 0.3),
                      ],
                      stops: [0.02, 0.5, 0.85],
                    ).createShader(bounds);
                  },
                  blendMode: BlendMode.dstIn,
                  child: user.avatar != null
                      ? UiImage(
                          url: user.avatar!.url,
                          cacheKey: user.avatar!.cacheKey,
                          fit: BoxFit.cover,
                        )
                      : Image.asset(
                          'assets/images/default_avatar.jpg',
                          fit: BoxFit.cover,
                        ),
                ),
              ),
            ),
          ),
          Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              SizedBox(height: context.top),
              UiAvatar(source: user.avatar, size: 80),
              Text(
                user.name,
                style: text.headline2.copyWith(fontWeight: FontWeight.w600),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
              Text(
                'Lv.${user.level}  Exp: ${user.exp}',
                style: text.footnote2.copyWith(
                  color: colors.onSurfaceVariantSummary,
                ),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
              const SizedBox(height: 8),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 30),
                child: Text(
                  user.slogan,
                  style: text.footnote2.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ),
            ],
          ),
          Positioned(
            right: 10,
            top: 10 + context.top,
            child: Semantics(
              label: '编辑资料',
              button: true,
              child: MiuixIconButton(
                onPressed: () => context.push('/personal_editor'),
                child: Icon(
                  Icons.drive_file_rename_outline,
                  size: 22,
                  color: colors.onSurfaceContainer,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
