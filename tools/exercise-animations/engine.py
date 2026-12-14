"""Motor de animaciones propias de ejercicios (figura de palitos, vista lateral, mirando a la derecha).

Obra original del proyecto (sin material de terceros) -> sin problemas de licencia.

Una animación = lista de poses clave (`keys`) que se interpolan en vaivén (ida y vuelta), más
`props` (objetos de la escena). Todo en un lienzo "mundo" de 256x256 (y hacia abajo).

POSE (todos los ángulos en grados):
  root   = (x, y)  posición de la cadera.
  torso  = inclinación del torso: 0 = erguido, + = inclinado hacia adelante (derecha), 90 = horizontal
           mirando a la derecha, -90 = acostado con la cabeza a la izquierda... (ver abajo), 180 = invertido.
  head   = inclinación extra de la cabeza respecto del torso (por defecto 0).
  uarm, farm   = ángulo ABSOLUTO del brazo y del antebrazo: 0 = cuelga hacia abajo, 90 = apunta hacia
                 adelante (derecha), 180 = hacia arriba, -90 = hacia atrás (izquierda).
  thigh, shin  = ángulo ABSOLUTO del muslo y de la pierna (misma convención que los brazos).
  foot   = ángulo absoluto del pie (por defecto 90 = hacia adelante/derecha, horizontal).
  Los miembros "lejanos" (más oscuros, detrás) usan sufijo `_f` (uarm_f, farm_f, thigh_f, shin_f);
  si faltan, copian a los cercanos con un pequeño desfase para que se vea el volumen.

CINEMÁTICA INVERSA (recomendada: evita pies que patinan/flotan y manos desconectadas del equipo):
  ft=(x,y), ft_f=(x,y)  tobillo cercano/lejano fijado a ese punto del mundo (p. ej. pies sobre el suelo,
                        y=FOOT_Y, o sobre una plataforma). kb / kb_f = lado de flexión de la rodilla:
                        +1 hacia adelante (normal), -1 hacia atrás.
  hd=(x,y), hd_f=(x,y)  muñeca cercana/lejana fijada a ese punto (asa, barra, mancuerna apoyada...).
                        eb / eb_f = lado de flexión del codo: -1 codo hacia atrás/abajo (normal), +1 adelante.
  Con IK solo se animan root/torso y los objetivos; los ángulos de ese miembro se calculan solos y las
  longitudes de hueso siempre se conservan. Si el objetivo está fuera de alcance, el miembro se estira.

La dirección de un ángulo a (miembros) es (sin a, cos a) en pantalla (y hacia abajo).
La del torso es (sin t, -cos t). Para acostarse boca arriba con la cabeza a la IZQUIERDA usa torso=-90
(la dirección del torso sale hacia la izquierda) y piernas con thigh/shin que apunten a la derecha.

PROPS (lista de dicts, se dibujan en orden):
  {"t":"line","a":(x,y)|"anchor","b":(x,y)|"anchor","w":3,"c":"prop"}
  {"t":"rect","x":..,"y":..,"w":..,"h":..,"c":"prop","r":3}        (banco, almohadillas, respaldos)
  {"t":"circle","at":(x,y)|"anchor","r":9,"c":"plate","fill":True}  (discos vistos de lado)
  {"t":"dumbbell","at":"hand"}      mancuerna en la mano (cabeza hexagonal vista de lado)
  {"t":"poly","pts":[...],"c":"prop"}
Un punto puede ser una tupla (x,y) o un ancla: "hand","elbow","shoulder","hip","knee","foot","head"
(del lado cercano) o con sufijo "_f" (lado lejano), además de un desfase: ("hand", dx, dy).
Colores: "prop" (verde acento), "plate" (verde claro), "bench" (gris azulado), "floor" (gris).
"""
from __future__ import annotations
import math
from PIL import Image, ImageDraw

W = 256
SS = 3                      # supersampling
BG = (20, 33, 61)           # #14213D
COLORS = {
    "body": (255, 255, 255), "body_f": (150, 165, 195),
    "rope": (150, 240, 192), "prop": (61, 220, 132), "plate": (61, 220, 132), "bench": (88, 104, 140), "floor": (52, 68, 104),
}
L = dict(torso=44, neck=6, head_r=10, uarm=26, farm=24, thigh=34, shin=32, foot=9)
LW = 8                      # grosor de miembros (px mundo)
ARM_W = [8.5, 7]            # brazo, antebrazo
LEG_W = [11, 8.5, 6]        # muslo, pierna, pie
TORSO_W = 14


def _dir(a):  # miembros
    r = math.radians(a)
    return (math.sin(r), math.cos(r))


