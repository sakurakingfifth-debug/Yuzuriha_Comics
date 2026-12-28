import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/utils/extension.dart';

/// Layout tokens taken from the Miuix v0.9.5 showcase.
abstract final class HkLayout {
  /// Cards sit 12dp from the screen edges in the showcase.
  static const double pageHorizontal = 12;
  static const double cardRadius = 16;
  static const double cardGap = 12;
  static const double fieldRadius = 22;
  static const double glassNavMaxWidth = 480;
}

/// Miuix vector icons used by the redesigned chrome (thin, rounded Miuix
/// glyphs instead of heavy Material icons).
abstract final class AppIcons {
  static final home = MiuixIcons.extended.byName('home')!;
  static final book = MiuixIcons.os4.book;
  static final search = MiuixIcons.os4.search;
  static final settings = MiuixIcons.os4.settings;
  static final tune = MiuixIcons.extended.byName('tune')!;
  static final more = MiuixIcons.os4.more;
  static final back = MiuixIcons.os4.chevronBackward;
  static final contacts = MiuixIcons.extended.byName('contacts')!;
  static final notifications = MiuixIcons.os4.notifications;
  static final starred = MiuixIcons.os4.starred;
  static final messages = MiuixIcons.os4.messages;
  static final album = MiuixIcons.os4.album;
  static final download = MiuixIcons.extended.byName('download')!;
  static final folder = MiuixIcons.extended.byName('folder')!;
  static final addFolder = MiuixIcons.os4.addFolder;
  static final image = MiuixIcons.os4.image;
  static final favorites = MiuixIcons.os4.favorites;
  static final favoritesFill = MiuixIcons.os4.favoritesFill;
  static final recent = MiuixIcons.extended.byName('recent')!;
  static final theme = MiuixIcons.os4.theme;
  static final info = MiuixIcons.extended.byName('info')!;
  static final create = MiuixIcons.extended.byName('create')!;
  static final refresh = MiuixIcons.extended.byName('refresh')!;
  static final close = MiuixIcons.extended.byName('close')!;
  static final add = MiuixIcons.os4.add;
  static final delete = MiuixIcons.extended.byName('delete')!;
  static final copy = MiuixIcons.extended.byName('copy')!;
  static final send = MiuixIcons.extended.byName('send')!;
  static final sort = MiuixIcons.extended.byName('sort')!;
  static final filter = MiuixIcons.extended.byName('filter')!;
  static final check = MiuixIcons.extended.byName('ok')!;
  static final forward = MiuixIcons.extended.byName('forward')!;
  static final link = MiuixIcons.extended.byName('link')!;
  static final expandMore = MiuixIcons.extended.byName('expandMore')!;
  static final expandLess = MiuixIcons.extended.byName('expandLess')!;
  static final lock = MiuixIcons.extended.byName('lock')!;
  static final edit = MiuixIcons.extended.byName('edit')!;
  static final clear = MiuixIcons.extended.byName('clear')!;
  static final reply = MiuixIcons.extended.byName('reply')!;
  static final share = MiuixIcons.extended.byName('share')!;
  static final createFolder = MiuixIcons.extended.byName('addFolder')!;
  static final imageAlbum = MiuixIcons.extended.byName('album')!;
  static final scan = MiuixIcons.extended.byName('scan')!;
  static final cloud = MiuixIcons.extended.byName('uploadCloud')!;
  static final infoCircle = MiuixIcons.extended.byName('help')!;
  static final folderFill = MiuixIcons.extended.byName('folderFill')!;
  static final block = MiuixIcons.extended.byName('blocklist')!;
  static final translate = MiuixIcons.extended.byName('translate')!;
}

/// Workaround for flutter_miuix 1.4.0's GlassTopAppBar sign mismatch.
///
/// The scroll behavior stores a positive pixel offset, while the glass top
/// bar expects the Compose convention (negative once scrolled): it uses
/// `contentOffset.isNegative` to switch its actions to glass and
/// `-contentOffset / 48` to ramp the progressive blur. Storing the negated
/// value here makes the blur band and floating glass buttons work while
/// leaving the collapse (`heightOffset`) mechanics untouched.
class _HakaTopAppBarState extends MiuixTopAppBarState {
  double _flipped = 0;

  @override
  double get contentOffset => _flipped;

  @override
  set contentOffset(double value) => _flipped = value == 0 ? 0 : -value;
}

/// [MiuixExitUntilCollapsedScrollBehavior] with the glass-top-bar sign fix.
class HakaScrollBehavior extends MiuixExitUntilCollapsedScrollBehavior {
  HakaScrollBehavior() : super(state: _HakaTopAppBarState());
}

