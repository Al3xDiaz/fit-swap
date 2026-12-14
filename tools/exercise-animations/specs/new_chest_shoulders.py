# Pecho, hombros y tríceps (9 ejercicios nuevos). IK: pies/manos fijos, proporciones humanas.
import math

TORSO = 44


def tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def shoulder_of(root, torso):
    d = tdir(torso)
    return (root[0] + d[0] * TORSO, root[1] + d[1] * TORSO)


def root_from_shoulder(S, torso):
    d = tdir(torso)
    return (S[0] - d[0] * TORSO, S[1] - d[1] * TORSO)


def rel(S, dx, dy):
    return (S[0] + dx, S[1] + dy)


def pad(hip, torso_deg, s0=-12, s1=70, off=8, th=8):
    u = tdir(torso_deg)
    n = (-math.cos(math.radians(torso_deg)), -math.sin(math.radians(torso_deg)))
    if n[0] > 0:
        n = (-n[0], -n[1])
    pt = lambda s, o: (hip[0] + u[0] * s + n[0] * o, hip[1] + u[1] * s + n[1] * o)
    return [pt(s0, off), pt(s1, off), pt(s1, off + th), pt(s0, off + th)]


def flat_bench(x0, x1, y=176):
    return [
        {"t": "rect", "x": x0, "y": y, "w": x1 - x0, "h": 9, "c": "bench", "r": 3},
        {"t": "rect", "x": x0 + 10, "y": y + 9, "w": 6, "h": 214 - y - 9, "c": "bench"},
        {"t": "rect", "x": x1 - 14, "y": y + 9, "w": 6, "h": 214 - y - 9, "c": "bench"},
    ]


def incline_bench(hip, tor):
    return [
        {"t": "poly", "pts": pad(hip, tor, -14, 78, 7, 9), "c": "bench"},
        {"t": "rect", "x": hip[0] - 22, "y": hip[1] + 8, "w": 44, "h": 8, "c": "bench", "r": 3},
        {"t": "rect", "x": hip[0] - 4, "y": hip[1] + 16, "w": 7, "h": 24, "c": "bench"},
        {"t": "line", "a": (hip[0] - 24, 212), "b": (hip[0] + 28, 212), "w": 4, "c": "bench"},
        {"t": "line", "a": (hip[0] - 2, hip[1] + 38), "b": (hip[0] - 2, 212), "w": 4, "c": "bench"},
    ]


# ---------- 1. Press de pecho en máquina (sentado, asas a la altura del pecho) ----------
_hm = (112, 178)
_tm = -4
_Sm = shoulder_of(_hm, _tm)
_lm = dict(root=_hm, torso=_tm, ft=(_hm[0] + 34, 212), ft_f=(_hm[0] + 38, 212), kb=1, kb_f=1)


def _mcp(dx, dy):
    h = rel(_Sm, dx, dy)
    return dict(_lm, hd=h, hd_f=(h[0] - 2, h[1]), eb=-1, eb_f=-1)


MACHINE_CHEST = {
    "supported": "sentado en la máquina con la espalda en el respaldo",
    "keys": [_mcp(10, 14), _mcp(30, 14), _mcp(46, 14)],
    "props": [
        {"t": "rect", "x": 96, "y": 112, "w": 9, "h": 72, "c": "bench", "r": 3},      # respaldo
        {"t": "rect", "x": 98, "y": 184, "w": 56, "h": 8, "c": "bench", "r": 3},       # asiento
        {"t": "rect", "x": 112, "y": 192, "w": 10, "h": 22, "c": "bench"},
        {"t": "rect", "x": 86, "y": 100, "w": 8, "h": 114, "c": "bench"},              # bastidor
        {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},            # asa
    ],
}

# ---------- 2. Press inclinado en Smith (banco a 45°, barra guiada en vertical) ----------
_hi = (128, 174)
_ti = -45
_Si = shoulder_of(_hi, _ti)
_BX = 104
_li = dict(root=_hi, torso=_ti, ft=(_hi[0] + 30, 212), ft_f=(_hi[0] + 36, 212), kb=1, kb_f=1)


