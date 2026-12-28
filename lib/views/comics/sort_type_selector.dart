import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

class SortTypeSelector extends StatefulWidget {
  const SortTypeSelector({
    super.key,
    required this.sortType,
    required this.onSortTypeChange,
  });

  final ComicSortType sortType;

  final ValueChanged<ComicSortType> onSortTypeChange;

  @override
  State<SortTypeSelector> createState() => _SortTypeSelectorState();
}

class _SortTypeSelectorState extends State<SortTypeSelector> {
  late ComicSortType _sortType;

  @override
  void initState() {
    super.initState();
    _sortType = widget.sortType;
  }

  void handleChange(ComicSortType type) {
    if (type == _sortType) return;
    setState(() {
      _sortType = type;
    });
    widget.onSortTypeChange(type);
    Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    return MiuixDialogCard(
      title: '排序方式',
      content: ConstrainedBox(
        constraints: const BoxConstraints(maxHeight: 260),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: ComicSortType.values
                .map(
                  (e) => MiuixRadioButtonPreference(
                    title: e.title,
                    selected: _sortType == e,
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 2,
                    ),
                    onClick: () => handleChange(e),
                  ),
                )
                .toList(),
          ),
        ),
      ),
      actions: MiuixButton(
        onPressed: () => Navigator.of(context).pop(),
        cornerRadius: 16,
        minHeight: 52,
        insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 15),
        child: const Text('关闭'),
      ),
    );
  }
}
