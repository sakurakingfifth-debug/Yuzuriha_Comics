import 'package:flutter/widgets.dart';
import 'package:go_router/go_router.dart' hide Block;
import 'package:haka_comic/config/setup_config.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/views/settings/app_icon.dart';
import 'package:haka_comic/views/settings/auth.dart';
import 'package:haka_comic/views/settings/browse_mode.dart';
import 'package:haka_comic/views/settings/change_image_quality.dart';
import 'package:haka_comic/views/settings/change_password.dart';
import 'package:haka_comic/views/settings/clear_cache.dart';
import 'package:haka_comic/views/settings/comic_block_scale.dart';
import 'package:haka_comic/views/settings/download_path.dart';
import 'package:haka_comic/views/settings/logout.dart';
import 'package:haka_comic/views/settings/pager.dart';
import 'package:haka_comic/views/settings/theme.dart' as t;
import 'package:haka_comic/views/settings/theme_color.dart';
import 'package:haka_comic/views/settings/widgets/block.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';

class Settings extends StatelessWidget {
  const Settings({super.key});

  @override
  Widget build(BuildContext context) {
    return MiuixPageScaffold(
      title: '设置',
      subtitle: 'v${SetupConf.appVersionName}',
      content: (context, padding) => ListView(
        padding: EdgeInsets.fromLTRB(
          HkLayout.pageHorizontal + padding.left,
          padding.top + 8,
          HkLayout.pageHorizontal + padding.right,
          padding.bottom + 28,
        ),
        children: [
          Block(
            title: '账号与外观',
            children: [
              const t.Theme(),
              const ThemeColor(),
              if (isAndroid) const AppIcon(),
              const Auth(),
            ],
          ),
          const SizedBox(height: HkLayout.cardGap),
          Block(
            title: '哔咔',
            children: [
              const ChangePassword(),
              const ChangeImageQuality(),
              MenuListTile.withAction(
                title: '线路切换',
                onTap: () => context.push('/api_settings'),
              ),
              MenuListTile.withAction(
                title: '显示的分类',
                onTap: () => context.push('/visible_categories'),
                subtitle: const Text('可设置分类页显示哪些分类'),
              ),
              MenuListTile.withAction(
                title: '屏蔽',
                onTap: () => context.push('/block_settings'),
              ),
            ],
          ),
          const SizedBox(height: HkLayout.cardGap),
          const Block(
            title: '阅读与浏览',
            children: [BrowseMode(), Pager(), ComicBlockScale()],
          ),
          const SizedBox(height: HkLayout.cardGap),
          Block(
            title: '数据与备份',
            children: [
              MenuListTile.withAction(
                title: 'WebDAV',
                onTap: () => context.push('/webdav'),
              ),
              if (!isIOS) const DownloadPathSetting(),
              const ClearCache(),
            ],
          ),
          const SizedBox(height: HkLayout.cardGap),
          Block(
            title: '其他',
            children: [
              MenuListTile.withAction(
                title: '关于',
                onTap: () => context.push('/about'),
              ),
              MenuListTile.withAction(
                title: '日志',
                onTap: () => context.push('/logs'),
              ),
              MenuListTile.withAction(
                title: 'SOCKS5代理',
                onTap: () => context.push('/proxy_settings'),
              ),
              const Logout(),
            ],
          ),
        ],
      ),
    );
  }
}
