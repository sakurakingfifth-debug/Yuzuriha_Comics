import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/toast.dart';

class CollectAction extends StatefulWidget {
  const CollectAction({super.key, required this.id, required this.isFavorite});

  final String id;

  final bool isFavorite;

  @override
  State<CollectAction> createState() => _CollectActionState();
}

class _CollectActionState extends State<CollectAction>
    with SingleTickerProviderStateMixin {
  late bool _isFavorite;
  late AnimationController _controller;
  late Animation<double> _animation;

  late final handler = favoriteComic.useRequest(
    manual: true,
    onSuccess: (data, _) {
      Log.i('Favorite comic success', data.action);
    },
    onError: (e, _) {
      Log.e('Favorite comic error', error: e);
      Toast.show(message: '收藏失败');
      setState(() {
        _isFavorite = !_isFavorite;
      });
    },
  );

  @override
  void initState() {
    super.initState();

    _isFavorite = widget.isFavorite;

    _controller = AnimationController(
      duration: const Duration(milliseconds: 250),
      vsync: this,
    );

    _animation = TweenSequence<double>([
      TweenSequenceItem(tween: Tween(begin: 1.0, end: 1.3), weight: 1),
      TweenSequenceItem(tween: Tween(begin: 1.3, end: 1.0), weight: 1),
    ]).animate(CurvedAnimation(parent: _controller, curve: Curves.easeInOut));
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _handlePress() {
    setState(() {
      _isFavorite = !_isFavorite;
    });
    _controller.forward(from: 0);

    handler.run(widget.id);
  }

  @override
  Widget build(BuildContext context) {
    final colors = _isFavorite
        ? MiuixButtonDefaults.buttonColorsPrimary(context)
        : MiuixButtonDefaults.buttonColors(context);
    return MiuixButton(
      onPressed: _handlePress,
      colors: colors,
      minHeight: 52,
      cornerRadius: 16,
      insideMargin: const EdgeInsets.symmetric(horizontal: 8, vertical: 12),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          ScaleTransition(
            scale: _animation,
            // MiuixIcons: starred = outlined star, unstar = filled star.
            child: MiuixIcon(
              vector: _isFavorite
                  ? MiuixIcons.os4.unstar
                  : MiuixIcons.os4.starred,
              size: 19,
            ),
          ),
          const SizedBox(width: 5),
          Flexible(
            child: MiuixText(
              '收藏',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