def _smith(y):
    h = (_BX, y)
    return dict(_li, hd=h, hd_f=h, eb=-1, eb_f=-1)


SMITH = {
    "supported": "recostado en banco inclinado",
    "keys": [_smith(_Si[1] - 8), _smith(_Si[1] - 28), _smith(_Si[1] - 46)],
    "props": incline_bench(_hi, _ti) + [
        {"t": "rect", "x": _BX + 8, "y": 40, "w": 6, "h": 174, "c": "bench"},        # guía vertical del Smith
        {"t": "line", "a": ("hand", -9, 0), "b": ("hand", 9, 0), "w": 4, "c": "prop", "front": True},   # barra
    ],
}

# ---------- 3. Press de hombros con mancuernas (sentado, respaldo vertical) ----------
_hd_ = (116, 178)
_td = -3
_Sd = shoulder_of(_hd_, _td)
_ld = dict(root=_hd_, torso=_td, ft=(_hd_[0] + 34, 212), ft_f=(_hd_[0] + 38, 212), kb=1, kb_f=1)


def _dsp(dx, dy, dx2=-1):
    h = rel(_Sd, dx, dy)
    return dict(_ld, hd=h, hd_f=(h[0] + dx2, h[1] + 1), eb=-1, eb_f=-1)


DB_SHOULDER = {
    "supported": "sentado en banco con respaldo",
    "keys": [_dsp(11, -6), _dsp(8, -28), _dsp(3, -47)],
    "props": [
        {"t": "rect", "x": 98, "y": 112, "w": 8, "h": 72, "c": "bench", "r": 3},      # respaldo
        {"t": "rect", "x": 98, "y": 184, "w": 54, "h": 8, "c": "bench", "r": 3},       # asiento
        {"t": "rect", "x": 114, "y": 192, "w": 8, "h": 22, "c": "bench"},
        {"t": "dumbbell", "at": "hand_f"},
        {"t": "dumbbell", "at": "hand", "front": True},
    ],
}

# ---------- 4. Press francés con barra Z (acostado, codos fijos hacia el techo) ----------
_Sk = (104, 166)
_hk = root_from_shoulder(_Sk, -90)
_lk = dict(root=_hk, torso=-90, ft=(_hk[0] + 28, 212), ft_f=(_hk[0] + 34, 212), kb=1, kb_f=1,
           uarm=200, uarm_f=203)


def _sk(fa):
    return dict(_lk, farm=fa, farm_f=fa + 3)


SKULL = {
    "supported": "tumbado en banco plano",
    "keys": [_sk(-164), _sk(-108), _sk(-52)],
    "props": flat_bench(62, 200) + [
        {"t": "circle", "at": "hand", "r": 10, "c": "plate", "fill": False, "front": True},   # disco visto de lado
        {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},                    # barra Z
    ],
}

# ---------- 5. Fondos en paralelas (manos fijas en las asas, cuerpo suspendido, rodillas flexionadas atras) ----------
# Manos fijas en las barras (altura del pecho-cintura), pies SIN tocar el suelo (rodillas flexionadas hacia atras),
# torso ligeramente inclinado y CONSTANTE; el cuerpo baja y sube casi en vertical mientras los codos se doblan hacia atras.
_H = (150, 126)


def _dip(dx, dy, torso):
    S = (_H[0] + dx, _H[1] + dy)
    r = root_from_shoulder(S, torso)
    return dict(root=r, torso=torso, hd=_H, hd_f=(_H[0], _H[1]), eb=-1, eb_f=-1,
                thigh=-4, shin=-52, foot=-30, thigh_f=0, shin_f=-46, foot_f=-26)


