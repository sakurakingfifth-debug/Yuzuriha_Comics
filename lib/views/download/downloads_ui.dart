import 'dart:async';
import 'dart:io';

import 'package:flutter/foundation.dart' show mergeSort;
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/utils/comic_exporter.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/loader.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/download/background_downloader.dart';
import 'package:haka_comic/views/download/download_storage.dart';
import 'package:haka_comic/views/download/local_comic_importer.dart';
import 'package:haka_comic/views/reader/state/comic_state.dart';
import 'package:haka_comic/widgets/empty.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_image.dart';
import 'package:material_ui/material_ui.dart' show Icon, IconData, Icons;

typedef _DownloadTaskAction = ({
  IconData icon,
  void Function(String taskId) action,
});

enum DownloadTaskSortOrder {
  oldestFirst('旧到新'),
  newestFirst('新到旧');

  const DownloadTaskSortOrder(this.label);

  final String label;

  static DownloadTaskSortOrder fromName(String? name) {
    return values.firstWhere(
      (value) => value.name == name,
      orElse: () => oldestFirst,
    );
  }
}

_DownloadTaskAction _resolveDownloadTaskAction(DownloadTaskStatus status) {
  return switch (status) {
    DownloadTaskStatus.paused => (
      icon: Icons.play_arrow,
      action: BackgroundDownloader.resumeTask,
    ),
    DownloadTaskStatus.downloading => (
      icon: Icons.pause,
      action: BackgroundDownloader.pauseTask,
    ),
    DownloadTaskStatus.error => (
      icon: Icons.refresh,
      action: BackgroundDownloader.resumeTask,
    ),
    _ => (icon: Icons.error, action: (_) {}),
  };
}

class Downloads extends StatefulWidget {
  const Downloads({
    super.key,
    this.taskStream,
    this.speedStream,
    this.onRequestTasks,
  });

  final Stream<List<ComicDownloadTask>>? taskStream;
  final Stream<int>? speedStream;
  final VoidCallback? onRequestTasks;

  @override
  State<Downloads> createState() => _DownloadsState();
}

class _DownloadsState extends State<Downloads> {
  List<ComicDownloadTask> tasks = [];
  late final StreamSubscription _subscription;
  late final StreamSubscription<int> _speedSubscription;
  late final StreamSubscription<void> _storageSubscription;
  final _searchController = TextEditingController();
  final _searchFocusNode = FocusNode();
  bool _isSearching = false;
  bool _isSelecting = false;
  Set<String> _selectedTaskIds = {};
  int _downloadSpeed = 0;
  DownloadStorage? _storage;
  late DownloadTaskSortOrder _sortOrder = AppConf().downloadTaskSortOrder;

  @override
  void initState() {
    super.initState();
    _resolveStorage();
    _subscription =
        (widget.taskStream ?? BackgroundDownloader.streamController.stream)
            .listen(_onTasksChanged);
    _speedSubscription =
        (widget.speedStream ??
                BackgroundDownloader.speedStreamController.stream)
            .listen((speed) => setState(() => _downloadSpeed = speed));
    _storageSubscription = BackgroundDownloader.storageChangeStream.listen(
      (_) => _resolveStorage(),
    );
    (widget.onRequestTasks ?? BackgroundDownloader.getTasks).call();
  }

  @override
  void dispose() {
    _subscription.cancel();
    _speedSubscription.cancel();
    _storageSubscription.cancel();
    _searchController.dispose();
    _searchFocusNode.dispose();
    super.dispose();
  }

  /// 本地导入漫画的封面以“相对 download 根目录”的形式存库，展示时在此拼回绝对路径，
  /// 规避应用沙盒目录变化导致绝对路径失效。
  Future<void> _resolveStorage() async {
    final storage = await DownloadStorage.load();
    if (mounted) {
      setState(() => _storage = storage);
    }
  }

