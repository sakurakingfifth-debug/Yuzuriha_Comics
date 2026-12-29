import 'dart:convert';

import 'package:file_picker/file_picker.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/providers/user_provider.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:haka_comic/widgets/ui_avatar.dart';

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
              cornerRadius: HkLayout.fieldRadius,
              insideMargin: const EdgeInsets.symmetric(
                horizontal: 18,
                vertical: 14,
              ),
              onSubmitted: (s) => Navigator.of(dialogContext).pop(s),
            ),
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
                    onPressed: () =>
                        Navigator.of(dialogContext).pop(controller.text),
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
        constraints: const BoxConstraints(maxWidth: 240),
        child: MiuixText(
          value,
          textAlign: TextAlign.end,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: text.headline1.copyWith(
            color: colors.onSurfaceVariantSummary,
            fontWeight: FontWeight.w500,
          ),
        ),
      );
    }

    return MiuixPageScaffold(
      title: '编辑',
      content: (context, padding) {
        final listPadding = EdgeInsets.fromLTRB(
          padding.left + HkLayout.pageHorizontal,
          padding.top + 8,
          padding.right + HkLayout.pageHorizontal,
          padding.bottom + 24,
        );
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: Stack(
              children: [
                ListView(
                  padding: listPadding,
                  children: [
                    const MiuixSectionTitle('个人资料'),
                    MiuixCard(
                      cornerRadius: 16,
                      child: ClipRRect(
                        borderRadius: BorderRadius.circular(16),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            MiuixBasicComponent(
                              title: '头像',
                              endActions: [
                                UiAvatar(size: 52, source: value.avatar),
                              ],
                              onClick: _pickImage,
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 10,
                              ),
                            ),
                            MiuixBasicComponent(
                              title: '昵称',
                              endActions: [valueText(value.name)],
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                            ),
                            MiuixBasicComponent(
                              title: '哔咔账号',
                              endActions: [valueText(value.email)],
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                            ),
                            MiuixBasicComponent(
                              title: '出生日期',
                              endActions: [
                                valueText(getFormattedDate(value.birthday)),
                              ],
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                            ),
                            MiuixBasicComponent(
                              title: '类别',
                              endActions: [
                                valueText(
                                  value.characters.isNotEmpty
                                      ? value.characters.join(', ')
                                      : '--',
                                ),
                              ],
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                            ),
                            MiuixArrowPreference(
                              title: '自我介绍',
                              summary: value.slogan.isEmpty
                                  ? null
                                  : value.slogan,
                              insideMargin: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 12,
                              ),
                              onClick: showSloganEditor,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ],
                ),
                if (loading)
                  Positioned(
                    top: padding.top,
                    left: HkLayout.pageHorizontal,
                    right: HkLayout.pageHorizontal,
                    child: const MiuixLinearProgressIndicator(),
                  ),
              ],
            ),
          ),
        );
      },
    );
  }
}
