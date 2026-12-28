import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

class Notifications extends StatefulWidget {
  const Notifications({super.key});

  @override
  State<Notifications> createState() => _NotificationsState();
}

class _NotificationsState extends State<Notifications>
    with RequestMixin, PaginationMixin {
  int _page = 1;
  late final _handler = fetchNotifications.useRequest(
    defaultParams: _page,
    onSuccess: (data, _) {
      Log.i('Fetch notifications success', data.toString());
    },
    onError: (e, _) {
      Log.e('Fetch notifications error', error: e);
    },
    reducer: (prev, current) {
      if (prev == null) return current;
      return current.copyWith.notifications(
        docs: [...prev.notifications.docs, ...current.notifications.docs],
      );
    },
  );

  @override
  bool get pagination => false;

  @override
  Future<void> loadMore() async {
    final pages = _handler.state.data?.notifications.pages ?? 1;
    if (_page >= pages) return;
    await _handler.run(++_page);
  }

  void _refresh() {
    _handler.mutate(NotificationsResponse.empty);
    _page = 1;
    _handler.run(_page);
  }

  @override
  Widget build(BuildContext context) {
    return MiuixPageScaffold(
      title: '通知',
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
              RequestState(:final data) when data != null => _buildList(
                context,
                data.notifications.docs,
                listPadding,
              ),
              Error(:final error) => ListView(
                padding: listPadding,
                children: [
                  SizedBox(
                    height: 300,
                    child: MiuixStatusView(
                      title: '加载失败',
                      message: error.toString(),
                      icon: AppIcons.notifications,
                      actionLabel: '重新加载',
                      onAction: _refresh,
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

  Widget _buildList(
    BuildContext context,
    List<NotificationDoc> docs,
    EdgeInsets listPadding,
  ) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    if (docs.isEmpty && !_handler.state.loading) {
      return ListView(
        padding: listPadding,
        children: [
          SizedBox(
            height: 300,
            child: MiuixStatusView(
              message: '暂时没有通知',
              icon: AppIcons.notifications,
            ),
          ),
        ],
      );
    }
    return ListView.separated(
      controller: scrollController,
      padding: listPadding,
      itemCount: docs.length + 1,
      separatorBuilder: (_, _) => const SizedBox(height: 10),
      itemBuilder: (context, index) {
        if (index >= docs.length) {
          return Padding(
            padding: const EdgeInsets.symmetric(vertical: 12),
            child: Center(
              child: _handler.state.loading
                  ? const MiuixCircularProgressIndicator(
                      size: 28,
                      strokeWidth: 3,
                    )
                  : MiuixText(
                      '没有更多数据了',
                      style: text.footnote1.copyWith(
                        color: colors.onSurfaceVariantSummary,
                      ),
                    ),
            ),
          );
        }
        final item = docs[index];
        return MiuixCard(
          key: ValueKey(item.uid),
          cornerRadius: 16,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(16),
            child: MiuixBasicComponent(
              startAction: UiAvatar(size: 48, source: item.sender.avatar),
              content: [
                MiuixText(item.content, style: text.headline1),
                const SizedBox(height: 2),
                MiuixText(
                  getFormattedTime(item.updatedAt),
                  style: text.footnote1.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                ),
              ],
              insideMargin: const EdgeInsets.symmetric(
                horizontal: 16,
                vertical: 12,
              ),
            ),
          ),
        );
      },
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler];
}