  void _onTasksChanged(List<ComicDownloadTask> event) {
    // 仅排序展示副本，添加时间相同时保留下载队列的相对顺序。
    final sorted = event.toList();
    mergeSort(
      sorted,
      compare: (a, b) => a.lastChapterAddedAt.compareTo(b.lastChapterAddedAt),
    );
    setState(() {
      tasks = sorted;
      if (_selectedTaskIds.isNotEmpty) {
        _selectedTaskIds.retainAll(
          _filterByTitle(tasks).map((task) => task.comic.id),
        );
      }
    });
  }

  List<ComicDownloadTask> get _selectedTasks {
    return tasks
        .where((task) => _selectedTaskIds.contains(task.comic.id))
        .toList();
  }

  Iterable<ComicDownloadTask> _filterByTitle(
    Iterable<ComicDownloadTask> items,
  ) {
    final keyword = _searchController.text.trim().toLowerCase();
    if (keyword.isEmpty) return items;
    return items.where(
      (task) => task.comic.title.toLowerCase().contains(keyword),
    );
  }

  List<ComicDownloadTask> get _displayTasks {
    final ordered = switch (_sortOrder) {
      DownloadTaskSortOrder.oldestFirst => tasks,
      DownloadTaskSortOrder.newestFirst => tasks.reversed,
    };
    final filtered = _filterByTitle(ordered);
    return filtered is List<ComicDownloadTask> ? filtered : filtered.toList();
  }

  void _toggleSearch() {
    setState(() => _isSearching = !_isSearching);
    if (_isSearching) {
      _searchFocusNode.requestFocus();
    } else {
      _searchFocusNode.unfocus();
      _searchController.clear();
    }
  }

  Widget _buildSearchField() {
    return MiuixTextField(
      controller: _searchController,
      focusNode: _searchFocusNode,
      label: '按标题筛选',
      useLabelAsPlaceholder: true,
      singleLine: true,
      textInputAction: TextInputAction.search,
      insideMargin: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
      cornerRadius: 16,
      trailingIcon: _searchController.text.isEmpty
          ? null
          : _TooltipIconButton(
              tooltip: '清空',
              icon: Icons.clear,
              onPressed: () {
                setState(_searchController.clear);
                _searchFocusNode.requestFocus();
              },
            ),
      onChanged: (_) => setState(() {}),
    );
  }

  void _setSortOrder(DownloadTaskSortOrder sortOrder) {
    if (_sortOrder == sortOrder) {
      return;
    }

    setState(() => _sortOrder = sortOrder);
    AppConf().downloadTaskSortOrder = sortOrder;
  }

  Future<void> _importLocalComic() async {
    PickedLocalComicSource? source;

    try {
      source = await LocalComicImporter.pickSource();
      if (source == null) {
        return;
      }

      Loader.show();

      final task = await LocalComicImporter.importSource(
        source,
        existingTitles: tasks.map((task) => task.comic.title),
      );

      BackgroundDownloader.importCompletedTask(task);
      Toast.show(message: '导入成功');
    } on LocalComicImportException catch (e) {
      Toast.show(message: e.message);
    } catch (e, st) {
      Log.e('Import local comic failed', error: e, stackTrace: st);
      Toast.show(message: '导入失败');
    } finally {
      if (source != null) {
        try {
          await LocalComicImporter.cleanupSource(source);
        } catch (e, st) {
          Log.e(
            'Cleanup local comic import source failed',
            error: e,
            stackTrace: st,
          );
        }
      }

      Loader.hide();
    }
  }

  void clearTasks() async {
    final result = await showMiuixConfirmDialog(
      context: context,
      title: '确认删除',
      message: '是否删除选中的下载任务？',
      confirmText: '删除',
      cancelText: '取消',
      destructive: true,
    );

    if (result) {
      BackgroundDownloader.deleteTasks(_selectedTaskIds.toList());
      close();
    }
  }

  bool get _canExportSelectedTasks {
    return _selectedTaskIds.isNotEmpty && isAllCompleted;
  }

