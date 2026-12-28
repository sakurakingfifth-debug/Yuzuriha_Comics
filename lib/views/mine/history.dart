import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:haka_comic/database/history_helper.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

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
    return MiuixPageScaffold(
      title: '最近浏览',
      actions: [
        MiuixTopBarAction(
          icon: AppIcons.delete,
          tooltip: '清除最近浏览',
          semanticLabel: '清除最近浏览',
          onPressed: _clearHistory,
        ),
      ],
      content: (context, padding) {
        final listPadding = EdgeInsets.fromLTRB(
          padding.left + HkLayout.pageHorizontal,
          padding.top + 8,
          padding.right + HkLayout.pageHorizontal,
          padding.bottom + 24,
        );
        final state = _handler.state;
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 840),
            child: switch (state) {
              RequestState(:final data) when data != null =>
                data.comics.isEmpty && !state.loading
                    ? ListView(
                        padding: listPadding,
                        children: [
                          SizedBox(
                            height: 300,
                            child: MiuixStatusView(
                              message: '还没有浏览记录',
                              icon: AppIcons.recent,
                            ),
                          ),
                        ],
                      )
                    : CommonTMIList(
                        safeArea: false,
                        padding: listPadding,
                        onSecondaryTapUp: _showContextMenu,
                        controller: scrollController,
                        comics: data.comics,
                      ),
              Error(:final error) => ListView(
                padding: listPadding,
                children: [
                  SizedBox(
                    height: 300,
                    child: MiuixStatusView(
                      title: '加载失败',
                      message: error.toString(),
                      icon: AppIcons.recent,
                      actionLabel: '重新加载',
                      onAction: _update,
                    ),
                  ),
                ],
              ),
              _ => ListView(
                padding: listPadding,
                children: const [
                  SizedBox(height: 300, child: MiuixLoadingView()),
                ],
              ),
            },
          ),
        );
      },
    );
  }

  Future<void> _showContextMenu(ComicBase item, Offset position) async {
    final value = await showMiuixContextMenu<String>(
      context: context,
      globalPosition: position,
      options: const [
        MiuixMenuOption(value: 'copy', label: '复制标题'),
        MiuixMenuOption(value: 'delete', label: '删除记录'),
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
