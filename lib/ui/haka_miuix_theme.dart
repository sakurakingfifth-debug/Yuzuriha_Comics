import 'package:flutter/foundation.dart'
    show TargetPlatform, defaultTargetPlatform;
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart';
import 'package:haka_comic/providers/theme_color_provider.dart';
import 'package:haka_comic/providers/theme_mode_provider.dart';

const _fontFallback = <String>[
  'MiSans',
  'OPPO Sans',
  'HarmonyOS Sans SC',
  'Noto Sans SC',
  'PingFang SC',
  'Microsoft YaHei',
  'Segoe UI',
  'sans-serif',
];

/// Accent colors sampled from the official Miuix showcase's key-color palette.
///
/// `System` and `Blue` use the stock Miuix palette (#3482FF light / #277AF7
/// dark), exactly like the showcase's default `ColorSchemeMode.System`. The
/// other named accents keep the Miuix neutral surfaces while replacing only
/// the accent family, so selection states stay vivid instead of turning into
/// desaturated Material tonal colors.
Color hakaAccentColor(ThemeColorOption option, {required bool dark}) {
  return switch (option) {
    ThemeColorOption.system || ThemeColorOption.blue =>
      dark ? const Color(0xFF277AF7) : const Color(0xFF3482FF),
    ThemeColorOption.red =>
      dark ? const Color(0xFFFF584F) : const Color(0xFFFF3B30),
    ThemeColorOption.pink =>
      dark ? const Color(0xFFFF5C93) : const Color(0xFFE91E63),
    ThemeColorOption.green =>
      dark ? const Color(0xFF42D774) : const Color(0xFF36D167),
    ThemeColorOption.yellow =>
      dark ? const Color(0xFFFFC247) : const Color(0xFFFFB21D),
    ThemeColorOption.orange =>
      dark ? const Color(0xFFFF7A45) : const Color(0xFFFF5722),
    ThemeColorOption.purple =>
      dark ? const Color(0xFF9A75FF) : const Color(0xFF7C4DFF),
  };
}

/// Builds the complete Miuix color set for the selected brightness/accent.
///
/// The neutral hierarchy (surface, cards, dividers, secondary controls and
/// the blue-grey section-title color) follows upstream `lightColorScheme()` /
/// `darkColorScheme()`, which is what the official example renders.
MiuixColors hakaMiuixColors({
  required Brightness brightness,
  required ThemeColorOption color,
}) {
  final dark = brightness == Brightness.dark;
  final base = dark ? darkColorScheme() : lightColorScheme();
  if (color == ThemeColorOption.system || color == ThemeColorOption.blue) {
    return base;
  }

  final accent = hakaAccentColor(color, dark: dark);
  final surface = base.surface;
  final container = base.surfaceContainer;
  final tint = Color.alphaBlend(
    accent.withValues(alpha: dark ? 0.24 : 0.12),
    container,
  );
  final onAccent = color == ThemeColorOption.yellow
      ? const Color(0xFF231800)
      : Colors.white;
  final disabledAccent = Color.alphaBlend(
    accent.withValues(alpha: 0.38),
    surface,
  );
  final disabledAccentForeground = Color.alphaBlend(
    onAccent.withValues(alpha: 0.62),
    disabledAccent,
  );
  return base.copy(
    primary: accent,
    onPrimary: onAccent,
    primaryVariant: accent,
    onPrimaryVariant: Color.alphaBlend(
      accent.withValues(alpha: dark ? 0.58 : 0.36),
      surface,
    ),
    disabledPrimary: disabledAccent,
    disabledOnPrimary: disabledAccentForeground,
    disabledPrimaryButton: disabledAccent,
    disabledOnPrimaryButton: disabledAccentForeground,
    disabledPrimarySlider: disabledAccent,
    primaryContainer: accent,
    onPrimaryContainer: onAccent,
    onTertiaryContainer: dark
        ? Color.lerp(accent, Colors.white, 0.22)!
        : accent,
    tertiaryContainer: tint,
    tertiaryContainerVariant: tint,
    sliderBackground: Color.alphaBlend(
      accent.withValues(alpha: dark ? 0.24 : 0.15),
      surface,
    ),
    sliderKeyPointForeground: Color.lerp(accent, Colors.white, 0.18)!,
  );
}

