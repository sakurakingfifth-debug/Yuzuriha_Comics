import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/views/settings/widgets/menu_list_tile.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

class ChangePassword extends StatelessWidget {
  const ChangePassword({super.key});

  @override
  Widget build(BuildContext context) {
    return MenuListTile.withAction(
      icon: Icons.edit_outlined,
      title: '修改密码',
      onTap: () {
        showMiuixDialog<void>(
          context: context,
          builder: (_) => const ChangePassWordDialog(),
        );
      },
    );
  }
}

class ChangePassWordDialog extends StatefulWidget {
  const ChangePassWordDialog({super.key});

  @override
  State<ChangePassWordDialog> createState() => _ChangePassWordDialogState();
}

class _ChangePassWordDialogState extends State<ChangePassWordDialog>
    with RequestMixin {
  final controller = TextEditingController();

  late final _handler = updatePassword.useRequest(
    manual: true,
    onSuccess: (data, _) {
      Toast.show(message: '修改成功');
      if (mounted) Navigator.of(context).pop();
    },
    onError: (e, _) {
      Toast.show(message: '修改失败');
    },
  );

  @override
  List<RequestHandler> registerHandler() => [_handler];

  @override
  void dispose() {
    controller.dispose();
    super.dispose();
  }

  void _submit() {
    final password = controller.text;
    if (password.isEmpty) {
      Toast.show(message: '请输入新密码');
      return;
    }
    _handler.run(
      UpdatePasswordPayload(
        newPassword: password,
        oldPassword: AppConf.instance.password,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final isLoading = _handler.state.loading;
    final colors = context.miuixColors;
    return MiuixDialogCard(
      title: '修改密码',
      content: MiuixTextField(
        controller: controller,
        autofocus: true,
        label: '新密码',
        useLabelAsPlaceholder: true,
        singleLine: true,
        insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      ),
      actions: Row(
        children: [
          Expanded(
            child: MiuixTextButton(
              '取消',
              onPressed: () => Navigator.of(context).pop(),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: MiuixButton(
              onPressed: isLoading ? null : _submit,
              colors: MiuixButtonDefaults.buttonColorsPrimary(context),
              child: isLoading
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
                  : const Text('确定'),
            ),
          ),
        ],
      ),
    );
  }
}
