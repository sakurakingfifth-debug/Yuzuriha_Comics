import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/local_favorites_helper.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comics/common_tmi_list.dart';
import 'package:haka_comic/views/search/miuix_search_field.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

class FolderComics extends StatefulWidget {
  const FolderComics({
    super.key,
    required this.folder,
    this.padding = EdgeInsets.zero,
  });

  final LocalFolder? folder;

  /// Insets applied inside the comic list (the parent page's top bar padding
  /// plus the page's own horizontal/bottom insets).
  final EdgeInsets padding;

  @override
  State<FolderComics> createState() => _FolderComicsState();
}

class _FolderComicsState extends State<FolderComics> with RequestMixin {
  final _helper = LocalFavoritesHelper();
  final _searchController = TextEditingController();
  final _searchFocusNode = FocusNode();

  bool _isSearching = false;
  String _keyword = '';

  late final _getFolderComicsHandler = _helper.getFolderComics.useRequest(
    manual: true,
    onSuccess: (comics, _) {
      Log.i('Get folder comics success', comics.toString());
    },
    onError: (e, _) {
      Log.e('Get folder comics error', error: e);
    },
  );

  Future<void> removeComic(String cid) async {
    if (widget.folder == null) return;
    await _helper.removeComicFromFolder(cid, widget.folder!.id);
  }

  List<HistoryDoc> cachedComics = [];
  late final _removeComicHandler = removeComic.useRequest(
    manual: true,
    onBefore: (cid) {
      final comics = _getFolderComicsHandler.state.data ?? [];
      cachedComics = comics;
      _getFolderComicsHandler.mutate(
        comics.where((c) => c.uid != cid).toList(),
      );
    },
    onSuccess: (_, cid) {
      Log.i('Remove comic from folder success', cid);
    },
    onError: (e, _) {
      Log.e('Remove comic from folder error', error: e);
      Toast.show(message: '移除失败');
      _getFolderComicsHandler.mutate(cachedComics);
    },
  );

  Future<void> _showContextMenu(ComicBase item, Offset position) async {
    final value = await showMiuixContextMenu<String>(
      context: context,
      globalPosition: position,
      options: const [
        MiuixMenuOption(value: 'copy', label: '复制标题'),
        MiuixMenuOption(value: 'delete', label: '移除漫画'),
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
        _removeComicHandler.run(item.uid);
        break;
    }
  }

  @override
  List<RequestHandler> registerHandler() => [
    _getFolderComicsHandler,
    _removeComicHandler,
  ];

  @override
  void initState() {
    super.initState();
    _getFolderComicsHandler.run(widget.folder?.id);
  }

  @override
  void didUpdateWidget(covariant FolderComics oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.folder?.id != oldWidget.folder?.id) {
      _getFolderComicsHandler.run(widget.folder?.id);
    }
  }

  @override
  void dispose() {
    _searchController.dispose();
    _searchFocusNode.dispose();
    super.dispose();
  }

  void _openSearch() {
    setState(() => _isSearching = true);
    _searchFocusNode.requestFocus();
  }

  void _closeSearch() {
    setState(() {
      _isSearching = false;
      _keyword = '';
      _searchController.clear();
    });
    _searchFocusNode.unfocus();
  }

  List<ComicBase> _filterComics(List<ComicBase> comics) {
    final keyword = _keyword.trim();
    if (keyword.isEmpty) return comics;

    final k = keyword.toLowerCase();
    bool contains(String value) => value.toLowerCase().contains(k);

    return comics.where((e) {
      if (contains(e.title)) return true;
      if (e.author.isNotEmpty && contains(e.author)) return true;
      if (e.tags.any(contains)) return true;
      if (e.categories.any(contains)) return true;
      return false;
    }).toList();
  }

  Widget _header(BuildContext context) {
    final colors = context.miuixColors;
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: _isSearching
          ? Row(
              children: [
                Semantics(
                  label: '返回',
                  button: true,
                  child: MiuixIconButton(
                    onPressed: _closeSearch,
                    child: MiuixIcon(
                      vector: AppIcons.back,
                      size: 24,
                      tint: colors.onSurface,
                    ),
                  ),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: HakaSearchField(
                    controller: _searchController,
                    focusNode: _searchFocusNode,
                    autofocus: true,
                    label: '搜索标题/作者/标签',
                    onChanged: (value) {
                      setState(() => _keyword = value);
                    },
                  ),
                ),
              ],
            )
          : Row(
              children: [
                Expanded(
                  child: MiuixText(
                    '收藏夹:${widget.folder?.name ?? '全部'}',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: context.miuixText.title4.copyWith(
                      fontWeight: FontWeight.w600,
                      color: colors.onSurface,
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Semantics(
                  label: '搜索',
                  button: true,
                  child: MiuixIconButton(
                    onPressed: _openSearch,
                    minWidth: 44,
                    minHeight: 44,
                    cornerRadius: 22,
                    backgroundColor: colors.surfaceContainerHigh,
                    child: MiuixIcon(
                      vector: AppIcons.search,
                      size: 21,
                      tint: colors.onSurface,
                    ),
                  ),
                ),
              ],
            ),
    );
  }

  Widget _buildContent(BuildContext context, List<HistoryDoc> data) {
    final filtered = _filterComics(data);
    if (data.isEmpty) {
      return ListView(
        padding: widget.padding,
        children: const [SizedBox(height: 260, child: Empty())],
      );
    }
    return CommonTMIList(
      safeArea: false,
      padding: widget.padding,
      header: _header(context),
      emptyPage: filtered.isEmpty ? const Empty() : null,
      onSecondaryTapUp: widget.folder == null ? null : _showContextMenu,
      comics: filtered,
    );
  }

  @override
  Widget build(BuildContext context) {
    return switch (_getFolderComicsHandler.state) {
      Success(:final data) => _buildContent(context, data),
      Error(:final error) => ListView(
        padding: widget.padding,
        children: [
          SizedBox(
            height: 260,
            child: ErrorPage(
              errorMessage: error.toString(),
              onRetry: _getFolderComicsHandler.refresh,
            ),
          ),
        ],
      ),
      _ => ListView(
        padding: widget.padding,
        children: const [SizedBox(height: 240, child: MiuixLoadingView())],
      ),
    };
  }
}
