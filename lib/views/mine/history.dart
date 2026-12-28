import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/database/history_helper.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class History extends StatefulWidget {
  const History({super.key});

  @override
  State<History> createState() => _HistoryState();
}

class _HistoryState extends State<History> with RequestMixin, PaginationMixin {
  final _helper = HistoryHelper();

  @override
  bool get pagination => false;

  late final _handler = _helper.queryPage.useRequest(
    defaultParams: 1,
    onSuccess: (data, _) {
      Log.i('Get history success', data.toString());
    },
    onError: (e, _) {
      Log.e('Get history error', error: e);
    },
    reducer: (prev, current) {
      if (prev == null) return current;
      return HistoryPageResult(
        comics: [...prev.comics, ...current.comics],
        hasMore: current.hasMore,
        page: current.page,
      );
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  void _listener() {
    final event = _helper.lastEvent;
    if (event == null) return;
    switch (event) {
      case DeleteAllEvent():
      case DeleteEvent():
      case InsertEvent(comic: final _):
        _update();
      case RestoreEvent():
        _update();
    }
  }

  @override
  void initState() {
    super.initState();
    _helper.addListener(_listener);
  }

  @override
  void dispose() {
    _helper.removeListener(_listener);
    super.dispose();
  }

  void _update() {
    scrollController.jumpTo(0.0);
    _handler.mutate(HistoryPageResult.empty);
    _handler.run(1);
  }

  @override
  Future<void> loadMore() async {
    final hasMore = _handler.state.data?.hasMore ?? false;
    if (!hasMore) return;
    final page = _handler.state.data?.page ?? 1;
    await _handler.run(page + 1);
  }

  Future<void> _clearHistory() async {
    final confirmed = await showMiuixConfirmDialog(
      context: context,
      title: '清除最近浏览',
      message: '确定要清除最近浏览记录吗？',
      confirmText: '确定',
      cancelText: '取消',
      destructive: true,
    );
    if (confirmed) _helper.deleteAll();
  }

  @override
  Widget build(BuildContext context) {
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '最近浏览',
        navigationIcon: Navigator.of(context).canPop()
            ? Semantics(
                label: '返回',
                button: true,
                child: MiuixIconButton(
                  onPressed: () => Navigator.of(context).maybePop(),
                  child: const Icon(Icons.chevron_left_rounded, size: 26),
                ),
              )
            : null,
        actions: [
          Semantics(
            label: '清除最近浏览',
            button: true,
            child: MiuixIconButton(
              onPressed: _clearHistory,
              child: const Icon(Icons.clear_all, size: 22),
            ),
          ),
        ],
      ),
      content: (padding) {
        return Padding(
          padding: padding,
          child: switch (_handler.state) {
            RequestState(:final data) when data != null => CommonTMIList(
              onSecondaryTapUp: _showContextMenu,
              controller: scrollController,
              comics: data.comics,
            ),
            Error(:final error) => ErrorPage(
              errorMessage: error.toString(),
              onRetry: _update,
            ),
            _ => const Center(child: MiuixCircularProgressIndicator()),
          },
        );
      },
    );
  }

  Future<void> _showContextMenu(ComicBase item, Offset position) async {
    final value = await showMiuixContextMenu<String>(
      context: context,
      globalPosition: position,
      options: const [
        MiuixMenuOption(value: 'copy', label: '复制标题', icon: Icons.copy),
        MiuixMenuOption(value: 'delete', label: '删除记录', icon: Icons.delete),
      ],
    );
    if (!mounted || value == null) return;
    switch (value) {
      case 'copy':
        final title = item.title;
        await Clipboard.setData(ClipboardData(text: title));
        Toast.show(message: '已复制');
        break;
      case 'delete':
        _helper.delete(item.uid);
        final comics =
            _handler.state.data?.comics
                .where((c) => c.uid != item.uid)
                .toList() ??
            [];
        final page = comics.isEmpty ? 1 : _handler.state.data?.page ?? 1;
        _handler.mutate(
          HistoryPageResult(
            comics: comics,
            hasMore: _handler.state.data?.hasMore ?? false,
            page: page,
          ),
        );
        break;
    }
  }
}
