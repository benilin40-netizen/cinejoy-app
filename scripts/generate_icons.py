#!/usr/bin/env python3
"""Generate Android, Android TV, Desktop, and iOS icon assets from CineJoy's official icon."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "assets" / "icon-512.png"
BG_COLOR = (11, 11, 15, 255)  # #0b0b0f


def load_icon() -> Image.Image:
    return Image.open(SRC).convert("RGBA")


def make_round(img: Image.Image) -> Image.Image:
    size = img.size[0]
    mask = Image.new("L", (size * 4, size * 4), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    mask = mask.resize((size, size), Image.Resampling.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def make_adaptive_foreground(icon: Image.Image, canvas_size: int) -> Image.Image:
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    inner = int(canvas_size * 0.62)
    resized = icon.resize((inner, inner), Image.Resampling.LANCZOS)
    offset = (canvas_size - inner) // 2
    canvas.paste(resized, (offset, offset), resized)
    return canvas


def load_font(size: int, bold: bool = True):
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
    ]
    for path in candidates:
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def make_tv_banner(icon: Image.Image, out_path: Path) -> None:
    # Android TV standard xhdpi banner: 320x180
    w, h = 640, 360  # draw at 2x then downsample
    base = Image.new("RGBA", (w, h), BG_COLOR)

    # Subtle crimson/orange ambient glow behind icon
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gdraw = ImageDraw.Draw(glow)
    gdraw.ellipse((20, 30, 340, 330), fill=(255, 45, 111, 95))
    gdraw.ellipse((140, 110, 420, 360), fill=(255, 77, 46, 55))
    glow = glow.filter(ImageFilter.GaussianBlur(70))
    base = Image.alpha_composite(base, glow)

    # Subtle thin border inside safe zone
    logo_size = 152
    logo = icon.resize((logo_size, logo_size), Image.Resampling.LANCZOS)
    logo_x = 92
    logo_y = (h - logo_size) // 2
    base.paste(logo, (logo_x, logo_y), logo)

    draw = ImageDraw.Draw(base)
    title_font = load_font(76, bold=True)
    sub_font = load_font(26, bold=False)

    text_x = logo_x + logo_size + 36
    draw.text((text_x, logo_y + 22), "CineJoy", font=title_font, fill=(255, 255, 255, 255))
    draw.text((text_x + 2, logo_y + 112), "Stream. Smile. Repeat.", font=sub_font, fill=(210, 210, 224, 230))

    banner = base.resize((320, 180), Image.Resampling.LANCZOS).convert("RGB")
    out_path.parent.mkdir(parents=True, exist_ok=True)
    banner.save(out_path, "PNG")


def main() -> None:
    icon = load_icon()

    # Android launcher & adaptive foreground icons
    densities = {
        "mdpi": (48, 108),
        "hdpi": (72, 162),
        "xhdpi": (96, 216),
        "xxhdpi": (144, 324),
        "xxxhdpi": (192, 432),
    }
    res_dir = ROOT / "android" / "app" / "src" / "main" / "res"
    for dpi, (legacy_sz, fg_sz) in densities.items():
        mipmap_dir = res_dir / f"mipmap-{dpi}"
        mipmap_dir.mkdir(parents=True, exist_ok=True)
        legacy = icon.resize((legacy_sz, legacy_sz), Image.Resampling.LANCZOS)
        legacy.save(mipmap_dir / "ic_launcher.png", "PNG")
        make_round(legacy).save(mipmap_dir / "ic_launcher_round.png", "PNG")
        make_adaptive_foreground(icon, fg_sz).save(mipmap_dir / "ic_launcher_foreground.png", "PNG")

    # Android TV banner
    make_tv_banner(icon, res_dir / "drawable-xhdpi" / "tv_banner.png")

    # Desktop icons
    desktop_build = ROOT / "desktop" / "build"
    desktop_build.mkdir(parents=True, exist_ok=True)
    icon.save(desktop_build / "icon.png", "PNG")
    ico_sizes = [(256, 256), (128, 128), (64, 64), (48, 48), (32, 32), (16, 16)]
    icon.save(desktop_build / "icon.ico", format="ICO", sizes=ico_sizes)

    # iOS AppIcon (1024x1024 opaque RGB on #0b0b0f background)
    ios_icon_dir = ROOT / "ios" / "CineJoy" / "Assets.xcassets" / "AppIcon.appiconset"
    ios_icon_dir.mkdir(parents=True, exist_ok=True)
    ios_canvas = Image.new("RGBA", (1024, 1024), BG_COLOR)
    scaled_full = icon.resize((1024, 1024), Image.Resampling.LANCZOS)
    ios_canvas.paste(scaled_full, (0, 0), scaled_full)
    ios_canvas.convert("RGB").save(ios_icon_dir / "AppIcon-1024.png", "PNG")

    print("Generated all icons successfully.")


if __name__ == "__main__":
    main()