def _dipbars():
    out = []
    # barra lejana (detras, algo desplazada): se ve como segunda barra paralela
    out += [{"t": "rect", "x": _H[0] - 28 + 9, "y": _H[1] - 3 - 6, "w": 60, "h": 5, "c": "bench", "r": 2},
            {"t": "rect", "x": _H[0] - 28 + 9, "y": _H[1] - 1 - 6, "w": 5, "h": 214 - _H[1] - 1 + 6, "c": "bench"},
            {"t": "rect", "x": _H[0] + 32 + 9 - 5, "y": _H[1] - 1 - 6, "w": 5, "h": 214 - _H[1] - 1 + 6, "c": "bench"}]
    # barra cercana + dos postes + base (zapatas en el suelo)
    out += [{"t": "rect", "x": _H[0] - 28, "y": _H[1] + 1, "w": 7, "h": 214 - _H[1] - 1, "c": "bench"},
            {"t": "rect", "x": _H[0] + 28, "y": _H[1] + 1, "w": 7, "h": 214 - _H[1] - 1, "c": "bench"},
            {"t": "rect", "x": _H[0] - 36, "y": 208, "w": 24, "h": 6, "c": "bench", "r": 2},
            {"t": "rect", "x": _H[0] + 20, "y": 208, "w": 24, "h": 6, "c": "bench", "r": 2},
            {"t": "rect", "x": _H[0] - 31, "y": _H[1] - 3, "w": 69, "h": 6, "c": "prop", "r": 3}]
    return out


DIPS = {
    "supported": "suspendido de las paralelas sin apoyo de pies",
    "keys": [_dip(3, -47, 26), _dip(5, -35, 29), _dip(7, -23, 32)],
    "props": _dipbars() + [{"t": "circle", "at": "hand", "r": 3.4, "c": "prop", "front": True}],   # puno cerrado sobre la barra
}

# ---------- 6. Aperturas inclinadas con mancuernas ----------
# VISTA LATERAL: persona recostada en banco inclinado (~30 deg sobre la horizontal), pies en el suelo. La mancuerna es un
# punto verde que recorre un ARCO por encima del cuerpo con el brazo casi recto (codo ~165 deg constante, nunca como
# un press): abajo a la altura del hombro/pecho (brazo casi horizontal hacia los pies) y arriba sobre el pecho (brazo
# vertical). El recuadro picture-in-picture "De frente" (FLY_FRONT, ver grips.py) muestra la apertura vista desde los pies.
_hf = (118, 176)
_tf = -60
_Sf = shoulder_of(_hf, _tf)
_lf = dict(root=_hf, torso=_tf, ft=(_hf[0] + 28, 212), ft_f=(_hf[0] + 34, 212), kb=1, kb_f=1)
_RF = 49.0   # alcance del brazo casi recto (codo ~165 deg)


def _fl(a):
    h = (_Sf[0] + _RF * math.sin(math.radians(a)), _Sf[1] + _RF * math.cos(math.radians(a)))
    return dict(_lf, hd=h, hd_f=h, eb=-1, eb_f=-1)


_FLY_ARC = [(_Sf[0] + _RF * math.sin(math.radians(a)), _Sf[1] + _RF * math.cos(math.radians(a))) for a in range(95, 181, 8)]

FLY = {
    "supported": "recostado en banco inclinado",
    "keys": [_fl(a) for a in (95, 116, 137, 158, 178)],
    "props": incline_bench(_hf, _tf) + [
        # estela del arco (puntitos tenues) y mancuerna = punto verde bien visible
    ] + [{"t": "circle", "at": q, "r": 1.4, "c": "floor", "front": False} for q in _FLY_ARC] + [
        {"t": "circle", "at": "hand", "r": 8.5, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 3.5, "c": "plate", "front": True},
    ],
}

# Spec frontal (desde los pies) usado SOLO como picture-in-picture de incline-dumbbell-fly (no es un ejercicio propio):
# brazos casi rectos (fa = ua + 10) de horizontales a los lados (ua~80) a casi verticales sobre el pecho (ua~184).
def _fly(u):
    return dict(hip_y=168, tsc=0.6, hsc=0.95, tw=20, legs=0.7, th_l=-27, th_r=27, sn_l=-12, sn_r=12, ua=u, fa=u + 10)


