"""Vista CENITAL (cámara desde arriba) para movimientos en el plano HORIZONTAL: aperturas en máquina
(pec deck / reverse pec deck), cruces de poleas, aperturas con brazos a la altura del hombro, remo al mentón
visto desde arriba, etc. En el spec añade "view": "top".

La figura mira hacia ARRIBA de la pantalla (y decreciente = "adelante"). Se ve: cabeza (círculo con nariz),
hombros (línea), tronco (óvalo), brazos de dos segmentos (hombro-codo-muñeca) con sus ángulos en el plano
horizontal, y piernas/pies si se piden. Misma paleta y mismos props que engine.py (ver su docstring).

POSE (grados; "l"/"r" son izquierda/derecha DE LA PANTALLA):
  cx, cy   = centro del pecho (línea de hombros) en el lienzo (por defecto 128, 130).
  head_dy  = desplazamiento de la cabeza hacia adelante (-) o atrás (+), p. ej. al inclinarse (def. 0).
  sa, fa   = ángulo horizontal del brazo y del antebrazo, simétricos: 0 = apunta hacia ADELANTE, 90 = hacia el
             lado (afuera), 180 = hacia atrás, negativo = cruzado hacia el centro (aducción). Con sa_l/sa_r/
             fa_l/fa_r se controla cada lado.
  ue, fe   = ELEVACIÓN del brazo / antebrazo sobre el plano horizontal (0 = horizontal, 90 = vertical hacia
             arriba, hacia la cámara). La longitud visible se acorta por cos(elevación): con fe=80 el antebrazo
             casi vertical se ve como un punto (antebrazo apoyado en un pad vertical). Por lado: ue_l, fe_r...
  legs     = "sit" (sentado: muslos hacia adelante y rodillas), "stand" (de pie: solo se ven los pies) o
             None. Para "stand": fl=(dx,dy), fr=(dx,dy) = posición de cada pie respecto de (cx, cy)
             (zancada: uno adelante con dy negativo, otro atrás con dy positivo).
  rot      = (opcional, ADITIVO) giro del tronco/hombros/cabeza/brazos respecto de la pelvis fija, en grados
             (+ = sentido horario visto desde arriba), alrededor de (cx, cy+6). Para rotación torácica.
  shw, shy = (opcional, ADITIVO) semiancho de hombros (def. 17) y retroceso de los hombros hacia atrás (+ px):
             retracción/protracción escapular.
Flexión del codo (3D) = ángulo entre el brazo y el antebrazo (0 = recto); en el plano el codo solo flexiona
hacia ADELANTE/adentro (fa < sa), nunca hacia afuera/atrás (hiperextensión).
Anclas para props: hand_l, hand_r, elbow_l, elbow_r, shoulder_l, shoulder_r, head, hip, knee_l, knee_r,
  foot_l, foot_r. ("hand" = hand_r, "hand_f" = hand_l, para reutilizar helpers).
Capas de props: por defecto bajo el cuerpo; "mid": True = sobre las piernas pero bajo tronco y brazos;
  "front": True = sobre todo.
Props extra (además de line/rect/circle/poly de engine.py): línea con puntas redondas {"t":"line","round":True}.
"""
from __future__ import annotations
import math
import engine as E
from PIL import Image, ImageDraw, ImageChops

W, SS = E.W, E.SS
SHW = 17                  # medio ancho de hombros (igual que la vista frontal)
TORSO_RX, TORSO_RY = 21, 9.5
HEAD_R = E.L["head_r"]
TORSO_COL = (205, 214, 232)
DEFAULTS = dict(cx=128, cy=130, head_dy=0, sa=0, fa=0, ue=0, fe=0, rot=0, shw=17, shy=0)


def _d(a, side):          # dirección horizontal en pantalla: 0 = adelante (arriba), 90 = afuera
    r = math.radians(a)
    return (side * math.sin(r), -math.cos(r))


