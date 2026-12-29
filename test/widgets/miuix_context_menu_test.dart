import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icons;

import '../helpers/miuix_test_host.dart';

void main() {
  testWidgets('Miuix context menu opens at pointer and returns value', (
    tester,
  ) async {
    String? selected;
    await tester.pumpWidget(
      miuixTestApp(
        home: MiuixScaffold(
          content: (padding) => Center(
            child: MiuixButton(
              onPressed: () async {
                selected = await showMiuixContextMenu<String>(
                  context: tester.element(find.byType(MiuixButton)),
                  globalPosition: const Offset(120, 140),
                  options: const [
                    MiuixMenuOption(
                      value: 'copy',
                      label: '复制标题',
                      icon: Icons.copy,
                    ),
                    MiuixMenuOption(
                      value: 'delete',
                      label: '删除记录',
                      icon: Icons.delete,
                    ),
                  ],
                );
              },
              child: const Text('打开菜单'),
            ),
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.text('打开菜单'));
    await tester.pumpAndSettle();
    expect(find.text('复制标题'), findsOneWidget);
    expect(find.text('删除记录'), findsOneWidget);
    expect(find.byType(MiuixSurface), findsWidgets);
    await tester.tap(find.text('复制标题'));
    await tester.pumpAndSettle();
    expect(selected, 'copy');
    expect(find.text('删除记录'), findsNothing);
  });
}
