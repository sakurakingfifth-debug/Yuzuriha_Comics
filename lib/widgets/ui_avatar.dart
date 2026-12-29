import 'package:flutter/widgets.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/ui_image.dart';

class UiAvatar extends StatelessWidget {
  const UiAvatar({super.key, this.source, required this.size});

  final ImageDetail? source;
  final double size;

  @override
  Widget build(BuildContext context) {
    return source == null
        ? ClipOval(
            child: Container(
              width: size,
              height: size,
              padding: EdgeInsets.all(size * 0.11),
              alignment: Alignment.center,
              color: context.miuixColors.surfaceContainerHigh,
              child: Image.asset(
                'assets/images/user.png',
                width: size * 0.78,
                height: size * 0.78,
              ),
            ),
          )
        : UiImage(
            url: source!.url,
            cacheKey: source!.cacheKey,
            width: size,
            height: size,
            shape: .circle,
          );
  }
}
