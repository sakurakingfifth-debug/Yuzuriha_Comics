import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/comic_details/title_box.dart';
import 'package:material_ui/material_ui.dart' show SelectionArea;

class DescriptionBox extends StatelessWidget {
  const DescriptionBox({super.key, required this.description});

  final String? description;

  @override
  Widget build(BuildContext context) {
    return TitleBox(
      title: '简介',
      builder: (context) {
        return MiuixCard(
          cornerRadius: HkLayout.cardRadius,
          insideMargin: const EdgeInsets.all(16),
          child: SelectionArea(
            child: MiuixText(
              description ?? '暂无简介',
              style: context.miuixText.body2.copyWith(
                color: context.miuixColors.onSurfaceContainer,
                height: 1.6,
              ),
            ),
          ),
        );
      },
    );
  }
}
