import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/providers/search_provider.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/search/item.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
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
    final colors = context.miuixColors;
    return ConstrainedBox(
      constraints: const BoxConstraints(minHeight: 150),
      child: switch (_handler.state) {
        Success(:final data) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          spacing: 10,
          children: [
            MiuixText(
              '热门搜索',
              style: context.miuixText.headline2.copyWith(
                fontWeight: FontWeight.w700,
                color: colors.onSurface,
              ),
            ),
            Wrap(
              spacing: 5,
              runSpacing: 5,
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
          ],
        ),
        Error(error: final _) => Center(
          child: MiuixIconButton(
            onPressed: _handler.refresh,
            child: const Icon(Icons.refresh),
          ),
        ),
        _ => const Center(child: MiuixCircularProgressIndicator()),
      },
    );
  }
}
