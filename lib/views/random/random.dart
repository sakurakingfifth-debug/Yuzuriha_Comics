import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/providers/block_provider.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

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
    final colors = context.miuixColors;
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '随机本子',
        navigationIcon: Navigator.of(context).canPop()
            ? MiuixIconButton(
                onPressed: () => Navigator.of(context).maybePop(),
                child: const Icon(Icons.chevron_left_rounded, size: 26),
              )
            : null,
      ),
      floatingActionButton: MiuixFloatingActionButton(
        onPressed: _handler.state.loading ? null : () => _handler.refresh(),
        child: Icon(Icons.refresh, color: colors.onPrimary),
      ),
      content: (padding) => Padding(
        padding: EdgeInsets.only(top: padding.top),
        child: MediaQuery.removePadding(
          context: context,
          removeTop: true,
          child: switch (_handler.state) {
            Success(:final data) => CommonTMIList(
              comics: context.filtered(data.comics),
            ),
            Error(:final error) => ErrorPage(
              errorMessage: error.toString(),
              onRetry: _handler.refresh,
            ),
            _ => const Center(child: MiuixCircularProgressIndicator()),
          },
        ),
      ),
    );
  }
}
