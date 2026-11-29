"""Génère le logo néon : icônes de lancement, logo interne, variante monochrome.

Usage : python3 scripts/logo-neon.py
"""
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageChops
import os
import sys

STOPS = [(0.00, (34, 211, 238)), (0.34, (59, 130, 246)),
         (0.66, (139, 92, 246)), (1.00, (232, 121, 249))]
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def sample(t):
    t = max(0.0, min(1.0, t))
    for i in range(len(STOPS) - 1):
        p0, c0 = STOPS[i]
        p1, c1 = STOPS[i + 1]
        if p0 <= t <= p1:
            f = 0 if p1 == p0 else (t - p0) / (p1 - p0)
            return tuple(round(c0[k] + (c1[k] - c0[k]) * f) for k in range(3))
    return STOPS[-1][1]


def gradient(w, h, gamma=1.0):
    small = 256
    img = Image.new("RGB", (small, small))
    px = img.load()
    for y in range(small):
        for x in range(small):
            t = (x + (small - 1 - y)) / (2 * (small - 1))
            if gamma != 1.0:
                t = t ** gamma
            px[x, y] = sample(t)
    return img.resize((w, h), Image.BICUBIC)


def neon(size, with_square, s_scale=0.62, glow=1.0):
    """Logo néon : glyphe S (et cadre arrondi optionnel) avec halo."""
    W = H = size
    grad = gradient(W, H)
    mask = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(mask)

    if with_square:
        inset = int(W * 0.129)
        d.rounded_rectangle(
            [inset, inset, W - inset, H - inset],
            radius=int(W * 0.156),
            outline=255,
            width=max(2, int(W * 0.029)),
        )

    font = ImageFont.truetype(FONT, int(W * s_scale))
    d.text((W / 2, H * 0.493), "S", font=font, fill=255, anchor="mm")

    # halo : trois passes de flou, colorisées par le dégradé
    glow_img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for radius, alpha in ((W * 0.085, 0.30), (W * 0.030, 0.55), (W * 0.011, 0.55)):
        blurred = mask.filter(ImageFilter.GaussianBlur(max(1, radius)))
        a = blurred.point(lambda v, k=alpha * glow: int(v * k))
        layer = grad.convert("RGBA").copy()
        layer.putalpha(a)
        glow_img = ImageChops.add(glow_img, layer)

    # corps du tube : dégradé saturé + liseré clair sur le bord seulement
    body = grad.convert("RGBA").copy()
    body.putalpha(mask)

    eroded = mask.filter(ImageFilter.MinFilter(9))
    edge = ImageChops.subtract(mask, eroded).filter(ImageFilter.GaussianBlur(1.4))
    rim = Image.new("RGBA", (W, H), (235, 245, 255, 0))
    rim.putalpha(edge.point(lambda v: int(v * 0.85)))

    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out = Image.alpha_composite(out, glow_img)
    out = Image.alpha_composite(out, body)
    out = Image.alpha_composite(out, rim)
    return out


def on_dark(logo, size, round_bg=False):
    bg = Image.new("RGBA", (size, size), (7, 6, 14, 255))
    halo = gradient(size, size).convert("RGBA")
    halo.putalpha(Image.new("L", (size, size), 26))
    if round_bg:
        m = Image.new("L", (size, size), 0)
        ImageDraw.Draw(m).ellipse([0, 0, size - 1, size - 1], fill=255)
        bg = Image.composite(Image.alpha_composite(bg, halo), Image.new("RGBA", (size, size), (0, 0, 0, 0)), m)
    else:
        bg = Image.alpha_composite(bg, halo)
    scaled = logo.resize((size, size), Image.LANCZOS)
    return Image.alpha_composite(bg, scaled)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "android", "app", "src", "main"
    )

    res = os.path.join(out, "res")

    master = neon(1024, with_square=True)
    master.save("/tmp/logo/master.png")
    master.save("/tmp/logo/preview_transparent.png")

    os.makedirs(os.path.join(res, "drawable-nodpi"), exist_ok=True)
    master.resize((1024, 1024), Image.LANCZOS).save(os.path.join(res, "drawable-nodpi", "logo_neon.png"))

    # icône adaptative : glyphe seul, zone de sécurité respectée
    fg = neon(432, with_square=False, s_scale=0.56, glow=1.35)
    fg.save(os.path.join(res, "drawable-nodpi", "ic_launcher_foreground.png"))

    # icône monochrome (Android 13) : glyphe blanc, halo atténué
    alpha = fg.split()[3].point(lambda v: 255 if v > 110 else 0).filter(ImageFilter.GaussianBlur(1.0))
    mono = Image.new("RGBA", fg.size, (255, 255, 255, 255))
    mono.putalpha(alpha)
    mono.save(os.path.join(res, "drawable-nodpi", "ic_launcher_monochrome.png"))

    sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for bucket, px in sizes.items():
        folder = os.path.join(res, "mipmap-" + bucket)
        os.makedirs(folder, exist_ok=True)
        square = on_dark(master, px).convert("RGB")
        square.save(os.path.join(folder, "ic_launcher.png"))
        rnd = on_dark(master, px, round_bg=True)
        rnd.save(os.path.join(folder, "ic_launcher_round.png"))

    on_dark(master, 512).convert("RGB").save("/tmp/logo/preview_icon.png")
    fg.save("/tmp/logo/preview_foreground.png")

    print("assets générés dans", out)


if __name__ == "__main__":
    main()
