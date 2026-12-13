"""Vista FRONTAL (la figura mira a la cámara) para movimientos laterales: elevaciones laterales,
aperturas, abductores/aductores, encogimientos, face pull.

Usa los mismos props, colores y salida que engine.py (ver su docstring). En el spec añade "view": "front".

POSE (grados, plano frontal; la figura está centrada en x=128; "izq/der" son de la pantalla):
  hip_y    = altura de la cadera (por defecto 150).
  shr      = elevación de los hombros en px (encogimiento; + sube; el torso no se alarga, el cuello se acorta).
  ua, fa   = ángulo del brazo y del antebrazo, simétricos: 0 = cuelga, 90 = horizontal hacia afuera,
             180 = vertical arriba; negativo = cruzado hacia el cuerpo. Con ua_l/ua_r/fa_l/fa_r se
             controla cada lado (l = izquierda de la pantalla).
  th, sn   = ángulo del muslo y de la pierna, simétricos: 0 = vertical, + = abierta hacia afuera
             (abducción), - = cerrada/cruzada. Con th_l/th_r/sn_l/sn_r por lado.
  legs     = escala de la longitud visible de las piernas (1 = de pie; ~0.45 = sentado de frente).
  tsc      = (opcional, modo recostado/inclinado visto desde los pies) escala del largo visible del torso y
             del cuello+cabeza por el escorzo (1 = erguido; ~0.6 = recostado 40-50 deg); hsc = escala de cuello+cabeza (por defecto = tsc); tw = grosor del
             torso dibujado (por defecto 14; ~20 para ver el pecho de frente al recostarse).
  kp_l/kp_r, fp_l/fp_r = (opcional, ADITIVO) rodilla / tobillo en puntos ABSOLUTOS del lienzo: sirven para escorzos
             (rodilla levantada hacia la cámara, círculo de cadera); no conservan la longitud del hueso (proyección 3D).
  ls_l/ls_r = escala de longitud de una sola pierna (pierna que se balancea ligeramente flexionada/elevada).
  ep_l/ep_r, hp_l/hp_r = idem para codo / muñeca (círculos de brazos vistos de frente).
  lean     = inclinación lateral del torso (grados, +derecha), por defecto 0.
Anclas para props: hand_l, hand_r, elbow_l, elbow_r, shoulder_l, shoulder_r, hip_l, hip_r, knee_l,
  knee_r, foot_l, foot_r, head. ("hand" = hand_r, "hand_f" = hand_l, para reutilizar helpers).
"""
from __future__ import annotations
import math
import engine as E
from PIL import Image, ImageDraw

W, SS = E.W, E.SS
CX = 128
SHW, HIPW = 17, 9          # medio ancho de hombros y de caderas


def _d(a, side):           # side: +1 derecha, -1 izquierda; 0 = abajo, 90 = afuera
    r = math.radians(a)
    return (side * math.sin(r), math.cos(r))


SHR_MAX = 8   # elevación máxima de hombros: más allá se salen del cuerpo (los hombros no pasan del cuello)


