import 'dart:io' show File, Directory;

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/database/history_helper.dart';
import 'package:haka_comic/database/images_helper.dart';
import 'package:haka_comic/database/local_favorites_helper.dart';
import 'package:haka_comic/database/read_record_helper.dart';
import 'package:haka_comic/rust/api/compress.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:path_provider/path_provider.dart';
import 'package:webdav_client/webdav_client.dart' hide File;
import 'package:path/path.dart' as p;

enum ActionType { upload, download }

class WebDAV extends StatefulWidget {
  const WebDAV({super.key});

  @override
  State<WebDAV> createState() => _WebDAVState();
}

class _WebDAVState extends State<WebDAV> {
  final appConf = AppConf();
  late final _urlController = TextEditingController()..text = appConf.webdavUrl;
  late final _usernameController = TextEditingController()
    ..text = appConf.webdavUser;
  late final _passwordController = TextEditingController()
    ..text = appConf.webdavPassword;
  ActionType _actionType = ActionType.upload;
  bool _loading = false;
  bool _obscurePassword = true;

  @override
  void dispose() {
    _urlController.dispose();
    _usernameController.dispose();
    _passwordController.dispose();

    super.dispose();
  }

  void connectWebDAV() async {
    const baseDir = '/HaKa Comic';
    final url = _urlController.text.trim();
    final username = _usernameController.text.trim();
    final password = _passwordController.text.trim();

    if (url.isEmpty || username.isEmpty || password.isEmpty) {
      Toast.show(message: '请填写完整信息');
      return;
    }

    final client = newClient(
      url,
      user: username,
      password: password,
      debug: kDebugMode,
    )..setHeaders({"Content-Type": "application/octet-stream"});

    setState(() {
      _loading = true;
    });

    try {
      final tempDir = await getTemporaryDirectory();
      final list = await client.readDir('/');
      if (_actionType == ActionType.upload) {
        await Future.wait([
          ImagesHelper().backup(),
          HistoryHelper().backup(),
          ReadRecordHelper().backup(),
          LocalFavoritesHelper().backup(),
        ]);

        final backupDir = Directory(p.join(tempDir.path, 'backup'));

        final zipFile = File(p.join(tempDir.path, 'backup.zip'));

        await compress(
          sourceFolderPath: backupDir.path,
          outputZipPath: zipFile.path,
          compressionMethod: CompressionMethod.deflated,
        );

        await client.writeFromFile(zipFile.path, '$baseDir/backup.zip');

        if (await zipFile.exists()) {
          await zipFile.delete();
        }

        Toast.show(message: '上传成功');
      } else if (_actionType == ActionType.download) {
        if (!list.any((item) => item.name == 'HaKa Comic')) {
          Toast.show(message: '远程目录不存在');
          return;
        }

        final restoreDir = Directory(p.join(tempDir.path, 'restore'));

        await client.read2File(
          '$baseDir/backup.zip',
          p.join(restoreDir.path, 'backup.zip'),
        );

        await decompress(
          sourceZipPath: p.join(restoreDir.path, 'backup.zip'),
          outputFolderPath: restoreDir.path,
        );

        final imagesDB = File(p.join(restoreDir.path, ImagesHelper().dbName));
        final historyDB = File(p.join(restoreDir.path, HistoryHelper().dbName));
        final readRecordDB = File(
          p.join(restoreDir.path, ReadRecordHelper().dbName),
        );
        final localFavoritesDB = File(
          p.join(restoreDir.path, LocalFavoritesHelper().dbName),
        );

        await Future.wait([
          ImagesHelper().restore(imagesDB),
          HistoryHelper().restore(historyDB),
          ReadRecordHelper().restore(readRecordDB),
          LocalFavoritesHelper().restore(localFavoritesDB),
        ]);

        Toast.show(message: '下载成功');
      }

      save();
    } catch (e) {
      Log.e('WebDAV error', error: e);
      showSnackBar('发生错误: ${e.toString()}');
    } finally {
      setState(() {
        _loading = false;
      });
    }
  }

  void save() {
    appConf.webdavUrl = _urlController.text.trim();
    appConf.webdavUser = _usernameController.text.trim();
    appConf.webdavPassword = _passwordController.text.trim();
  }

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    return SettingsPageScaffold(
      title: 'WebDAV',
      content: (padding) => Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 400),
          child: ListView(
            padding: EdgeInsets.fromLTRB(
              12,
              padding.top + 12,
              12,
              padding.bottom + 24,
            ),
            children: [
              MiuixTextField(
                controller: _urlController,
                singleLine: true,
                label: 'URL',
                useLabelAsPlaceholder: true,
                onChanged: (_) => save(),
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 14,
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(4, 6, 4, 0),
                child: MiuixText(
                  '例如：https://example.com/webdav',
                  style: text.footnote2.copyWith(
                    color: colors.onSurfaceVariantSummary,
                  ),
                ),
              ),
              const SizedBox(height: 12),
              MiuixTextField(
                controller: _usernameController,
                singleLine: true,
                label: '用户名',
                useLabelAsPlaceholder: true,
                onChanged: (_) => save(),
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 14,
                ),
              ),
              const SizedBox(height: 12),
              MiuixTextField(
                controller: _passwordController,
                singleLine: true,
                label: '密码',
                useLabelAsPlaceholder: true,
                obscureText: _obscurePassword,
                onChanged: (_) => save(),
                trailingIcon: Padding(
                  padding: const EdgeInsets.only(right: 8),
                  child: MiuixIconButton(
                    onPressed: () {
                      setState(() => _obscurePassword = !_obscurePassword);
                    },
                    child: Icon(
                      _obscurePassword
                          ? Icons.visibility_off
                          : Icons.visibility,
                      size: 22,
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                ),
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 14,
                ),
              ),
              const SizedBox(height: 20),
              MiuixText(
                '操作',
                style: text.subtitle.copyWith(
                  color: colors.onBackgroundVariant,
                ),
              ),
              const SizedBox(height: 8),
              MiuixCard(
                cornerRadius: 20,
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    MiuixRadioButtonPreference(
                      title: '上传',
                      selected: _actionType == ActionType.upload,
                      onClick: () {
                        setState(() => _actionType = ActionType.upload);
                      },
                      insideMargin: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 12,
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.only(left: 16),
                      child: MiuixHorizontalDivider(color: colors.dividerLine),
                    ),
                    MiuixRadioButtonPreference(
                      title: '下载',
                      selected: _actionType == ActionType.download,
                      onClick: () {
                        setState(() => _actionType = ActionType.download);
                      },
                      insideMargin: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 12,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 20),
              MiuixButton(
                onPressed: _loading ? null : connectWebDAV,
                colors: MiuixButtonDefaults.buttonColorsPrimary(context),
                minWidth: double.infinity,
                insideMargin: const EdgeInsets.symmetric(vertical: 13),
                child: _loading
                    ? SizedBox.square(
                        dimension: 18,
                        child: MiuixCircularProgressIndicator(
                          size: 18,
                          strokeWidth: 2,
                          colors: MiuixProgressIndicatorColors(
                            foregroundColor: colors.onPrimary,
                            disabledForegroundColor: colors.onPrimary,
                            backgroundColor: colors.onPrimary.withValues(
                              alpha: 0.2,
                            ),
                          ),
                        ),
                      )
                    : const Text('继续'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