def arm_vectors(p, name):
    """Devuelve (flexión 3D del codo, giro plano sa-fa) para validar."""
    q = {**DEFAULTS, **p}
    side = 1 if name == "r" else -1
    sa = q.get("sa_" + name, q["sa"]); fa = q.get("fa_" + name, q["fa"])
    ue = math.radians(q.get("ue_" + name, q["ue"])); fe = math.radians(q.get("fe_" + name, q["fe"]))
    du, df = _d(sa, side), _d(fa, side)
    u = (du[0] * math.cos(ue), du[1] * math.cos(ue), math.sin(ue))
    f = (df[0] * math.cos(fe), df[1] * math.cos(fe), math.sin(fe))
    dot = max(-1, min(1, sum(a * b for a, b in zip(u, f))))
    return math.degrees(math.acos(dot)), sa - fa, math.degrees(fe)


def joints(p):
    q = {**DEFAULTS, **p}
    cx, cy = q["cx"], q["cy"]
    J = {"hip": (cx, cy + 6), "shoulder": (cx, cy), "head": (cx, cy - 1 + q["head_dy"])}
    for name, side in (("r", 1), ("l", -1)):
        sh = (cx + side * q["shw"], cy + q["shy"])
        sa = q.get("sa_" + name, q["sa"]); fa = q.get("fa_" + name, q["fa"])
        ue = math.radians(q.get("ue_" + name, q["ue"])); fe = math.radians(q.get("fe_" + name, q["fe"]))
        du, df = _d(sa, side), _d(fa, side)
        el = (sh[0] + du[0] * E.L["uarm"] * math.cos(ue), sh[1] + du[1] * E.L["uarm"] * math.cos(ue))
        ha = (el[0] + df[0] * E.L["farm"] * math.cos(fe), el[1] + df[1] * E.L["farm"] * math.cos(fe))
        J.update({"shoulder_" + name: sh, "elbow_" + name: el, "hand_" + name: ha})
        if q.get("legs") == "sit":
            hp = (cx + side * 9, cy + 6)
            kn = (cx + side * 13, cy + 6 - E.L["thigh"])
            J.update({"hip_" + name: hp, "knee_" + name: kn, "foot_" + name: (kn[0] + side * 1, kn[1] - 8)})
        elif q.get("legs") == "stand":
            off = q.get("f" + name, (side * 9, 10))
            J.update({"hip_" + name: (cx + side * 9, cy + 6), "foot_" + name: (cx + off[0], cy + off[1])})
    if q["rot"]:
        piv = (cx, cy + 6)
        c, s_ = math.cos(math.radians(q["rot"])), math.sin(math.radians(q["rot"]))
        for k in list(J):
            if k.startswith(("shoulder", "elbow", "hand", "head")):
                x, y = J[k][0] - piv[0], J[k][1] - piv[1]
                J[k] = (piv[0] + x * c - y * s_, piv[1] + x * s_ + y * c)
    J["hand"], J["hand_f"] = J["hand_r"], J["hand_l"]
    return J


def _line_round(d, a, b, c, w):
    a, b = E._s(a), E._s(b)
    d.line([a, b], fill=c, width=int(w * SS))
    r = w * SS / 2
    for q in (a, b):
        d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=c)


def _draw_prop(d, pr, J):
    if pr["t"] == "line" and pr.get("round"):
        _line_round(d, E._pt(pr["a"], J), E._pt(pr["b"], J), E.COLORS[pr.get("c", "prop")], pr.get("w", 3))
    else:
        E._draw_prop(d, pr, J)


