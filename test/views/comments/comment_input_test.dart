import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/comments/comment_input.dart';
import 'package:material_ui/material_ui.dart'
    show MaterialPageRoute, Scaffold, showModalBottomSheet;

import '../../helpers/miuix_test_host.dart';

void main() {
  late Completer<void> pending;
  late List<SendCommentPayload> requests;

  Future<void> openInput(WidgetTester tester) async {
    pending = Completer<void>();
    requests = [];
    await tester.pumpWidget(
      miuixTestApp(home: const Scaffold(body: Text('details'))),
    );
    final context = tester.element(find.text('details'));
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => const Scaffold(body: Text('comments')),
      ),
    );
    await tester.pumpAndSettle();
    showModalBottomSheet<void>(
      context: tester.element(find.text('comments')),
      isScrollControlled: true,
      builder: (_) => CommentInput(
        id: '1',
        handler: RequestHandlerWithParams<void, SendCommentPayload>((payload) {
          requests.add(payload);
          return pending.future;
        }, manual: true),
      ),
    );
    await tester.pumpAndSettle();
    expect(find.byType(MiuixTextField), findsOneWidget);
    await tester.enterText(find.byType(EditableText), 'hello');
    await tester.pump();
  }

  testWidgets('rapid send taps submit once and only close the input', (
    tester,
  ) async {
    await openInput(tester);
    await tester.tap(find.text('发送'));
    await tester.tap(find.text('发送'));
    expect(requests, hasLength(1));
    pending.complete();
    await tester.pumpAndSettle();
    expect(find.byType(CommentInput), findsNothing);
    expect(find.text('comments'), findsOneWidget);
  });

  testWidgets('send completing during cancellation leaves comments open', (
    tester,
  ) async {
    await openInput(tester);
    await tester.tap(find.text('发送'));
    await tester.pump();
    await tester.tap(find.text('取消'));
    await tester.pump();
    expect(find.byType(CommentInput), findsOneWidget);
    pending.complete();
    await tester.pumpAndSettle();
    expect(find.byType(CommentInput), findsNothing);
    expect(find.text('comments'), findsOneWidget);
  });
}
