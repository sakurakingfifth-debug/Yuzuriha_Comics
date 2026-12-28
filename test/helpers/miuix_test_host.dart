// ignore_for_file: deprecated_member_use
import 'package:flutter/material.dart' as legacy;
import 'package:flutter/widgets.dart';
import 'package:material_ui/material_ui.dart'
    show MaterialApp, MaterialUiCompatibilityBridge;

/// Gives tests the same legacy-Material bridge that `main.dart` installs.
///
/// `flutter_miuix` text fields/tooltips use the Flutter SDK's legacy Material
/// primitives, which need a legacy `Material` + localizations ancestor distinct
/// from `material_ui`'s classes. Place this above the Navigator via
/// `MaterialApp.builder` (or [miuixTestAppBuilder]) so dialogs, bottom sheets
/// and route overlays also inherit it.
Widget miuixTestHost(Widget child) {
  return MaterialUiCompatibilityBridge(
    child: legacy.Material(
      type: legacy.MaterialType.transparency,
      child: child,
    ),
  );
}

TransitionBuilder get miuixTestAppBuilder {
  return (context, child) => miuixTestHost(child!);
}

/// A `material_ui` MaterialApp wired identically to the real app bootstrap.
MaterialApp miuixTestApp({required Widget home}) {
  return MaterialApp(
    builder: miuixTestAppBuilder,
    home: home,
  );
}
