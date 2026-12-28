import 'package:flutter/foundation.dart'
    show TargetPlatform, defaultTargetPlatform;
import 'package:flutter_miuix/miuix.dart';
import 'package:material_ui/material_ui.dart';
import 'package:haka_comic/providers/theme_color_provider.dart';
import 'package:haka_comic/providers/theme_mode_provider.dart';

const _fontFallback = <String>[
  'MiSans',
  'HarmonyOS Sans SC',
  'Noto Sans SC',
  'PingFang SC',
  'Microsoft YaHei',
  'Segoe UI',
  'sans-serif',
];

/// Keeps the accent derived from the user's wallpaper / theme colour, while
/// restoring Miuix's neutral HyperOS surfaces and its soft accent containers.
///
/// `flutter_miuix`'s default Monet mapping faithfully follows Material's tonal
/// surfaces (tinted cards, lavender `tertiaryContainer`). That reads as leftover
/// Material You in a Miuix app, so this app-level normalizer restores the
/// upstream Miuix surface hierarchy and derives selection backgrounds from the
/// active accent instead.
MiuixColors hakaHyperOsColors(MiuixThemeData theme) {
  final c = theme.colors;
  final dark = theme.brightness == Brightness.dark;
  final primary = c.primary;
  final surface = dark ? const Color(0xFF000000) : const Color(0xFFF7F7F7);
  final container = dark ? const Color(0xFF242424) : const Color(0xFFFFFFFF);
  final high = dark ? const Color(0xFF292929) : const Color(0xFFF0F0F0);
  final highest = dark ? const Color(0xFF2D2D2D) : const Color(0xFFE8E8E8);
  final onSurface = dark ? const Color(0xFFF2F2F2) : const Color(0xFF000000);
  final accentContainer = Color.alphaBlend(
    primary.withValues(alpha: dark ? 0.24 : 0.10),
    container,
  );

  return c.copy(
    background: dark ? const Color(0xFF242424) : const Color(0xFFFFFFFF),
    onBackground: dark ? const Color(0xE6FFFFFF) : const Color(0xFF000000),
    onBackgroundVariant: primary,
    surface: surface,
    onSurface: onSurface,
    surfaceVariant: container,
    onSurfaceSecondary: dark
        ? const Color(0xCCFFFFFF)
        : const Color(0xCC000000),
    onSurfaceVariantSummary: dark
        ? const Color(0x80FFFFFF)
        : const Color(0x99000000),
    onSurfaceVariantActions: dark
        ? const Color(0x66FFFFFF)
        : const Color(0x66000000),
    disabledOnSurface: dark ? const Color(0xFF666666) : const Color(0xFFB2B2B2),
    surfaceContainer: container,
    onSurfaceContainer: dark
        ? const Color(0xE6FFFFFF)
        : const Color(0xFF000000),
    surfaceContainerHigh: high,
    onSurfaceContainerHigh: dark
        ? const Color(0xE6FFFFFF)
        : const Color(0xFF000000),
    surfaceContainerHighest: highest,
    onSurfaceContainerHighest: onSurface,
    outline: dark ? const Color(0xFF404040) : const Color(0xFFD9D9D9),
    dividerLine: dark ? const Color(0xFF393939) : const Color(0xFFE0E0E0),
    windowDimming: dark ? const Color(0x99000000) : const Color(0x4D000000),
    // Neutral grey secondary controls (Miuix buttons, text fields, sheets).
    secondary: dark ? const Color(0xFF505050) : const Color(0xFFE6E6E6),
    onSecondary: const Color(0xFFFFFFFF),
    secondaryVariant: dark ? const Color(0xFF434343) : const Color(0xFFF0F0F0),
    onSecondaryVariant: dark
        ? const Color(0xFFD9D9D9)
        : const Color(0xFF303030),
    disabledSecondary: dark ? const Color(0xFF3F3F3F) : const Color(0xFFF0F0F0),
    disabledOnSecondary: dark
        ? const Color(0xFF797979)
        : const Color(0xFFFCFCFC),
    disabledSecondaryVariant: dark
        ? const Color(0xFF404040)
        : const Color(0xFFF2F2F2),
    disabledOnSecondaryVariant: dark
        ? const Color(0xFF707170)
        : const Color(0xFFB2B2B2),
    secondaryContainer: dark
        ? const Color(0xFF434343)
        : const Color(0xFFF0F0F0),
    onSecondaryContainer: dark
        ? const Color(0xFF7C7C7C)
        : const Color(0xFFA9A9A9),
    secondaryContainerVariant: dark
        ? const Color(0xFF4F4F4F)
        : const Color(0xFFF0F0F0),
    onSecondaryContainerVariant: dark
        ? const Color(0xFF959595)
        : const Color(0xFFA8A8A8),
    // HyperOS selection / badge colour follows the current accent.
    primaryContainer: primary,
    onPrimaryContainer: c.onPrimary,
    primaryVariant: primary,
    onPrimaryVariant: c.onPrimary,
    tertiaryContainer: accentContainer,
    tertiaryContainerVariant: accentContainer,
    onTertiaryContainer: dark ? c.primaryVariant : primary,
  );
}

/// Maps the Miuix token set onto the small part of Material's `ColorScheme`
/// that legacy screens still read for colors (icons, overlays, image labels).
///
/// All visible controls and surfaces are rendered by `flutter_miuix`; keeping
/// this bridge to one place prevents stray Material purple/tonal colours from
/// leaking into the HyperOS palette while screens are migrated incrementally.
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

/// Material theme retained only as the navigator/overlay infrastructure.
///
/// Widgets that still read `Theme.of(context).colorScheme` receive Miuix
/// colours, and Miuix widgets themselves read `MiuixTheme.of(context)`.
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
      fontWeight: FontWeight.w600,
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
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: BorderSide.none,
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: BorderSide.none,
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: BorderSide(color: c.primary, width: 2),
      ),
      errorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: BorderSide(color: c.error, width: 1.5),
      ),
    ),
  );
}

/// Rebuilds the app's Miuix theme from the user's brightness/colour choices.
///
/// `flutter_miuix` already ships HCT dynamic palette generation and Android
/// wallpaper Monet extraction, so the previous `dynamic_color` bridge is no
/// longer needed. "System" uses the wallpaper seed; named colours use their
/// Material accent as the Miuix key colour.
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
    // "System" reads the wallpaper on Android. Other platforms have no Monet
    // provider, so use Miuix's signature blue instead of the package's purple
    // fallback seed (which would look like leftover Material You).
    final keyColor = switch (themeColor) {
      ThemeColorOption.system =>
        defaultTargetPlatform == TargetPlatform.android
            ? null
            : const Color(0xFF3482FF),
      _ => themeColor.color,
    };
    return MiuixThemeController(
      colorSchemeMode: isDark
          ? MiuixColorSchemeMode.monetDark
          : MiuixColorSchemeMode.monetLight,
      keyColor: keyColor,
      textStyles: defaultTextStyles(),
      isDark: isDark,
      child: Builder(
        builder: (context) {
          final theme = MiuixTheme.of(context)
              .copyWith(colors: hakaHyperOsColors(MiuixTheme.of(context)));
          return Theme(
            data: hakaThemeFromMiuix(
              theme,
              pageTransitionsTheme: pageTransitionsTheme,
            ),
            child: MiuixTheme(data: theme, child: child),
          );
        },
      ),
    );
  }
}
