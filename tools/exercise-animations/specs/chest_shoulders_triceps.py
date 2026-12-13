# Pecho, hombros y tríceps (10 ejercicios), reescritos con IK (pies/manos fijos) y proporciones humanas.
# Vista lateral mirando a la derecha, salvo pec-deck y elevaciones laterales (vista frontal).
import math

TORSO = 44


def tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def root_from_shoulder(S, torso):
    d = tdir(torso)
    return (S[0] - d[0] * TORSO, S[1] - d[1] * TORSO)


def shoulder_of(root, torso):
    d = tdir(torso)
    return (root[0] + d[0] * TORSO, root[1] + d[1] * TORSO)


def rel(S, dx, dy):
    return (S[0] + dx, S[1] + dy)


def pad(hip, torso_deg, s0=-12, s1=70, off=8, th=8):
    """Respaldo: cinta paralela al torso, por detrás (a la izquierda/abajo cuando se reclina)."""
    u = tdir(torso_deg)
    n = (-math.cos(math.radians(torso_deg)), -math.sin(math.radians(torso_deg)))
    if n[0] > 0:
        n = (-n[0], -n[1])
    pt = lambda s, o: (hip[0] + u[0] * s + n[0] * o, hip[1] + u[1] * s + n[1] * o)
    return [pt(s0, off), pt(s1, off), pt(s1, off + th), pt(s0, off + th)]


# ---------- 1. Press inclinado con mancuernas (banco a 45°, pies en el suelo) ----------
_hip = (124, 172)
_t = -45
_S = shoulder_of(_hip, _t)
_leg = dict(root=_hip, torso=_t, ft=(_hip[0] + 30, 212), ft_f=(_hip[0] + 36, 212), kb=1, kb_f=1)


def _inc(dx, dy, ddx=0):
    h = rel(_S, dx, dy)
    return dict(_leg, hd=h, hd_f=(h[0] - 3, h[1]), eb=-1, eb_f=-1)


def _dbell(a, front=False):
    """Mancuerna con el mango horizontal en la mano y un disco a cada lado (en vez del blob del motor)."""
    f = {"front": True} if front else {}
    return [
        {"t": "line", "a": (a, -9, 0), "b": (a, 9, 0), "w": 3, "c": "prop", **f},
        {"t": "poly", "pts": [(a, -12, -6), (a, -8, -6), (a, -8, 6), (a, -12, 6)], "c": "plate", **f},
        {"t": "poly", "pts": [(a, 8, -6), (a, 12, -6), (a, 12, 6), (a, 8, 6)], "c": "plate", **f},
    ]


INCLINE = {
    "keys": [_inc(22, 7), _inc(17, -22), _inc(8, -47)],
    "supported": "sentado en banco inclinado",
    "props": [
        {"t": "poly", "pts": pad(_hip, _t, -14, 78, 7, 9), "c": "bench"},
        {"t": "rect", "x": _hip[0] - 22, "y": _hip[1] + 8, "w": 44, "h": 8, "c": "bench", "r": 3},
        {"t": "rect", "x": _hip[0] - 4, "y": _hip[1] + 16, "w": 7, "h": 26, "c": "bench"},
        {"t": "line", "a": (_hip[0] - 4, _hip[1] + 40), "b": (_hip[0] - 24, 214), "w": 4, "c": "bench"},
        {"t": "line", "a": (_hip[0] + 6, _hip[1] + 40), "b": (_hip[0] + 28, 214), "w": 4, "c": "bench"},
        {"t": "line", "a": (_hip[0] - 24, 212), "b": (_hip[0] + 28, 212), "w": 4, "c": "bench"},
    ] + _dbell("hand_f") + _dbell("hand", front=True),
}

# ---------- 2. Press banca con barra (acostado, pies en el suelo, barra sobre el pecho) ----------
_Sb = (104, 166)
_hb = root_from_shoulder(_Sb, -90)
_lb = dict(root=_hb, torso=-90, ft=(_hb[0] + 28, 212), ft_f=(_hb[0] + 34, 212), kb=1, kb_f=1)


def _bp(dx, dy):
    h = rel(_Sb, dx, dy)
    return dict(_lb, hd=h, hd_f=h, eb=-1, eb_f=-1)


BENCH = {
    "keys": [_bp(12, -17), _bp(9, -33), _bp(5, -48)],
    "supported": "tumbado en banco",
    "props": [
        {"t": "rect", "x": 62, "y": 176, "w": 96, "h": 9, "c": "bench", "r": 3},      # banco corto: los muslos quedan fuera
        {"t": "rect", "x": 72, "y": 185, "w": 6, "h": 29, "c": "bench"},
        {"t": "rect", "x": 146, "y": 185, "w": 6, "h": 29, "c": "bench"},
        {"t": "rect", "x": 56, "y": 100, "w": 6, "h": 114, "c": "bench"},     # soporte de la barra
        {"t": "rect", "x": 56, "y": 112, "w": 20, "h": 4, "c": "bench"},
        {"t": "circle", "at": "hand", "r": 14, "c": "plate", "fill": False, "front": True},
        {"t": "circle", "at": "hand", "r": 3, "c": "plate", "front": True},
    ],
}

