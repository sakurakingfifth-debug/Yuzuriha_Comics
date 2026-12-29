from __future__ import annotations

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

SRC = Path(__file__).resolve().parent.parent / "assets" / "app_icon_source.png"
PROJECT = Path(__file__).resolve().parent.parent
OUT = PROJECT / "screenshots" / "miuix"
RES = PROJECT / "android" / "app" / "src" / "main" / "res"

SOURCE = Image.open(SRC).convert("RGBA")
CLASSIC_BG = (43, 44, 48, 255)  # sampled from the uploaded artwork background
MODERN_BG = (255, 233, 242, 255)
CLASSIC_RING = (255, 198, 219, 255)
MODERN_RING = (255, 151, 185, 255)
WHITE = (255, 255, 255, 255)


def circle_portrait(
    canvas_size: int,
    outer_diameter: int,
    ring_color: tuple[int, int, int, int] | None = None,
    ring_width: float = 0,
) -> Image.Image:
    """A supersampled, antialiased circular portrait on a transparent canvas."""
    ss = 4 if canvas_size <= 512 else 2
    big = canvas_size * ss
    layer = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = max(2, outer_diameter * ss)
    if ring_color is not None and ring_width > 0:
        ImageDraw.Draw(layer).ellipse(
            ((big - d) // 2, (big - d) // 2, (big + d) // 2, (big + d) // 2),
            fill=ring_color,
        )
    inner = max(2, d - int(round(ring_width * ss * 2)))
    portrait = SOURCE.resize((inner, inner), Image.Resampling.LANCZOS)
    mask = Image.new("L", (inner, inner), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, inner - 1, inner - 1), fill=255)
    off = (big - inner) // 2
    layer.paste(portrait, (off, off), mask)
    return layer.resize((canvas_size, canvas_size), Image.Resampling.LANCZOS)


def rounded_icon(
    size: int,
    bg: tuple[int, int, int, int],
    ring_color: tuple[int, int, int, int],
    radius_ratio: float = 0.22,
) -> Image.Image:
    """Opaque rounded-square fallback icon for legacy mipmaps / desktop icons."""
    ss = 2
    big = size * ss
    base = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    ImageDraw.Draw(base).rounded_rectangle(
        (0, 0, big - 1, big - 1),
        radius=int(round(big * radius_ratio)),
        fill=bg,
    )
    portrait = circle_portrait(
        big,
        int(round(big * 0.875)),
        ring_color,
        big * 0.018,
    )
    base.alpha_composite(portrait)
    return base.resize((size, size), Image.Resampling.LANCZOS)


def opaque_icon(size: int, bg: tuple[int, int, int, int], ratio: float) -> Image.Image:
    """Opaque square icon (iOS AppIcon must not contain alpha)."""
    base = Image.new("RGBA", (size, size), bg)
    portrait = circle_portrait(size, int(round(size * ratio)), CLASSIC_RING, size * 0.012)
    base.alpha_composite(portrait)
    return base.convert("RGB")


def monochrome_layer(size: int, diameter_ratio: float = 64 / 108) -> Image.Image:
    """Themed icon glyph: alpha derived from the artwork luminance inside a circle."""
    ss = 4
    big = size * ss
    d = max(2, int(round(big * diameter_ratio)))
    gray = SOURCE.convert("L").resize((d, d), Image.Resampling.LANCZOS)
    arr = np.asarray(gray, dtype=np.float32) / 255.0
    alpha = np.clip((arr - 0.16) / 0.52, 0.0, 1.0)
    mask = Image.new("L", (d, d), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, d - 1, d - 1), fill=255)
    alpha = (alpha * (np.asarray(mask, dtype=np.float32) / 255.0) * 255).astype(np.uint8)
    rgba = np.zeros((d, d, 4), dtype=np.uint8)
    rgba[..., :3] = 255
    rgba[..., 3] = alpha
    glyph = Image.fromarray(rgba, mode="RGBA")
    layer = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    off = (big - d) // 2
    layer.paste(glyph, (off, off))
    return layer.resize((size, size), Image.Resampling.LANCZOS)


def solid_bg(size: int, bg: tuple[int, int, int, int]) -> Image.Image:
    return Image.new("RGBA", (size, size), bg)


# --- Android adaptive icon layers -------------------------------------------------
DENSITIES = {
    "mdpi": 108,
    "hdpi": 162,
    "xhdpi": 216,
    "xxhdpi": 324,
    "xxxhdpi": 432,
}
LEGACY_SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

for density, px in DENSITIES.items():
    drawable = RES / f"drawable-{density}"
    drawable.mkdir(parents=True, exist_ok=True)
    dial = px * 64 / 108
    ring = px * 1.6 / 108
    solid_bg(px, CLASSIC_BG).save(drawable / "ic_launcher_background.png", optimize=True)
    circle_portrait(px, int(round(dial)), CLASSIC_RING, ring).save(
        drawable / "ic_launcher_foreground.png", optimize=True
    )
    monochrome_layer(px).save(drawable / "ic_launcher_monochrome.png", optimize=True)

    solid_bg(px, MODERN_BG).save(drawable / "ic_launcher_background_modern.png", optimize=True)
    circle_portrait(px, int(round(dial)), MODERN_RING, ring).save(
        drawable / "ic_launcher_foreground_modern.png", optimize=True
    )
    monochrome_layer(px).save(drawable / "ic_launcher_monochrome_modern.png", optimize=True)

    mipmap = RES / f"mipmap-{density}"
    mipmap.mkdir(parents=True, exist_ok=True)
    legacy = LEGACY_SIZES[density]
    rounded_icon(legacy, CLASSIC_BG, CLASSIC_RING).save(mipmap / "ic_launcher.png", optimize=True)
    rounded_icon(legacy, MODERN_BG, MODERN_RING).save(
        mipmap / "ic_launcher_modern.png", optimize=True
    )

