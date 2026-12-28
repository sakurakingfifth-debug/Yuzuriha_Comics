import 'dart:async';
import 'dart:io';

import 'package:flutter/foundation.dart' show mergeSort;
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/comic_exporter.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/loader.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/views/download/background_downloader.dart';
import 'package:haka_comic/views/download/download_storage.dart';
import 'package:haka_comic/views/download/local_comic_importer.dart';
import 'package:haka_comic/views/reader/state/comic_state.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/tag.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_image.dart';

typedef _DownloadTaskAction = ({
  MiuixVectorIcon icon,
  String tooltip,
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
      icon: MiuixIcons.os4.play,
      tooltip: '继续下载',
      action: BackgroundDownloader.resumeTask,
    ),
    DownloadTaskStatus.downloading => (
      icon: MiuixIcons.os4.pause,
      tooltip: '暂停下载',
      action: BackgroundDownloader.pauseTask,
    ),
    DownloadTaskStatus.error => (
      icon: AppIcons.refresh,
      tooltip: '重试',
      action: BackgroundDownloader.resumeTask,
    ),
    _ => (icon: AppIcons.info, tooltip: '任务状态', action: (_) {}),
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
    final next = !_isSearching;
    setState(() => _isSearching = next);
    if (next) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted && _isSearching) _searchFocusNode.requestFocus();
      });
    } else {
      _searchFocusNode.unfocus();
      _searchController.clear();
    }
  }

  Widget _buildSearchField() {
    final colors = context.miuixColors;
    return MiuixTextField(
      controller: _searchController,
      focusNode: _searchFocusNode,
      label: '按标题筛选',
      useLabelAsPlaceholder: true,
      singleLine: true,
      textInputAction: TextInputAction.search,
      leadingIcon: Padding(
        padding: const EdgeInsets.only(left: 14, right: 8),
        child: MiuixIcon(
          vector: AppIcons.search,
          size: 20,
          tint: colors.onSurfaceVariantSummary,
        ),
      ),
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 13),
      cornerRadius: HkLayout.fieldRadius,
      trailingIcon: _searchController.text.isEmpty
          ? null
          : _TooltipIconButton(
              tooltip: '清空',
              icon: AppIcons.clear,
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

  Future<void> _showSortMenu() async {
    final selected = await showMiuixActionSheet<DownloadTaskSortOrder>(
      context: context,
      title: '排序',
      selected: _sortOrder,
      options: [
        for (final order in DownloadTaskSortOrder.values)
          MiuixMenuOption(value: order, label: order.label),
      ],
    );
    if (selected == null || !mounted) return;
    _setSortOrder(selected);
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
      options: [
        MiuixMenuOption(
          value: 'copy',
          label: '复制标题',
          vectorIcon: AppIcons.copy,
        ),
        MiuixMenuOption(
          value: 'select',
          label: '选中该项',
          vectorIcon: MiuixIcons.os4.selectAll,
        ),
        MiuixMenuOption(
          value: 'details',
          label: '查看详情',
          vectorIcon: AppIcons.infoCircle,
        ),
        MiuixMenuOption(
          value: 'delete',
          label: '删除任务',
          vectorIcon: AppIcons.delete,
        ),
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
        break;
      case 'delete':
        await _deleteTask(task);
    }
  }

  Future<void> _deleteTask(ComicDownloadTask task) async {
    final confirmed = await showMiuixConfirmDialog(
      context: context,
      title: '确认删除',
      message: '是否删除该下载任务？',
      confirmText: '删除',
      cancelText: '取消',
      destructive: true,
    );
    if (!confirmed || !mounted) return;
    BackgroundDownloader.deleteTasks([task.comic.id]);
    Toast.show(message: '已删除');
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

  String _subtitle() {
    if (_isSelecting) return '已选任务';
    if (tasks.isEmpty) return '本地下载与导入';
    final count = '共 ${tasks.length} 个任务';
    final downloading = tasks.any(
      (task) => task.status == DownloadTaskStatus.downloading,
    );
    return downloading ? '$count · ${_formatSpeed(_downloadSpeed)}' : count;
  }

  Widget? _leadingOverride() {
    if (_isSelecting) {
      return MiuixGlassIconButton(
        onPressed: close,
        tooltip: '取消选择',
        semanticLabel: '取消选择',
        child: MiuixIcon(vector: AppIcons.close, size: 24),
      );
    }
    if (_isSearching) {
      return MiuixGlassIconButton(
        onPressed: _toggleSearch,
        tooltip: '退出搜索',
        semanticLabel: '退出搜索',
        child: MiuixIcon(vector: AppIcons.back, size: 24),
      );
    }
    return null;
  }

  List<Widget> _actions() {
    if (_isSelecting) {
      return [
        MiuixTopBarAction(
          icon: MiuixIcons.os4.remove,
          tooltip: '取消全选',
          onPressed: () => setState(() => _selectedTaskIds.clear()),
        ),
        MiuixTopBarAction(
          icon: MiuixIcons.os4.selectAll,
          tooltip: '全选',
          onPressed: () => setState(
            () => _selectedTaskIds = _displayTasks
                .map((task) => task.comic.id)
                .toSet(),
          ),
        ),
        MiuixTopBarAction(
          icon: MiuixIcons.os4.replace,
          tooltip: '反选',
          onPressed: () {
            final allIds = _displayTasks.map((task) => task.comic.id).toSet();
            setState(() {
              _selectedTaskIds = allIds.difference(_selectedTaskIds);
            });
          },
        ),
      ];
    }
    return [
      if (!_isSearching) ...[
        MiuixTopBarAction(
          icon: AppIcons.search,
          tooltip: '按标题筛选',
          onPressed: _toggleSearch,
        ),
        MiuixTopBarAction(
          icon: MiuixIcons.os4.import,
          tooltip: '导入漫画',
          onPressed: _importLocalComic,
        ),
      ],
      MiuixTopBarAction(
        icon: AppIcons.sort,
        tooltip: '排序',
        onPressed: _showSortMenu,
      ),
      MiuixTopBarAction(
        icon: MiuixIcons.os4.tasks,
        tooltip: '批量选择',
        onPressed: () => setState(() => _isSelecting = true),
      ),
    ];
  }

  @override
  Widget build(BuildContext context) {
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
      child: MiuixPageScaffold(
        title: _isSelecting ? '${_selectedTaskIds.length}' : '我的下载',
        subtitle: _subtitle(),
        leadingOverride: _leadingOverride(),
        actions: _actions(),
        bottomContent: _isSearching && !_isSelecting
            ? Padding(
                padding: const EdgeInsets.fromLTRB(12, 0, 12, 10),
                child: _buildSearchField(),
              )
            : null,
        bottomBar: _isSelecting
            ? _SelectionFooter(
                onExportPdf: exportFile(type: ExportFileType.pdf),
                onExportZip: exportFile(type: ExportFileType.zip),
                onDelete: _selectedTaskIds.isEmpty ? null : clearTasks,
              )
            : null,
        content: (context, padding) => _buildContent(context, padding),
      ),
    );
  }

  Widget _buildContent(BuildContext context, EdgeInsets padding) {
    final displayTasks = _displayTasks;
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 720),
        child: CustomScrollView(
          slivers: [
            SliverPadding(
              padding: EdgeInsets.fromLTRB(
                HkLayout.pageHorizontal + padding.left,
                padding.top + 8,
                HkLayout.pageHorizontal + padding.right,
                padding.bottom + 28,
              ),
              sliver: SliverMainAxisGroup(
                slivers: [
                  if (displayTasks.isEmpty)
                    SliverToBoxAdapter(child: _buildEmptyState(context)),
                  if (displayTasks.isNotEmpty) ...[
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(bottom: 8),
                        child: MiuixSectionTitle(
                          _isSearching
                              ? '筛选结果 · ${displayTasks.length}'
                              : '下载任务 · ${displayTasks.length}',
                        ),
                      ),
                    ),
                    SliverToBoxAdapter(
                      child: MiuixCard(
                        cornerRadius: HkLayout.cardRadius,
                        insideMargin: EdgeInsets.zero,
                        child: ClipRRect(
                          borderRadius: BorderRadius.circular(
                            HkLayout.cardRadius,
                          ),
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              for (final task in displayTasks)
                                _DownloadTaskRow(
                                  task: task,
                                  isSelecting: _isSelecting,
                                  isSelected: _selectedTaskIds.contains(
                                    task.comic.id,
                                  ),
                                  storage: _storage,
                                  downloadSpeed: _downloadSpeed,
                                  onTap: () {
                                    if (_isSelecting) {
                                      setState(() {
                                        if (_selectedTaskIds.contains(
                                          task.comic.id,
                                        )) {
                                          _selectedTaskIds.remove(
                                            task.comic.id,
                                          );
                                        } else {
                                          _selectedTaskIds.add(task.comic.id);
                                        }
                                      });
                                    } else {
                                      _startReader(task);
                                    }
                                  },
                                  onShowMenu: (position) =>
                                      _showContextMenu(task, position),
                                ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ],
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildEmptyState(BuildContext context) {
    if (tasks.isEmpty) {
      return SizedBox(
        height: 360,
        child: MiuixStatusView(
          title: '还没有下载',
          message: '在漫画详情页下载，或把本地漫画导入这里',
          icon: AppIcons.download,
          actionLabel: '导入本地漫画',
          onAction: _importLocalComic,
        ),
      );
    }
    return SizedBox(
      height: 300,
      child: MiuixStatusView(
        message: '没有匹配的下载任务',
        icon: AppIcons.filter,
        compact: true,
        actionLabel: '清空筛选',
        onAction: () {
          setState(_searchController.clear);
          _searchFocusNode.requestFocus();
        },
      ),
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
    required MiuixVectorIcon icon,
    required String label,
    required VoidCallback? onPressed,
    required MiuixButtonColors colors,
  }) {
    return Expanded(
      child: MiuixButton(
        onPressed: onPressed,
        colors: colors,
        cornerRadius: 16,
        minHeight: 52,
        insideMargin: const EdgeInsets.symmetric(horizontal: 10, vertical: 14),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            MiuixIcon(vector: icon, size: 18),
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
    final primaryColors = MiuixButtonDefaults.buttonColorsPrimary(context);
    final secondaryColors = MiuixButtonDefaults.buttonColors(context);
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
            MiuixHorizontalDivider(color: colors.dividerLine),
            Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 720),
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(
                    HkLayout.pageHorizontal,
                    10,
                    HkLayout.pageHorizontal,
                    10,
                  ),
                  child: Row(
                    children: [
                      _action(
                        icon: MiuixIcons.os4.file,
                        label: 'PDF',
                        onPressed: onExportPdf,
                        colors: primaryColors,
                      ),
                      const SizedBox(width: 8),
                      _action(
                        icon: MiuixIcons.os4.fileDownloads,
                        label: 'ZIP',
                        onPressed: onExportZip,
                        colors: secondaryColors,
                      ),
                      const SizedBox(width: 8),
                      _action(
                        icon: AppIcons.delete,
                        label: '删除',
                        onPressed: onDelete,
                        colors: deleteColors,
                      ),
                    ],
                  ),
                ),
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
  final MiuixVectorIcon icon;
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
      child: MiuixIconButton(
        onPressed: onPressed,
        child: MiuixIcon(vector: icon, size: 22),
      ),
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

class _DownloadTaskRow extends StatelessWidget {
  final ComicDownloadTask task;
  final bool isSelecting;
  final bool isSelected;
  final DownloadStorage? storage;
  final VoidCallback onTap;
  final void Function(Offset globalPosition) onShowMenu;
  final int downloadSpeed;

  const _DownloadTaskRow({
    required this.task,
    required this.isSelecting,
    required this.isSelected,
    required this.storage,
    required this.onTap,
    required this.onShowMenu,
    required this.downloadSpeed,
  });

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final image = task.comic.image;
    final isImported = task.source == DownloadTaskSource.import;
    final cover = task.comic.cover;
    final action = _resolveDownloadTaskAction(task.status);
    final isError = task.status == DownloadTaskStatus.error;
    final progress = task.total == 0 ? null : task.completed / task.total;
    final tagBackground = isError
        ? colors.errorContainer
        : isSelected
        ? colors.surface
        : null;
    final tagForeground = isError
        ? colors.error
        : isSelected
        ? colors.onTertiaryContainer
        : null;
    return GestureDetector(
      key: ValueKey(task.comic.id),
      behavior: HitTestBehavior.translucent,
      onSecondaryTapUp: isSelecting
          ? null
          : (details) => onShowMenu(details.globalPosition),
      child: MiuixPressable(
        onPressed: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 160),
          curve: Curves.easeOut,
          color: isSelected
              ? colors.tertiaryContainer
              : const Color(0x00000000),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              SizedBox(
                width: 60,
                height: 86,
                child: isImported
                    ? _StoredCoverImage(storage: storage, relativePath: cover)
                    : UiImage(
                        url: image?.url ?? task.comic.cover,
                        cacheKey: image?.cacheKey,
                        cacheWidth: 180,
                        width: 60,
                        height: 86,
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
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: text.headline1.copyWith(
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Wrap(
                      spacing: 8,
                      runSpacing: 4,
                      crossAxisAlignment: WrapCrossAlignment.center,
                      children: [
                        Tag(
                          tag: task.status.displayName,
                          size: TagSize.small,
                          color: tagBackground,
                          foregroundColor: tagForeground,
                        ),
                        MiuixText(
                          '${task.chapters.length} 章',
                          style: text.footnote1.copyWith(
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ),
                        MiuixText(
                          '${task.completed} / ${task.total}',
                          style: text.footnote1.copyWith(
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ),
                        if (task.status == DownloadTaskStatus.downloading)
                          MiuixText(
                            _formatSpeed(downloadSpeed),
                            style: text.footnote1.copyWith(
                              color: colors.onSurfaceVariantSummary,
                            ),
                          ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    MiuixLinearProgressIndicator(progress: progress),
                  ],
                ),
              ),
              const SizedBox(width: 6),
              SizedBox(
                height: 86,
                child: isSelecting
                    ? Center(
                        child: MiuixCheckbox(
                          value: isSelected,
                          onChanged: (_) => onTap(),
                        ),
                      )
                    : Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          if (task.status.isOperable)
                            _TooltipIconButton(
                              tooltip: action.tooltip,
                              icon: action.icon,
                              onPressed: () => action.action(task.comic.id),
                            ),
                          Builder(
                            builder: (buttonContext) => _TooltipIconButton(
                              tooltip: '更多操作',
                              icon: AppIcons.more,
                              onPressed: () {
                                final box =
                                    buttonContext.findRenderObject()
                                        as RenderBox?;
                                final position = box == null
                                    ? Offset.zero
                                    : box.localToGlobal(
                                        box.size.bottomRight(Offset.zero),
                                      );
                                onShowMenu(position);
                              },
                            ),
                          ),
                        ],
                      ),
              ),
            ],
          ),
        ),
      ),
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
    final colors = context.miuixColors;
    return ClipRRect(
      borderRadius: BorderRadius.circular(12),
      child: ColoredBox(
        color: colors.surfaceContainerHigh,
        child: Center(
          child: MiuixIcon(
            vector: AppIcons.image,
            size: 22,
            tint: colors.onSurfaceVariantSummary,
          ),
        ),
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
