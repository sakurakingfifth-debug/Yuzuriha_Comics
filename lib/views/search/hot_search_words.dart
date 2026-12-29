import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/search/item.dart';
import 'package:provider/provider.dart';

class HotSearchWords extends StatefulWidget {
  const HotSearchWords({
    super.key,
    required this.isRouteAnimationCompleted,
    required this.onSearch,
  });

  final bool isRouteAnimationCompleted;
  final ValueChanged<String> onSearch;

  @override
  State<HotSearchWords> createState() => _HotSearchWordsState();
}

class _HotSearchWordsState extends State<HotSearchWords> with RequestMixin {
  final _handler = fetchHotSearchWords.useRequest(
    onSuccess: (data) {
      Log.i('Fetch hot search words success', data.toString());
    },
    onError: (e) {
      Log.e('Fetch hot search words error', error: e);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  Widget build(BuildContext context) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const MiuixSectionTitle('热门搜索'),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 2, 16, 6),
          child: switch (_handler.state) {
            Success(:final data) => Wrap(
              spacing: 8,
              runSpacing: 8,
              children: data.keywords
                  .map(
                    (e) => Item(
                      title: e,
                      onTap: () {
                        context.read<SearchProvider>().add(e);
                        widget.onSearch(e);
                      },
                    ),
                  )
                  .toList(),
            ),
            Error(error: final _) => SizedBox(
              height: 120,
              child: Center(
                child: MiuixButton(
                  onPressed: _handler.refresh,
                  cornerRadius: 16,
                  minHeight: 48,
                  insideMargin: const EdgeInsets.symmetric(
                    horizontal: 22,
                    vertical: 13,
                  ),
                  child: const Text('重新加载'),
                ),
              ),
            ),
            _ => const SizedBox(height: 120, child: MiuixLoadingView()),
          },
        ),
      ],
    );
  }
}