def joints(p):
    hip_y = p.get("hip_y", 150)
    lean = math.radians(p.get("lean", 0))
    tx, ty = math.sin(lean), -math.cos(lean)
    hipc = (CX, hip_y)
    tsc = p.get("tsc", 1.0)
    hsc = p.get("hsc", tsc)
    shc = (CX + tx * E.L["torso"] * tsc, hip_y + ty * E.L["torso"] * tsc)
    head = (shc[0] + tx * (E.L["neck"] + E.L["head_r"]) * hsc, shc[1] + ty * (E.L["neck"] + E.L["head_r"]) * hsc)
    J = {"head": head, "hip": hipc, "shoulder": shc}
    sc = p.get("legs", 1.0)
    for name, side in (("r", 1), ("l", -1)):
        sh = (shc[0] + side * SHW, shc[1] - min(p.get("shr", 0), SHR_MAX))   # shr: suben los hombros (trapecio), con tope
        ua = p.get("ua_" + name, p.get("ua", 0)); fa = p.get("fa_" + name, p.get("fa", ua))
        el = E._add(sh, _d(ua, side), E.L["uarm"])
        ha = E._add(el, _d(fa, side), E.L["farm"])
        hp = (hipc[0] + side * HIPW, hipc[1])
        th = p.get("th_" + name, p.get("th", 0)); sn = p.get("sn_" + name, p.get("sn", th))
        sc_ = p.get("ls_" + name, sc)          # ls_l / ls_r (opcional, ADITIVO): escala de la longitud de esa pierna
        kn = E._add(hp, _d(th, side), E.L["thigh"] * sc_)
        ft = E._add(kn, _d(sn, side), E.L["shin"] * sc_)
        if "kp_" + name in p: kn = p["kp_" + name]
        if "fp_" + name in p: ft = p["fp_" + name]
        if "ep_" + name in p: el = p["ep_" + name]
        if "hp_" + name in p: ha = p["hp_" + name]
        J.update({"shoulder_" + name: sh, "elbow_" + name: el, "hand_" + name: ha,
                  "hip_" + name: hp, "knee_" + name: kn, "foot_" + name: ft})
    J["hand"], J["hand_f"] = J["hand_r"], J["hand_l"]
    return J


def draw_frame(pose, props, view=None):
    J = joints(pose)
    img = Image.new("RGB", (W * SS, W * SS), E.BG)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 214 * SS, W * SS, W * SS], fill=E.COLORS["floor"])
    for pr in props:
        if not pr.get("front"):
            E._draw_prop(d, pr, J)
    body = E.COLORS["body"]
    E._draw_limb(d, [J["hip_l"], J["knee_l"], J["foot_l"]], body)
    E._draw_limb(d, [J["hip_r"], J["knee_r"], J["foot_r"]], body)
    E._draw_limb(d, [J["hip"], J["shoulder"]], body, w=pose.get("tw", E.LW + 6))
    # trapecio: une el extremo del torso con ambos hombros, así al encoger siguen unidos al cuerpo
    E._draw_limb(d, [J["shoulder_l"], J["shoulder"], J["shoulder_r"]], body, w=E.LW + 2)
    E._draw_limb(d, [J["hip_l"], J["hip_r"]], body, w=E.LW)
    E._draw_limb(d, [J["shoulder_l"], J["elbow_l"], J["hand_l"]], body)
    E._draw_limb(d, [J["shoulder_r"], J["elbow_r"], J["hand_r"]], body)
    hx, hy = E._s(J["head"]); r = E.L["head_r"] * E.SS
    d.ellipse([hx - r, hy - r, hx + r, hy + r], fill=body)
    for pr in props:
        if pr.get("front"):
            E._draw_prop(d, pr, J)
    return E._finish(img, view)


def lerp_pose(a, b, t):
    out = {}
    for k in set(a) | set(b):
        va, vb = a.get(k, b.get(k, 0)), b.get(k, a.get(k, 0))
        if isinstance(va, tuple):
            out[k] = (va[0] + (vb[0] - va[0]) * t, va[1] + (vb[1] - va[1]) * t)
        else:
            out[k] = va + (vb - va) * t
    return out


def render(spec, steps=10, frame_ms=55, hold_ms=250, zoom=True):
    steps, frame_ms, hold_ms = spec.get("steps", steps), spec.get("frame_ms", frame_ms), spec.get("hold_ms", hold_ms)
    seq = E.key_seq(spec)
    poses = []
    for i in range(len(seq) - 1):
        a, b = seq[i], seq[i + 1]
        for s in range(steps):
            t = s / steps
            if not spec.get("loop"):
                t = t * t * (3 - 2 * t)
            poses.append(lerp_pose(a, b, t))
    view = E.auto_view(draw_frame, poses, spec.get("props", [])) if zoom else None
    frames, dur = [], []
    for i in range(len(seq) - 1):
        for s in range(steps):
            frames.append(draw_frame(poses[i * steps + s], spec.get("props", []), view))
            dur.append(frame_ms)
        dur[-steps] = hold_ms
    return frames, dur


save_gif = E.save_gif
