import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

typedef BlockItemAction = FutureOr<void> Function(String value);

class BlockListPage extends StatelessWidget {
  const BlockListPage({
    super.key,
    required this.items,
    required this.addDialogTitle,
    required this.inputHintText,
    required this.lengthErrorMessage,
    required this.onInsert,
    required this.onDelete,
    this.minLength = 2,
    this.maxLength = 20,
    this.duplicateMessageBuilder,
  });

  final List<String> items;
  final String addDialogTitle;
  final String inputHintText;
  final String lengthErrorMessage;
  final BlockItemAction onInsert;
  final BlockItemAction onDelete;
  final int minLength;
  final int maxLength;
  final String Function(String value)? duplicateMessageBuilder;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Column(
      children: [
        Expanded(
          child: items.isEmpty
              ? const Empty()
              : LayoutBuilder(
                  builder: (context, constraints) {
                    final crossAxisCount = (constraints.maxWidth / 220)
                        .floor()
                        .clamp(1, 6)
                        .toInt();

                    return GridView.builder(
                      padding: const EdgeInsets.fromLTRB(
                        HkLayout.pageHorizontal,
                        12,
                        HkLayout.pageHorizontal,
                        24,
                      ),
                      itemCount: items.length,
                      gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                        crossAxisCount: crossAxisCount,
                        mainAxisSpacing: 12,
                        crossAxisSpacing: 12,
                        mainAxisExtent: 72,
                      ),
                      itemBuilder: (context, index) {
                        final item = items[index];
                        return _BlockItemCard(
                          key: ValueKey(item),
                          title: item,
                          onDelete: () async {
                            await onDelete(item);
                          },
                        );
                      },
                    );
                  },
                ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(
            HkLayout.pageHorizontal,
            8,
            HkLayout.pageHorizontal,
            12,
          ),
          child: Align(
            alignment: AlignmentDirectional.centerEnd,
            heightFactor: 1,
            child: MiuixPrimaryButton(
              expanded: false,
              onPressed: () => _promptAndInsert(context),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  MiuixIcon(
                    vector: AppIcons.add,
                    size: 18,
                    tint: colors.onPrimary,
                  ),
                  const SizedBox(width: 6),
                  Text(addDialogTitle),
                ],
              ),
            ),
          ),
        ),
      ],
    );
  }

  Future<void> _promptAndInsert(BuildContext context) async {
    final input = await _showInputDialog(context);
    if (input == null) return;

    final value = input.trim();
    if (value.length < minLength || value.length > maxLength) {
      Toast.show(message: lengthErrorMessage);
      return;
    }

    if (items.contains(value)) {
      Toast.show(
        message: duplicateMessageBuilder?.call(value) ?? '「$value」已存在',
      );
      return;
    }

    await onInsert(value);
  }

  Future<String?> _showInputDialog(BuildContext context) {
    return showMiuixDialog<String>(
      context: context,
      builder: (_) =>
          _BlockInputDialog(title: addDialogTitle, hintText: inputHintText),
    );
  }
}

class _BlockInputDialog extends StatefulWidget {
  const _BlockInputDialog({required this.title, required this.hintText});

  final String title;
  final String hintText;

  @override
  State<_BlockInputDialog> createState() => _BlockInputDialogState();
}

class _BlockInputDialogState extends State<_BlockInputDialog> {
  final _controller = TextEditingController();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MiuixDialogCard(
      title: widget.title,
      content: MiuixTextField(
        controller: _controller,
        autofocus: true,
        label: widget.hintText,
        useLabelAsPlaceholder: true,
        singleLine: true,
        insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        onSubmitted: (value) => Navigator.of(context).pop(value),
      ),
      actions: Row(
        children: [
          Expanded(
            child: MiuixTextButton(
              '取消',
              minHeight: 52,
              onPressed: () => Navigator.of(context).pop(),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: MiuixPrimaryButton(
              onPressed: () => Navigator.of(context).pop(_controller.text),
              child: const Text('添加'),
            ),
          ),
        ],
      ),
    );
  }
}

class _BlockItemCard extends StatelessWidget {
  const _BlockItemCard({
    super.key,
    required this.title,
    required this.onDelete,
  });

  final String title;
  final VoidCallback onDelete;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;

    return MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      colors: MiuixCardColors(
        color: colors.surfaceContainer,
        contentColor: colors.onSurfaceContainer,
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 5),
        child: Row(
          children: [
            Expanded(
              child: MiuixText(
                title,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: context.miuixText.body1.copyWith(
                  color: colors.onSurface,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            const SizedBox(width: 8),
            Semantics(
              label: '删除',
              button: true,
              child: MiuixIconButton(
                onPressed: onDelete,
                child: MiuixIcon(
                  vector: AppIcons.delete,
                  size: 22,
                  tint: colors.onSurfaceVariantSummary,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
