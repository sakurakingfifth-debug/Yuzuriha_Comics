import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/local_favorites_helper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/toast.dart';

class SortFolders extends StatefulWidget {
  const SortFolders({super.key, required this.folders});

  final List<LocalFolder> folders;

  @override
  State<SortFolders> createState() => _SortFoldersState();
}

class _SortFoldersState extends State<SortFolders> {
  late final _helper = LocalFavoritesHelper();
  late final List<LocalFolder> _folders;

  bool _dirty = false;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _folders = List.of(widget.folders);
  }

  void _onReorder(int oldIndex, int newIndex) {
    if (_saving) return;
    setState(() {
      final item = _folders.removeAt(oldIndex);
      _folders.insert(newIndex, item);
      _dirty = true;
    });
  }

  Future<void> _save() async {
    if (_saving) return;
    if (!_dirty) {
      Navigator.of(context).pop(false);
      return;
    }

    setState(() => _saving = true);
    try {
      await _helper.updateFolderOrder(_folders.map((e) => e.id).toList());
      if (!mounted) return;
      Toast.show(message: '保存成功');
      Navigator.of(context).pop(true);
    } catch (_) {
      if (!mounted) return;
      Toast.show(message: '保存失败');
      setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (_folders.isEmpty)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 32),
            child: MiuixText(
              '没有可排序的收藏夹',
              style: text.body1.copyWith(color: colors.onSurfaceVariantSummary),
            ),
          )
        else
          Flexible(
            child: ReorderableList(
              shrinkWrap: true,
              primary: false,
              physics: const ClampingScrollPhysics(),
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
              itemCount: _folders.length,
              onReorderItem: _onReorder,
              itemBuilder: (context, index) {
                final folder = _folders[index];
                return Padding(
                  key: ValueKey(folder.id),
                  padding: const EdgeInsets.only(bottom: 10),
                  child: MiuixCard(
                    cornerRadius: HkLayout.cardRadius,
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 10,
                    ),
                    child: Row(
                      children: [
                        Container(
                          width: 34,
                          height: 34,
                          alignment: Alignment.center,
                          decoration: BoxDecoration(
                            color: colors.tertiaryContainer,
                            shape: BoxShape.circle,
                          ),
                          child: MiuixText(
                            '${index + 1}',
                            style: text.footnote1.copyWith(
                              fontWeight: FontWeight.w600,
                              color: colors.onTertiaryContainer,
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              MiuixText(
                                folder.name,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: text.headline1.copyWith(
                                  fontWeight: FontWeight.w600,
                                  color: colors.onSurface,
                                ),
                              ),
                              const SizedBox(height: 2),
                              MiuixText(
                                '漫画：${folder.comicCount}',
                                style: text.footnote1.copyWith(
                                  color: colors.onSurfaceVariantSummary,
                                ),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(width: 8),
                        ReorderableDragStartListener(
                          index: index,
                          child: Padding(
                            padding: const EdgeInsets.all(6),
                            child: MiuixIcon(
                              vector: MiuixIcons.os4.more,
                              size: 20,
                              tint: colors.onSurfaceVariantActions,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
          child: Row(
            children: [
              Expanded(
                child: MiuixButton(
                  onPressed: _saving
                      ? null
                      : () => Navigator.of(context).pop(false),
                  cornerRadius: 16,
                  minHeight: 52,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 15,
                  ),
                  child: const Text('取消'),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: MiuixButton(
                  onPressed: (_dirty && !_saving) ? _save : null,
                  colors: MiuixButtonDefaults.buttonColorsPrimary(context),
                  cornerRadius: 16,
                  minHeight: 52,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 15,
                  ),
                  child: _saving
                      ? const SizedBox.square(
                          dimension: 20,
                          child: MiuixCircularProgressIndicator(
                            size: 20,
                            strokeWidth: 2.2,
                          ),
                        )
                      : const Text('保存'),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
