import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:go_router/go_router.dart';
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/http.dart';
import 'package:haka_comic/network/models.dart';
import 'package:haka_comic/ui/miuix_kit.dart';
import 'package:haka_comic/utils/common.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/log.dart';
import 'package:haka_comic/utils/request/request.dart';
import 'package:haka_comic/widgets/miuix_dialogs.dart';

final MiuixVectorIcon _showPasswordIcon = MiuixIcons.extended.byName('show')!;
final MiuixVectorIcon _hidePasswordIcon = MiuixIcons.extended.byName('hide')!;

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
    return MiuixPageScaffold(
      title: 'Yuzuriha  Comics',
      subtitle: '登录以同步收藏与阅读进度',
      actions: [
        MiuixTopBarAction(
          icon: AppIcons.more,
          tooltip: '设置',
          semanticLabel: '设置',
          onPressed: _openSettingsMenu,
        ),
      ],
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
                  const SizedBox(height: 12),
                  Center(
                    child: ClipRRect(
                      borderRadius: BorderRadius.circular(24),
                      child: Image.asset(
                        'assets/images/foreground.png',
                        width: 92,
                        height: 92,
                      ),
                    ),
                  ),
                  const SizedBox(height: 28),
                  _buildLoginForm(context),
                ],
              ),
            ),
          ),
        );
      },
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

  Widget _buildLoginForm(BuildContext context) {
    final colors = context.miuixColors;
    final text = context.miuixText;
    final password = _passwordController.text;
    final email = _emailController.text;
    final enable = password.isNotEmpty && email.isNotEmpty;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        MiuixTextField(
          controller: _emailController,
          label: '账号',
          useLabelAsPlaceholder: true,
          singleLine: true,
          cornerRadius: HkLayout.fieldRadius,
          insideMargin: const EdgeInsets.symmetric(
            horizontal: 20,
            vertical: 18,
          ),
          onChanged: _update,
          onSubmitted: (value) {
            _passwordFocusNode.requestFocus();
          },
        ),
        const SizedBox(height: 14),
        MiuixTextField(
          controller: _passwordController,
          label: '密码',
          useLabelAsPlaceholder: true,
          singleLine: true,
          obscureText: !_showPassword,
          focusNode: _passwordFocusNode,
          cornerRadius: HkLayout.fieldRadius,
          insideMargin: const EdgeInsets.symmetric(
            horizontal: 20,
            vertical: 18,
          ),
          trailingIcon: password.isNotEmpty
              ? Semantics(
                  label: _showPassword ? '隐藏密码' : '显示密码',
                  button: true,
                  child: MiuixIconButton(
                    onPressed: () =>
                        setState(() => _showPassword = !_showPassword),
                    child: MiuixIcon(
                      vector: _showPassword
                          ? _hidePasswordIcon
                          : _showPasswordIcon,
                      size: 20,
                      tint: colors.onSurfaceVariantSummary,
                    ),
                  ),
                )
              : null,
          onChanged: _update,
          onSubmitted: (value) => enable ? _login() : null,
        ),
        const SizedBox(height: 24),
        MiuixPrimaryButton(
          onPressed: enable ? _login : null,
          isLoading: handler.state.loading,
          child: const Text('登录'),
        ),
        const SizedBox(height: 10),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            MiuixText(
              '没有账号？',
              style: text.body2.copyWith(color: colors.onSurfaceVariantSummary),
            ),
            const SizedBox(width: 2),
            MiuixButton(
              onPressed: _openRegister,
              colors: MiuixButtonColors(
                color: const Color(0x00000000),
                disabledColor: const Color(0x00000000),
                contentColor: colors.primary,
                disabledContentColor: colors.disabledOnSurface,
              ),
              minHeight: 40,
              insideMargin: const EdgeInsets.symmetric(
                horizontal: 12,
                vertical: 6,
              ),
              child: const Text('注册'),
            ),
          ],
        ),
      ],
    );
  }
}