# ---------- 3. Cruce de poleas de abajo arriba (zancada, torso inclinado) ----------
_hc = (112, 150)
_tc = 20
_Sc = shoulder_of(_hc, _tc)
_lc = dict(root=_hc, torso=_tc, ft=(134, 212), ft_f=(92, 212), kb=1, kb_f=1)


def _cx(u, off_f=6):
    """Brazos casi rectos (flexión de codo ~12° constante), arco sagital desde la cadera hasta delante de la barbilla."""
    return dict(_lc, uarm=u, farm=u + 12, uarm_f=u + off_f, farm_f=u + off_f + 12)


CROSSOVER = {
    "keys": [_cx(8), _cx(40), _cx(72), _cx(100, 2)],   # arco del brazo casi recto: cadera -> pecho -> barbilla
    "props": [
        {"t": "rect", "x": 30, "y": 40, "w": 10, "h": 174, "c": "bench"},
        {"t": "circle", "at": (35, 192), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (35, 192), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (35, 192), "b": "hand", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
    ],
}

# ---------- 4. Pec deck (vista frontal): antebrazos verticales sobre las almohadillas ----------
_pd = dict(view="front")
PECDECK = {
    "view": "front",
    "supported": "sentado en máquina",
    "keys": [
        dict(hip_y=176, legs=0.55, th=10, sn=4, ua=90, fa=180),
        dict(hip_y=176, legs=0.55, th=10, sn=4, ua=84, fa=200),
        dict(hip_y=176, legs=0.55, th=10, sn=4, ua=76, fa=232),
    ],
    "props": [
        {"t": "rect", "x": 108, "y": 188, "w": 40, "h": 8, "c": "bench", "r": 3},      # asiento
        {"t": "rect", "x": 118, "y": 196, "w": 20, "h": 18, "c": "bench"},
        {"t": "rect", "x": 112, "y": 104, "w": 32, "h": 80, "c": "bench", "r": 5},     # respaldo
        {"t": "line", "a": "elbow_r", "b": "hand_r", "w": 5, "c": "prop", "ok": "almohadilla del antebrazo", "front": True},
        {"t": "line", "a": "elbow_l", "b": "hand_l", "w": 5, "c": "prop", "ok": "almohadilla del antebrazo", "front": True},
    ],
}

# ---------- 5. Elevaciones laterales con mancuernas (frontal) ----------
LATERAL = {
    "view": "front",
    "keys": [
        dict(hip_y=146, th=3, sn=3, ua=5, fa=3),
        dict(hip_y=146, th=3, sn=3, ua=45, fa=41, shr=1),
        dict(hip_y=146, th=3, sn=3, ua=86, fa=78, shr=2),
    ],
    "props": [{"t": "dumbbell", "at": "hand_r", "front": True}, {"t": "dumbbell", "at": "hand_l", "front": True}],
}

# ---------- 6. Elevación lateral en polea (frontal, brazo derecho; mano izquierda en la columna) ----------
_cl = dict(hip_y=146, th=3, sn=3, ua_l=29, fa_l=83, lean=-3)
CABLELAT = {
    "view": "front",
    "keys": [
        dict(_cl, ua_r=-14, fa_r=-16),
        dict(_cl, ua_r=34, fa_r=30, shr=1),
        dict(_cl, ua_r=84, fa_r=76, shr=2),
    ],
    "props": [
        {"t": "rect", "x": 62, "y": 60, "w": 10, "h": 154, "c": "bench"},
        {"t": "circle", "at": (67, 196), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (67, 196), "b": "hand_r", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand_r", "r": 4, "c": "prop", "front": True},
    ],
}

# ---------- 7. Press de hombros en máquina (sentado con respaldo) ----------
_hm = (116, 180)
_tm = -4
_Sm = shoulder_of(_hm, _tm)
_lm = dict(root=_hm, torso=_tm, ft=(_hm[0] + 34, 212), ft_f=(_hm[0] + 38, 212), kb=1, kb_f=1)


def _ms(dx, dy):
    h = rel(_Sm, dx, dy)
    return dict(_lm, hd=h, hd_f=(h[0] - 2, h[1]), eb=-1, eb_f=-1)


MSP = {
    "keys": [_ms(22, -20), _ms(18, -34), _ms(12, -47)],
    "supported": "sentado en máquina",
    "props": [
        {"t": "rect", "x": 86, "y": 20, "w": 8, "h": 194, "c": "bench"},               # columna/guía
        {"t": "rect", "x": 96, "y": 106, "w": 12, "h": 78, "c": "bench", "r": 4},      # respaldo ancho
        {"t": "circle", "at": (90, 112), "r": 5, "c": "plate"},                        # pivote de la palanca
        {"t": "line", "a": (90, 112), "b": "hand_f", "w": 4, "c": "bench"},            # palanca (brazo lejano)
        {"t": "line", "a": (90, 112), "b": "hand", "w": 5, "c": "bench"},              # palanca hasta el asa
        {"t": "rect", "x": 102, "y": 188, "w": 56, "h": 8, "c": "bench", "r": 3},      # asiento
        {"t": "rect", "x": 118, "y": 196, "w": 10, "h": 18, "c": "bench"},
        {"t": "line", "a": ("hand", -8, 0), "b": ("hand", 8, 0), "w": 4, "c": "prop", "front": True},   # asa horizontal
    ],
}

# ---------- 8. Extensión de tríceps en polea alta (de pie, codos pegados) ----------
_hp = (112, 150)
_lp = dict(root=_hp, torso=10, ft=(128, 212), ft_f=(104, 212), kb=1, kb_f=1, uarm=4, uarm_f=-2)
PUSHDOWN = {
    "keys": [
        dict(_lp, farm=105, farm_f=100),
        dict(_lp, farm=55, farm_f=50),
        dict(_lp, farm=5, farm_f=2),
    ],
    "supported": "de pie junto a la polea",
    "props": [
        {"t": "rect", "x": 196, "y": 24, "w": 10, "h": 190, "c": "bench"},
        {"t": "circle", "at": (190, 36), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (190, 42), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (190, 42), "b": "hand", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
    ],
}

# ---------- 9. Extensión de tríceps sobre la cabeza en polea (de espaldas a la polea) ----------
_ho = (118, 152)
_lo = dict(root=_ho, torso=24, ft=(140, 212), ft_f=(98, 212), kb=1, kb_f=1, uarm=170, uarm_f=172)
OVERHEAD = {   # polea baja detras, torso inclinado, codos arriba junto a la cabeza (Maeo 2022; ACE)
    "keys": [
        dict(_lo, farm=-40, farm_f=-36),
        dict(_lo, farm=-105, farm_f=-100),
        dict(_lo, farm=-188, farm_f=-186),
    ],
    "props": [
        {"t": "rect", "x": 30, "y": 110, "w": 10, "h": 104, "c": "bench"},
        {"t": "circle", "at": (45, 196), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (45, 196), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (45, 196), "b": "hand", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
    ],
}

# ---------- 10. Fondos asistidos en maquina (misma estructura que assisted-pull-up-machine) ----------
_H = (142, 130)           # manos fijas en las asas de fondos


_DT = 6                   # torso casi vertical y CONSTANTE (triceps); el cuerpo solo sube y baja
_DSX = _H[0] - 18         # x constante del hombro: movimiento vertical por gravedad


def _dip(sy):
    S = (_DSX, sy)
    r = root_from_shoulder(S, _DT)
    return dict(root=r, torso=_DT, hd=_H, hd_f=(_H[0] - 2, _H[1]), eb=-1, eb_f=-1,
                thigh=4, shin=-82, foot=-90, thigh_f=8, shin_f=-78, foot_f=-90)


DIP = {
    "keys": [_dip(_H[1] - 46), _dip(_H[1] - 33), _dip(_H[1] - 20)],   # arriba (brazos extendidos) -> abajo (~115 deg de flexion)
    "supported": "sostenido de las asas con las rodillas sobre la plataforma asistida",
    "props": [
        {"t": "rect", "x": 166, "y": 100, "w": 10, "h": 114, "c": "bench"},            # columna
        {"t": "rect", "x": _H[0] - 12, "y": _H[1] - 3, "w": 38, "h": 6, "c": "prop"},   # asas de fondos desde la columna
        # plataforma de rodillas, unida a la columna, sube y baja con el cuerpo
        {"t": "poly", "pts": [("knee", -12, 6), ("knee", 34, 6), ("knee", 34, 13), ("knee", -12, 13)], "c": "bench"},
    ],
}

SPECS = {
    "incline-dumbbell-press": INCLINE,
    "barbell-bench-press": BENCH,
    "cable-crossover-low-to-high": CROSSOVER,
    "pec-deck-fly": PECDECK,
    "dumbbell-lateral-raise": LATERAL,
    "cable-lateral-raise": CABLELAT,
    "machine-shoulder-press": MSP,
    "cable-triceps-pushdown": PUSHDOWN,
    "overhead-cable-triceps-extension": OVERHEAD,
    "assisted-dip-machine": DIP,
}
