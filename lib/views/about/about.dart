import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/config/setup_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:url_launcher/url_launcher.dart';

class About extends StatefulWidget {
  const About({super.key});

  @override
  State<About> createState() => _AboutState();
}

class _AboutState extends State<About> with RequestMixin {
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
    return MiuixPageScaffold(
      title: '关于',
      content: (context, padding) {
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: ListView(
              padding: EdgeInsets.fromLTRB(
                padding.left + HkLayout.pageHorizontal,
                padding.top + 8,
                padding.right + HkLayout.pageHorizontal,
                padding.bottom + 24,
              ),
              children: [
                const SizedBox(height: 8),
                Center(
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(24),
                    child: Image.asset(
                      'assets/images/foreground.png',
                      width: 92,
                      height: 92,
                      fit: BoxFit.cover,
                    ),
                  ),
                ),
                const SizedBox(height: 14),
                Center(
                  child: MiuixText(
                    'Yuzuriha  Comics',
                    style: text.title3.copyWith(fontWeight: FontWeight.w700),
                  ),
                ),
                const SizedBox(height: 4),
                Center(
                  child: MiuixText(
                    'Version ${SetupConf.appVersion}',
                    style: text.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 24),
                  child: MiuixText(
                    'HaKa Comic是一个开源免费的第三方哔咔漫画客户端',
                    textAlign: TextAlign.center,
                    style: text.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                      height: 1.4,
                    ),
                  ),
                ),
                const SizedBox(height: 20),
                const MiuixSectionTitle('更新'),
                MiuixCard(
                  cornerRadius: 16,
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(16),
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
                            vertical: 8,
                          ),
                        ),
                        MiuixArrowPreference(
                          title: '检查更新',
                          endActions: [
                            if (_handler.state.loading)
                              const MiuixCircularProgressIndicator(
                                size: 18,
                                strokeWidth: 2,
                              ),
                          ],
                          insideMargin: const EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 14,
                          ),
                          onClick: () => _handler.run(),
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                const MiuixSectionTitle('链接'),
                MiuixCard(
                  cornerRadius: 16,
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(16),
                    child: MiuixArrowPreference(
                      title: 'Github',
                      insideMargin: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 14,
                      ),
                      onClick: () =>
                          _launchURL('https://github.com/raoxwup/haka_comic'),
                    ),
                  ),
                ),
              ],
            ),
          ),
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
                minHeight: 48,
                cornerRadius: 14,
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: MiuixPrimaryButton(
                onPressed: () async {
                  await launchUrl(
                    Uri.parse('https://github.com/raoxwup/haka_comic/releases'),
                  );
                  if (dialogContext.mounted) {
                    Navigator.of(dialogContext).pop();
                  }
                },
                child: const Text('前往'),
              ),
            ),
          ],
        ),
      );
    },
  );
}
