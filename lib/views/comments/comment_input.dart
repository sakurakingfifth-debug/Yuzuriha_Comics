import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/button.dart';

class CommentInput extends StatefulWidget {
  const CommentInput({super.key, required this.id, required this.handler});

  final String id;

  final RequestHandlerWithParams<void, SendCommentPayload> handler;

  @override
  State<CommentInput> createState() => _CommentInputState();
}

class _CommentInputState extends State<CommentInput> with RequestMixin {
  late final _handler = widget.handler;
  final _commentController = TextEditingController();

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  void dispose() {
    _commentController.dispose();
    super.dispose();
  }

  void _close() {
    if (ModalRoute.isCurrentOf(context) == true) {
      Navigator.of(context).pop();
    }
  }

  Future<void> _send(String content) async {
    if (_handler.state.loading || ModalRoute.isCurrentOf(context) != true) {
      return;
    }
    await _handler.run(SendCommentPayload(id: widget.id, content: content));
    if (mounted && _handler.state is Success) _close();
  }

  @override
  Widget build(BuildContext context) {
    final content = _commentController.text;

    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 12),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        spacing: 10,
        children: [
          MiuixTextField(
            controller: _commentController,
            label: '评论',
            useLabelAsPlaceholder: true,
            minLines: 3,
            maxLines: 10,
            keyboardType: TextInputType.multiline,
            autofocus: true,
            onChanged: (_) => setState(() {}),
          ),
          Row(
            spacing: 8,
            children: [
              const Spacer(),
              Button.text(onPressed: _close, child: const Text('取消')),
              Button.text(
                isLoading: _handler.state.loading,
                onPressed: content.isEmpty ? null : () => _send(content),
                child: const Text('发送'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