def _tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def _add(p, d, n):
    return (p[0] + d[0] * n, p[1] + d[1] * n)


DEFAULT = dict(root=(128, 150), torso=0, head=0, uarm=0, farm=0, thigh=0, shin=0, foot=90)


FOOT_Y = 212  # y del tobillo cuando el pie está apoyado en el suelo (el suelo empieza en y=214)


def _ik(base, target, l1, l2, bend):
    """Codo/rodilla para ir de base a target con huesos l1, l2. bend=+1: articulación hacia +x cuando el
    miembro apunta hacia abajo (rodilla normal); -1 al lado contrario. Fuera de alcance: se estira."""
    dx, dy = target[0] - base[0], target[1] - base[1]
    dist = math.hypot(dx, dy)
    if dist < 1e-6:
        ux, uy = 0.0, 1.0
    else:
        ux, uy = dx / dist, dy / dist
    d = max(min(dist, l1 + l2 - 1e-3), abs(l1 - l2) + 1e-3)
    a = (l1 * l1 - l2 * l2 + d * d) / (2 * d)
    h = math.sqrt(max(l1 * l1 - a * a, 0))
    mid = (base[0] + a * ux + bend * h * uy, base[1] + a * uy - bend * h * ux)
    end = (base[0] + d * ux, base[1] + d * uy)
    return mid, end


def joints(p):
    p = {**DEFAULT, **p}
    hip = p["root"]
    sh = _add(hip, _tdir(p["torso"]), L["torso"])
    head = _add(sh, _tdir(p["torso"] + p["head"]), L["neck"] + L["head_r"])
    out = {"hip": hip, "shoulder": sh, "head": head}
    for side, suf, off in (("", "", 0), ("_f", "_f", 8)):
        # brazo
        if ("hd" + suf) in p:
            el, ha = _ik(sh, p["hd" + suf], L["uarm"], L["farm"], p.get("eb" + suf, -1))
        else:
            ua = p.get("uarm" + suf, p["uarm"] + off * (1 if suf else 0))
            fa = p.get("farm" + suf, p["farm"] + off * (1 if suf else 0))
            el = _add(sh, _dir(ua), L["uarm"])
            ha = _add(el, _dir(fa), L["farm"])
        # pierna
        if ("ft" + suf) in p:
            kn, ft = _ik(hip, p["ft" + suf], L["thigh"], L["shin"], p.get("kb" + suf, 1))
            fdir = p.get("foot" + suf, 90)
        else:
            th = p.get("thigh" + suf, p["thigh"] - off * (1 if suf else 0))
            sn = p.get("shin" + suf, p["shin"] - off * (1 if suf else 0))
            kn = _add(hip, _dir(th), L["thigh"])
            ft = _add(kn, _dir(sn), L["shin"])
            fdir = p.get("foot" + suf, 90)
        toe = _add(ft, _dir(fdir), L["foot"])
        out.update({"elbow" + side: el, "hand" + side: ha, "knee" + side: kn, "foot" + side: ft, "toe" + side: toe})
    return out


def lerp_pose(a, b, t):
    keys = set(a) | set(b)
    out = {}
    for k in keys:
        va, vb = a.get(k, DEFAULT.get(k)), b.get(k, DEFAULT.get(k))
        if va is None or vb is None:
            out[k] = va if vb is None else vb
        elif isinstance(va, tuple):
            out[k] = (va[0] + (vb[0] - va[0]) * t, va[1] + (vb[1] - va[1]) * t)
        else:
            out[k] = va + (vb - va) * t
    return out


def _pt(spec, J):
    if isinstance(spec, str):
        return J[spec]
    if len(spec) == 3 and isinstance(spec[0], str):
        b = J[spec[0]]
        return (b[0] + spec[1], b[1] + spec[2])
    return tuple(spec)


def _s(p):
    return (p[0] * SS, p[1] * SS)


def _draw_limb(d, pts, color, w=LW, widths=None):
    """Cadena de segmentos; `widths` = grosor por segmento (más grueso arriba, fino abajo)."""
    pts = [_s(p) for p in pts]
    widths = widths or [w] * (len(pts) - 1)
    for (a, b), wd in zip(zip(pts, pts[1:]), widths):
        d.line([a, b], fill=color, width=int(wd * SS))
        r = wd * SS / 2
        for q in (a, b):
            d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=color)


