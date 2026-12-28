import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/database/local_favorites_helper.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/local_favorites/folder_comics.dart';
import 'package:haka_comic/views/local_favorites/sort_folders.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class LocalFavorites extends StatefulWidget {
  const LocalFavorites({super.key});

  @override
  State<LocalFavorites> createState() => _LocalFavoritesState();
}

class _LocalFavoritesState extends State<LocalFavorites> with RequestMixin {
  LocalFolder? selectedFolder;
  bool isSearchingComic = false;
  bool _foldersOpen = false;
  late final _helper = LocalFavoritesHelper();
  late final _getFoldersHandler = _helper.getFoldersWithCount.useRequest(
    onSuccess: (data) {
      Log.i('Get local folders success', data.toString());
    },
    onError: (e) => Log.e('Get local folders error', error: e),
  );

  late final _getFavoritedComicCount = _helper.getFavoritedComicCount
      .useRequest(
        onSuccess: (data) {
          Log.i('Get favorited comic count success', data.toString());
        },
        onError: (e) => Log.e('Get favorited comic count error', error: e),
      );

  late final _createFolderHandler = _helper.createFolder.useRequest(
    manual: true,
    onSuccess: (data, name) {
      if (data) {
        Log.i('Create folder success', name);
        _getFoldersHandler.refresh();
      } else {
        Toast.show(message: '「$name」已存在');
        Log.i('Create folder failed. $name already exists', name);
      }
    },
    onError: (e, name) {
      Toast.show(message: '创建失败');
      Log.e('Create folder $name error', error: e);
    },
  );

  Future<void> _createFolder() async {
    final name = await showMiuixDialog<String>(
      context: context,
      builder: (dialogContext) =>
          const _FolderNameDialog(title: '新建收藏夹', confirmText: '新建'),
    );

    if (name == null || name.trim().isEmpty) return;

    _createFolderHandler.run(name.trim());
  }

  @override
  List<RequestHandler> registerHandler() => [
    _getFoldersHandler,
    _createFolderHandler,
    _deleteFolderHandler,
    _renameFolderHandler,
    _getFavoritedComicCount,
  ];