# --- Adaptive XML: layers already respect the 66dp safe zone ---------------------
ADAPTIVE_CLASSIC = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@drawable/ic_launcher_background"/>
  <foreground android:drawable="@drawable/ic_launcher_foreground"/>
  <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
"""
ADAPTIVE_MODERN = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@drawable/ic_launcher_background_modern"/>
  <foreground android:drawable="@drawable/ic_launcher_foreground_modern"/>
  <monochrome android:drawable="@drawable/ic_launcher_monochrome_modern"/>
</adaptive-icon>
"""
(RES / "mipmap-anydpi-v26" / "ic_launcher.xml").write_text(ADAPTIVE_CLASSIC, encoding="utf-8", newline="\n")
(RES / "mipmap-anydpi-v26" / "ic_launcher_modern.xml").write_text(
    ADAPTIVE_MODERN, encoding="utf-8", newline="\n"
)

# --- Shared source assets (in-app preview, login logo, desktop metadata) ----------
assets = PROJECT / "assets" / "icons"
(assets / "android").mkdir(parents=True, exist_ok=True)
solid_bg(432, CLASSIC_BG).save(assets / "android" / "ic_launcher_background.png", optimize=True)
circle_portrait(432, int(round(432 * 64 / 108)), CLASSIC_RING, 432 * 1.6 / 108).save(
    assets / "android" / "ic_launcher_foreground.png", optimize=True
)
monochrome_layer(432).save(assets / "android" / "ic_launcher_monochrome.png", optimize=True)

# Transparent circular portrait used by the login header and the modern icon preview.
circle_portrait(512, 468, CLASSIC_RING, 7).save(
    PROJECT / "assets" / "images" / "foreground.png", optimize=True
)

classic_512 = rounded_icon(512, CLASSIC_BG, CLASSIC_RING)
classic_512.save(assets / "pc" / "linux_icon.png", optimize=True)
classic_512.save(assets / "pc" / "windows_icon.png", optimize=True)
classic_1024 = rounded_icon(1024, CLASSIC_BG, CLASSIC_RING)
classic_1024.save(assets / "pc" / "windows_icon_source.png", optimize=True)
classic_512.save(assets / "pc" / "macos_icon.png", optimize=True)
classic_256 = rounded_icon(256, CLASSIC_BG, CLASSIC_RING)
classic_256.save(
    assets / "pc" / "windows_icon.ico",
    format="ICO",
    sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
)

# macOS AppIcon set in shared assets.
macos = assets / "macos"
for px in (32, 64, 128, 256, 512, 1024):
    rounded_icon(px, CLASSIC_BG, CLASSIC_RING).save(macos / f"Icon-{px}.png", optimize=True)

# iOS shared icon previews (opaque square, iOS applies its own mask).
opaque_icon(1024, CLASSIC_BG, 0.82).save(assets / "ios" / "AppIcon.png", optimize=True)
opaque_icon(1024, (24, 24, 28, 255), 0.82).save(assets / "ios" / "DarkAppIcon.png", optimize=True)
opaque_icon(1024, (225, 225, 225, 255), 0.82).save(assets / "ios" / "TintedAppIcon.png", optimize=True)

fastlane_icon = PROJECT / "fastlane" / "metadata" / "android" / "en-US" / "images" / "icon.png"
fastlane_icon.parent.mkdir(parents=True, exist_ok=True)
classic_512.save(fastlane_icon, optimize=True)

# --- Visual QA contact sheet (not part of the app) --------------------------------
def composite_adaptive(px: int, bg: Image.Image, fg: Image.Image, circle_mask: bool = True) -> Image.Image:
    canvas = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    b = bg.resize((px, px), Image.Resampling.LANCZOS)
    f = fg.resize((px, px), Image.Resampling.LANCZOS)
    b.alpha_composite(f)
    if circle_mask:
        mask = Image.new("L", (px * 2, px * 2), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, px * 2 - 1, px * 2 - 1), fill=255)
        mask = mask.resize((px, px), Image.Resampling.LANCZOS)
        out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out.paste(b, (0, 0), mask)
        return out
    return b


preview = Image.new("RGBA", (1080, 360), (245, 245, 247, 255))
x = 40
for label, bg, fg in [
    ("classic", solid_bg(432, CLASSIC_BG), circle_portrait(432, int(round(432 * 64 / 108)), CLASSIC_RING, 432 * 1.6 / 108)),
    ("modern", solid_bg(432, MODERN_BG), circle_portrait(432, int(round(432 * 64 / 108)), MODERN_RING, 432 * 1.6 / 108)),
]:
    # Crop the 72dp visible viewport (2/3 of 108dp layer) then show at 240px.
    visible_bg = bg.crop((72, 72, 360, 360))
    visible_fg = fg.crop((72, 72, 360, 360))
    icon = composite_adaptive(240, visible_bg, visible_fg, circle_mask=True)
    preview.alpha_composite(icon, (x, 30))
    x += 270
preview.alpha_composite(rounded_icon(240, CLASSIC_BG, CLASSIC_RING), (x, 30))
x += 270
preview.alpha_composite(rounded_icon(240, MODERN_BG, MODERN_RING), (x, 30))
OUT.mkdir(parents=True, exist_ok=True)
preview.convert("RGB").save(OUT / "preview_icons.png", quality=95)
print("icons generated")