def draw_frame(pose, props, view=None):
    J = joints(pose)
    img = Image.new("RGB", (W * SS, W * SS), BG)
    d = ImageDraw.Draw(img)
    # suelo
    d.rectangle([0, 214 * SS, W * SS, W * SS], fill=COLORS["floor"])
    for pr in props:
        if pr.get("front"):
            continue
        _draw_prop(d, pr, J)
    # lado lejano (detrás)
    _draw_limb(d, [J["shoulder"], J["elbow_f"], J["hand_f"]], COLORS["body_f"], widths=ARM_W)
    _draw_limb(d, [J["hip"], J["knee_f"], J["foot_f"], J["toe_f"]], COLORS["body_f"], widths=LEG_W)
    # tronco y cercano
    _draw_limb(d, [J["hip"], J["shoulder"]], COLORS["body"], w=TORSO_W)
    hx, hy = _s(J["head"])
    r = L["head_r"] * SS
    d.ellipse([hx - r, hy - r, hx + r, hy + r], fill=COLORS["body"])
    _draw_limb(d, [J["hip"], J["knee"], J["foot"], J["toe"]], COLORS["body"], widths=LEG_W)
    _draw_limb(d, [J["shoulder"], J["elbow"], J["hand"]], COLORS["body"], widths=ARM_W)
    for pr in props:
        if pr.get("front"):
            _draw_prop(d, pr, J)
    return _finish(img, view)


def _finish(img, view):
    if view:
        x0, y0, size = view
        img = img.crop((int(x0 * SS), int(y0 * SS), int((x0 + size) * SS), int((y0 + size) * SS)))
    return img.resize((W, W), Image.LANCZOS)


def _draw_prop(d, pr, J):
    t = pr["t"]
    c = COLORS[pr.get("c", "prop")]
    if t == "line":
        a, b = _s(_pt(pr["a"], J)), _s(_pt(pr["b"], J))
        d.line([a, b], fill=c, width=int(pr.get("w", 3) * SS))
    elif t == "rect":
        x, y, w, h = pr["x"], pr["y"], pr["w"], pr["h"]
        d.rounded_rectangle([x * SS, y * SS, (x + w) * SS, (y + h) * SS], radius=pr.get("r", 3) * SS, fill=c)
    elif t == "circle":
        x, y = _s(_pt(pr["at"], J))
        r = pr["r"] * SS
        if pr.get("fill", True):
            d.ellipse([x - r, y - r, x + r, y + r], fill=c)
        else:
            d.ellipse([x - r, y - r, x + r, y + r], outline=c, width=int(3 * SS))
    elif t == "dumbbell":
        x, y = _s(_pt(pr.get("at", "hand"), J))
        r = 7 * SS
        d.ellipse([x - r, y - r, x + r, y + r], fill=c)
    elif t == "dbrot":
        # Mancuerna/cuerda en agarre neutro que ROTA con el antebrazo: el mango queda perpendicular al antebrazo
        # y dentro del plano sagital. "at" = ancla de la mano, "fore" = ancla del codo, "len" = largo del mango,
        # "disc" = largo de cada disco (visto de canto), "style": "db" (discos) | "rope" (extremos de cuerda).
        h = _pt(pr.get("at", "hand"), J)
        e = _pt(pr.get("fore", "elbow"), J)
        fx, fy = h[0] - e[0], h[1] - e[1]
        n = math.hypot(fx, fy) or 1.0
        fx, fy = fx / n, fy / n
        px, py = fy, -fx                       # perpendicular al antebrazo (cos a, -sin a)
        off = pr.get("off", 3)
        cx, cy = h[0] + fx * off, h[1] + fy * off
        hl = pr.get("len", 16) / 2
        a = (cx - px * hl, cy - py * hl)
        b = (cx + px * hl, cy + py * hl)
        d.line([_s(a), _s(b)], fill=c, width=int(pr.get("w", 4) * SS))
        if pr.get("style", "db") == "rope":
            for q in (a, b):
                x, y = _s(q)
                r = 3.2 * SS
                d.ellipse([x - r, y - r, x + r, y + r], fill=COLORS[pr.get("ce", "plate")])
        else:
            dl = pr.get("disc", 12) / 2
            for q in (a, b):
                d.line([_s((q[0] - fx * dl, q[1] - fy * dl)), _s((q[0] + fx * dl, q[1] + fy * dl))],
                       fill=COLORS[pr.get("ce", "plate")], width=int(4.5 * SS))
    elif t == "cablerope":
        # Cable + cuerda COLINEALES: cable fino de "src" (polea) a un anillo situado "ring" px antes de la mano; de ahi dos
        # cabos de cuerda (mas gruesos, claros) siguen la MISMA recta, pasan por el punido y acaban "tail" px mas alla en un tope.
        src = _pt(pr["src"], J); h = _pt(pr.get("at", "hand"), J)
        vx, vy = src[0] - h[0], src[1] - h[1]
        n = math.hypot(vx, vy) or 1.0
        ux, uy = vx / n, vy / n
        ring = pr.get("ring", 14); tail = pr.get("tail", 10)
        a = (h[0] + ux * ring, h[1] + uy * ring)
        b = (h[0] - ux * tail, h[1] - uy * tail)
        d.line([_s(src), _s(a)], fill=COLORS["prop"], width=int(2 * SS))
        px, py = -uy, ux
        spl = pr.get("splay", 2.0)
        for sg in (-1, 1):
            e = (b[0] + px * spl * sg, b[1] + py * spl * sg)
            d.line([_s(a), _s(e)], fill=BG, width=int(6 * SS))
        for sg in (-1, 1):
            e = (b[0] + px * spl * sg, b[1] + py * spl * sg)
            d.line([_s(a), _s(e)], fill=COLORS["rope"], width=int(4 * SS))
            x, y = _s(e); r = 3.6 * SS
            d.ellipse([x - r, y - r, x + r, y + r], fill=COLORS["prop"], outline=BG, width=int(1 * SS))
        x, y = _s(a); r = 3.4 * SS
        d.ellipse([x - r, y - r, x + r, y + r], fill=BG, outline=COLORS["plate"], width=int(1.6 * SS))
    elif t == "poly":
        d.polygon([_s(_pt(p, J)) for p in pr["pts"]], fill=c)


