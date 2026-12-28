import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/categories/categories.dart';
import 'package:haka_comic/views/home/navigation.dart';
import 'package:haka_comic/views/mine/mine.dart';

class Home extends StatefulWidget {
  const Home({super.key});

  @override
  State<Home> createState() => _HomeState();
}

class _HomeState extends State<Home> {
  int _selectedIndex = 0;

  Widget _buildAppNavigationBar() => AppNavigationBar(
    selectedIndex: _selectedIndex,
    onDestinationSelected: (int index) {
      setState(() {
        _selectedIndex = index;
      });
    },
  );

  @override
  Widget build(BuildContext context) {
    final isMobile = UiMode.m1(context);
    final media = MediaQuery.of(context);
    // 与旧页面骨架的沉浸式行为保持一致：即使“我的”页顶栏透明、内容绘制到
    // 顶栏下方，其内部仍以完整顶栏高度作为顶部内边距，头像头部因此不会被
    // 顶栏文字遮挡；底部则让出导航栏高度。
    final body = Row(
      children: [
        if (!isMobile) _buildAppNavigationBar(),
        Expanded(
          child: IndexedStack(
            index: _selectedIndex,
            children: const [Categories(), Mine()],
          ),
        ),
      ],
    );
    return MiuixScaffold(
      topBar: isMobile ? AppHeaderBar(selectedIndex: _selectedIndex) : null,
      bottomBar: isMobile ? _buildAppNavigationBar() : null,
      content: (padding) {
        return MediaQuery(
          data: media.copyWith(
            padding: EdgeInsets.fromLTRB(
              media.padding.left,
              padding.top,
              media.padding.right,
              padding.bottom,
            ),
          ),
          child: body,
        );
      },
    );
  }
}