  Future<void> _sortFolders(List<LocalFolder> folders) async {
    final isSorted = await showMiuixBottomSheet<bool>(
      context: context,
      title: '排序',
      maxWidth: 560,
      builder: (_) => SortFolders(folders: folders),
    );

    if (isSorted == true) {
      _getFoldersHandler.refresh();
    }
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final isPhone = UiMode.m1(context);
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '本地收藏夹',
        navigationIcon: Navigator.of(context).canPop()
            ? MiuixIconButton(
                onPressed: () => context.pop(),
                child: const Icon(Icons.chevron_left_rounded, size: 26),
              )
            : null,
        actions: [
          if (isPhone)
            MiuixIconButton(
              onPressed: () => setState(() => _foldersOpen = !_foldersOpen),
              child: Icon(_foldersOpen ? Icons.close : Icons.folder_open),
            ),
        ],
      ),
      content: (padding) => Padding(
        padding: EdgeInsets.only(top: padding.top),
        child: MediaQuery.removePadding(
          context: context,
          removeTop: true,
          child: isPhone
              ? _buildPhoneBody(context, colors)
              : _buildWideBody(context, colors),
        ),
      ),
    );
  }

  Widget _buildWideBody(BuildContext context, MiuixColors colors) {
    return Row(
      spacing: 5,
      children: [
        Container(
          width: 270,
          decoration: BoxDecoration(
            border: Border(
              right: BorderSide(width: 2, color: colors.dividerLine),
            ),
          ),
          child: _buildFolders(),
        ),
        Expanded(child: FolderComics(folder: selectedFolder)),
      ],
    );
  }

  Widget _buildPhoneBody(BuildContext context, MiuixColors colors) {
    return Stack(
      children: [
        Positioned.fill(child: FolderComics(folder: selectedFolder)),
        if (_foldersOpen) ...[
          Positioned.fill(
            child: GestureDetector(
              behavior: HitTestBehavior.opaque,
              onTap: () => setState(() => _foldersOpen = false),
              child: ColoredBox(color: colors.windowDimming),
            ),
          ),
          Positioned(
            left: 0,
            top: 0,
            bottom: 0,
            width: 300,
            child: MiuixSurface(
              color: colors.surfaceContainer,
              contentColor: colors.onSurfaceContainer,
              shadowElevation: 12,
              child: _buildFolders(),
            ),
          ),
        ],
      ],
    );
  }

  late final _deleteFolderHandler = _helper.deleteFolder.useRequest(
    manual: true,
    onSuccess: (_, id) {
      Log.i('Delete folder success', id.toString());
      if (selectedFolder?.id == id) {
        selectedFolder = null;
      }
      _getFoldersHandler.refresh();
    },
    onError: (e, _) {
      Log.e('Delete folder error', error: e);
      Toast.show(message: '删除失败');
    },
  );

  late final _renameFolderHandler = _helper.renameFolder.useRequest(
    manual: true,
    onSuccess: (_, payload) {
      Log.i('Rename folder success', payload.id.toString());
      _getFoldersHandler.refresh();
    },
    onError: (e, _) {
      Log.e('Rename folder error', error: e);
      Toast.show(message: '重命名失败');
    },
  );

  Future<void> _showFolderContextMenu(
    LocalFolder folder,
    Offset position,
  ) async {
    final value = await showMiuixContextMenu<String>(
      context: context,
      globalPosition: position,
      options: const [
        MiuixMenuOption(value: 'rename', label: '重命名', icon: Icons.edit),
        MiuixMenuOption(value: 'delete', label: '删除', icon: Icons.delete),
      ],
    );
    if (!mounted || value == null) return;
    switch (value) {
      case 'rename':
        _renameFolder(folder);
        break;
      case 'delete':
        _deleteFolder(folder);
        break;
    }
  }

  // 类似于_createFolder，弹窗修改
  Future<void> _renameFolder(LocalFolder folder) async {
    if (_renameFolderHandler.state.loading) return;

    final name = await showMiuixDialog<String>(
      context: context,
      builder: (dialogContext) => _FolderNameDialog(
        title: '重命名收藏夹',
        initialValue: folder.name,
        confirmText: '确定',
      ),
    );

    final trimmed = name?.trim();
    if (trimmed == null || trimmed.isEmpty) return;
    if (trimmed == folder.name) return;

    final folders = _getFoldersHandler.state.data;
    final conflict =
        folders?.any((e) => e.id != folder.id && e.name.trim() == trimmed) ??
        false;
    if (conflict) {
      Toast.show(message: '「$trimmed」已存在');
      return;
    }

    _renameFolderHandler.run(RenameFolderPayload(id: folder.id, name: trimmed));
  }

  // 需要弹窗确认
  Future<void> _deleteFolder(LocalFolder folder) async {
    if (_deleteFolderHandler.state.loading) return;

    final ok = await showMiuixConfirmDialog(
      context: context,
      title: '确认删除',
      message:
          '确定删除收藏夹「${folder.name}」？\n'
          '删除后收藏夹中的漫画也将被删除。',
      confirmText: '删除',
      destructive: true,
    );

    if (!ok) return;

    _deleteFolderHandler.run(folder.id);
  }

  Widget _folderTile({
    required Key key,
    required String title,
    required int count,
    required bool selected,
    required VoidCallback onTap,
  }) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final foreground = selected ? colors.onTertiaryContainer : colors.onSurface;
    return Padding(
      key: key,
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
      child: MiuixPressable(
        onPressed: onTap,
        borderRadius: BorderRadius.circular(14),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
          decoration: BoxDecoration(
            color: selected ? colors.tertiaryContainer : null,
            borderRadius: BorderRadius.circular(14),
          ),
          child: Row(
            spacing: 10,
            children: [
              Icon(
                Icons.folder,
                size: 30,
                color: selected
                    ? colors.primary
                    : colors.onSurfaceVariantSummary,
              ),
              Expanded(
                child: MiuixText(
                  title,
                  style: text.headline2.copyWith(color: foreground),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ),
              MiuixText(
                '$count',
                style: text.body2.copyWith(
                  color: selected
                      ? colors.onTertiaryContainer
                      : colors.onSurfaceVariantSummary,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _folderActions(List<LocalFolder> data) {
    return Padding(
      padding: const .symmetric(horizontal: 8, vertical: 4),
      child: Row(
        spacing: 5,
        children: [
          const Spacer(),
          MiuixIconButton(
            onPressed: () => _sortFolders(data),
            child: const Icon(Icons.sort),
          ),
          MiuixIconButton(
            onPressed: _createFolderHandler.state.loading
                ? null
                : _createFolder,
            child: const Icon(Icons.add),
          ),
        ],
      ),
    );
  }

  void _selectFolder(LocalFolder? folder) {
    final isPhone = UiMode.m1(context);
    setState(() {
      selectedFolder = folder;
      if (isPhone) _foldersOpen = false;
    });
  }

  Widget _folderList(List<LocalFolder> data) {
    final total = _getFavoritedComicCount.state.data ?? 0;

    return Expanded(
      child: ListView.builder(
        padding: const EdgeInsets.only(bottom: 12),
        itemCount: data.length + 1,
        itemBuilder: (context, index) {
          if (index == 0) {
            return _folderTile(
              key: const ValueKey('all'),
              title: '全部',
              count: total,
              selected: selectedFolder == null,
              onTap: () {
                if (selectedFolder == null) {
                  if (UiMode.m1(context) && _foldersOpen) {
                    setState(() => _foldersOpen = false);
                  }
                  return;
                }
                _selectFolder(null);
              },
            );
          }

          final folder = data[index - 1];
          return GestureDetector(
            behavior: HitTestBehavior.translucent,
            onSecondaryTapUp: (details) =>
                _showFolderContextMenu(folder, details.globalPosition),
            child: _folderTile(
              key: ValueKey(folder.id),
              title: folder.name,
              count: folder.comicCount,
              selected: selectedFolder?.id == folder.id,
              onTap: () {
                if (selectedFolder?.id == folder.id) {
                  if (UiMode.m1(context) && _foldersOpen) {
                    setState(() => _foldersOpen = false);
                  }
                  return;
                }
                _selectFolder(folder);
              },
            ),
          );
        },
      ),
    );
  }

  Widget _buildFolders() {
    final colors = context.miuixColors;
    return SafeArea(
      child: switch (_getFoldersHandler.state) {
        Success(:final data) =>
          data.isEmpty
              ? Column(
                  spacing: 10,
                  mainAxisAlignment: .center,
                  children: [
                    MiuixText(
                      '没有收藏夹，新建一个？',
                      style: context.miuixText.body2.copyWith(
                        color: colors.onSurfaceVariantSummary,
                      ),
                    ),
                    MiuixTextButton('新建', onPressed: _createFolder),
                  ],
                )
              : Column(children: [_folderActions(data), _folderList(data)]),

        Error(:final error) => ErrorPage(
          errorMessage: error.toString(),
          onRetry: _getFoldersHandler.refresh,
        ),

        _ => const Center(child: MiuixCircularProgressIndicator()),
      },
    );
  }
}

class _FolderNameDialog extends StatefulWidget {
  const _FolderNameDialog({
    required this.title,
    required this.confirmText,
    this.initialValue = '',
  });

  final String title;
  final String confirmText;
  final String initialValue;

  @override
  State<_FolderNameDialog> createState() => _FolderNameDialogState();
}

class _FolderNameDialogState extends State<_FolderNameDialog> {
  late final TextEditingController _controller;

  @override
  void initState() {
    super.initState();
    _controller = TextEditingController(text: widget.initialValue);
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MiuixDialogCard(
      title: widget.title,
      content: MiuixTextField(
        controller: _controller,
        autofocus: true,
        singleLine: true,
        label: '输入收藏夹名称',
        useLabelAsPlaceholder: true,
        insideMargin: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        onSubmitted: (value) => Navigator.of(context).pop(value),
      ),
      actions: Row(
        children: [
          Expanded(
            child: MiuixTextButton(
              '取消',
              onPressed: () => Navigator.of(context).pop(),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: MiuixButton(
              onPressed: () => Navigator.of(context).pop(_controller.text),
              colors: MiuixButtonDefaults.buttonColorsPrimary(context),
              child: Text(widget.confirmText),
            ),
          ),
        ],
      ),
    );
  }
}
