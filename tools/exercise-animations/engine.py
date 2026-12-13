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
    "prop": (61, 220, 132), "plate": (61, 220, 132), "bench": (88, 104, 140), "floor": (52, 68, 104),
}
L = dict(torso=44, neck=6, head_r=10, uarm=26, farm=24, thigh=34, shin=32, foot=9)
LW = 8                      # grosor de miembros (px mundo)


def _dir(a):  # miembros
    r = math.radians(a)
    return (math.sin(r), math.cos(r))


def _tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def _add(p, d, n):
    return (p[0] + d[0] * n, p[1] + d[1] * n)


DEFAULT = dict(root=(128, 150), torso=0, head=0, uarm=0, farm=0, thigh=0, shin=0, foot=90)


def joints(p):
    p = {**DEFAULT, **p}
    hip = p["root"]
    sh = _add(hip, _tdir(p["torso"]), L["torso"])
    head = _add(sh, _tdir(p["torso"] + p["head"]), L["neck"] + L["head_r"])
    out = {"hip": hip, "shoulder": sh, "head": head}
    for side, suf, off in (("", "", 0), ("_f", "_f", 8)):
        ua = p.get("uarm" + suf, p["uarm"] + off * (1 if suf else 0))
        fa = p.get("farm" + suf, p["farm"] + off * (1 if suf else 0))
        th = p.get("thigh" + suf, p["thigh"] - off * (1 if suf else 0))
        sn = p.get("shin" + suf, p["shin"] - off * (1 if suf else 0))
        el = _add(sh, _dir(ua), L["uarm"])
        ha = _add(el, _dir(fa), L["farm"])
        kn = _add(hip, _dir(th), L["thigh"])
        ft = _add(kn, _dir(sn), L["shin"])
        toe = _add(ft, _dir(p["foot"]), L["foot"])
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


def _draw_limb(d, pts, color, w=LW):
    pts = [_s(p) for p in pts]
    d.line(pts, fill=color, width=int(w * SS), joint="curve")
    for p in (pts[0], pts[-1]):
        r = w * SS / 2
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=color)
    for p in pts[1:-1]:
        r = w * SS / 2
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=color)


def draw_frame(pose, props):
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
    _draw_limb(d, [J["shoulder"], J["elbow_f"], J["hand_f"]], COLORS["body_f"])
    _draw_limb(d, [J["hip"], J["knee_f"], J["foot_f"], J["toe_f"]], COLORS["body_f"])
    # tronco y cercano
    _draw_limb(d, [J["hip"], J["shoulder"]], COLORS["body"], w=LW + 3)
    hx, hy = _s(J["head"])
    r = L["head_r"] * SS
    d.ellipse([hx - r, hy - r, hx + r, hy + r], fill=COLORS["body"])
    _draw_limb(d, [J["hip"], J["knee"], J["foot"], J["toe"]], COLORS["body"])
    _draw_limb(d, [J["shoulder"], J["elbow"], J["hand"]], COLORS["body"])
    for pr in props:
        if pr.get("front"):
            _draw_prop(d, pr, J)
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
    elif t == "poly":
        d.polygon([_s(_pt(p, J)) for p in pr["pts"]], fill=c)


def render(spec, steps=10, frame_ms=55, hold_ms=250):
    """spec: {"keys":[pose,...], "props":[...]}. Devuelve (frames, durations). Vaivén: k0->k1->...->k0."""
    keys = spec["keys"]
    seq = keys + keys[-2::-1] if len(keys) > 1 else keys
    frames, dur = [], []
    for i in range(len(seq) - 1):
        a, b = seq[i], seq[i + 1]
        for s in range(steps):
            t = s / steps
            t = t * t * (3 - 2 * t)  # suavizado
            frames.append(draw_frame(lerp_pose(a, b, t), spec.get("props", [])))
            dur.append(frame_ms)
        # pausa en cada pose clave
        dur[-steps] = hold_ms
    return frames, dur


def save_gif(frames, durations, path):
    pal = frames[0].quantize(colors=16, method=Image.Quantize.MEDIANCUT)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    q[0].save(path, save_all=True, append_images=q[1:], duration=durations, loop=0, optimize=True, disposal=1)
