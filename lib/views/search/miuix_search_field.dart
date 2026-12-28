import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

/// Showcase-style search capsule used by the browse/search pages.
///
/// It wraps [MiuixTextField] with a 24dp radius, a soft grey surface and the
/// thin Miuix search/clear glyphs. The clear button appears only while the
/// field contains text and reports the cleared value through [onChanged].
class HakaSearchField extends StatefulWidget {
  const HakaSearchField({
    super.key,
    required this.controller,
    this.focusNode,
    this.autofocus = false,
    this.label = '搜索',
    this.onChanged,
    this.onSubmitted,
    this.textInputAction = TextInputAction.search,
  });

  final TextEditingController controller;
  final FocusNode? focusNode;
  final bool autofocus;
  final String label;
  final ValueChanged<String>? onChanged;
  final ValueChanged<String>? onSubmitted;
  final TextInputAction textInputAction;

  @override
  State<HakaSearchField> createState() => _HakaSearchFieldState();
}

class _HakaSearchFieldState extends State<HakaSearchField> {
  @override
  void initState() {
    super.initState();
    widget.controller.addListener(_onTextChanged);
  }

  @override
  void didUpdateWidget(covariant HakaSearchField oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.controller != widget.controller) {
      oldWidget.controller.removeListener(_onTextChanged);
      widget.controller.addListener(_onTextChanged);
    }
  }

  @override
  void dispose() {
    widget.controller.removeListener(_onTextChanged);
    super.dispose();
  }

  void _onTextChanged() {
    if (mounted) setState(() {});
  }

  void _clear() {
    widget.controller.clear();
    widget.onChanged?.call('');
    widget.focusNode?.requestFocus();
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final hasText = widget.controller.text.isNotEmpty;
    return MiuixTextField(
      controller: widget.controller,
      focusNode: widget.focusNode,
      autofocus: widget.autofocus,
      label: widget.label,
      useLabelAsPlaceholder: true,
      singleLine: true,
      textInputAction: widget.textInputAction,
      onChanged: widget.onChanged,
      onSubmitted: widget.onSubmitted,
      cornerRadius: 24,
      insideMargin: const EdgeInsets.symmetric(vertical: 6),
      colors: MiuixTextFieldColors(
        backgroundColor: colors.surfaceContainerHigh,
        labelColor: colors.onSurfaceVariantSummary,
        borderColor: colors.primary,
      ),
      leadingIcon: Padding(
        padding: const EdgeInsets.only(left: 16, right: 10),
        child: MiuixIcon(
          vector: AppIcons.search,
          size: 20,
          tint: colors.onSurfaceVariantSummary,
        ),
      ),
      trailingIcon: hasText
          ? Padding(
              padding: const EdgeInsets.only(right: 6),
              child: Semantics(
                label: '清空',
                button: true,
                child: MiuixIconButton(
                  onPressed: _clear,
                  minWidth: 36,
                  minHeight: 36,
                  child: MiuixIcon(
                    vector: AppIcons.clear,
                    size: 18,
                    tint: colors.onSurfaceVariantSummary,
                  ),
                ),
              ),
            )
          : const SizedBox(width: 16),
    );
  }
}
