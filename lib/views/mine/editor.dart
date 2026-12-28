import 'dart:convert';

import 'package:file_picker/file_picker.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/providers/user_provider.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class Editor extends StatefulWidget {
  const Editor({super.key});

  @override
  State<Editor> createState() => _EditorState();
}

class _EditorState extends State<Editor> with RequestMixin {
  @override
  registerHandler() => [_avatarUpdateHandler, _sloganUpdateHandler];

  late final _avatarUpdateHandler = updateAvatar.useRequest(
    manual: true,
    onSuccess: (data, _) {
      Toast.show(message: '头像更新成功');
      Log.i('Update avatar success', 'avatar');
      context.userReader.userHandler.refresh();
    },
    onError: (e, _) {
      Toast.show(message: '头像更新失败');
      Log.e('Update avatar error', error: e);
    },
  );

  late final _sloganUpdateHandler = updateProfile.useRequest(
    manual: true,
    onSuccess: (data, _) {
      Toast.show(message: '自我介绍更新成功');
      Log.i('Update slogan success', 'slogan');
      context.userReader.userHandler.refresh();
    },
    onError: (e, _) {
      Toast.show(message: '自我介绍更新失败');
      Log.e('Update slogan error', error: e);
    },
  );

  Future<void> _pickImage() async {
    try {
      final pickedFile = await FilePicker.pickFile(type: FileType.image);
      if (pickedFile != null) {
        final size = await pickedFile.length();
        if (size == null) {
          Toast.show(message: '文件读取失败');
          return;
        }
        if (size > 5 * 1024 * 1024) {
          Toast.show(message: '图片不能大于5MB');
          return;
        }
        // 读取文件字节
        final bytes = await pickedFile.readAsBytes();
        // 转换为 Base64
        final base64 = base64Encode(bytes);
        await _avatarUpdateHandler.run(base64);
      }
    } catch (e) {
      Log.e("Error picking image", error: e);
      Toast.show(message: '选择图片失败');
    }
  }

  void showSloganEditor() async {
    final slogan = await showMiuixDialog<String>(
      context: context,
      builder: (dialogContext) {
        final controller = TextEditingController();
        // 键盘弹出时把输入弹窗顶到键盘上方，避免操作按钮被遮挡。
        return SingleChildScrollView(
          padding: EdgeInsets.only(
            bottom: MediaQuery.viewInsetsOf(dialogContext).bottom,
          ),
          child: MiuixDialogCard(
            title: '编辑',
            content: MiuixTextField(
              controller: controller,
              label: '自我介绍',
              useLabelAsPlaceholder: true,
              minLines: 3,
              maxLines: 8,
              autofocus: true,
              onSubmitted: (s) => Navigator.of(dialogContext).pop(s),
            ),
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
                    onPressed: () =>
                        Navigator.of(dialogContext).pop(controller.text),
                    colors: MiuixButtonDefaults.buttonColorsPrimary(
                      dialogContext,
                    ),
                    child: const Text('确定'),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
    if (slogan != null && slogan.isNotEmpty) {
      _sloganUpdateHandler.run(slogan);
    }
  }

  @override
  Widget build(BuildContext context) {
    final handler = context.userWatcher.userHandler;
    final value = handler.state.data!.user;
    final text = context.miuixText;
    final colors = context.miuixColors;
    final loading =
        handler.state.loading ||
        _avatarUpdateHandler.state.loading ||
        _sloganUpdateHandler.state.loading;

    Widget valueText(String value) {
      return ConstrainedBox(
        constraints: BoxConstraints(maxWidth: context.width * 0.5),
        child: Text(
          value,
          textAlign: TextAlign.end,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: text.body2.copyWith(color: colors.onSurfaceVariantSummary),
        ),
      );
    }

    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '编辑',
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
        return Padding(
          padding: padding,
          child: Stack(
            children: [
              if (loading)
                const Positioned(
                  top: 0,
                  left: 0,
                  right: 0,
                  child: MiuixLinearProgressIndicator(),
                ),
              ListView(
                children: [
                  ListItem(
                    onTap: _pickImage,
                    title: Text('头像', style: text.headline2),
                    trailing: UiAvatar(size: 64, source: value.avatar),
                  ),
                  ListItem(
                    title: Text('昵称', style: text.headline2),
                    trailing: valueText(value.name),
                  ),
                  ListItem(
                    title: Text('哔咔账号', style: text.headline2),
                    trailing: valueText(value.email),
                  ),
                  ListItem(
                    title: Text('出生日期', style: text.headline2),
                    trailing: valueText(getFormattedDate(value.birthday)),
                  ),
                  ListItem(
                    title: Text('类别', style: text.headline2),
                    trailing: valueText(
                      (value.characters.isNotEmpty)
                          ? value.characters.join(', ')
                          : '--',
                    ),
                  ),
                  ListItem(
                    title: Text('自我介绍', style: text.headline2),
                    subtitle: Text(
                      value.slogan,
                      style: text.body2.copyWith(
                        color: colors.onSurfaceVariantSummary,
                      ),
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                    ),
                    trailing: Icon(
                      Icons.edit_outlined,
                      size: 22,
                      color: colors.onSurfaceVariantSummary,
                    ),
                    onTap: showSloganEditor,
                  ),
                ],
              ),
            ],
          ),
        );
      },
    );
  }
}

class ListItem extends StatelessWidget {
  const ListItem({
    super.key,
    required this.title,
    required this.trailing,
    this.onTap,
    this.subtitle,
  });

  final Widget title;

  final Widget trailing;

  final Widget? subtitle;

  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return MiuixBasicComponent(
      content: [title, ?subtitle],
      endActions: [trailing],
      onClick: onTap,
      insideMargin: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
    );
  }
}