  Future<({List<ComicExportItem> items, List<String> cleanupPaths})>
  _getSelectedExportItems() async {
    final storage = _storage ?? await DownloadStorage.load();
    final cleanupPaths = <String>[];
    final items = <ComicExportItem>[];
    try {
      for (final task in _selectedTasks) {
        final relativePath = task.comic.title.legalized;
        final sourcePath =
            storage.absoluteFilePath(relativePath) ??
            await storage.materializeDirectory(relativePath);
        if (storage.isAndroidSaf) cleanupPaths.add(sourcePath);
        items.add((fileStem: relativePath, sourceFolderPath: sourcePath));
      }
      return (items: items, cleanupPaths: cleanupPaths);
    } catch (_) {
      await _cleanupMaterializedExports(cleanupPaths);
      rethrow;
    }
  }

  Future<void> _exportSelectedTasks({required ExportFileType type}) async {
    ({List<ComicExportItem> items, List<String> cleanupPaths})? prepared;
    try {
      prepared = await _getSelectedExportItems();
      if (!mounted) return;
      await ComicExporter.export(
        context: context,
        items: prepared.items,
        type: type,
        onComplete: close,
      );
    } catch (error, stackTrace) {
      Log.e(
        'Prepare downloaded comics for export failed',
        error: error,
        stackTrace: stackTrace,
      );
      Toast.show(message: '无法读取下载文件，请检查下载位置权限');
    } finally {
      await _cleanupMaterializedExports(prepared?.cleanupPaths ?? const []);
    }
  }

  Future<void> _cleanupMaterializedExports(List<String> paths) async {
    for (final path in paths) {
      final directory = Directory(path);
      if (await directory.exists()) {
        await directory.delete(recursive: true);
      }
    }
  }

  VoidCallback? exportFile({required ExportFileType type}) {
    if (!_canExportSelectedTasks) {
      return null;
    }

    return () => _exportSelectedTasks(type: type);
  }

  void close() {
    setState(() {
      _isSelecting = false;
      _selectedTaskIds.clear();
    });
  }

  bool get isAllCompleted => _selectedTasks.every(
    (task) => task.status == DownloadTaskStatus.completed,
  );

  Future<void> _showContextMenu(ComicDownloadTask task, Offset position) async {
    final value = await showMiuixContextMenu<String>(
      context: context,
      globalPosition: position,
      options: const [
        MiuixMenuOption(value: 'copy', label: '复制标题', icon: Icons.copy),
        MiuixMenuOption(value: 'select', label: '选中该项', icon: Icons.check),
        MiuixMenuOption(value: 'details', label: '查看详情', icon: Icons.details),
      ],
    );
    if (!mounted || value == null) return;
    await _onContextMenuItemPress(value, task);
  }

  Future<void> _onContextMenuItemPress(
    String value,
    ComicDownloadTask task,
  ) async {
    switch (value) {
      case 'copy':
        final title = task.comic.title;
        await Clipboard.setData(ClipboardData(text: title));
        Toast.show(message: '已复制');
        break;
      case 'select':
        setState(() {
          _isSelecting = true;
          _selectedTaskIds.add(task.comic.id);
        });
        break;
      case 'details':
        if (task.source == DownloadTaskSource.import) {
          Toast.show(message: '导入漫画没有详情');
          return;
        }

        context.push('/details/${task.comic.id}');
    }
  }

