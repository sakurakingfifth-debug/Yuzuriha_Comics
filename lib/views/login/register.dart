import 'dart:async';
import 'dart:math';

import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:jiffy/jiffy.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/button.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class Register extends StatefulWidget {
  const Register({super.key, this.onRegister = register});

  final Future<void> Function(RegisterPayload) onRegister;

  @override
  State<Register> createState() => _RegisterState();
}

class _RegisterState extends State<Register> with RequestMixin {
  final _random = Random.secure();
  final _nicknameController = TextEditingController();
  final _usernameController = TextEditingController();
  final _passwordController = TextEditingController();
  final _confirmPasswordController = TextEditingController();
  Timer? _retryTimer;
  int _retrySeconds = 0;
  String _genderValue = 'm';

  String get _birthday => '${DateTime.now().year - 18}-01-01';

  late final _handler = widget.onRegister.useRequest(
    manual: true,
    onSuccess: (data, _) {
      if (!mounted) return;
      Log.i('Register success', '');
      Toast.show(message: '注册成功');
      context.pop();
    },
    onError: (e, _) {
      if (!mounted) return;
      Log.e('Register error', error: e);
      showSnackBar(
        e.toString().replaceFirst("email is already exist", "用户名已存在"),
      );
    },
  );

  late final _quickHandler = widget.onRegister.useRequest(
    manual: true,
    onSuccess: (_, payload) => _showCredentials(payload),
    onError: (_, _) => _scheduleRetry(),
  );

  bool get _loading =>
      _handler.state.loading ||
      _quickHandler.state.loading ||
      _retryTimer != null;

  void _scheduleRetry() {
    if (!mounted || ModalRoute.isCurrentOf(context) != true) return;
    _retrySeconds = (_retrySeconds * 2).clamp(1, 30);
    _retryTimer = Timer(Duration(seconds: _retrySeconds), () {
      _retryTimer = null;
      _quickRegister();
    });
  }

  void _quickRegister() {
    if (_loading || ModalRoute.isCurrentOf(context) != true) return;
    FocusScope.of(context).unfocus();
    final date = Jiffy.now().format(pattern: 'yyyyMMdd');
    String randomBase36(int length) {
      const alphabet = '0123456789abcdefghijklmnopqrstuvwxyz';
      return List.generate(
        length,
        (_) => alphabet[_random.nextInt(alphabet.length)],
      ).join();
    }

    _quickHandler.run(
      RegisterPayload(
        name: randomBase36(14),
        password: '${randomBase36(7)}${date}p',
        email: '${randomBase36(7)}${date}u',
        gender: 'bot',
        birthday: _birthday,
      ),
    );
  }

