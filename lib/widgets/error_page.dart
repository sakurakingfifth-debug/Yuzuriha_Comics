import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';

class ErrorPage extends StatefulWidget {
  const ErrorPage({
    super.key,
    required this.errorMessage,
    required this.onRetry,
    this.canPop = false,
    this.extraButton,
  });

  final String errorMessage;
  final Function() onRetry;
  final bool canPop;
  final Widget? extraButton;

  @override
  State<ErrorPage> createState() => _ErrorPageState();
}

class _ErrorPageState extends State<ErrorPage> {
  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32, vertical: 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          spacing: 0,
          children: [
            Container(
              width: 72,
              height: 72,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: colors.surfaceContainerHigh,
                borderRadius: BorderRadius.circular(24),
              ),
              child: MiuixIcon(
                vector: AppIcons.infoCircle,
                size: 34,
                tint: colors.onSurfaceVariantSummary,
              ),
            ),
            const SizedBox(height: 18),
            MiuixText(
              widget.errorMessage,
              maxLines: 4,
              textAlign: TextAlign.center,
              overflow: TextOverflow.ellipsis,
              style: text.body2.copyWith(
                color: colors.onSurfaceVariantSummary,
                height: 1.4,
              ),
            ),
            const SizedBox(height: 20),
            Wrap(
              spacing: 12,
              runSpacing: 12,
              alignment: WrapAlignment.center,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                MiuixButton(
                  onPressed: widget.onRetry,
                  colors: MiuixButtonDefaults.buttonColorsPrimary(context),
                  cornerRadius: 16,
                  minHeight: 46,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 24,
                    vertical: 12,
                  ),
                  child: const Text('重新加载'),
                ),
                if (widget.canPop && context.canPop())
                  MiuixTextButton('返回', onPressed: () => context.pop()),
              ],
            ),
            if (widget.extraButton != null) ...[
              const SizedBox(height: 12),
              widget.extraButton!,
            ],
          ],
        ),
      ),
    );
  }
}
