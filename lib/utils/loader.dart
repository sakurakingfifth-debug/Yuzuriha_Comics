import 'package:flutter/widgets.dart';
import 'package:flutter_miuix/miuix.dart';
import 'package:haka_comic/config/setup_config.dart';
import 'package:haka_comic/utils/extension.dart';

class Loader {
  static bool isShowing = false;
  static OverlayEntry? _entry;

  static void show() {
    if (isShowing) return;
    final overlay = navigatorKey.currentState?.overlay;
    if (overlay == null) return;
    isShowing = true;
    _entry = OverlayEntry(
      builder: (context) {
        final colors = context.miuixColors;
        return Stack(
          children: [
            const ModalBarrier(dismissible: false, color: Color(0x00000000)),
            Center(
              child: MiuixSurface(
                color: colors.surfaceContainer,
                contentColor: colors.onSurfaceContainer,
                cornerRadius: 16,
                shadowElevation: 12,
                child: const SizedBox(
                  width: 70,
                  height: 70,
                  child: Center(
                    child: MiuixCircularProgressIndicator(
                      size: 28,
                      strokeWidth: 3,
                    ),
                  ),
                ),
              ),
            ),
          ],
        );
      },
    );
    overlay.insert(_entry!);
  }

  static void hide() {
    if (!isShowing) return;
    isShowing = false;
    _entry?.remove();
    _entry = null;
  }
}