/// Typography for the redesigned app.
///
/// Weights stay at the upstream Miuix values. The heavier look of the showcase
/// comes from the Android system `sans-serif` family (`SysFont` / OPPO Sans on
/// this device) that Compose uses by default, not from an artificial weight
/// bump. Flutter's default Roboto made the first attempt look noticeably
/// thinner, so the font family is switched in [hakaMiuixTextStyles] instead.
MiuixTextStyles hakaMiuixTextStyles() {
  final base = defaultTextStyles();
  // The v0.9.5 showcase APK renders with the device's SysSans/OPSans typeface
  // and a heavy effective weight (the ColorOS system font weight). Flutter's
  // default Roboto looked much thinner; `sys-sans-en` is the Android system
  // family that matches the reference glyphs.
  final family = defaultTargetPlatform == TargetPlatform.android
      ? 'sys-sans-en'
      : null;
  TextStyle font(TextStyle style) =>
      family == null ? style : style.copyWith(fontFamily: family);
  return MiuixTextStyles(
    main: font(base.main),
    paragraph: font(base.paragraph),
    body1: font(base.body1),
    body2: font(base.body2),
    button: font(base.button),
    footnote1: font(base.footnote1),
    footnote2: font(base.footnote2),
    headline1: font(base.headline1),
    headline2: font(base.headline2),
    // With the +300 Android adjustment a bold base would clamp to w900 for
    // CJK glyphs (heavier than the reference's 700). Start from w500 so
    // section titles land at the same effective weight as row titles.
    subtitle: font(
      base.subtitle.copyWith(
        letterSpacing: 0,
        fontWeight: family == null ? base.subtitle.fontWeight : FontWeight.w500,
      ),
    ),
    title1: font(base.title1),
    title2: font(base.title2),
    title3: font(base.title3.copyWith(letterSpacing: 0)),
    title4: font(base.title4.copyWith(letterSpacing: 0)),
  );
}

/// Maps the Miuix token set onto the part of Material's `ColorScheme` that
/// legacy infrastructure still reads (icons, overlays, image placeholders).
ColorScheme hakaColorSchemeFromMiuix(MiuixThemeData theme) {
  final c = theme.colors;
  final brightness = theme.brightness;
  final base = ColorScheme.fromSeed(
    seedColor: c.primary,
    brightness: brightness,
  );
  return base.copyWith(
    primary: c.primary,
    onPrimary: c.onPrimary,
    primaryContainer: c.tertiaryContainer,
    onPrimaryContainer: c.onTertiaryContainer,
    secondary: c.primaryContainer,
    onSecondary: c.onPrimaryContainer,
    secondaryContainer: c.secondaryContainer,
    onSecondaryContainer: c.onBackground,
    tertiary: c.primaryVariant,
    onTertiary: c.onPrimary,
    tertiaryContainer: c.tertiaryContainer,
    onTertiaryContainer: c.onTertiaryContainer,
    error: c.error,
    onError: c.onError,
    errorContainer: c.errorContainer,
    onErrorContainer: c.onErrorContainer,
    surface: c.surface,
    onSurface: c.onSurface,
    onSurfaceVariant: c.onSurfaceVariantSummary,
    surfaceContainerLowest: brightness == Brightness.light
        ? c.surface
        : c.background,
    surfaceContainerLow: c.surfaceContainer,
    surfaceContainer: c.surfaceContainer,
    surfaceContainerHigh: c.surfaceContainerHigh,
    surfaceContainerHighest: c.surfaceContainerHighest,
    outline: c.outline,
    outlineVariant: c.dividerLine,
    shadow: Colors.black,
    scrim: Colors.black,
    inverseSurface: c.background,
    onInverseSurface: c.onBackground,
    inversePrimary: c.onPrimaryVariant,
    surfaceTint: Colors.transparent,
  );
}

