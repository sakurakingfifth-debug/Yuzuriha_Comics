import 'package:flutter/widgets.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/views/comics/list_item.dart';
import 'package:haka_comic/views/comics/simple_list_item.dart';
import 'package:haka_comic/views/comics/tmi_list.dart';
import 'package:haka_comic/views/settings/browse_mode.dart';

class CommonTMIList extends StatelessWidget {
  const CommonTMIList({
    super.key,
    required this.comics,
    this.pageSelectorBuilder,
    this.emptyPage,
    this.controller,
    this.footerBuilder,
    this.onSecondaryTapUp,
    this.onItemSelected,
    this.selectedCids,
    this.onItemLongPress,
  });

  final List<ComicBase> comics;

  final Widget Function(BuildContext)? pageSelectorBuilder;

  final Widget? emptyPage;

  final Widget Function(BuildContext)? footerBuilder;

  final ScrollController? controller;

  final void Function(dynamic, ComicBase)? onItemSelected;

  /// Desktop secondary-click handler (receives the clicked comic and the
  /// global pointer position) used to show a Miuix context menu.
  final void Function(ComicBase item, Offset globalPosition)? onSecondaryTapUp;

  final Set<String>? selectedCids;

  final void Function(ComicBase)? onItemLongPress;

  bool get isSimpleMode => AppConf().comicBlockMode == ComicBlockMode.simple;

  @override
  Widget build(BuildContext context) {
    if (comics.isEmpty && emptyPage != null) {
      return SafeArea(
        child: Center(child: SingleChildScrollView(child: emptyPage)),
      );
    }

    return TMIList(
      controller: controller,
      itemCount: comics.length,
      pageSelectorBuilder: pageSelectorBuilder,
      footerBuilder: footerBuilder,
      itemBuilder: (context, index) {
        final item = comics[index];
        final key = ValueKey(item.uid);
        final isSelected = selectedCids?.contains(item.uid) ?? false;
        final isSelecting = selectedCids != null;
        final void Function(dynamic, ComicBase)? itemSelected = isSelecting
            ? (_, _) => onItemSelected?.call(null, item)
            : onItemSelected;

        Widget child = isSimpleMode
            ? SimpleListItem(
                doc: item,
                key: key,
                onItemSelected: itemSelected,
                onSecondaryTapUp: onSecondaryTapUp == null
                    ? null
                    : (position) => onSecondaryTapUp!(item, position),
                isSelected: isSelected,
                isSelecting: isSelecting,
              )
            : ListItem(
                doc: item,
                key: key,
                onItemSelected: itemSelected,
                onSecondaryTapUp: onSecondaryTapUp == null
                    ? null
                    : (position) => onSecondaryTapUp!(item, position),
                isSelected: isSelected,
                isSelecting: isSelecting,
              );

        if (onItemLongPress != null) {
          child = GestureDetector(
            behavior: HitTestBehavior.translucent,
            onLongPress: () => onItemLongPress!(item),
            onSecondaryTapUp: onSecondaryTapUp == null
                ? null
                : (details) => onSecondaryTapUp!(item, details.globalPosition),
            child: child,
          );
        }

        return child;
      },
    );
  }
}
