"""Recuadro de agarre (esquina superior derecha) para los GIF.
Uso: apply_inset(frames, grip) -> (frames_nuevos, info)   con grip = {"tool","grip","label", ["w"], ["n"]}.
Dibuja el implemento visto de frente y los puntos de agarre (circulos verdes). Si el recuadro tocaria
figura/equipo en algun fotograma, lo reduce o lo mueve a otra esquina; si no hay hueco, no lo dibuja."""
from __future__ import annotations
from PIL import Image, ImageDraw, ImageFont

BG = (20, 33, 61)
BOX = (9, 16, 33)
BORDER = (84, 100, 138)
BAR = (176, 184, 198)
PLATE = (112, 122, 142)
GREEN = (61, 220, 132)
GREEN_D = (14, 70, 40)
TXT = (232, 238, 248)
SS = 4
_FONTS = ["/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf",
          "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]


def _font(px):
    for p in _FONTS:
        try:
            return ImageFont.truetype(p, px)
        except OSError:
            pass
    return ImageFont.load_default()


def _interp(pts, x):
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        if x0 <= x <= x1 and x1 > x0:
            return y0 + (y1 - y0) * (x - x0) / (x1 - x0)
    return pts[0][1] if x < pts[0][0] else pts[-1][1]


# polilineas (x en [-0.5,0.5], y en [0,1] del area del implemento)
_EZ = [(-.46, .5), (-.36, .5), (-.22, .66), (-.08, .34), (.08, .34), (.22, .66), (.36, .5), (.46, .5)]
_LAT = [(-.47, .7), (-.40, .5), (.40, .5), (.47, .7)]
_VBAR = [(-.26, .85), (-.03, .38), (.03, .38), (.26, .85)]
_STRAIGHT = [(-.46, .5), (.46, .5)]

DEFAULT_W = {"bar": .20, "latbar": .36, "vbar": .12, "ez_inner": .14, "ez_outer": .29, "parallel": .30, "rope": .13,
             "dumbbell": .25, "barbell": .24, "smith": .22, "pullup": .30, "dipbars": .27, "dhandle": 0}


def _draw_icon(d, tool, grip, w, n, s, ox, oy, ww, hh):
    """Dibuja implemento en el rectangulo (ox,oy,ww,hh) (px supersampleados). Devuelve lista de manos (x,y,r_extra)."""
    def X(x): return ox + (x + .5) * ww
    def Y(y): return oy + y * hh
    th = max(3, int(hh * .11))
    hands = []

    def poly(pts, width=th):
        P = [(X(x), Y(y)) for x, y in pts]
        d.line(P, fill=BAR, width=width, joint="curve")
        for p in (P[0], P[-1]):
            d.ellipse([p[0] - width / 2, p[1] - width / 2, p[0] + width / 2, p[1] + width / 2], fill=BAR)

    def cable(x, y):  # cable subiendo hacia la polea
        d.line([(X(x), Y(y)), (X(x), Y(-.02))], fill=PLATE, width=max(2, th // 3))
    if tool in ("bar", "latbar", "ez_inner", "ez_outer", "vbar"):
        pts = {"bar": _STRAIGHT, "latbar": _LAT, "vbar": _VBAR}.get(tool, _EZ)
        poly(pts, th if tool != "vbar" else int(th * .9))
        if tool in ("latbar", "vbar"):
            cable(0, .38 if tool == "vbar" else .5)
        for sx in (-1, 1):
            hands.append((X(sx * w), Y(_interp(pts, sx * w))))
    elif tool == "rope":
        top = (0, .12)
        d.line([(X(0), Y(.0)), (X(0), Y(.3))], fill=PLATE, width=max(2, th // 3))
        for sx in (-1, 1):
            pts = [(0, .3), (sx * .16, .45), (sx * .2, .85)] if w < .2 else [(0, .3), (sx * .3, .5), (sx * .36, .85)]
            P = [(X(x), Y(y)) for x, y in pts]
            d.line(P, fill=BAR, width=th, joint="curve")
            q = P[-1]; r = th * .85
            d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=BAR)
            ys = .55 if w < .2 else .55
            hx = sx * (.16 + (.2 - .16) * (ys - .45) / .4) if w < .2 else sx * (.3 + .06 * (ys - .5) / .35)
            hands.append((X(hx), Y(ys)))
    elif tool in ("parallel", "dipbars"):
        t2 = th if tool == "parallel" else int(th * 1.2)
        L = .26
        for sx in (-1, 1):
            c = sx * w
            d.line([(X(c - L / 2), Y(.5)), (X(c + L / 2), Y(.5))], fill=BAR, width=t2)
            d.ellipse([X(c - L / 2) - t2 / 2, Y(.5) - t2 / 2, X(c - L / 2) + t2 / 2, Y(.5) + t2 / 2], fill=BAR)
            d.ellipse([X(c + L / 2) - t2 / 2, Y(.5) - t2 / 2, X(c + L / 2) + t2 / 2, Y(.5) + t2 / 2], fill=BAR)
            hands.append((X(c), Y(.5)))
        d.line([(X(-w), Y(.5 + .22)), (X(w), Y(.5 + .22))], fill=PLATE, width=max(2, th // 2))
        for sx in (-1, 1):
            d.line([(X(sx * w), Y(.5)), (X(sx * w), Y(.72))], fill=PLATE, width=max(2, th // 2))
    elif tool == "pullup":
        poly(_STRAIGHT, th)
        for sx in (-1, 1):
            d.line([(X(sx * .46), Y(.5)), (X(sx * .46), Y(1.0))], fill=PLATE, width=max(3, th // 2))
            hands.append((X(sx * w), Y(.5)))
    elif tool == "barbell":
        d.line([(X(-.5), Y(.5)), (X(.5), Y(.5))], fill=BAR, width=max(3, th // 2 + 1))
        for sx in (-1, 1):
            for off, hgt, wd in ((.36, .78, .07), (.43, .58, .06)):
                cx = X(sx * off)
                d.rounded_rectangle([cx - wd * ww / 2, Y(.5 - hgt / 2), cx + wd * ww / 2, Y(.5 + hgt / 2)], radius=2 * s // 2, fill=PLATE, outline=BAR)
            hands.append((X(sx * w), Y(.5)))
    elif tool == "smith":
        for sx in (-1, 1):
            d.line([(X(sx * .46), Y(.0)), (X(sx * .46), Y(1.0))], fill=PLATE, width=max(3, th // 2))
            d.rectangle([X(sx * .46) - th * .8, Y(.5) - th * .7, X(sx * .46) + th * .8, Y(.5) + th * .7], fill=PLATE)
        poly([(-.46, .5), (.46, .5)], th)
        for sx in (-1, 1):
            hands.append((X(sx * w), Y(.5)))
    elif tool == "dumbbell":
        cs = [0] if n == 1 else [-.24, .24]
        for c in cs:
            if grip == "neutral":   # mancuerna girada 90 grados: ejes de frente, palmas enfrentadas
                x = X(c)
                d.line([(x, Y(.12)), (x, Y(.88))], fill=BAR, width=max(3, th // 2 + 1))
                for yy in (.14, .86):
                    d.rounded_rectangle([x - ww * .08, Y(yy) - hh * .06, x + ww * .08, Y(yy) + hh * .06], radius=2, fill=PLATE, outline=BAR)
                hands.append((x, Y(.5)))
            else:
                d.line([(X(c - .17), Y(.5)), (X(c + .17), Y(.5))], fill=BAR, width=max(3, th // 2 + 1))
                for sx in (-1, 1):
                    xx = X(c + sx * .17)
                    d.rounded_rectangle([xx - ww * .045, Y(.5) - hh * .26, xx + ww * .045, Y(.5) + hh * .26], radius=2, fill=PLATE, outline=BAR)
                hands.append((X(c), Y(.5)))
    elif tool == "dhandle":
        d.line([(X(0), Y(0)), (X(0), Y(.3))], fill=PLATE, width=max(2, th // 3))
        d.rounded_rectangle([X(-.2), Y(.3), X(.2), Y(.62)], radius=th, outline=BAR, width=max(2, th // 2))
        hands.append((X(0), Y(.46)))
    return hands


def _draw_box(size, grip):
    """Devuelve imagen RGBA size x size del recuadro, a resolucion final."""
    S = size * SS
    im = Image.new("RGB", (S, S), BOX)
    d = ImageDraw.Draw(im)
    tool, kind = grip["tool"], grip.get("grip", "pronated")
    w = grip.get("w", DEFAULT_W.get(tool, .2))
    if tool == "ez_inner" and "w" not in grip: w = .14
    hands = _draw_icon(d, tool, kind, w, grip.get("n", 2), SS, S * .07, S * .07, S * .86, S * .60)
    r = S * .078
    for x, y in hands:
        d.ellipse([x - r - SS, y - r - SS, x + r + SS, y + r + SS], fill=BOX)  # halo oscuro
        d.ellipse([x - r, y - r, x + r, y + r], fill=GREEN, outline=(255, 255, 255), width=max(1, SS // 2))
        if kind == "supinated":   # palma hacia arriba: punto oscuro central
            rr = r * .38
            d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=GREEN_D)
    img = im.resize((size, size), Image.LANCZOS)
    dd = ImageDraw.Draw(img)
    label = grip["label"]
    fs = max(8, round(size * .15))
    f = _font(fs)
    while dd.textlength(label, font=f) > size - 6 and fs > 7:
        fs -= 1; f = _font(fs)
    tw = dd.textlength(label, font=f)
    dd.text(((size - tw) / 2, size - fs - 5), label, font=f, fill=TXT)
    dd.rectangle([0, 0, size - 1, size - 1], outline=BORDER)
    return img


def _free(frames, rect, thr=24):
    """True si en TODOS los fotogramas el rectangulo contiene solo fondo (tolerancia thr por canal)."""
    x0, y0, x1, y1 = rect
    for f in frames:
        c = f.crop(rect)
        lo, hi = c.getextrema(), None
        for ch, bgv in zip(lo, BG):
            if ch[0] < bgv - thr or ch[1] > bgv + thr:
                return False
    return True


def apply_inset(frames, grip, base=256, margin=3):
    W = frames[0].width
    k = W / base
    tries = []
    for corner in ("tr", "tl"):
        for sz in (72, 64, 56, 48):
            tries.append((corner, sz))
    tries += [("tr", 40), ("tl", 40)]
    for corner, sz in tries:
        s = round(sz * k); m = round(margin * k)
        x0 = W - s - m if corner == "tr" else m
        rect = (x0 - 2, m - 2, x0 + s + 2, m + s + 2)
        if _free(frames, rect):
            box = _draw_box(s, grip)
            out = []
            for f in frames:
                g = f.copy(); g.paste(box, (x0, m)); out.append(g)
            return out, {"corner": corner, "size": sz, "moved": (corner, sz) != ("tr", 72)}
    return frames, {"corner": None, "size": 0, "moved": True}


def _pip_box(pf, size, label):
    """Miniatura (size x size): imagen del fotograma del spec auxiliar (recortada al figura, sin la franja del suelo) y
    debajo una franja con el rotulo."""
    k = 3
    strip = max(12, round(size * .17))
    ih = size - strip
    W = pf.width
    cw = .87 * W; ch = cw * ih / size
    x0 = (W - cw) / 2; y0 = .10 * W
    im = pf.crop((int(x0), int(y0), int(x0 + cw), int(y0 + ch))).resize((size * k, ih * k), Image.LANCZOS)
    box = Image.new("RGB", (size * k, size * k), BOX)
    box.paste(im, (0, 0))
    d = ImageDraw.Draw(box)
    fs = strip - 3
    f = _font(fs * k)
    tw = d.textlength(label, font=f)
    while tw > (size - 6) * k and fs > 6:
        fs -= 1; f = _font(fs * k); tw = d.textlength(label, font=f)
    d.text(((size * k - tw) / 2, (ih + (strip - fs) / 2 - 1) * k), label, font=f, fill=TXT)
    d.line([(0, ih * k), (size * k, ih * k)], fill=BORDER, width=k)
    out = box.resize((size, size), Image.LANCZOS)
    ImageDraw.Draw(out).rectangle([0, 0, size - 1, size - 1], outline=BORDER)
    return out


def apply_pip(frames, pip_frames, label, base=256, margin=3, sizes=(84, 78, 72)):
    """Picture-in-picture: pega en una esquina la miniatura del spec auxiliar `pip_frames` sincronizada fotograma a
    fotograma (mismo indice relativo del ciclo). Prueba esquinas sup. der., sup. izq. y tamanos 84/78/72."""
    W = frames[0].width
    k = W / base
    n, m_ = len(frames), len(pip_frames)
    for corner in ("tr", "tl"):
        for sz in sizes:
            s = round(sz * k); m = round(margin * k)
            x0 = W - s - m if corner == "tr" else m
            if _free(frames, (x0 - 2, m - 2, x0 + s + 2, m + s + 2)):
                out = []
                for i, f in enumerate(frames):
                    g = f.copy(); g.paste(_pip_box(pip_frames[min(m_ - 1, round(i * m_ / n))], s, label), (x0, m)); out.append(g)
                return out, {"corner": corner, "size": sz, "moved": (corner, sz) != ("tr", sizes[0])}
    return frames, {"corner": None, "size": 0, "moved": True}


def save_gif(frames, durations, path):
    """Igual que engine.save_gif pero con 32 colores y una muestra de los colores del recuadro, para que no se laven."""
    sw = Image.new("RGB", (frames[0].width, 48), BOX)
    d = ImageDraw.Draw(sw)
    for i, c in enumerate([GREEN, GREEN_D, BAR, PLATE, TXT, BORDER, BOX, (255, 255, 255)]):
        d.rectangle([i * 32, 0, i * 32 + 31, 47], fill=c)
    n = min(len(frames), 8)
    sample = Image.new("RGB", (frames[0].width, frames[0].height * n + 48))
    for i, f in enumerate(frames[:: max(1, len(frames) // 8)][:8]):
        sample.paste(f, (0, i * frames[0].height))
    sample.paste(sw, (0, frames[0].height * n))
    pal = sample.quantize(colors=40, method=Image.Quantize.MEDIANCUT)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    q[0].save(path, save_all=True, append_images=q[1:], duration=durations, loop=0, optimize=True, disposal=1)