/// Material theme retained only as navigator/overlay infrastructure.
ThemeData hakaThemeFromMiuix(
  MiuixThemeData theme, {
  required PageTransitionsTheme pageTransitionsTheme,
}) {
  final c = theme.colors;
  final base = ThemeData(
    useMaterial3: true,
    brightness: theme.brightness,
    colorScheme: hakaColorSchemeFromMiuix(theme),
  );
  final baseText = base.textTheme.apply(
    bodyColor: c.onBackground,
    displayColor: c.onBackground,
    fontFamily: defaultTargetPlatform == TargetPlatform.android
        ? 'sys-sans-en'
        : null,
    fontFamilyFallback: _fontFallback,
  );
  final textTheme = baseText.copyWith(
    bodySmall: baseText.bodySmall?.copyWith(fontSize: 13, height: 1.3),
    bodyMedium: baseText.bodyMedium?.copyWith(fontSize: 14, height: 1.35),
    bodyLarge: baseText.bodyLarge?.copyWith(fontSize: 16, height: 1.35),
    labelSmall: baseText.labelSmall?.copyWith(fontSize: 11),
    labelMedium: baseText.labelMedium?.copyWith(fontSize: 13),
    labelLarge: baseText.labelLarge?.copyWith(
      fontSize: 14,
      fontWeight: FontWeight.w600,
    ),
    titleSmall: baseText.titleSmall?.copyWith(
      fontSize: 14,
      fontWeight: FontWeight.w700,
    ),
    titleMedium: baseText.titleMedium?.copyWith(
      fontSize: 16,
      fontWeight: FontWeight.w600,
    ),
    titleLarge: baseText.titleLarge?.copyWith(
      fontSize: 18,
      fontWeight: FontWeight.w600,
    ),
    headlineSmall: baseText.headlineSmall?.copyWith(
      fontSize: 20,
      fontWeight: FontWeight.w600,
    ),
    headlineMedium: baseText.headlineMedium?.copyWith(
      fontSize: 24,
      fontWeight: FontWeight.w600,
    ),
  );

  return base.copyWith(
    scaffoldBackgroundColor: c.surface,
    canvasColor: c.surface,
    cardColor: c.surfaceContainer,
    dividerColor: c.dividerLine,
    primaryColor: c.primary,
    disabledColor: c.disabledOnSurface,
    highlightColor: Colors.transparent,
    splashColor: Colors.transparent,
    hoverColor: c.primary.withValues(alpha: 0.06),
    textTheme: textTheme,
    iconTheme: IconThemeData(color: c.onSurfaceSecondary, size: 22),
    appBarTheme: AppBarTheme(
      backgroundColor: c.surface,
      foregroundColor: c.onSurface,
      surfaceTintColor: Colors.transparent,
      scrolledUnderElevation: 0,
      elevation: 0,
      centerTitle: false,
      titleTextStyle: textTheme.titleLarge?.copyWith(color: c.onSurface),
    ),
    dividerTheme: DividerThemeData(
      color: c.dividerLine,
      thickness: 0.75,
      space: 0.75,
    ),
    pageTransitionsTheme: pageTransitionsTheme,
    visualDensity: VisualDensity.standard,
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: c.secondaryContainer,
      hintStyle: TextStyle(color: c.onSurfaceVariantSummary),
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide.none,
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide.none,
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide(color: c.primary, width: 2),
      ),
      errorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide(color: c.error, width: 1.5),
      ),
    ),
  );
}

/// Applies the selected Miuix brightness/accent palette to the whole app.
///
/// Unlike the old Material seed flow this no longer pulls the wallpaper's
/// purple Monet palette for the default "System" option; it uses the official
/// Miuix blue palette just like the v0.9.5 showcase, while the named accents
/// remain available in the settings sheet.
class HakaMiuixThemeHost extends StatelessWidget {
  const HakaMiuixThemeHost({
    super.key,
    required this.themeMode,
    required this.themeColor,
    required this.pageTransitionsTheme,
    required this.child,
  });

  final ThemeModeOption themeMode;
  final ThemeColorOption themeColor;
  final PageTransitionsTheme pageTransitionsTheme;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final systemDark =
        MediaQuery.platformBrightnessOf(context) == Brightness.dark;
    final isDark = switch (themeMode) {
      ThemeModeOption.light => false,
      ThemeModeOption.dark => true,
      ThemeModeOption.system => systemDark,
    };
    final brightness = isDark ? Brightness.dark : Brightness.light;
    final themeData = MiuixThemeData(
      colors: hakaMiuixColors(brightness: brightness, color: themeColor),
      textStyles: hakaMiuixTextStyles(),
      brightness: brightness,
      // The showcase's text measures as SysSans weight 700 across titles,
      // rows, values and labels (the device applies a heavy system font
      // weight). Matching it needs +300 over Miuix's normal 400/500 bases.
      fontWeightAdjustment: defaultTargetPlatform == TargetPlatform.android
          ? 300
          : 0,
    );
    return MiuixTheme(
      data: themeData,
      child: Theme(
        data: hakaThemeFromMiuix(
          themeData,
          pageTransitionsTheme: pageTransitionsTheme,
        ),
        child: child,
      ),
    );
  }
}
