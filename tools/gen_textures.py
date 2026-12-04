"""Paints every texture atlas (panel lines, rivets, weathering, markings) with numpy + Pillow."""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import gen_models as gm


# ------------------------------------------------------------------ utilities
def rect(region, size):
    w, h = size
    return (int(round(region.x0 * w)), int(round(region.y0 * h)), int(round(region.x1 * w)), int(round(region.y1 * h)))


def noise(w, h, scale, seed):
    rng = np.random.default_rng(seed)
    gw, gh = max(2, w // scale), max(2, h // scale)
    a = (rng.random((gh, gw)) * 255).astype("uint8")
    return np.asarray(Image.fromarray(a).resize((w, h), Image.BICUBIC), dtype=float) / 255.0


def fbm(w, h, seed, scales=(96, 48, 24, 12, 6)):
    out = np.zeros((h, w))
    amp, tot = 1.0, 0.0
    for i, s in enumerate(scales):
        out += amp * noise(w, h, s, seed + i * 17)
        tot += amp
        amp *= 0.55
    return out / tot


def streaks(w, h, seed, along_x=True, scale=64):
    rng = np.random.default_rng(seed)
    if along_x:
        a = (rng.random((h, max(2, w // scale))) * 255).astype("uint8")
    else:
        a = (rng.random((max(2, h // scale), w)) * 255).astype("uint8")
    return np.asarray(Image.fromarray(a).resize((w, h), Image.BICUBIC), dtype=float) / 255.0


def font(size):
    try:
        return ImageFont.load_default(size=size)
    except Exception:  # pragma: no cover - very old Pillow
        return ImageFont.load_default()


def text_layer(text, size, fill, rotate180=False, mirror=False):
    f = font(size)
    probe = ImageDraw.Draw(Image.new("RGBA", (4, 4)))
    box = probe.textbbox((0, 0), text, font=f)
    w, h = box[2] - box[0] + 6, box[3] - box[1] + 6
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(layer).text((3 - box[0], 3 - box[1]), text, font=f, fill=fill)
    if mirror:
        layer = layer.transpose(Image.FLIP_LEFT_RIGHT)
    if rotate180:
        layer = layer.rotate(180)
    return layer


def paste_center(img, layer, cx, cy):
    img.alpha_composite(layer, (int(cx - layer.width / 2), int(cy - layer.height / 2)))


def star_points(cx, cy, r, rot=-90):
    pts = []
    for k in range(10):
        rad = r if k % 2 == 0 else r * 0.382
        a = math.radians(rot + 36 * k)
        pts.append((cx + rad * math.cos(a), cy + rad * math.sin(a)))
    return pts


def roundel(size, blue=(0, 40, 104), white=(240, 240, 240), outline=(178, 34, 52), star_only=False, low_vis=False):
    s = size * 4
    layer = Image.new("RGBA", (s * 2 + 8, s + 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy, r = layer.width // 2, layer.height // 2, s // 2
    if low_vis:
        blue, white, outline = (70, 74, 80), (150, 154, 158), (70, 74, 80)
    # bars
    bw, bh = int(r * 1.0), int(r * 0.52)
    for sgn in (-1, 1):
        x0 = cx + sgn * int(r * 0.95)
        d.rectangle((min(x0, x0 + sgn * bw), cy - bh // 2, max(x0, x0 + sgn * bw), cy + bh // 2), fill=white,
                    outline=outline, width=max(2, r // 14))
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=blue, outline=white, width=max(2, r // 10))
    d.polygon(star_points(cx, cy, r * 0.78), fill=white)
    return layer.resize((layer.width // 4, layer.height // 4), Image.LANCZOS)


def clamp(a):
    return np.clip(a, 0, 255).astype("uint8")


def paint_panels(img, box, base, seed, pw=128, ph=56, jitter=7, line=(0, 0, 0, 70), rivet=True, weather=0.12,
                 brushed=0.05, rows_offset=True):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    rng = np.random.default_rng(seed)
    arr = np.zeros((h, w, 3))
    arr[:] = base
    arr *= (1 - brushed + brushed * 2 * streaks(w, h, seed + 1, True, 48))[:, :, None]
    # panel tone jitter
    for ry in range(0, h, ph):
        off = (int(rng.integers(0, pw)) if rows_offset else 0)
        for rx in range(-off, w, pw):
            tone = 1 + rng.uniform(-jitter, jitter) / 100.0
            xs, xe = max(0, rx), min(w, rx + pw)
            if xe > xs:
                arr[ry:ry + ph, xs:xe] *= tone
    dirt = fbm(w, h, seed + 5)
    arr *= (1 - weather + weather * 1.6 * dirt)[:, :, None]
    tile = Image.fromarray(clamp(arr)).convert("RGBA")
    d = ImageDraw.Draw(tile, "RGBA")
    rng = np.random.default_rng(seed + 9)
    for ry in range(0, h, ph):
        d.line((0, ry, w, ry), fill=line, width=1)
        if rivet:
            for rx in range(2, w, 9):
                d.point((rx, ry + 2), fill=(0, 0, 0, 80))
                d.point((rx, ry - 2), fill=(255, 255, 255, 40))
        off = int(rng.integers(0, pw))
        for rx in range(-off, w, pw):
            if rx > 0:
                d.line((rx, ry, rx, min(h, ry + ph)), fill=line, width=1)
                if rivet:
                    for k in range(ry + 3, min(h, ry + ph), 8):
                        d.point((rx + 2, k), fill=(0, 0, 0, 80))
    img.paste(tile, (x0, y0))


def streak_overlay(img, box, color, seed, strength=0.2, along_x=True):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    a = np.asarray(img.crop(box).convert("RGB"), dtype=float)
    s = streaks(w, h, seed, along_x, 96) * fbm(w, h, seed + 2)
    s = np.clip((s - 0.45) * 2.2, 0, 1)[:, :, None] * strength
    a = a * (1 - s) + np.array(color, float) * s
    img.paste(Image.fromarray(clamp(a)), (x0, y0))


# ------------------------------------------------------------------ aircraft
def aircraft_texture(kind):
    size = gm.AIRCRAFT_ATLAS
    img = Image.new("RGBA", size, (128, 128, 128, 255))
    fus = rect(gm.FUS, size)
    wing = rect(gm.WING, size)
    tail = rect(gm.TAIL, size)
    dark = rect(gm.DARK, size)
    glass = rect(gm.GLASS, size)
    eng = rect(gm.ENGINE, size)
    tire = rect(gm.TIRE, size)
    if kind == "b29":
        alu = (196, 200, 204)
        paint_panels(img, fus, alu, 11, 150, 60, 8)
        paint_panels(img, wing, (192, 196, 200), 12, 110, 48, 8)
        paint_panels(img, tail, (192, 196, 200), 13, 90, 40, 8)
        paint_panels(img, eng, (150, 154, 158), 14, 70, 40, 10, brushed=0.12)
        paint_panels(img, dark, (74, 77, 80), 15, 60, 32, 10, weather=0.2)
        streak_overlay(img, fus, (60, 58, 54), 31, 0.35)
        streak_overlay(img, wing, (70, 64, 58), 32, 0.30)
        draw_b29_markings(img, fus, wing, tail)
    else:
        grey = (118, 124, 128)
        paint_panels(img, fus, grey, 21, 170, 64, 6, weather=0.16)
        paint_panels(img, wing, (112, 118, 122), 22, 120, 52, 6, weather=0.18)
        paint_panels(img, tail, (116, 122, 126), 23, 100, 44, 6)
        paint_panels(img, eng, (92, 96, 100), 24, 70, 40, 8, brushed=0.1)
        paint_panels(img, dark, (60, 63, 66), 25, 60, 32, 10, weather=0.2)
        streak_overlay(img, fus, (30, 30, 30), 41, 0.45)
        streak_overlay(img, wing, (35, 34, 32), 42, 0.40)
        draw_b52_markings(img, fus, wing, tail)
    paint_glass(img, glass, kind)
    paint_tire(img, tire)
    return img


def paint_glass(img, box, kind):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    tint = (150, 200, 215, 95) if kind == "b29" else (60, 70, 80, 150)
    tile = Image.new("RGBA", (w, h), tint)
    d = ImageDraw.Draw(tile)
    frame = (52, 56, 52, 255)
    step_x, step_y = max(8, w // 14), max(8, h // 5)
    for x in range(0, w, step_x):
        d.line((x, 0, x, h), fill=frame, width=3)
    for y in range(0, h, step_y):
        d.line((0, y, w, y), fill=frame, width=3)
    n = noise(w, h, 24, 77)
    a = np.asarray(tile, dtype=float)
    a[:, :, 3] = np.where(a[:, :, 3] > 200, a[:, :, 3], np.clip(a[:, :, 3] * (0.8 + 0.5 * n), 0, 255))
    img.paste(Image.fromarray(clamp(a), "RGBA"), (x0, y0))


def paint_tire(img, box):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    base = np.zeros((h, w, 3)) + 28
    base *= (0.85 + 0.3 * fbm(w, h, 91, (32, 16, 8)))[:, :, None]
    tile = Image.fromarray(clamp(base)).convert("RGBA")
    d = ImageDraw.Draw(tile)
    for y in range(0, h, 10):
        d.line((0, y, w, y + 5), fill=(12, 12, 12, 255), width=2)
    for x in (w // 5, w // 2, 4 * w // 5):
        d.line((x, 0, x, h), fill=(12, 12, 12, 255), width=3)
    img.paste(tile, (x0, y0))


def u_of(z, z_tail, length, box):
    return box[0] + (z - z_tail) / length * (box[2] - box[0])


def draw_b29_markings(img, fus, wing, tail):
    z_tail, L = -17.18, 30.18
    h = fus[3] - fus[1]
    yp, yn = fus[1] + 0.25 * h, fus[1] + 0.75 * h  # port (+X) / starboard (-X)
    black = (20, 20, 22, 255)
    rd = roundel(64)
    for y, rot in ((yp, True), (yn, False)):
        layer = rd.rotate(180) if rot else rd
        paste_center(img, layer, u_of(-8.2, z_tail, L, fus), y)
    # nose art: ENOLA GAY on port side
    paste_center(img, text_layer("ENOLA GAY", 22, black, rotate180=True), u_of(9.35, z_tail, L, fus), yp - 4)
    paste_center(img, text_layer("UNITED STATES AIR FORCES", 16, black, rotate180=True),
                 u_of(-2.0, z_tail, L, fus), yp - 22)
    paste_center(img, text_layer("UNITED STATES AIR FORCES", 16, black), u_of(-2.0, z_tail, L, fus), yn - 22)
    # tail: circle R and "82"
    tw, th = tail[2] - tail[0], tail[3] - tail[1]
    for cx in (tail[0] + 0.25 * tw, tail[0] + 0.75 * tw):
        d = ImageDraw.Draw(img)
        r = th * 0.22
        cy = tail[1] + th * 0.62
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=black, width=5)
        paste_center(img, text_layer("R", int(th * 0.28), black), cx, cy)
        paste_center(img, text_layer("82", int(th * 0.30), black), cx, tail[1] + th * 0.22)
    # wing roundel (top of port wing)
    ww, wh = wing[2] - wing[0], wing[3] - wing[1]
    paste_center(img, roundel(44), wing[0] + 0.22 * ww, wing[1] + 0.55 * wh)
    paste_center(img, roundel(44), wing[0] + 0.78 * ww, wing[1] + 0.55 * wh)
    # de-icer boots on leading edge
    d = ImageDraw.Draw(img, "RGBA")
    d.rectangle((wing[0] + int(0.47 * ww), wing[1], wing[0] + int(0.53 * ww), wing[3]), fill=(40, 40, 42, 255))


def draw_b52_markings(img, fus, wing, tail):
    z_tail, L = -23.6, 48.5
    h = fus[3] - fus[1]
    yp, yn = fus[1] + 0.25 * h, fus[1] + 0.75 * h
    dgrey = (62, 66, 70, 255)
    rd = roundel(70, low_vis=True)
    for y, rot in ((yp, True), (yn, False)):
        layer = rd.rotate(180) if rot else rd
        paste_center(img, layer, u_of(14.0, z_tail, L, fus), y)
    paste_center(img, text_layer("U.S. AIR FORCE", 30, dgrey, rotate180=True), u_of(-12.0, z_tail, L, fus), yp)
    paste_center(img, text_layer("U.S. AIR FORCE", 30, dgrey), u_of(-12.0, z_tail, L, fus), yn)
    paste_center(img, text_layer("60-0023", 18, dgrey, rotate180=True), u_of(-19.0, z_tail, L, fus), yp + 22)
    paste_center(img, text_layer("60-0023", 18, dgrey), u_of(-19.0, z_tail, L, fus), yn + 22)
    tw, th = tail[2] - tail[0], tail[3] - tail[1]
    for cx in (tail[0] + 0.25 * tw, tail[0] + 0.75 * tw):
        d = ImageDraw.Draw(img, "RGBA")
        d.rectangle((cx - tw * 0.2, tail[1] + th * 0.12, cx + tw * 0.2, tail[1] + th * 0.28), fill=(200, 40, 40, 255))
        paste_center(img, text_layer("BARKSDALE", 20, (230, 230, 230, 255)), cx, tail[1] + th * 0.20)
        paste_center(img, text_layer("2nd BW", 22, dgrey), cx, tail[1] + th * 0.55)
    ww, wh = wing[2] - wing[0], wing[3] - wing[1]
    paste_center(img, roundel(52, low_vis=True), wing[0] + 0.22 * ww, wing[1] + 0.55 * wh)
    paste_center(img, roundel(52, low_vis=True), wing[0] + 0.78 * ww, wing[1] + 0.55 * wh)


# ------------------------------------------------------------------ bombs
def bomb_texture(name):
    size = gm.BOMB_ATLAS
    img = Image.new("RGBA", size, (100, 100, 100, 255))
    body = rect(gm.BODY, size)
    fin = rect(gm.FIN, size)
    chute = rect(gm.CHUTE, size)
    bw, bh = body[2] - body[0], body[3] - body[1]
    yp, yn = body[1] + 0.25 * bh, body[1] + 0.75 * bh
    if name == "little_boy":
        paint_panels(img, body, (92, 94, 92), 51, 90, 48, 8, weather=0.2)
        paint_panels(img, fin, (30, 30, 32), 52, 70, 30, 8)
        ink = (225, 225, 220, 255)
        paint_ring_seams(img, body, [0.18, 0.35, 0.82])
        paste_center(img, text_layer("LITTLE BOY", 34, ink, rotate180=True), body[0] + bw * 0.5, yp)
        paste_center(img, text_layer("LITTLE BOY", 34, ink), body[0] + bw * 0.5, yn)
    elif name == "fat_man":
        paint_panels(img, body, (150, 134, 72), 61, 100, 50, 9, weather=0.22)
        paint_panels(img, fin, (122, 108, 58), 62, 70, 30, 8)
        ink = (24, 24, 22, 255)
        paint_ring_seams(img, body, [0.22, 0.5, 0.74])
        paste_center(img, text_layer("FAT MAN", 36, ink, rotate180=True), body[0] + bw * 0.55, yp)
        paste_center(img, text_layer("FAT MAN", 36, ink), body[0] + bw * 0.55, yn)
        paste_center(img, text_layer("No. 3", 22, ink, rotate180=True), body[0] + bw * 0.55, yp - 38)
    elif name == "tsar_bomba":
        paint_panels(img, body, (232, 232, 228), 71, 120, 54, 4, weather=0.1)
        paint_panels(img, fin, (222, 222, 218), 72, 70, 30, 4)
        d = ImageDraw.Draw(img, "RGBA")
        d.rectangle((body[0] + int(bw * 0.12), body[1], body[0] + int(bw * 0.16), body[3]), fill=(190, 25, 25, 255))
        d.rectangle((body[0] + int(bw * 0.84), body[1], body[0] + int(bw * 0.88), body[3]), fill=(190, 25, 25, 255))
        d.rectangle((body[0] + int(bw * 0.9), body[1], body[2], body[3]), fill=(30, 30, 30, 255))
        paint_ring_seams(img, body, [0.3, 0.5, 0.7])
        red = (190, 25, 25, 255)
        paste_center(img, text_layer("RDS-220", 44, red, rotate180=True), body[0] + bw * 0.5, yp)
        paste_center(img, text_layer("RDS-220", 44, red), body[0] + bw * 0.5, yn)
    else:
        paint_panels(img, body, (92, 98, 92), 81, 120, 52, 7, weather=0.22)
        paint_panels(img, fin, (36, 38, 40), 82, 70, 30, 8)
        d = ImageDraw.Draw(img, "RGBA")
        d.rectangle((body[0] + int(bw * 0.80), body[1], body[0] + int(bw * 0.83), body[3]), fill=(220, 190, 30, 255))
        d.rectangle((body[0] + int(bw * 0.86), body[1], body[0] + int(bw * 0.89), body[3]), fill=(220, 190, 30, 255))
        paint_ring_seams(img, body, [0.1, 0.3, 0.55, 0.75])
        ink = (235, 235, 230, 255)
        paste_center(img, text_layer("GBU-57/B  MOP", 34, ink, rotate180=True), body[0] + bw * 0.45, yp)
        paste_center(img, text_layer("GBU-57/B  MOP", 34, ink), body[0] + bw * 0.45, yn)
        paste_center(img, text_layer("30,000 LB", 22, ink, rotate180=True), body[0] + bw * 0.45, yp - 36)
        paste_center(img, text_layer("30,000 LB", 22, ink), body[0] + bw * 0.45, yn + 36)
    paint_chute(img, chute)
    return img


def paint_ring_seams(img, box, fractions):
    d = ImageDraw.Draw(img, "RGBA")
    w = box[2] - box[0]
    for f in fractions:
        x = box[0] + int(f * w)
        d.line((x, box[1], x, box[3]), fill=(0, 0, 0, 120), width=2)
        d.line((x + 2, box[1], x + 2, box[3]), fill=(255, 255, 255, 40), width=1)


def paint_chute(img, box):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    tile = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(tile)
    gores = 16
    for g in range(gores):
        col = (236, 236, 232, 255) if g % 2 == 0 else (224, 96, 28, 255)
        d.rectangle((0, int(g * h / gores), w, int((g + 1) * h / gores)), fill=col)
    a = np.asarray(tile, dtype=float)
    a[:, :, :3] *= (0.9 + 0.2 * fbm(w, h, 99))[:, :, None]
    img.paste(Image.fromarray(clamp(a), "RGBA"), (x0, y0))


# ------------------------------------------------------------------ entry
def generate(out_dir):
    tex_dir = os.path.join(out_dir, "textures", "entity")
    os.makedirs(tex_dir, exist_ok=True)
    for kind in ("b29", "b52h"):
        aircraft_texture(kind).save(os.path.join(tex_dir, kind + ".png"), optimize=True)
    for name in gm.BOMBS:
        bomb_texture(name).save(os.path.join(tex_dir, name + ".png"), optimize=True)


if __name__ == "__main__":
    generate(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "loyaldestroyer"))