/// Frosted band brush for the collapsed glass top bar.
///
/// [MiuixGlassTopAppBar]'s progressive-blur mode only tints the band with 30%
/// surface, which leaves scrolling content readable behind the title. The
/// v0.9.5 showcase's top bar is much more opaque/frosted, so add a stronger
/// surface gradient that fades out before the band's bottom edge.
LinearGradient hakaTopBarBandBrush(BuildContext context) {
  final surface = context.miuixColors.surface;
  return LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    stops: const [0, 0.55, 1],
    colors: [
      surface.withValues(alpha: 0.78),
      surface.withValues(alpha: 0.66),
      surface.withValues(alpha: 0),
    ],
  );
}

/// Glass icon action used in [MiuixGlassTopAppBar.actions].
class MiuixTopBarAction extends StatelessWidget {
  const MiuixTopBarAction({
    super.key,
    required this.icon,
    required this.onPressed,
    this.tooltip,
    this.semanticLabel,
    this.iconSize = 24,
  });

  final MiuixVectorIcon icon;
  final VoidCallback? onPressed;
  final String? tooltip;
  final String? semanticLabel;
  final double iconSize;

  @override
  Widget build(BuildContext context) {
    return MiuixGlassIconButton(
      onPressed: onPressed,
      tooltip: tooltip,
      semanticLabel: semanticLabel ?? tooltip,
      child: MiuixIcon(vector: icon, size: iconSize),
    );
  }
}

/// The Miuix v0.9.5 showcase page skeleton: expanding glass TopAppBar with
/// large title + subtitle, blur on scroll, content backdrop capture and an
/// optional glass bottom bar.
class MiuixPageScaffold extends StatefulWidget {
  const MiuixPageScaffold({
    super.key,
    required this.title,
    required this.content,
    this.subtitle = '',
    this.actions = const [],
    this.bottomContent,
    this.bottomBar,
    this.automaticallyImplyLeading = true,
    this.leadingOverride,
    this.progressiveBlur = true,
  });

  final String title;
  final String subtitle;
  final List<Widget> actions;
  final Widget? bottomContent;
  final Widget? bottomBar;
  final bool automaticallyImplyLeading;
  final Widget? leadingOverride;
  final bool progressiveBlur;

  /// Same contract as `MiuixScaffold.content`: apply the received padding to
  /// the page's scrollable so the large title never overlaps the first card.
  final Widget Function(BuildContext context, EdgeInsets padding) content;

  @override
  State<MiuixPageScaffold> createState() => _MiuixPageScaffoldState();
}

class _MiuixPageScaffoldState extends State<MiuixPageScaffold> {
  final _contentBackdrop = MiuixLayerBackdrop();
  final _behavior = HakaScrollBehavior();

  @override
  void dispose() {
    _behavior.state.dispose();
    _contentBackdrop.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final canPop =
        widget.automaticallyImplyLeading && Navigator.of(context).canPop();
    final navigationIcon =
        widget.leadingOverride ??
        (canPop
            ? MiuixGlassIconButton(
                onPressed: () => Navigator.of(context).maybePop(),
                tooltip: '返回',
                semanticLabel: '返回',
                child: MiuixIcon(vector: AppIcons.back, size: 24),
              )
            : null);
    return MiuixScaffold(
      topBar: MiuixGlassTopAppBar(
        title: widget.title,
        subtitle: widget.subtitle,
        largeTitle: widget.title,
        backdrop: _contentBackdrop,
        progressiveBlur: widget.progressiveBlur,
        bandBrush: hakaTopBarBandBrush(context),
        scrollBehavior: _behavior,
        navigationIcon: navigationIcon,
        actions: widget.actions,
        bottomContent: widget.bottomContent,
      ),
      bottomBar: widget.bottomBar,
      content: (padding) => MiuixLayerBackdropCapture(
        backdrop: _contentBackdrop,
        child: ColoredBox(
          color: context.miuixColors.surface,
          child: MiuixScrollBehaviorListener(
            behavior: _behavior,
            child: widget.content(context, padding),
          ),
        ),
      ),
    );
  }
}

/// Section title in the showcase's blue-grey bold style. If used inside a
/// list that already has 12dp horizontal padding, the default 16dp padding
/// aligns the text to the same 28dp inset as the large page title.
class MiuixSectionTitle extends StatelessWidget {
  const MiuixSectionTitle(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    return MiuixSmallTitle(
      text,
      insideMargin: const EdgeInsets.fromLTRB(16, 8, 16, 8),
    );
  }
}

/// Sample-style search entry pill ("Search" bar from the showcase Home).
class MiuixSearchEntry extends StatelessWidget {
  const MiuixSearchEntry({
    super.key,
    required this.hint,
    required this.onTap,
    this.autofocus = false,
  });

