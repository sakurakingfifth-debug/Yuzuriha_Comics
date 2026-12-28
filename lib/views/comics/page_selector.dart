import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

class PageSelector extends StatelessWidget {
  const PageSelector({
    super.key,
    required this.currentPage,
    required this.pages,
    required this.onPageChange,
    this.isSliver,
  });

  final int currentPage;

  final int pages;

  final AsyncValueSetter<int> onPageChange;

  final bool? isSliver;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final Widget child = MiuixCard(
      cornerRadius: HkLayout.cardRadius,
      insideMargin: const EdgeInsets.symmetric(horizontal: 8, vertical: 8),
      child: Row(
        children: [
          MiuixTextButton(
            '上一页',
            onPressed: currentPage <= 1
                ? null
                : () => onPageChange(currentPage - 1),
            cornerRadius: 14,
            minWidth: 64,
            minHeight: 40,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 8,
            ),
            textStyle: text.body2,
          ),
          const Spacer(),
          MiuixPressable(
            onPressed: () {
              showPageSelector(context, pages, onPageChange);
            },
            borderRadius: BorderRadius.circular(12),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
              decoration: BoxDecoration(
                color: colors.tertiaryContainer,
                borderRadius: BorderRadius.circular(12),
              ),
              child: MiuixText(
                '页面: $currentPage / $pages',
                style: text.body2.copyWith(
                  color: colors.onTertiaryContainer,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
          ),
          const Spacer(),
          MiuixTextButton(
            '下一页',
            onPressed: currentPage >= pages
                ? null
                : () => onPageChange(currentPage + 1),
            cornerRadius: 14,
            minWidth: 64,
            minHeight: 40,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 12,
              vertical: 8,
            ),
            textStyle: text.body2,
          ),
        ],
      ),
    );

    return isSliver ?? true
        ? SliverToBoxAdapter(
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 6),
              child: child,
            ),
          )
        : child;
  }

  void showPageSelector(
    BuildContext context,
    int pages,
    Function(int page) onSubmit,
  ) async {
    final res = await showMiuixDialog<String>(
      context: context,
      builder: (dialogContext) => _PageJumpDialog(pages: pages),
    );
    if (int.tryParse(res ?? '') != null) {
      int i = int.parse(res!);
      if (i > 0 && i <= pages) {
        onSubmit(i);
        return;
      }
    }
    if (res != null && res != "") {
      Future.delayed(const Duration(milliseconds: 500), () {
        Toast.show(message: '跳转页码不正确');
      });
    }
  }
}

class _PageJumpDialog extends StatefulWidget {
  const _PageJumpDialog({required this.pages});

  final int pages;

  @override
  State<_PageJumpDialog> createState() => _PageJumpDialogState();
}

class _PageJumpDialogState extends State<_PageJumpDialog> {
  final _controller = TextEditingController();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _submit() {
    Navigator.of(context).pop(_controller.text);
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixDialogCard(
      title: '页面跳转',
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          MiuixTextField(
            controller: _controller,
            autofocus: true,
            singleLine: true,
            keyboardType: TextInputType.number,
            textInputAction: TextInputAction.done,
            label: '页码',
            useLabelAsPlaceholder: true,
            cornerRadius: 22,
            insideMargin: const EdgeInsets.symmetric(
              horizontal: 14,
              vertical: 12,
            ),
            colors: MiuixTextFieldColors(
              backgroundColor: colors.surfaceContainerHigh,
              labelColor: colors.onSurfaceVariantSummary,
              borderColor: colors.primary,
            ),
            onSubmitted: (s) => Navigator.of(context).pop(s),
          ),
          const SizedBox(height: 8),
          MiuixText(
            '输入范围: 1-${widget.pages}',
            style: context.miuixText.footnote1.copyWith(
              color: colors.onSurfaceVariantSummary,
            ),
          ),
        ],
      ),
      actions: Row(
        children: [
          Expanded(
            child: MiuixTextButton(
              '取消',
              onPressed: () => Navigator.of(context).pop(),
              cornerRadius: 16,
              minHeight: 52,
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: MiuixButton(
              onPressed: _submit,
              colors: MiuixButtonDefaults.buttonColorsPrimary(context),
              cornerRadius: 16,
              minHeight: 52,
              insideMargin: const EdgeInsets.symmetric(
                horizontal: 16,
                vertical: 15,
              ),
              child: const Text('提交'),
            ),
          ),
        ],
      ),
    );
  }
}
