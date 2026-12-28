import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons, SelectionArea;
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/toast.dart';

class Logs extends StatefulWidget {
  const Logs({super.key});

  @override
  State<Logs> createState() => _LogsState();
}

class _LogsState extends State<Logs> with RequestMixin {
  late final _handler = Log.getLogs.useRequest(
    onSuccess: (data) {
      Log.i('Successfully fetched logs', '${data.length} logs');
    },
    onError: (error) {
      Log.e('Failed to fetch logs', error: error);
    },
  );

  late final _clearHandler = Log.clear.useRequest(
    manual: true,
    onSuccess: (data) {
      Log.i('Successfully cleared logs', 'clear logs');
      _handler.mutate([]);
    },
    onError: (error) {
      Log.e('Failed to clear logs', error: error);
      Toast.show(message: '清理日志失败');
    },
  );

  ({Color textColor, Color bgColor, IconData icon}) _levelStyle(
    BuildContext context,
    String level,
  ) {
    final colors = context.miuixColors;
    final isDark = context.miuix.brightness == Brightness.dark;

    return switch (level.toLowerCase()) {
      'error' || 'fatal' => (
        textColor: colors.error,
        bgColor: colors.errorContainer.withValues(alpha: 0.4),
        icon: Icons.error_rounded,
      ),
      'warning' || 'warn' => (
        textColor: isDark ? const Color(0xFFFFCB75) : const Color(0xFF8B5200),
        bgColor: isDark ? const Color(0xFF4A340B) : const Color(0xFFFFEBC9),
        icon: Icons.warning_amber_rounded,
      ),
      'info' => (
        textColor: isDark ? const Color(0xFF8AC7FF) : const Color(0xFF0A6FD0),
        bgColor: isDark ? const Color(0xFF133B5D) : const Color(0xFFDCEEFF),
        icon: Icons.info_rounded,
      ),
      'debug' || 'trace' => (
        textColor: colors.primaryVariant,
        bgColor: colors.tertiaryContainer.withValues(alpha: 0.45),
        icon: Icons.code_rounded,
      ),
      _ => (
        textColor: colors.primary,
        bgColor: colors.tertiaryContainer.withValues(alpha: 0.45),
        icon: Icons.circle,
      ),
    };
  }

  String _levelLabel(String level) {
    return switch (level.toLowerCase()) {
      'warning' => 'WARN',
      _ => level.toUpperCase(),
    };
  }

  Future<void> _copyLog(HaKaLog log) async {
    await Clipboard.setData(ClipboardData(text: log.toString()));
    if (!mounted) return;
    Toast.show(message: '已复制');
  }

  Widget _buildBody(BuildContext context, EdgeInsets padding) {
    return switch (_handler.state) {
      Success(:final data) => _buildSuccessState(context, data, padding),
      Error(:final error) => Padding(
        padding: EdgeInsets.only(top: padding.top, bottom: padding.bottom),
        child: ErrorPage(
          errorMessage: error.toString(),
          onRetry: _handler.refresh,
        ),
      ),
      _ => Padding(
        padding: EdgeInsets.only(top: padding.top, bottom: padding.bottom),
        child: const Center(
          child: MiuixCircularProgressIndicator(size: 22, strokeWidth: 2),
        ),
      ),
    };
  }

  Widget _buildSuccessState(
    BuildContext context,
    List<HaKaLog> data,
    EdgeInsets padding,
  ) {
    if (data.isEmpty) {
      return Padding(
        padding: EdgeInsets.only(top: padding.top, bottom: padding.bottom),
        child: Center(
          child: MiuixText(
            '暂无日志',
            style: context.miuixText.body1.copyWith(
              color: context.miuixColors.onSurfaceVariantSummary,
            ),
          ),
        ),
      );
    }
    return ListView.separated(
      padding: EdgeInsets.fromLTRB(
        12,
        padding.top + 8,
        12,
        padding.bottom + 10,
      ),
      itemCount: data.length,
      reverse: true,
      separatorBuilder: (context, index) => const SizedBox(height: 10),
      itemBuilder: (context, index) {
        final log = data[data.length - 1 - index];
        return _buildLogItem(context, log);
      },
    );
  }

