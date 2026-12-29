import 'dart:async';
import 'dart:math';

import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:jiffy/jiffy.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:haka_comic/widgets/toast.dart';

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
                  MiuixText(
                    '请截图保存用户名和密码，以免忘记。',
                    style: text.body2.copyWith(
                      color: colors.onSurfaceVariantSummary,
                    ),
                  ),
                  const SizedBox(height: 16),
                  MiuixText(usernameLine, style: text.body2),
                  const SizedBox(height: 8),
                  MiuixText(passwordLine, style: text.body2),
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
                    minHeight: 48,
                    cornerRadius: 14,
                    insideMargin: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 12,
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      spacing: 6,
                      children: [
                        MiuixIcon(vector: AppIcons.copy, size: 18),
                        const Text('复制'),
                      ],
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: MiuixPrimaryButton(
                    onPressed: () => Navigator.of(dialogContext).pop(true),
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
    final text = context.miuixText;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        MiuixRadioButton(
          selected: _genderValue == value,
          onChanged: (_) => onGenderChange(value),
        ),
        const SizedBox(width: 4),
        MiuixText(label, style: text.headline1),
      ],
    );
  }

  Widget _buildTextField({
    required TextEditingController controller,
    required String label,
    bool obscureText = false,
  }) {
    return MiuixTextField(
      controller: controller,
      label: label,
      useLabelAsPlaceholder: true,
      singleLine: true,
      obscureText: obscureText,
      cornerRadius: HkLayout.fieldRadius,
      insideMargin: const EdgeInsets.symmetric(horizontal: 20, vertical: 18),
    );
  }

  @override
  Widget build(BuildContext context) {
    final text = context.miuixText;
    final colors = context.miuixColors;
    return MiuixPageScaffold(
      title: '注册',
      subtitle: '创建账号，同步收藏与阅读进度',
      content: (context, padding) {
        return SingleChildScrollView(
          padding: EdgeInsets.only(
            top: padding.top + 8,
            bottom:
                padding.bottom + 24 + MediaQuery.viewInsetsOf(context).bottom,
            left: padding.left + HkLayout.pageHorizontal,
            right: padding.right + HkLayout.pageHorizontal,
          ),
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const SizedBox(height: 8),
                  Center(
                    child: ClipRRect(
                      borderRadius: BorderRadius.circular(24),
                      child: Image.asset(
                        'assets/images/foreground.png',
                        width: 88,
                        height: 88,
                      ),
                    ),
                  ),
                  const SizedBox(height: 24),
                  _buildTextField(controller: _nicknameController, label: '昵称'),
                  const SizedBox(height: 14),
                  _buildTextField(
                    controller: _usernameController,
                    label: '用户名',
                  ),
                  const SizedBox(height: 14),
                  _buildTextField(
                    controller: _passwordController,
                    label: '密码',
                    obscureText: true,
                  ),
                  const SizedBox(height: 14),
                  _buildTextField(
                    controller: _confirmPasswordController,
                    label: '确认密码',
                    obscureText: true,
                  ),
                  const SizedBox(height: 20),
                  MiuixText(
                    '性别：',
                    style: text.headline1.copyWith(fontWeight: FontWeight.w600),
                  ),
                  const SizedBox(height: 8),
                  Wrap(
                    crossAxisAlignment: WrapCrossAlignment.center,
                    spacing: 16,
                    runSpacing: 8,
                    children: [
                      _buildGenderOption('m', '男'),
                      _buildGenderOption('f', '女'),
                      _buildGenderOption('bot', '机器人'),
                    ],
                  ),
                  const SizedBox(height: 24),
                  MiuixPrimaryButton(
                    onPressed: _loading ? null : submit,
                    isLoading: _handler.state.loading,
                    child: const Text('注册'),
                  ),
                  const SizedBox(height: 12),
                  if (_retryTimer != null)
                    Center(
                      child: MiuixText(
                        '注册失败，$_retrySeconds 秒后自动重试',
                        style: text.body2.copyWith(
                          color: colors.onSurfaceVariantSummary,
                        ),
                      ),
                    )
                  else
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Center(
                          child: MiuixText(
                            '懒得填写或注册总失败？',
                            style: text.body2.copyWith(
                              color: colors.onSurfaceVariantSummary,
                            ),
                          ),
                        ),
                        const SizedBox(height: 2),
                        Center(
                          child: MiuixButton(
                            onPressed: _loading ? null : _quickRegister,
                            colors: MiuixButtonColors(
                              color: const Color(0x00000000),
                              disabledColor: const Color(0x00000000),
                              contentColor: colors.primary,
                              disabledContentColor: colors.disabledOnSurface,
                            ),
                            minHeight: 44,
                            insideMargin: const EdgeInsets.symmetric(
                              horizontal: 16,
                              vertical: 8,
                            ),
                            child: _quickHandler.state.loading
                                ? const Row(
                                    mainAxisSize: MainAxisSize.min,
                                    spacing: 8,
                                    children: [
                                      SizedBox.square(
                                        dimension: 16,
                                        child: MiuixCircularProgressIndicator(
                                          size: 16,
                                          strokeWidth: 2,
                                        ),
                                      ),
                                      Text('一键注册'),
                                    ],
                                  )
                                : const Text('一键注册'),
                          ),
                        ),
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
