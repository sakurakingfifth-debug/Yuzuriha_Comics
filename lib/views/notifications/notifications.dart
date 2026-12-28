import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/mixin/pagination.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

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
    final colors = context.miuixColors;
    final text = context.miuixText;
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '通知',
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
      ),
      content: (padding) {
        return Padding(
          padding: padding,
          child: switch (_handler.state) {
            RequestState(:final data) when data != null => ListView.builder(
              controller: scrollController,
              padding: const EdgeInsets.symmetric(vertical: 8),
              itemBuilder: (context, index) {
                if (index == data.notifications.docs.length) {
                  return Padding(
                    padding: const EdgeInsets.symmetric(vertical: 16),
                    child: Center(
                      child: _handler.state.loading
                          ? const MiuixCircularProgressIndicator(
                              size: 28,
                              strokeWidth: 3,
                            )
                          : Text(
                              '没有更多数据了',
                              style: text.footnote2.copyWith(
                                color: colors.onSurfaceVariantSummary,
                              ),
                            ),
                    ),
                  );
                }
                final item = data.notifications.docs[index];
                return Padding(
                  key: ValueKey(item.uid),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 4,
                  ),
                  child: MiuixCard(
                    cornerRadius: 16,
                    child: MiuixBasicComponent(
                      startAction: UiAvatar(
                        size: 48,
                        source: item.sender.avatar,
                      ),
                      content: [
                        Text(
                          item.content,
                          style: text.body2.copyWith(
                            fontWeight: FontWeight.w500,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          getFormattedTime(item.updatedAt),
                          style: text.footnote2.copyWith(
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ),
                      ],
                      insideMargin: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 10,
                      ),
                    ),
                  ),
                );
              },
              itemCount: data.notifications.docs.length + 1,
            ),
            Error(:final error) => ErrorPage(
              errorMessage: error.toString(),
              onRetry: _refresh,
            ),
            _ => const Center(child: MiuixCircularProgressIndicator()),
          },
        );
      },
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler];
}
