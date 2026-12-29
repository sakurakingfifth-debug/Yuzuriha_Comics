import 'package:flutter/widgets.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/widgets/error_page.dart';

class Random extends StatefulWidget {
  const Random({super.key});

  @override
  State<Random> createState() => _RandomState();
}

class _RandomState extends State<Random> with RequestMixin {
  late final _handler = fetchRandomComics.useRequest(
    onSuccess: (data) {
      Log.i('fetch random comics success', data.toString());
    },
    onError: (e) {
      Log.e('fetch random comics error', error: e);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Widget build(BuildContext context) {
    return MiuixPageScaffold(
      title: '随机本子',
      subtitle: '试试手气，发现一部没看过的作品',
      actions: [
        MiuixTopBarAction(
          icon: AppIcons.refresh,
          tooltip: '换一批',
          semanticLabel: '换一批',
          onPressed: _handler.state.loading ? null : () => _handler.refresh(),
        ),
      ],
      content: (context, padding) {
        final listPadding = EdgeInsets.fromLTRB(
          padding.left + HkLayout.pageHorizontal,
          padding.top + 8,
          padding.right + HkLayout.pageHorizontal,
          padding.bottom + 24,
        );
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 840),
            child: switch (_handler.state) {
              Success(:final data) => CommonTMIList(
                safeArea: false,
                padding: listPadding,
                comics: context.filtered(data.comics),
              ),
              Error(:final error) => ListView(
                padding: listPadding,
                children: [
                  SizedBox(
                    height: 300,
                    child: ErrorPage(
                      errorMessage: error.toString(),
                      onRetry: _handler.refresh,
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
}