FLY_FRONT = {
    "view": "front",
    "supported": "recostado en banco inclinado",
    "keys": [_fly(u) for u in (80, 106, 132, 158, 184)],
    "props": [
        {"t": "rect", "x": 113, "y": 108, "w": 30, "h": 66, "c": "bench", "r": 6},      # respaldo inclinado (cabeza y espalda)
        {"t": "rect", "x": 112, "y": 170, "w": 32, "h": 9, "c": "bench", "r": 3},       # asiento
        {"t": "rect", "x": 124, "y": 178, "w": 8, "h": 32, "c": "bench"},               # columna del banco
        {"t": "rect", "x": 100, "y": 208, "w": 56, "h": 6, "c": "bench", "r": 2},       # base
        {"t": "circle", "at": "hand_l", "r": 7, "c": "prop", "front": True},
        {"t": "circle", "at": "hand_r", "r": 7, "c": "prop", "front": True},
        {"t": "circle", "at": "hand_l", "r": 2.5, "c": "plate", "front": True},
        {"t": "circle", "at": "hand_r", "r": 2.5, "c": "plate", "front": True},
    ],
}

# ---------- 7. Cruce de poleas a media altura (de pie, zancada, cables desde torres laterales) ----------
_hc = (116, 150)
_tc = 14
_Sc = shoulder_of(_hc, _tc)
_lc = dict(root=_hc, torso=_tc, ft=(136, 212), ft_f=(94, 212), kb=1, kb_f=1)
_PY = round(_Sc[1] + 6)


def _cx(dx, dy=6):
    h = rel(_Sc, dx, dy)
    return dict(_lc, hd=h, hd_f=(h[0] - 3, h[1] + 2), eb=-1, eb_f=-1)


CROSS = {
    "keys": [_cx(-14, 12), _cx(6, 8), _cx(26, 6), _cx(44)],
    "props": [
        {"t": "rect", "x": 26, "y": 40, "w": 10, "h": 174, "c": "bench"},
        {"t": "circle", "at": (36, _PY), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (38, _PY), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (38, _PY), "b": "hand", "w": 2, "c": "prop"},
        {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
    ],
}

# ---------- 8. Press plano con mancuernas (banco plano, pies en el suelo) ----------
_Sp = (104, 166)
_hp = root_from_shoulder(_Sp, -90)
_lp = dict(root=_hp, torso=-90, ft=(_hp[0] + 28, 212), ft_f=(_hp[0] + 34, 212), kb=1, kb_f=1)


def _fp(dx, dy):
    h = rel(_Sp, dx, dy)
    return dict(_lp, hd=h, hd_f=(h[0] - 1, h[1]), eb=-1, eb_f=-1)


FLAT_DB = {
    "supported": "tumbado en banco plano",
    "keys": [_fp(8, -18), _fp(6, -34), _fp(4, -49)],
    "props": flat_bench(62, 200) + [
        {"t": "dumbbell", "at": "hand_f"},
        {"t": "dumbbell", "at": "hand", "front": True},
    ],
}

# ---------- 9. Pullover con mancuerna (tumbado en banco, brazos casi rectos, arco por detrás de la cabeza) ----------
_Su = (104, 166)
_hu = root_from_shoulder(_Su, -90)
_lu = dict(root=_hu, torso=-90, ft=(_hu[0] + 28, 212), ft_f=(_hu[0] + 34, 212), kb=1, kb_f=1)


def _pull(ua, fa):
    return dict(_lu, uarm=ua, farm=fa, uarm_f=ua + 3, farm_f=fa + 3)


PULLOVER = {
    "supported": "tumbado en banco plano",
    "keys": [_pull(178, 190), _pull(218, 230), _pull(258, 268)],
    "props": flat_bench(58, 200) + [
        {"t": "circle", "at": "hand", "r": 8, "c": "plate", "front": True},    # mancuerna sujeta con ambas manos
    ],
}

SPECS = {
    "machine-chest-press": MACHINE_CHEST,
    "incline-smith-press": SMITH,
    "dumbbell-shoulder-press": DB_SHOULDER,
    "ez-bar-skull-crusher": SKULL,
    "parallel-bar-dips": DIPS,
    "incline-dumbbell-fly": FLY,
    "mid-cable-crossover": CROSS,
    "flat-dumbbell-press": FLAT_DB,
    "dumbbell-pullover": PULLOVER,
}
