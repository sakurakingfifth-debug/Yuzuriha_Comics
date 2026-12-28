import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/button.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;

class Login extends StatefulWidget {
  const Login({super.key});

  @override
  State<Login> createState() => _LoginState();
}

class _LoginState extends State<Login> with RequestMixin {
  final TextEditingController _emailController = TextEditingController();
  final TextEditingController _passwordController = TextEditingController();
  final FocusNode _passwordFocusNode = FocusNode();

  late final handler = login.useRequest(
    manual: true,
    onSuccess: (data, params) {
      Log.i('Sign in success', data.toString());
      AppConf().email = params.email;
      AppConf().password = params.password;
      AppConf().token = data.token;
      context.go('/');
    },
    onError: (e, _) {
      Log.e('Sign in failed', error: e);
      showSnackBar(e.toString());
    },
  );

  @override
  List<RequestHandler> registerHandler() => [handler];

  bool _showPassword = false;

  void _login() {
    handler.run(
      LoginPayload(
        email: _emailController.text,
        password: _passwordController.text,
      ),
    );
  }

  void _update(_) => setState(() {});

  Future<void> _openRegister() async {
    final credentials = await context.push<LoginPayload>('/register');
    if (!mounted || credentials == null) return;
    setState(() {
      _emailController.text = credentials.email;
      _passwordController.text = credentials.password;
      _showPassword = false;
    });
  }

  @override
  void initState() {
    super.initState();
    _emailController.text = AppConf().email;
    _passwordController.text = AppConf().password;
  }

  @override
  void dispose() {
    _emailController.dispose();
    _passwordController.dispose();
    _passwordFocusNode.dispose();

    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MiuixScaffold(
      topBar: MiuixSmallTopAppBar(title: '', actions: [_buildSettingsMenu()]),
      content: (padding) {
        return SingleChildScrollView(
          padding: EdgeInsets.only(
            top: padding.top + (isDesktop ? 30 : 20),
            bottom: padding.bottom + MediaQuery.viewInsetsOf(context).bottom,
            left: padding.left,
            right: padding.right,
          ),
          child: Center(
            child: Column(
              spacing: 20,
              children: [
                Image.asset('assets/images/foreground.png', width: 180),
                _buildLoginForm(),
              ],
            ),
          ),
        );
      },
    );
  }

  Widget _buildSettingsMenu() {
    return Semantics(
      label: '设置',
      button: true,
      child: MiuixIconButton(
        onPressed: _openSettingsMenu,
        child: const Icon(Icons.more_horiz, size: 24),
      ),
    );
  }

  Future<void> _openSettingsMenu() async {
    final path = await showMiuixActionSheet<String>(
      context: context,
      title: '设置',
      options: const [
        MiuixMenuOption(value: '/api_settings', label: '线路切换'),
        MiuixMenuOption(value: '/proxy_settings', label: '代理设置'),
      ],
    );
    if (!mounted || path == null) return;
    await context.push(path);
  }

  Widget _buildLoginForm() {
    final password = _passwordController.text;
    final email = _emailController.text;
    final enable = password.isNotEmpty && email.isNotEmpty;

    return ConstrainedBox(
      constraints: const BoxConstraints(maxWidth: 375),
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          children: [
            MiuixTextField(
              controller: _emailController,
              label: '账号',
              useLabelAsPlaceholder: true,
              singleLine: true,
              leadingIcon: const Icon(Icons.person, size: 20),
              onChanged: _update,
              onSubmitted: (value) {
                _passwordFocusNode.requestFocus();
              },
            ),
            const SizedBox(height: 20),
            MiuixTextField(
              controller: _passwordController,
              label: '密码',
              useLabelAsPlaceholder: true,
              singleLine: true,
              obscureText: !_showPassword,
              focusNode: _passwordFocusNode,
              leadingIcon: const Icon(Icons.lock, size: 20),
              trailingIcon: password.isNotEmpty
                  ? Semantics(
                      label: _showPassword ? '隐藏密码' : '显示密码',
                      button: true,
                      child: MiuixIconButton(
                        onPressed: () =>
                            setState(() => _showPassword = !_showPassword),
                        child: Icon(
                          _showPassword
                              ? Icons.visibility
                              : Icons.visibility_off,
                          size: 20,
                        ),
                      ),
                    )
                  : null,
              onChanged: _update,
              onSubmitted: (value) => enable ? _login() : null,
            ),
            const SizedBox(height: 20),
            Row(
              children: [
                Expanded(
                  child: Button.filled(
                    onPressed: enable ? _login : null,
                    isLoading: handler.state.loading,
                    child: const Text('登录'),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 5),
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                const Text('没有账号？'),
                MiuixTextButton('注册', onPressed: _openRegister),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