def draw_frame(pose, props, view=None):
    q = {**DEFAULTS, **pose}
    J = joints(pose)
    img = Image.new("RGB", (W * SS, W * SS), E.BG)
    d = ImageDraw.Draw(img)
    for pr in props:
        if not pr.get("front") and not pr.get("mid"):
            _draw_prop(d, pr, J)
    body, dark = E.COLORS["body"], E.COLORS["body_f"]
    cx, cy = q["cx"], q["cy"]
    # piernas
    if q.get("legs") == "sit":
        for n in ("l", "r"):
            E._draw_limb(d, [J["hip_" + n], J["knee_" + n]], dark, widths=[11])
            E._draw_limb(d, [J["knee_" + n], J["foot_" + n]], dark, widths=[8])
    elif q.get("legs") == "stand":
        for n in ("l", "r"):
            fx, fy = E._s(J["foot_" + n])
            d.rounded_rectangle([fx - 5 * SS, fy - 9 * SS, fx + 5 * SS, fy + 9 * SS], radius=4 * SS, fill=dark)
    for pr in props:                      # props "mid": sobre las piernas, bajo el tronco y los brazos (p. ej. cojín)
        if pr.get("mid"):
            _draw_prop(d, pr, J)
    # tronco (óvalo) y línea de hombros
    rr = math.radians(q["rot"]); rc, rs = math.cos(rr), math.sin(rr)
    piv = (cx, cy + 6)
    def _rp(x, y):
        x, y = x - piv[0], y - piv[1]
        return (piv[0] + x * rc - y * rs, piv[1] + x * rs + y * rc)
    oval = [_rp(cx + TORSO_RX * math.cos(a * math.pi / 18), cy + 1 + TORSO_RY * math.sin(a * math.pi / 18)) for a in range(36)]
    d.polygon([E._s(p_) for p_ in oval], fill=TORSO_COL)
    E._draw_limb(d, [J["shoulder_l"], J["shoulder_r"]], body, w=9)
    # brazos (el antebrazo vertical se ve como un punto: se dibuja una muñeca redonda encima)
    for n in ("l", "r"):
        E._draw_limb(d, [J["shoulder_" + n], J["elbow_" + n], J["hand_" + n]], body, widths=E.ARM_W)
    # cabeza con contorno oscuro y nariz (dirección hacia donde mira)
    hx, hy = E._s(J["head"]); r = HEAD_R * SS
    ro = r + 1.6 * SS
    d.ellipse([hx - ro, hy - ro, hx + ro, hy + ro], fill=E.BG)
    d.ellipse([hx - r, hy - r, hx + r, hy + r], fill=body)
    nr = 2.6 * SS
    nx, ny = hx + (-math.sin(rr)) * r, hy - math.cos(rr) * r      # la nariz gira con la cabeza
    d.ellipse([nx - nr, ny - nr, nx + nr, ny + nr], fill=body)
    for pr in props:
        if pr.get("front"):
            _draw_prop(d, pr, J)
    return E._finish(img, view)


def _lerp(a, b, t):
    out = {}
    for k in set(a) | set(b):
        va, vb = a.get(k, b.get(k)), b.get(k, a.get(k))
        if isinstance(va, tuple):
            out[k] = (va[0] + (vb[0] - va[0]) * t, va[1] + (vb[1] - va[1]) * t)
        elif isinstance(va, (int, float)) and isinstance(vb, (int, float)):
            out[k] = va + (vb - va) * t
        else:
            out[k] = va
    return out


lerp_pose = _lerp


def auto_view(draw, poses, props, margin=36, min_size=150):
    x0 = y0 = 10 ** 9; x1 = y1 = -1
    for p in poses:
        im = draw(p, props)
        m = None
        for ch in "RGB":
            c = im.getchannel(ch).point(lambda v: 255 if v > 140 else 0)
            m = c if m is None else ImageChops.multiply(m, c)
        bb = m.getbbox()
        if bb:
            x0, y0, x1, y1 = min(x0, bb[0]), min(y0, bb[1]), max(x1, bb[2]), max(y1, bb[3])
    if x1 < 0:
        return None
    size = min(max(max(x1 - x0, y1 - y0) + 2 * margin, min_size), W)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    return (min(max(cx - size / 2, 0), W - size), min(max(cy - size / 2, 0), W - size), size)


def render(spec, steps=10, frame_ms=55, hold_ms=250, zoom=True):
    steps, frame_ms, hold_ms = spec.get("steps", steps), spec.get("frame_ms", frame_ms), spec.get("hold_ms", hold_ms)
    seq = E.key_seq(spec)
    poses = []
    for i in range(len(seq) - 1):
        for s in range(steps):
            t = s / steps
            if not spec.get("loop"):
                t = t * t * (3 - 2 * t)
            poses.append(_lerp(seq[i], seq[i + 1], t))
    view = auto_view(draw_frame, poses, spec.get("props", [])) if zoom else None
    frames, dur = [], []
    for i in range(len(seq) - 1):
        for s in range(steps):
            frames.append(draw_frame(poses[i * steps + s], spec.get("props", []), view))
            dur.append(frame_ms)
        dur[-steps] = hold_ms
    return frames, dur


save_gif = E.save_gif