  Widget _buildLogItem(BuildContext context, HaKaLog log) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final levelStyle = _levelStyle(context, log.level);
    final hasError = log.error?.trim().isNotEmpty ?? false;
    final hasStackTrace = log.stackTrace?.trim().isNotEmpty ?? false;

    return DecoratedBox(
      decoration: BoxDecoration(
        color: colors.surfaceContainer,
        borderRadius: BorderRadius.circular(16),
        border: Border(left: BorderSide(color: levelStyle.textColor, width: 4)),
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(12, 10, 12, 12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _buildLogHeader(context, log, levelStyle),
            const SizedBox(height: 10),
            SelectionArea(
              child: MiuixText(
                log.message,
                style: text.body1.copyWith(
                  color: colors.onSurface,
                  height: 1.4,
                ),
              ),
            ),
            if (hasError) ...[
              const SizedBox(height: 10),
              _LogDetailBlock(
                title: 'Error',
                text: log.error!,
                backgroundColor: colors.errorContainer.withValues(alpha: 0.28),
                titleColor: colors.error,
                textColor: colors.onErrorContainer,
              ),
            ],
            if (hasStackTrace) ...[
              const SizedBox(height: 10),
              _LogDetailBlock(
                title: 'Stack Trace',
                text: log.stackTrace!,
                backgroundColor: colors.surfaceContainerHighest,
                titleColor: colors.onSurfaceVariantSummary,
                textColor: colors.onSurface,
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildLogHeader(
    BuildContext context,
    HaKaLog log,
    ({Color textColor, Color bgColor, IconData icon}) levelStyle,
  ) {
    final colors = context.miuixColors;
    return Row(
      spacing: 8,
      children: [
        _buildLevelBadge(context, log, levelStyle),
        Expanded(
          child: MiuixText(
            log.time,
            textAlign: TextAlign.end,
            style: context.miuixText.footnote2.copyWith(
              color: colors.onSurfaceVariantSummary,
            ),
          ),
        ),
        Semantics(
          label: '复制日志',
          button: true,
          child: MiuixIconButton(
            onPressed: () => _copyLog(log),
            minWidth: 36,
            minHeight: 36,
            child: Icon(
              Icons.copy_rounded,
              size: 18,
              color: colors.onSurfaceVariantSummary,
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildLevelBadge(
    BuildContext context,
    HaKaLog log,
    ({Color textColor, Color bgColor, IconData icon}) levelStyle,
  ) {
    return DecoratedBox(
      decoration: BoxDecoration(
        color: levelStyle.bgColor,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(10, 4, 10, 4),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          spacing: 4,
          children: [
            Icon(levelStyle.icon, size: 14, color: levelStyle.textColor),
            MiuixText(
              _levelLabel(log.level),
              style: context.miuixText.footnote2.copyWith(
                color: levelStyle.textColor,
                fontWeight: FontWeight.w800,
                letterSpacing: 0.2,
              ),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final isClearing = _clearHandler.state.loading;
    return SettingsPageScaffold(
      title: '日志',
      actions: [
        Semantics(
          label: '清空日志',
          button: true,
          child: MiuixIconButton(
            onPressed: isClearing ? null : _clearHandler.run,
            child: isClearing
                ? const SizedBox.square(
                    dimension: 18,
                    child: MiuixCircularProgressIndicator(
                      size: 18,
                      strokeWidth: 2,
                    ),
                  )
                : const Icon(Icons.delete_forever_rounded),
          ),
        ),
      ],
      content: (padding) => _buildBody(context, padding),
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler, _clearHandler];
}

class _LogDetailBlock extends StatelessWidget {
  const _LogDetailBlock({
    required this.title,
    required this.text,
    required this.backgroundColor,
    required this.titleColor,
    required this.textColor,
  });

  final String title;
  final String text;
  final Color backgroundColor;
  final Color titleColor;
  final Color textColor;

  @override
  Widget build(BuildContext context) {
    final textTheme = context.miuixText;
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.fromLTRB(10, 8, 10, 8),
      decoration: BoxDecoration(
        color: backgroundColor,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 4,
        children: [
          MiuixText(
            title,
            style: textTheme.footnote2.copyWith(
              color: titleColor,
              fontWeight: FontWeight.w700,
            ),
          ),
          SelectionArea(
            child: MiuixText(
              text,
              style: textTheme.footnote2.copyWith(
                color: textColor,
                height: 1.35,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
