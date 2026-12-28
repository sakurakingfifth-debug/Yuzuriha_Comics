import 'dart:async';
import 'dart:io';

import 'package:pool/pool.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart' show Icon, Icons;
import 'package:haka_comic/config/app_config.dart';
import 'package:haka_comic/network/client.dart';
import 'package:haka_comic/network/utils.dart';
import 'package:haka_comic/utils/extension.dart';
import 'package:haka_comic/utils/ui.dart';
import 'package:haka_comic/views/settings/settings_page_scaffold.dart';
import 'package:haka_comic/views/settings/widgets/block.dart';

class ApiSettings extends StatefulWidget {
  const ApiSettings({super.key});

  @override
  State<ApiSettings> createState() => _ApiSettingsState();
}

typedef _LatencyTone = ({Color light, Color dark});
typedef _Latency = ({String label, _LatencyTone tone});

const _fastLatencyTone = (light: Color(0xFF2E7D32), dark: Color(0xFFA5D6A7));
const _slowLatencyTone = (light: Color(0xFFFF8F00), dark: Color(0xFFFFE082));
const _failedLatencyTone = (light: Color(0xFFC62828), dark: Color(0xFFEF9A9A));

class _ApiSettingsState extends State<ApiSettings> {
  Api _api = AppConf().api;
  bool _testing = false;
  final _latencies = <Api, _Latency>{};
  final _clients = <Api, HttpClient>{};

  @override
  void initState() {
    super.initState();
    unawaited(_testApis());
  }

  Future<void> _testApis() async {
    if (_testing) return;
    setState(() {
      _testing = true;
      _latencies.clear();
    });
    final pool = Pool(4);
    try {
      await Future.wait(
        Api.values.map(
          (api) => pool.withResource(() async {
            if (!mounted) return;
            final result = await _measure(api);
            if (mounted) setState(() => _latencies[api] = result);
          }),
        ),
      );
    } finally {
      await pool.close();
      if (mounted) setState(() => _testing = false);
    }
  }

  Future<_Latency> _measure(Api api) async {
    final client = HttpClient();
    setState(() => _clients[api] = client);
    final uri = Uri.parse(api.host);
    final watch = Stopwatch()..start();
    try {
      // 收到响应头即完成测速，包括 HTTP 400。
      await client
          .getUrl(uri)
          .then((request) {
            request.followRedirects = false;
            return request.close();
          })
          .timeout(const Duration(seconds: 5));
      final ms = watch.elapsedMilliseconds;
      return (
        label: '$ms ms',
        tone: ms < 300 ? _fastLatencyTone : _slowLatencyTone,
      );
    } on TimeoutException {
      return (label: '超时', tone: _failedLatencyTone);
    } on IOException {
      return (label: '连接失败', tone: _failedLatencyTone);
    } finally {
      _clients.remove(api);
      client.close(force: true);
    }
  }