  Future<void> _showCredentials(RegisterPayload payload) async {
    if (!mounted || ModalRoute.isCurrentOf(context) != true) return;
    final usernameLine = '用户名：${payload.email}';
    final passwordLine = '密码：${payload.password}';
    final goToLogin = await showMiuixDialog<bool>(
      context: context,
      barrierDismissible: false,
      builder: (dialogContext) {
        final text = dialogContext.miuixText;
        final colors = dialogContext.miuixColors;
        return PopScope(
          canPop: false,
          child: MiuixDialogCard(
            title: '注册成功',
            content: SingleChildScrollView(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    '请截图保存用户名和密码，以免忘记。',
                    style: text.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                  const SizedBox(height: 16),
                  Text(usernameLine, style: text.body2),
                  const SizedBox(height: 8),
                  Text(passwordLine, style: text.body2),
                ],
              ),
            ),
            actions: Row(
              children: [
                Expanded(
                  child: MiuixButton(
                    onPressed: () async {
                      await Clipboard.setData(
                        ClipboardData(text: '$usernameLine\n$passwordLine'),
                      );
                      if (!dialogContext.mounted) return;
                      Toast.show(message: '已复制用户名和密码');
                    },
                    child: const Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Icon(Icons.copy, size: 18),
                        SizedBox(width: 6),
                        Text('复制'),
                      ],
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: MiuixButton(
                    onPressed: () => Navigator.of(dialogContext).pop(true),
                    colors: MiuixButtonDefaults.buttonColorsPrimary(
                      dialogContext,
                    ),
                    child: const Text('去登录'),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
    if (!mounted || goToLogin != true) return;
    context.pop(LoginPayload(email: payload.email, password: payload.password));
  }

  void submit() {
    if (_loading) return;
    final nickname = _nicknameController.text;
    final username = _usernameController.text;
    final password = _passwordController.text;
    final confirmPassword = _confirmPasswordController.text;
    final gender = _genderValue;

    if (nickname.isEmpty ||
        username.isEmpty ||
        password.isEmpty ||
        confirmPassword.isEmpty ||
        gender.isEmpty) {
      Toast.show(message: '请填写完整信息');
      return;
    }

    if (nickname.length < 2) {
      Toast.show(message: '昵称长度至少2个字符');
      return;
    }

    if (nickname.length > 50) {
      Toast.show(message: '昵称长度不能超过50个字符');
      return;
    }

    if (!RegExp(r'^[a-zA-Z0-9]+$').hasMatch(username)) {
      Toast.show(message: '用户名只能包含字母和数字');
      return;
    }

    if (password.length < 8) {
      Toast.show(message: '密码长度至少8个字符');
      return;
    }

    if (password != confirmPassword) {
      Toast.show(message: '两次密码不一致');
      return;
    }

    _handler.run(
      RegisterPayload(
        name: nickname,
        password: password,
        email: username,
        gender: gender,
        birthday: _birthday,
      ),
    );
  }

  @override
  List<RequestHandler> registerHandler() => [_handler, _quickHandler];

  @override
  void dispose() {
    _retryTimer?.cancel();
    _nicknameController.dispose();
    _usernameController.dispose();
    _passwordController.dispose();
    _confirmPasswordController.dispose();
    super.dispose();
  }

  void onGenderChange(String? value) {
    setState(() {
      _genderValue = value!;
    });
  }

  Widget _buildGenderOption(String value, String label) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        MiuixRadioButton(
          selected: _genderValue == value,
          onChanged: (_) => onGenderChange(value),
        ),
        const SizedBox(width: 2),
        Text(label),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    final text = context.miuixText;
    final colors = context.miuixColors;
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(
        title: '注册',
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
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 400),
              child: ListView(
                padding: EdgeInsets.fromLTRB(
                  16,
                  16,
                  16,
                  24 + MediaQuery.viewInsetsOf(context).bottom,
                ),
                children: [
                  MiuixTextField(
                    controller: _nicknameController,
                    label: '昵称',
                    useLabelAsPlaceholder: true,
                    singleLine: true,
                  ),
                  const SizedBox(height: 20),
                  MiuixTextField(
                    controller: _usernameController,
                    label: '用户名',
                    useLabelAsPlaceholder: true,
                    singleLine: true,
                  ),
                  const SizedBox(height: 20),
                  MiuixTextField(
                    controller: _passwordController,
                    label: '密码',
                    useLabelAsPlaceholder: true,
                    singleLine: true,
                    obscureText: true,
                  ),
                  const SizedBox(height: 20),
                  MiuixTextField(
                    controller: _confirmPasswordController,
                    label: '确认密码',
                    useLabelAsPlaceholder: true,
                    singleLine: true,
                    obscureText: true,
                  ),
                  const SizedBox(height: 20),
                  Wrap(
                    crossAxisAlignment: WrapCrossAlignment.center,
                    spacing: 8,
                    runSpacing: 4,
                    children: [
                      Text('性别：', style: text.headline2),
                      _buildGenderOption('m', '男'),
                      _buildGenderOption('f', '女'),
                      _buildGenderOption('bot', '机器人'),
                    ],
                  ),
                  const SizedBox(height: 20),
                  Button.filled(
                    onPressed: _loading ? null : submit,
                    isLoading: _handler.state.loading,
                    child: const Text('注册'),
                  ),
                  const SizedBox(height: 5),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.end,
                    children: [
                      if (_retryTimer != null)
                        Flexible(
                          child: Text(
                            '注册失败，$_retrySeconds 秒后自动重试',
                            style: text.body2.copyWith(
                              color: colors.onSurfaceVariantSummary,
                            ),
                          ),
                        )
                      else ...[
                        const Text('懒得填写或注册总失败？'),
                        Button.text(
                          onPressed: _loading ? null : _quickRegister,
                          isLoading: _quickHandler.state.loading,
                          child: const Text('一键注册'),
                        ),
                      ],
                    ],
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }
}
