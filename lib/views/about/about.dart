import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/config/setup_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class About extends StatefulWidget {
  const About({super.key});

  @override
  State<About> createState() => _AboutState();
}

class _AboutState extends State<About> with RequestMixin {
  String version = '';
  bool _checkUpdate = AppConf().checkUpdate;

  late final _handler = checkIsUpdated.useRequest(
    manual: true,
    onSuccess: (shouldCheckUpdate) {
      if (shouldCheckUpdate) {
        showUpdateDialog();
      } else {
        Toast.show(message: '当前已是最新版本');
      }
    },
    onError: (error) {
      Log.e('fetch release error', error: error);
      Toast.show(message: '获取版本信息失败');
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  Future<void> _launchURL(String url) async {
    final Uri uri = Uri.parse(url);
    if (!await launchUrl(uri)) {
      Toast.show(message: '无法打开链接');
    }
  }

  @override
  Widget build(BuildContext context) {
    final text = context.miuixText;
    final colors = context.miuixColors;
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '关于',
        navigationIcon: Navigator.of(context).canPop()
            ? Semantics(
                label: '返回',
                button: true,
                child: MiuixIconButton(
                  onPressed: () => Navigator.of(context).maybePop(),
                  child: const Icon(Icons.chevron_left_rounded, size: 26),
                ),
              )
            : null,
      ),
      content: (padding) {
        return ListView(
          padding: EdgeInsets.only(
            top: padding.top + 20,
            bottom: padding.bottom + 24,
            left: padding.left,
            right: padding.right,
          ),
          children: [
            ConstrainedBox(
              constraints: BoxConstraints.tight(const Size(120, 120)),
              child: Center(
                child: ClipRRect(
                  borderRadius: BorderRadius.circular(25),
                  child: Image.asset(
                    'assets/images/foreground.png',
                    fit: BoxFit.cover,
                  ),
                ),
              ),
            ),
            const SizedBox(height: 10),
            Text(
              'Version ${SetupConf.appVersion}',
              textAlign: TextAlign.center,
              style: text.headline2.copyWith(fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 15),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 40.0),
              child: Text(
                'HaKa Comic是一个开源免费的第三方哔咔漫画客户端',
                textAlign: TextAlign.center,
                style: text.body2.copyWith(
                  color: colors.onSurfaceVariantSummary,
                ),
              ),
            ),
            const SizedBox(height: 20),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              child: MiuixCard(
                cornerRadius: 20,
                child: ClipRRect(
                  borderRadius: BorderRadius.circular(20),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      MiuixSwitchPreference(
                        title: '启动时检查更新',
                        value: _checkUpdate,
                        onChanged: (value) {
                          setState(() {
                            _checkUpdate = value;
                            AppConf().checkUpdate = value;
                          });
                        },
                        insideMargin: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 6,
                        ),
                      ),
                      const MiuixHorizontalDivider(),
                      MiuixArrowPreference(
                        title: '检查更新',
                        endActions: [
                          if (_handler.state.loading)
                            const MiuixCircularProgressIndicator(
                              size: 16,
                              strokeWidth: 2,
                            ),
                        ],
                        insideMargin: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 8,
                        ),
                        onClick: () => _handler.run(),
                      ),
                      const MiuixHorizontalDivider(),
                      MiuixBasicComponent(
                        title: 'Github',
                        endActions: [
                          Icon(
                            Icons.launch,
                            size: 20,
                            color: colors.onSurfaceVariantSummary,
                          ),
                        ],
                        insideMargin: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 14,
                        ),
                        onClick: () =>
                            _launchURL('https://github.com/raoxwup/haka_comic'),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ],
        );
      },
    );
  }
}

void showUpdateDialog() {
  final context = navigatorKey.currentContext;
  if (context == null) return;
  showMiuixDialog<void>(
    context: context,
    builder: (dialogContext) {
      return MiuixDialogCard(
        title: '更新',
        message: '有新版本可用，是否前往下载?',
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
                onPressed: () async {
                  await launchUrl(
                    Uri.parse('https://github.com/raoxwup/haka_comic/releases'),
                  );
                  if (dialogContext.mounted) {
                    Navigator.of(dialogContext).pop();
                  }
                },
                colors: MiuixButtonDefaults.buttonColorsPrimary(dialogContext),
                child: const Text('前往'),
              ),
            ),
          ],
        ),
      );
    },
  );
}