  @override
  void dispose() {
    for (final client in _clients.values) {
      client.close(force: true);
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final columns = switch (getMode(context)) {
      UiModes.m1 => 1,
      UiModes.m2 => 2,
      UiModes.m3 => 3,
    };
    final inset = columns == 1 ? 12.0 : 24.0;

    return SettingsPageScaffold(
      title: '线路切换',
      actions: [
        Semantics(
          label: _testing ? '测速中' : '重新测速',
          button: true,
          child: MiuixIconButton(
            onPressed: _testing ? null : _testApis,
            child: _testing
                ? const SizedBox.square(
                    dimension: 20,
                    child: MiuixCircularProgressIndicator(
                      size: 20,
                      strokeWidth: 2,
                    ),
                  )
                : const Icon(Icons.bolt_rounded, size: 28),
          ),
        ),
      ],
      content: (padding) => Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 1128),
          child: ListView(
            padding: EdgeInsets.fromLTRB(
              inset,
              padding.top + 8,
              inset,
              padding.bottom + 20,
            ),
            children: [
              _buildGroup(context, '直连', ApiType.direct, 1),
              const SizedBox(height: 20),
              _buildGroup(context, 'CDN分流', ApiType.proxy, columns),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildGroup(
    BuildContext context,
    String title,
    ApiType type,
    int columns,
  ) {
    final tiles = [
      for (final api in Api.values.where((api) => api.type == type))
        _ApiTile(
          api: api,
          latency: _latencies[api],
          testing: _clients.containsKey(api),
          selected: _api == api,
          onTap: () => _selectApi(api),
        ),
    ];

    return Block(
      title: title,
      children: [
        for (var start = 0; start < tiles.length; start += columns)
          Row(
            children: [
              for (var i = start; i < start + columns; i++)
                Expanded(
                  child: i < tiles.length ? tiles[i] : const SizedBox.shrink(),
                ),
            ],
          ),
      ],
    );
  }

  void _selectApi(Api api) {
    setState(() {
      _api = api;
      AppConf().api = api;
      Client.setBaseUrl(api.host);
    });
  }
}

class _ApiTile extends StatelessWidget {
  const _ApiTile({
    required this.api,
    required this.latency,
    required this.testing,
    required this.selected,
    required this.onTap,
  });

  final Api api;
  final _Latency? latency;
  final bool testing;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final isDark = context.miuix.brightness == Brightness.dark;
    final latencyColor = latency == null
        ? null
        : (isDark ? latency!.tone.dark : latency!.tone.light);

    final cloud = Icon(
      selected ? Icons.cloud_done_outlined : Icons.cloud_queue_outlined,
      size: 22,
      color: selected ? colors.primary : colors.onSurfaceVariantSummary,
    );

    return MiuixBasicComponent(
      title: api.title,
      titleColor: MiuixBasicComponentColors(
        color: selected ? colors.primary : colors.onBackground,
        disabledColor: colors.disabledOnSecondaryVariant,
      ),
      summary: latency?.label ?? '测速中…',
      summaryColor: latencyColor == null
          ? null
          : MiuixBasicComponentColors(
              color: latencyColor,
              disabledColor: latencyColor,
            ),
      startAction: Stack(
        clipBehavior: Clip.none,
        children: [
          Container(
            padding: const EdgeInsets.all(6),
            decoration: BoxDecoration(
              color: selected
                  ? colors.primary.withValues(alpha: 0.14)
                  : colors.onSurfaceVariantSummary.withValues(alpha: 0.1),
              shape: BoxShape.circle,
            ),
            child: cloud,
          ),
          if (testing && !MediaQuery.disableAnimationsOf(context))
            const Positioned.fill(child: _SignalRipple()),
        ],
      ),
      endActions: [
        Icon(
          selected ? Icons.check_circle : Icons.radio_button_unchecked,
          color: selected ? colors.primary : colors.onSurfaceVariantSummary,
        ),
      ],
      insideMargin: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
      onClick: onTap,
    );
  }
}

class _SignalRipple extends StatelessWidget {
  const _SignalRipple();

  @override
  Widget build(BuildContext context) {
    final color = context.miuixColors.primary;
    return RepeatingAnimationBuilder<double>(
      duration: const Duration(milliseconds: 1500),
      animatable: Tween<double>(begin: 0, end: 1),
      builder: (context, t, _) {
        final spread = const Interval(
          0,
          0.87,
          curve: Curves.easeOut,
        ).transform(t);
        final opacity = t < 0.15
            ? Curves.easeOut.transform(t / 0.15)
            : 1 -
                  const Interval(
                    0.15,
                    0.87,
                    curve: Curves.easeOut,
                  ).transform(t);
        return Transform.scale(
          scale: 0.78 + 0.77 * spread,
          child: DecoratedBox(
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              border: Border.all(
                width: 1.5,
                color: color.withValues(alpha: 0.75 * opacity),
              ),
            ),
          ),
        );
      },
    );
  }
}
