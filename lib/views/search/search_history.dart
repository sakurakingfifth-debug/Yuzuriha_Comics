import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/search/item.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:provider/provider.dart';

class SearchHistory extends StatefulWidget {
  const SearchHistory({super.key, required this.onSearch});

  final ValueChanged<String> onSearch;

  @override
  State<SearchHistory> createState() => _SearchHistoryState();
}

class _SearchHistoryState extends State<SearchHistory> {
  void clear() async {
    final result = await showMiuixConfirmDialog(
      context: context,
      title: '清除',
      message: '确定要清除所有搜索历史吗？',
    );
    if (result) {
      if (mounted) {
        context.read<SearchProvider>().clear();
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final List<String> history = context.watch<SearchProvider>().history;
    return history.isEmpty
        ? const SizedBox.shrink()
        : Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            spacing: 2,
            children: [
              Row(
                spacing: 5,
                children: [
                  MiuixText(
                    '搜索历史',
                    style: context.miuixText.headline2.copyWith(
                      fontWeight: FontWeight.w700,
                      color: colors.onSurface,
                    ),
                  ),
                  const Spacer(),
                  MiuixIconButton(
                    onPressed: clear,
                    child: const Icon(Icons.clear_all),
                  ),
                ],
              ),
              Wrap(
                spacing: 5,
                runSpacing: 5,
                children: history
                    .map(
                      (e) => Item(
                        title: e,
                        onTap: () {
                          context.read<SearchProvider>().add(e);
                          widget.onSearch(e);
                        },
                      ),
                    )
                    .toList(),
              ),
            ],
          );
  }
}