  void _startReader(ComicDownloadTask task) async {
    if (task.status != DownloadTaskStatus.completed) {
      Toast.show(message: '任务未完成');
      return;
    }
    final chapters = task.chapters.map((e) => e.toChapter()).toList();

    chapters.sort((a, b) => a.order.compareTo(b.order));

    final helper = ReadRecordHelper();

    final record = await helper.query(task.comic.id);

    var pageNo = 0;
    var chapter = chapters.firstWhereOrNull((e) => e.id == record?.chapterId);

    if (chapter != null) {
      pageNo = record!.pageNo;
    }

    if (!mounted) return;
    context.push(
      '/reader',
      extra: ComicState(
        id: task.comic.id,
        title: task.comic.title,
        chapters: chapters,
        pageNo: pageNo,
        chapter: chapter ?? chapters.first,
        type: ReaderType.local,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final width = context.width;
    final displayTasks = _displayTasks;
    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (didPop) return;
        if (_isSelecting) {
          close();
        } else if (_isSearching) {
          _toggleSearch();
        } else {
          context.pop();
        }
      },
      child: MiuixScaffold(
        topBar: _isSelecting
            ? _SelectionTopBar(
                selectedCount: _selectedTaskIds.length,
                onClose: close,
                onDeselectAll: () => setState(() => _selectedTaskIds.clear()),
                onSelectAll: () => setState(
                  () => _selectedTaskIds = displayTasks
                      .map((e) => e.comic.id)
                      .toSet(),
                ),
                onInvertSelection: () {
                  final allIds = displayTasks.map((e) => e.comic.id).toSet();
                  setState(() {
                    _selectedTaskIds = allIds.difference(_selectedTaskIds);
                  });
                },
              )
            : _NormalTopBar(
                searchField: _isSearching ? _buildSearchField() : null,
                onToggleSearch: _toggleSearch,
                onEnterSelection: () => setState(() => _isSelecting = true),
                onImportLocalComic: _importLocalComic,
                sortOrder: _sortOrder,
                onSortOrderChanged: _setSortOrder,
              ),
        bottomBar: _isSelecting
            ? _SelectionFooter(
                onExportPdf: exportFile(type: ExportFileType.pdf),
                onExportZip: exportFile(type: ExportFileType.zip),
                onDelete: _selectedTaskIds.isEmpty ? null : clearTasks,
              )
            : null,
        content: (padding) => CustomScrollView(
          slivers: [
            SliverPadding(
              padding: EdgeInsets.fromLTRB(
                12 + padding.left,
                padding.top + 8,
                12 + padding.right,
                padding.bottom + 24,
              ),
              sliver: SliverMainAxisGroup(
                slivers: [
                  if (displayTasks.isEmpty)
                    SliverToBoxAdapter(
                      child: tasks.isEmpty
                          ? const Empty()
                          : SizedBox(
                              height: 200,
                              child: Center(
                                child: MiuixText(
                                  '没有匹配的下载任务',
                                  style: context.miuixText.body1.copyWith(
                                    color: context
                                        .miuixColors
                                        .onSurfaceVariantSummary,
                                  ),
                                ),
                              ),
                            ),
                    ),
                  SliverGrid.builder(
                    gridDelegate: SliverGridDelegateWithMaxCrossAxisExtent(
                      maxCrossAxisExtent: UiMode.m1(context)
                          ? width
                          : UiMode.m2(context)
                          ? width / 2
                          : width / 3,
                      mainAxisSpacing: 5,
                      crossAxisSpacing: 5,
                      childAspectRatio: 2.5,
                    ),
                    itemBuilder: (context, index) {
                      final task = displayTasks[index];
                      final isSelected = _selectedTaskIds.contains(
                        task.comic.id,
                      );
                      return _DownloadTaskItem(
                        task: task,
                        isSelecting: _isSelecting,
                        isSelected: isSelected,
                        storage: _storage,
                        onTap: () {
                          if (_isSelecting) {
                            setState(() {
                              if (isSelected) {
                                _selectedTaskIds.remove(task.comic.id);
                              } else {
                                _selectedTaskIds.add(task.comic.id);
                              }
                            });
                          } else {
                            _startReader(task);
                          }
                        },
                        onSecondaryTapUp: (position) =>
                            _showContextMenu(task, position),
                        downloadSpeed: _downloadSpeed,
                      );
                    },
                    itemCount: displayTasks.length,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SelectionTopBar extends StatelessWidget {
  final int selectedCount;
  final VoidCallback onClose;
  final VoidCallback onDeselectAll;
  final VoidCallback onSelectAll;
  final VoidCallback onInvertSelection;

  const _SelectionTopBar({
    required this.selectedCount,
    required this.onClose,
    required this.onDeselectAll,
    required this.onSelectAll,
    required this.onInvertSelection,
  });

  @override
  Widget build(BuildContext context) {
    return MiuixSmallTopAppBar(
      title: '$selectedCount',
      navigationIcon: MiuixIconButton(
        onPressed: onClose,
        child: const Icon(Icons.close, size: 24),
      ),
      actions: [
        MiuixIconButton(
          onPressed: onDeselectAll,
          child: const Icon(Icons.deselect, size: 22),
        ),
        MiuixIconButton(
          onPressed: onSelectAll,
          child: const Icon(Icons.select_all, size: 22),
        ),
        MiuixIconButton(
          onPressed: onInvertSelection,
          child: const Icon(Icons.repeat, size: 22),
        ),
      ],
    );
  }
}

class _NormalTopBar extends StatelessWidget {
  final Widget? searchField;
  final VoidCallback onToggleSearch;
  final VoidCallback onEnterSelection;
  final VoidCallback onImportLocalComic;
  final DownloadTaskSortOrder sortOrder;
  final ValueChanged<DownloadTaskSortOrder> onSortOrderChanged;

  const _NormalTopBar({
    required this.searchField,
    required this.onToggleSearch,
    required this.onEnterSelection,
    required this.onImportLocalComic,
    required this.sortOrder,
    required this.onSortOrderChanged,
  });

  Future<void> _showSortMenu(BuildContext context) async {
    final selected = await showMiuixActionSheet<DownloadTaskSortOrder>(
      context: context,
      title: '排序',
      selected: sortOrder,
      options: [
        for (final order in DownloadTaskSortOrder.values)
          MiuixMenuOption(value: order, label: order.label),
      ],
    );
    if (selected == null || !context.mounted) return;
    onSortOrderChanged(selected);
  }

  @override
  Widget build(BuildContext context) {
    final isSearching = searchField != null;
    return MiuixSmallTopAppBar(
      title: isSearching ? '' : '我的下载',
      navigationIcon: isSearching
          ? MiuixIconButton(
              onPressed: onToggleSearch,
              child: const Icon(Icons.chevron_left_rounded, size: 26),
            )
          : Navigator.of(context).canPop()
          ? MiuixIconButton(
              onPressed: () => Navigator.of(context).maybePop(),
              child: const Icon(Icons.chevron_left_rounded, size: 26),
            )
          : null,
      actions: [
        if (!isSearching) ...[
          _TooltipIconButton(
            tooltip: '按标题筛选',
            icon: Icons.search,
            onPressed: onToggleSearch,
          ),
          _TooltipIconButton(
            tooltip: '导入漫画',
            icon: Icons.file_upload,
            onPressed: onImportLocalComic,
          ),
        ],
        _TooltipIconButton(
          tooltip: '排序',
          icon: Icons.sort,
          onPressed: () => _showSortMenu(context),
        ),
        MiuixIconButton(
          onPressed: onEnterSelection,
          child: const Icon(Icons.checklist_rtl, size: 22),
        ),
      ],
      bottomContent: isSearching
          ? Padding(
              padding: const EdgeInsets.fromLTRB(12, 4, 12, 10),
              child: searchField,
            )
          : null,
    );
  }
}

class _SelectionFooter extends StatelessWidget {
  final VoidCallback? onExportPdf;
  final VoidCallback? onExportZip;
  final VoidCallback? onDelete;

  const _SelectionFooter({
    required this.onExportPdf,
    required this.onExportZip,
    required this.onDelete,
  });

  Widget _action({
    required IconData icon,
    required String label,
    required VoidCallback? onPressed,
    required MiuixButtonColors colors,
  }) {
    final enabled = onPressed != null;
    final contentColor = enabled
        ? colors.contentColor
        : colors.disabledContentColor;
    return Expanded(
      child: MiuixButton(
        onPressed: onPressed,
        colors: colors,
        minHeight: 44,
        insideMargin: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 18, color: contentColor),
            const SizedBox(width: 6),
            Text(label),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final tonalColors = MiuixButtonColors(
      color: colors.tertiaryContainer,
      disabledColor: colors.disabledSecondaryVariant,
      contentColor: colors.onTertiaryContainer,
      disabledContentColor: colors.disabledOnSecondaryVariant,
    );
    final deleteColors = MiuixButtonColors(
      color: colors.error,
      disabledColor: colors.disabledSecondaryVariant,
      contentColor: colors.onError,
      disabledContentColor: colors.disabledOnSecondaryVariant,
    );
    return MiuixSurface(
      color: colors.surface,
      contentColor: colors.onSurface,
      child: SafeArea(
        top: false,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const MiuixHorizontalDivider(),
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 8, 12, 8),
              child: Row(
                children: [
                  _action(
                    icon: Icons.picture_as_pdf,
                    label: 'PDF',
                    onPressed: onExportPdf,
                    colors: tonalColors,
                  ),
                  const SizedBox(width: 8),
                  _action(
                    icon: Icons.folder_zip,
                    label: 'ZIP',
                    onPressed: onExportZip,
                    colors: tonalColors,
                  ),
                  const SizedBox(width: 8),
                  _action(
                    icon: Icons.delete_forever,
                    label: '删除',
                    onPressed: onDelete,
                    colors: deleteColors,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _TooltipIconButton extends StatelessWidget {
  final String tooltip;
  final IconData icon;
  final VoidCallback? onPressed;

  const _TooltipIconButton({
    required this.tooltip,
    required this.icon,
    required this.onPressed,
  });

  @override
  Widget build(BuildContext context) {
    return RawTooltip(
      semanticsTooltip: tooltip,
      ignorePointer: true,
      tooltipBuilder: (context, animation) {
        final colors = context.miuixColors;
        return FadeTransition(
          opacity: animation,
          child: MiuixSurface(
            color: colors.surfaceContainerHighest,
            contentColor: colors.onSurface,
            cornerRadius: 10,
            shadowElevation: 6,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              child: MiuixText(
                tooltip,
                style: context.miuixText.footnote1,
                maxLines: 1,
              ),
            ),
          ),
        );
      },
      child: MiuixIconButton(onPressed: onPressed, child: Icon(icon, size: 22)),
    );
  }
}

String _formatSpeed(int bytesPerSecond) {
  if (bytesPerSecond >= 1024 * 1024) {
    return '${(bytesPerSecond / (1024 * 1024)).toStringAsFixed(1)}MB/s';
  } else if (bytesPerSecond >= 1024) {
    return '${(bytesPerSecond / 1024).toStringAsFixed(0)}KB/s';
  }
  return '${bytesPerSecond}B/s';
}

class _DownloadTaskItem extends StatelessWidget {
  final ComicDownloadTask task;
  final bool isSelecting;
  final bool isSelected;
  final DownloadStorage? storage;
  final VoidCallback onTap;
  final void Function(Offset globalPosition) onSecondaryTapUp;
  final int downloadSpeed;

  const _DownloadTaskItem({
    required this.task,
    required this.isSelecting,
    required this.isSelected,
    required this.storage,
    required this.onTap,
    required this.onSecondaryTapUp,
    required this.downloadSpeed,
  });

  @override
  Widget build(BuildContext context) {
    final image = task.comic.image;
    final isImported = task.source == DownloadTaskSource.import;
    final cover = task.comic.cover;
    final card = MiuixCard(
      cornerRadius: 16,
      insideMargin: EdgeInsets.zero,
      onPressed: onTap,
      feedbackType: MiuixPressFeedbackType.sink,
      colors: isSelected
          ? MiuixCardColors(
              color: context.miuixColors.tertiaryContainer,
              contentColor: context.miuixColors.onTertiaryContainer,
            )
          : null,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 8, horizontal: 12),
        child: Row(
          children: [
            AspectRatio(
              aspectRatio: 90 / 130,
              child: isImported
                  ? _StoredCoverImage(storage: storage, relativePath: cover)
                  : UiImage(
                      url: image?.url ?? task.comic.cover,
                      cacheKey: image?.cacheKey,
                      cacheWidth: 180,
                      shape: .rectangle,
                      borderRadius: BorderRadius.circular(12),
                    ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  MiuixText(
                    task.comic.title,
                    style: context.miuixText.body2.copyWith(
                      fontWeight: FontWeight.w600,
                    ),
                    maxLines: 3,
                    overflow: TextOverflow.ellipsis,
                  ),
                  const Spacer(),
                  if (task.status.isOperable)
                    Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Builder(
                          builder: (_) {
                            final action = _resolveDownloadTaskAction(
                              task.status,
                            );
                            return MiuixIconButton(
                              onPressed: () {
                                action.action(task.comic.id);
                              },
                              child: Icon(action.icon, size: 22),
                            );
                          },
                        ),
                      ],
                    ),
                  Row(
                    spacing: 8,
                    children: [
                      MiuixText(
                        task.status.displayName,
                        style: context.miuixText.footnote1.copyWith(
                          color: context.miuixColors.primary,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      MiuixText(
                        '${task.completed} / ${task.total}',
                        style: context.miuixText.footnote1.copyWith(
                          color: context.miuixColors.onSurfaceVariantSummary,
                        ),
                      ),
                      if (task.status == DownloadTaskStatus.downloading)
                        MiuixText(
                          _formatSpeed(downloadSpeed),
                          style: context.miuixText.footnote1.copyWith(
                            color: context.miuixColors.onSurfaceVariantSummary,
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 5),
                  MiuixLinearProgressIndicator(
                    progress: task.total == 0
                        ? null
                        : task.completed / task.total,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
    return GestureDetector(
      key: ValueKey(task.comic.id),
      behavior: HitTestBehavior.translucent,
      onSecondaryTapUp: isSelecting
          ? null
          : (details) => onSecondaryTapUp(details.globalPosition),
      child: card,
    );
  }
}

class _LocalCoverImage extends StatelessWidget {
  const _LocalCoverImage({required this.path});

  final String? path;

  @override
  Widget build(BuildContext context) {
    final coverPath = path;
    if (coverPath == null || coverPath.isEmpty) {
      return _placeholder(context);
    }

    return ClipRRect(
      borderRadius: BorderRadius.circular(12),
      child: Image.file(
        File(coverPath),
        fit: BoxFit.cover,
        errorBuilder: (_, _, _) => _placeholder(context),
      ),
    );
  }

  Widget _placeholder(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(12),
      child: ColoredBox(
        color: context.miuixColors.surfaceContainerHigh,
        child: const Center(child: Icon(Icons.broken_image)),
      ),
    );
  }
}

class _StoredCoverImage extends StatelessWidget {
  const _StoredCoverImage({required this.storage, required this.relativePath});

  final DownloadStorage? storage;
  final String relativePath;
  static final Map<String, Future<String?>> _materializedCovers = {};

  @override
  Widget build(BuildContext context) {
    final currentStorage = storage;
    if (currentStorage == null || relativePath.isEmpty) {
      return const _LocalCoverImage(path: null);
    }

    final localPath = currentStorage.absoluteFilePath(relativePath);
    if (localPath != null) return _LocalCoverImage(path: localPath);

    final cacheKey = '${currentStorage.androidTreeUri}|$relativePath';
    return FutureBuilder<String?>(
      future: _materializedCovers.putIfAbsent(
        cacheKey,
        () => currentStorage.materializeFile(relativePath),
      ),
      builder: (_, snapshot) => _LocalCoverImage(path: snapshot.data),
    );
  }
}
