"""Prépare les visuels exigés par la fiche Play Store.

Sortie : docs/play/assets/
  - icone-512.png          icône 512 × 512, opaque
  - banniere-1024x500.png  graphique de présentation
  - captures/*.png         captures téléphone 1080 × 1920 (9:16)

Usage : python3 scripts/play-assets.py   (après ./gradlew :app:testDebugUnitTest)
"""
import importlib.util
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, "android", "app", "build", "screenshots")
OUT = os.path.join(ROOT, "docs", "play", "assets")

BACKGROUND = (7, 6, 14)
CYAN = (34, 211, 238)
FONT_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

CAPTURES = [
    ("01-connexion.png", "capture-1-connexion.png"),
    ("02-accueil.png", "capture-2-accueil.png"),
    ("03-explorer.png", "capture-3-explorer.png"),
    ("12-abonnements.png", "capture-4-abonnements.png"),
    ("13-offres.png", "capture-5-offres.png"),
]


def load_logo_module():
    path = os.path.join(ROOT, "scripts", "logo-neon.py")
    spec = importlib.util.spec_from_file_location("logo_neon", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def radial_glow(size, strength=70):
    """Halo doux cyan → violet derrière le logo."""
    w, h = size
    small = 200
    layer = Image.new("RGBA", (small, small))
    px = layer.load()
    for y in range(small):
        for x in range(small):
            dx = (x - small / 2) / (small / 2)
            dy = (y - small / 2) / (small / 2)
            d = min(1.0, (dx * dx + dy * dy) ** 0.5)
            alpha = int(strength * (1 - d) ** 2)
            t = (x / small + y / small) / 2
            colour = (
                int(34 + (139 - 34) * t),
                int(211 + (92 - 211) * t),
                int(238 + (246 - 238) * t),
                max(0, alpha),
            )
            px[x, y] = colour
    return layer.resize((w, h), Image.BICUBIC)


def icon(logo_module, path):
    master = logo_module.neon(1024, with_square=True)
    logo_module.on_dark(master, 512).convert("RGB").save(path, "PNG")
    print("icône 512 :", path)


def fit_font(draw, text, max_width, start_size, font_path=FONT_BOLD):
    """Réduit la taille jusqu'à ce que le texte tienne dans max_width."""
    size = start_size
    while size > 8:
        font = ImageFont.truetype(font_path, size)
        if draw.textlength(text, font=font) <= max_width:
            return font
        size -= 1
    return ImageFont.truetype(font_path, 8)


def banner(logo_module, path):
    width, height = 1024, 500
    canvas = Image.new("RGBA", (width, height), BACKGROUND + (255,))
    canvas.alpha_composite(radial_glow((440, 440), strength=95), (0, 30))

    # glyphe seul : le cadre carré de l'icône laisserait une couture dans la bannière
    logo = logo_module.neon(1024, with_square=False, s_scale=0.66, glow=1.15)
    fade = Image.new("L", (256, 256))
    fade_px = fade.load()
    for y in range(256):
        for x in range(256):
            d = (((x - 128) / 128) ** 2 + ((y - 128) / 128) ** 2) ** 0.5
            fade_px[x, y] = int(255 * max(0.0, min(1.0, (1.0 - d) / 0.45)))
    fade = fade.resize((1024, 1024), Image.BICUBIC)
    logo.putalpha(ImageChops.multiply(logo.getchannel("A"), fade))
    canvas.alpha_composite(logo.resize((330, 330), Image.LANCZOS), (40, 85))

    draw = ImageDraw.Draw(canvas)
    left, right = 400, width - 44
    available = right - left

    title_font = fit_font(draw, "StreamShere", available, 78)
    draw.text((left, 195), "StreamShere", font=title_font, fill=(255, 255, 255, 255), anchor="lm")

    slogan = "STREAM • SHARE • CONNECT"
    slogan_font = fit_font(draw, slogan, available, 26)
    draw.text((left, 275), slogan, font=slogan_font, fill=CYAN + (255,), anchor="lm")

    tagline = "Le réseau social du streaming"
    tagline_font = fit_font(draw, tagline, available, 23)
    draw.text((left, 330), tagline, font=tagline_font, fill=(148, 152, 170, 255), anchor="lm")

    canvas.convert("RGB").save(path, "PNG")
    print("bannière 1024 × 500 :", path)


def capture(source, target):
    image = Image.open(source).convert("RGB")
    width, height = image.size
    scale = 1920 / height
    resized = image.resize((round(width * scale), 1920), Image.LANCZOS)
    canvas = Image.new("RGB", (1080, 1920), BACKGROUND)
    canvas.paste(resized, ((1080 - resized.width) // 2, 0))
    canvas.save(target, "PNG")
    print("capture 1080 × 1920 :", os.path.basename(target))


def main():
    os.makedirs(os.path.join(OUT, "captures"), exist_ok=True)
    logo_module = load_logo_module()

    icon(logo_module, os.path.join(OUT, "icone-512.png"))
    banner(logo_module, os.path.join(OUT, "banniere-1024x500.png"))

    for source_name, target_name in CAPTURES:
        source = os.path.join(SHOTS, source_name)
        if not os.path.exists(source):
            sys.exit(f"capture manquante : {source}\nLance d'abord ./gradlew :app:testDebugUnitTest")
        capture(source, os.path.join(OUT, "captures", target_name))


if __name__ == "__main__":
    main()