def auto_view(draw, poses, props, margin=44, min_size=150):
    """Encuadre cuadrado centrado en el CUERPO (píxeles blancos/grises) de todos los fotogramas, con un margen
    para que se vea el equipo cercano (zoom de cámara). El equipo lejano puede quedar recortado."""
    from PIL import ImageChops
    x0 = y0 = 10 ** 9; x1 = y1 = -1
    for p in poses:
        im = draw(p, props)
        im.paste(BG, (0, 214, W, W))                      # ignora la franja de suelo
        m = None
        for ch in "RGB":
            c = im.getchannel(ch).point(lambda v: 255 if v > 140 else 0)
            m = c if m is None else ImageChops.multiply(m, c)
        bb = m.getbbox()
        if bb:
            x0, y0, x1, y1 = min(x0, bb[0]), min(y0, bb[1]), max(x1, bb[2]), max(y1, bb[3])
    if x1 < 0:
        return None
    size = max(x1 - x0, y1 - y0) + 2 * margin
    size = min(max(size, min_size), W)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2 + 8
    vx = min(max(cx - size / 2, 0), W - size)
    vy = min(max(cy - size / 2, 0), W - size)
    return (vx, vy, size)


def key_seq(spec):
    """Secuencia de poses clave: vaivén k0..kn..k0, o ciclo cerrado k0..kn,k0 si el spec trae "loop": True."""
    keys = spec["keys"]
    if spec.get("loop"):
        return keys + keys[:1]
    return keys + keys[-2::-1] if len(keys) > 1 else keys


def render(spec, steps=10, frame_ms=55, hold_ms=250, zoom=True):
    """spec: {"keys":[pose,...], "props":[...]}. Devuelve (frames, durations). Vaivén: k0->k1->...->k0.
    Opcionales en el spec: "loop" (ciclo cerrado, interpolación lineal), "steps", "hold_ms", "frame_ms"."""
    steps, frame_ms, hold_ms = spec.get("steps", steps), spec.get("frame_ms", frame_ms), spec.get("hold_ms", hold_ms)
    seq = key_seq(spec)
    frames, dur = [], []
    poses = []
    for i in range(len(seq) - 1):
        for s in range(steps):
            t = s / steps
            if not spec.get("loop"):
                t = t * t * (3 - 2 * t)  # suavizado
            poses.append(lerp_pose(seq[i], seq[i + 1], t))
    view = auto_view(draw_frame, poses, spec.get("props", [])) if zoom else None
    for i in range(len(seq) - 1):
        for s in range(steps):
            frames.append(draw_frame(poses[i * steps + s], spec.get("props", []), view))
            dur.append(frame_ms)
        # pausa en cada pose clave
        dur[-steps] = hold_ms
    return frames, dur


def save_gif(frames, durations, path):
    # Paleta compartida calculada con TODOS los fotogramas (si no, se pierden los verdes/grises intermedios).
    sample = Image.new("RGB", (frames[0].width, frames[0].height * min(len(frames), 8)))
    for i, f in enumerate(frames[:: max(1, len(frames) // 8)][:8]):
        sample.paste(f, (0, i * frames[0].height))
    pal = sample.quantize(colors=24, method=Image.Quantize.MEDIANCUT)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    q[0].save(path, save_all=True, append_images=q[1:], duration=durations, loop=0, optimize=True, disposal=1)