  final String hint;
  final VoidCallback onTap;
  final bool autofocus;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return MiuixPressable(
      onPressed: onTap,
      borderRadius: BorderRadius.circular(26),
      child: Container(
        height: 52,
        padding: const EdgeInsets.symmetric(horizontal: 20),
        decoration: BoxDecoration(
          color: colors.surfaceContainerHigh,
          borderRadius: BorderRadius.circular(26),
        ),
        child: Row(
          children: [
            MiuixIcon(
              vector: AppIcons.search,
              size: 22,
              tint: colors.onSurfaceVariantSummary,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: MiuixText(
                hint,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: context.miuixText.headline1.copyWith(
                  color: colors.onSurfaceVariantSummary,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Centered loading state with the stock Miuix spinner.
class MiuixLoadingView extends StatelessWidget {
  const MiuixLoadingView({super.key, this.label});

  final String? label;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        spacing: 14,
        children: [
          MiuixCircularProgressIndicator(
            size: 32,
            strokeWidth: 3,
            colors: MiuixProgressIndicatorColors(
              foregroundColor: colors.primary,
              disabledForegroundColor: colors.disabledPrimary,
              backgroundColor: colors.sliderBackground,
            ),
          ),
          if (label != null)
            MiuixText(
              label!,
              style: context.miuixText.body2.copyWith(
                color: colors.onSurfaceVariantSummary,
              ),
            ),
        ],
      ),
    );
  }
}

/// Miuix empty/error state with a large rounded placeholder and primary CTA.
class MiuixStatusView extends StatelessWidget {
  const MiuixStatusView({
    super.key,
    required this.message,
    this.title,
    this.icon,
    this.actionLabel,
    this.onAction,
    this.compact = false,
  });

  final String message;
  final String? title;
  final MiuixVectorIcon? icon;
  final String? actionLabel;
  final VoidCallback? onAction;
  final bool compact;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    return Center(
      child: Padding(
        padding: EdgeInsets.symmetric(
          horizontal: 32,
          vertical: compact ? 24 : 48,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: compact ? 56 : 72,
              height: compact ? 56 : 72,
              decoration: BoxDecoration(
                color: colors.surfaceContainerHigh,
                borderRadius: BorderRadius.circular(compact ? 18 : 24),
              ),
              alignment: Alignment.center,
              child: MiuixIcon(
                vector: icon ?? AppIcons.infoCircle,
                size: compact ? 28 : 34,
                tint: colors.onSurfaceVariantSummary,
              ),
            ),
            const SizedBox(height: 18),
            if (title != null) ...[
              MiuixText(
                title!,
                textAlign: TextAlign.center,
                style: context.miuixText.title4.copyWith(
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(height: 6),
            ],
            MiuixText(
              message,
              textAlign: TextAlign.center,
              maxLines: 4,
              overflow: TextOverflow.ellipsis,
              style: context.miuixText.body2.copyWith(
                color: colors.onSurfaceVariantSummary,
                height: 1.4,
              ),
            ),
            if (actionLabel != null && onAction != null) ...[
              const SizedBox(height: 20),
              MiuixButton(
                onPressed: onAction,
                colors: MiuixButtonDefaults.buttonColorsPrimary(context),
                minHeight: 46,
                insideMargin: const EdgeInsets.symmetric(
                  horizontal: 28,
                  vertical: 12,
                ),
                child: Text(actionLabel!),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

/// Primary button with the showcase's dimensions (about 52dp tall, 16dp
/// radius, 17sp semibold label).
class MiuixPrimaryButton extends StatelessWidget {
  const MiuixPrimaryButton({
    super.key,
    required this.onPressed,
    required this.child,
    this.isLoading = false,
    this.expanded = true,
  });

  final VoidCallback? onPressed;
  final Widget child;
  final bool isLoading;
  final bool expanded;

  @override
  Widget build(BuildContext context) {
    final colors = context.miuixColors;
    final button = MiuixButton(
      onPressed: isLoading ? null : onPressed,
      enabled: !isLoading && onPressed != null,
      colors: MiuixButtonDefaults.buttonColorsPrimary(context),
      cornerRadius: 16,
      minHeight: 52,
      insideMargin: const EdgeInsets.symmetric(horizontal: 20, vertical: 15),
      child: isLoading
          ? SizedBox.square(
              dimension: 20,
              child: MiuixCircularProgressIndicator(
                size: 20,
                strokeWidth: 2.2,
                colors: MiuixProgressIndicatorColors(
                  foregroundColor: colors.onPrimary,
                  disabledForegroundColor: colors.disabledOnPrimaryButton,
                  backgroundColor: colors.onPrimary.withValues(alpha: 0.25),
                ),
              ),
            )
          : DefaultTextStyle.merge(
              style: TextStyle(
                fontSize: 17,
                fontWeight: FontWeight.w700,
                color: onPressed != null
                    ? colors.onPrimary
                    : colors.disabledOnPrimaryButton,
              ),
              child: child,
            ),
    );
    if (!expanded) return button;
    return SizedBox(width: double.infinity, child: button);
  }
}
