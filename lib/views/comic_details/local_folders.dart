import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/database/local_favorites_helper.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/error_page.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:material_ui/material_ui.dart' show Icons;

class LocalFolders extends StatefulWidget {
  const LocalFolders({super.key, required this.comic});

  final Comic comic;

  @override
  State<LocalFolders> createState() => _LocalFoldersState();
}

class _LocalFoldersState extends State<LocalFolders> with RequestMixin {
  final _helper = LocalFavoritesHelper();

  late final _getFoldersHandler = _helper.getFoldersByComic.useRequest(
    defaultParams: widget.comic.id,
    onSuccess: (data, _) {
      Log.i('Get local folders success', data.toString());
    },
    onError: (e, _) => Log.e('Get local folders error', error: e),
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

  List<LocalFolderWithFavorited> cacheFolders = [];
  late final _toggleFolderHandler = _helper.toggleComicInFolder.useRequest(
    manual: true,
    onBefore: (payload) {
      final folders = _getFoldersHandler.state.data ?? [];
      cacheFolders = folders;
      _getFoldersHandler.mutate(
        folders.map((f) {
          if (f.id != payload.folderId) return f;
          final delta = f.favorited ? -1 : 1;
          final nextCount = f.comicCount + delta;
          return LocalFolderWithFavorited(
            id: f.id,
            name: f.name,
            sortOrder: f.sortOrder,
            createdAt: f.createdAt,
            updatedAt: f.updatedAt,
            comicCount: nextCount < 0 ? 0 : nextCount,
            favorited: !f.favorited,
          );
        }).toList(),
      );
    },
    onSuccess: (_, payload) {
      Log.i(
        'Toggle comic in folder success',
        '${payload.comic.id} in ${payload.folderId}',
      );
    },
    onError: (e, _) {
      Log.e('Toggle comic in folder error', error: e);
      Toast.show(message: '操作失败');
      _getFoldersHandler.mutate(cacheFolders);
    },
  );

  @override
  List<RequestHandler> registerHandler() => [
    _getFoldersHandler,
    _createFolderHandler,
    _toggleFolderHandler,
  ];

  Future<void> _createFolder() async {
    final name = await showMiuixDialog<String>(
      context: context,
      builder: (dialogContext) {
        String name = '';
        return MiuixDialogCard(
          title: '新建收藏夹',
          content: MiuixTextField(
            autofocus: true,
            singleLine: true,
            label: '输入收藏夹名称',
            useLabelAsPlaceholder: true,
            onChanged: (value) => name = value,
            onSubmitted: (value) => Navigator.of(dialogContext).pop(value),
          ),
          actions: Row(
            children: [
              Expanded(
                child: MiuixTextButton(
                  '取消',
                  onPressed: () => Navigator.of(dialogContext).pop(),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: MiuixButton(
                  onPressed: () => Navigator.of(dialogContext).pop(name),
                  colors: MiuixButtonDefaults.buttonColorsPrimary(
                    dialogContext,
                  ),
                  child: const Text('新建'),
                ),
              ),
            ],
          ),
        );
      },
    );

    if (name == null || name.trim().isEmpty) return;

    _createFolderHandler.run(name.trim());
  }

  void _retry() {
    _getFoldersHandler.refresh();
  }

  Widget _header(BuildContext context) {
    final busy = _createFolderHandler.state.loading;
    final colors = context.miuixColors;
    final iconColor = busy ? colors.disabledOnSurface : colors.onSurface;

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
      child: Row(
        children: [
          const SizedBox(width: 8),
          MiuixText(
            '收藏夹',
            style: context.miuixText.title4.copyWith(
              color: colors.onSurface,
              fontWeight: FontWeight.w600,
            ),
          ),
          const Spacer(),
          MiuixIconButton(
            onPressed: busy ? null : _retry,
            child: Icon(
              Icons.refresh,
              size: 22,
              color: iconColor,
              semanticLabel: '刷新',
            ),
          ),
          const SizedBox(width: 4),
          MiuixIconButton(
            onPressed: busy ? null : _createFolder,
            child: Icon(
              Icons.add,
              size: 22,
              color: iconColor,
              semanticLabel: '新建收藏夹',
            ),
          ),
        ],
      ),
    );
  }

  Widget _folderTile({
    required LocalFolderWithFavorited folder,
    required VoidCallback onTap,
  }) {
    final enabled = !_toggleFolderHandler.state.loading;
    final colors = context.miuixColors;
    return MiuixTooltipBox(
      tooltip: (context, scope) =>
          MiuixPlainTooltip(scope: scope, child: Text(folder.name)),
      child: MiuixCard(
        cornerRadius: 16,
        child: MiuixBasicComponent(
          title: folder.name,
          summary: '漫画：${folder.comicCount}',
          startAction: Icon(Icons.folder, size: 36, color: colors.primary),
          endActions: [
            MiuixCheckbox(value: folder.favorited, onChanged: (_) => onTap()),
          ],
          insideMargin: const EdgeInsets.symmetric(
            horizontal: 16,
            vertical: 10,
          ),
          onClick: enabled ? onTap : null,
          enabled: enabled,
        ),
      ),
    );
  }

  Widget _buildFolders(List<LocalFolderWithFavorited> folders) {
    if (folders.isEmpty) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          spacing: 12,
          children: [
            MiuixText(
              '没有收藏夹，新建一个？',
              style: context.miuixText.body1.copyWith(
                color: context.miuixColors.onSurfaceVariantSummary,
              ),
            ),
            MiuixButton(
              onPressed: _createFolderHandler.state.loading
                  ? null
                  : _createFolder,
              colors: MiuixButtonDefaults.buttonColorsPrimary(context),
              child: const Text('新建'),
            ),
          ],
        ),
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.fromLTRB(12, 8, 12, 8),
      itemCount: folders.length,
      separatorBuilder: (context, index) => const SizedBox(height: 8),
      itemBuilder: (context, index) {
        final folder = folders[index];
        return _folderTile(
          folder: folder,
          onTap: () {
            _toggleFolderHandler.run(
              ToggleComicInFolderPayload(
                comic: widget.comic,
                folderId: folder.id,
              ),
            );
          },
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    return switch (_getFoldersHandler.state) {
      Success(:final data) => Column(
        children: [
          _header(context),
          MiuixHorizontalDivider(color: context.miuixColors.dividerLine),
          Expanded(child: _buildFolders(data)),
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
            child: MiuixText(
              '勾选可将《${widget.comic.title}》加入/移除对应收藏夹',
              style: context.miuixText.footnote1.copyWith(
                color: context.miuixColors.outline,
              ),
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
      ),
      Error(:final error) => SizedBox(
        height: 280,
        child: ErrorPage(errorMessage: error.toString(), onRetry: _retry),
      ),
      _ => const SizedBox(
        height: 200,
        child: Center(
          child: MiuixCircularProgressIndicator(size: 26, strokeWidth: 3),
        ),
      ),
    };
  }
}
