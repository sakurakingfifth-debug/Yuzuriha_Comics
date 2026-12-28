import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/views/search/item.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:provider/provider.dart';

class SearchHistory extends StatefulWidget {
  const SearchHistory({super.key, required this.onSearch});

  final ValueChanged<String> onSearch;

  @override
  State<SearchHistory> createState() => _SearchHistoryState();
}

class _SearchHistoryState extends State<SearchHistory> {
  Future<void> clear() async {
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
    final List<String> history = context.watch<SearchProvider>().history;
    if (history.isEmpty) return const SizedBox.shrink();
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            const Expanded(child: MiuixSectionTitle('搜索历史')),
            Padding(
              padding: const EdgeInsets.only(right: 8),
              child: Semantics(
                label: '清除搜索历史',
                button: true,
                child: MiuixIconButton(
                  onPressed: clear,
                  minWidth: 40,
                  minHeight: 40,
                  child: MiuixIcon(
                    vector: AppIcons.clear,
                    size: 21,
                    tint: context.miuixColors.onSurfaceVariantSummary,
                  ),
                ),
              ),
            ),
          ],
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 2, 16, 6),
          child: Wrap(
            spacing: 8,
            runSpacing: 8,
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
        ),
      ],
    );
  }
}
