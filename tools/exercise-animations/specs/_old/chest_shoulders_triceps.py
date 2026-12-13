# Pecho, hombros y tríceps (10 ejercicios). Figura lateral mirando a la derecha.
import math

FLOOR = 214
LEN = dict(torso=44, uarm=26, farm=24, thigh=34, shin=32)


def _d(a):
    r = math.radians(a)
    return (math.sin(r), math.cos(r))


def stand_y(thigh, shin, ankle=212):
    """y de la cadera para que el tobillo quede a `ankle`."""
    return ankle - LEN["thigh"] * _d(thigh)[1] - LEN["shin"] * _d(shin)[1]


def hand_off(p):
    """Desfase hombro->mano (cercana) de una pose, para anclar la mano."""
    t = math.radians(p.get("torso", 0))
    sh = (LEN["torso"] * math.sin(t), -LEN["torso"] * math.cos(t))
    u = _d(p["uarm"]); f = _d(p["farm"])
    return (sh[0] + u[0] * LEN["uarm"] + f[0] * LEN["farm"],
            sh[1] + u[1] * LEN["uarm"] + f[1] * LEN["farm"])  # cadera->mano


def anchor_hand(p, target):
    o = hand_off(p)
    return dict(p, root=(target[0] - o[0], target[1] - o[1]))


def back_pad(hip, torso_deg, t0=-10, t1=80, off=6, th=8):
    t = math.radians(torso_deg)
    u = (math.sin(t), -math.cos(t))
    n = (-u[1] * -1, u[0] * -1)  # perpendicular
    # n debe apuntar "detrás" (izquierda/abajo cuando se reclina)
    n = (-math.cos(t), -math.sin(t))
    if n[0] > 0:
        n = (-n[0], -n[1])
    def pt(s, o):
        return (hip[0] + u[0] * s + n[0] * o, hip[1] + u[1] * s + n[1] * o)
    return [pt(t0, off), pt(t1, off), pt(t1, off + th), pt(t0, off + th)]


# ---------- 1. Press inclinado con mancuernas ----------
_hip = (122, 176)
_inc = -45
_th, _sn = 82, 4
_pad = back_pad(_hip, _inc, t0=-14, t1=84)
INCLINE = {
    "keys": [
        dict(root=_hip, torso=_inc, thigh=_th, shin=_sn, uarm=65, farm=175),
        dict(root=_hip, torso=_inc, thigh=_th, shin=_sn, uarm=158, farm=162),
    ],
    "props": [
        {"t": "poly", "pts": _pad, "c": "bench"},
        {"t": "rect", "x": 100, "y": 185, "w": 56, "h": 8, "c": "bench"},
        {"t": "rect", "x": 118, "y": 193, "w": 7, "h": 21, "c": "bench"},
        {"t": "line", "a": (112, 190), "b": (80, 214), "w": 4, "c": "bench"},
        {"t": "dumbbell", "at": "hand_f"},
        {"t": "dumbbell", "at": "hand", "front": True},
    ],
}

# ---------- 2. Press banca con barra ----------
BENCH = {
    "keys": [
        dict(root=(150, 168), torso=-90, thigh=60, shin=-5, uarm=100, farm=180),
        dict(root=(150, 168), torso=-90, thigh=60, shin=-5, uarm=180, farm=180),
    ],
    "props": [
        {"t": "rect", "x": 70, "y": 176, "w": 120, "h": 10, "c": "bench"},
        {"t": "rect", "x": 80, "y": 186, "w": 6, "h": 28, "c": "bench"},
        {"t": "rect", "x": 175, "y": 186, "w": 6, "h": 28, "c": "bench"},
        {"t": "rect", "x": 88, "y": 120, "w": 5, "h": 56, "c": "bench"},
        {"t": "circle", "at": "hand", "r": 14, "c": "plate", "front": True},
    ],
}

# ---------- 3. Cruce de poleas de abajo arriba ----------
_p0 = dict(torso=12, thigh=14, shin=-6, thigh_f=-14, shin_f=-16)
_y = stand_y(14, -6)
CROSSOVER = {
    "keys": [
        dict(_p0, root=(125, _y), uarm=-28, farm=-22, uarm_f=-34, farm_f=-28),
        dict(_p0, root=(125, _y), uarm=112, farm=118, uarm_f=106, farm_f=112),
    ],
    "props": [
        {"t": "rect", "x": 40, "y": 40, "w": 9, "h": 174, "c": "bench"},
        {"t": "circle", "at": (44, 190), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (44, 190), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (44, 190), "b": "hand", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},
    ],
}

# ---------- 4. Aperturas en máquina (pec deck) ----------
_sy = 180
PECDECK = {
    "keys": [
        dict(root=(120, _sy), torso=0, thigh=88, shin=2, uarm=-80, farm=78, uarm_f=-80, farm_f=78),
        dict(root=(120, _sy), torso=0, thigh=88, shin=2, uarm=90, farm=90, uarm_f=90, farm_f=90),
    ],
    "props": [
        {"t": "rect", "x": 104, "y": 112, "w": 8, "h": 74, "c": "bench"},   # respaldo
        {"t": "rect", "x": 104, "y": 188, "w": 54, "h": 8, "c": "bench"},   # asiento
        {"t": "rect", "x": 116, "y": 196, "w": 10, "h": 18, "c": "bench"},
        {"t": "rect", "x": 88, "y": 100, "w": 8, "h": 114, "c": "bench"},   # columna
        {"t": "line", "a": (92, 120), "b": "hand", "w": 4, "c": "bench"},
        {"t": "circle", "at": "hand", "r": 5, "c": "prop", "front": True},
    ],
}

# ---------- 5. Elevaciones laterales con mancuernas ----------
_y5 = stand_y(3, -2)
LATERAL = {
    "keys": [
        dict(root=(120, _y5), torso=4, thigh=3, shin=-2, uarm=3, farm=8),
        dict(root=(120, _y5), torso=4, thigh=3, shin=-2, uarm=82, farm=76),
    ],
    "props": [
        {"t": "dumbbell", "at": "hand_f"},
        {"t": "dumbbell", "at": "hand", "front": True},
    ],
}

# ---------- 6. Elevaciones laterales en polea ----------
CABLELAT = {
    "keys": [
        dict(root=(125, _y5), torso=4, thigh=3, shin=-2, uarm=3, farm=8),
        dict(root=(125, _y5), torso=4, thigh=3, shin=-2, uarm=82, farm=76),
    ],
    "props": [
        {"t": "rect", "x": 62, "y": 50, "w": 9, "h": 164, "c": "bench"},
        {"t": "circle", "at": (66, 198), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (66, 198), "b": "hand_f", "w": 2, "c": "prop"},
        {"t": "line", "a": (66, 198), "b": "hand", "w": 2, "c": "prop", "front": True},
        {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},
    ],
}

# ---------- 7. Press de hombros en máquina ----------
MSP = {
    "keys": [
        dict(root=(122, _sy), torso=0, thigh=88, shin=2, uarm=28, farm=175),
        dict(root=(122, _sy), torso=0, thigh=88, shin=2, uarm=172, farm=176),
    ],
    "props": [
        {"t": "rect", "x": 106, "y": 112, "w": 8, "h": 74, "c": "bench"},
        {"t": "rect", "x": 106, "y": 188, "w": 54, "h": 8, "c": "bench"},
        {"t": "rect", "x": 118, "y": 196, "w": 10, "h": 18, "c": "bench"},
        {"t": "rect", "x": 94, "y": 30, "w": 8, "h": 184, "c": "bench"},
        {"t": "line", "a": ("hand", -30, 0), "b": "hand", "w": 5, "c": "bench"},
        {"t": "circle", "at": "hand", "r": 5, "c": "prop", "front": True},
    ],
}

# ---------- 8. Extensión de tríceps en polea (jalón) ----------
_y8 = stand_y(4, -2)
PUSHDOWN = {
    "keys": [
        dict(root=(110, _y8), torso=10, thigh=4, shin=-2, uarm=4, farm=104),
        dict(root=(110, _y8), torso=10, thigh=4, shin=-2, uarm=2, farm=4),
    ],
    "props": [
        {"t": "rect", "x": 200, "y": 30, "w": 10, "h": 184, "c": "bench"},
        {"t": "circle", "at": (196, 40), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (196, 46), "b": "hand", "w": 2, "c": "prop"},
        {"t": "circle", "at": "hand", "r": 5, "c": "prop", "front": True},
    ],
}

# ---------- 9. Extensión de tríceps sobre la cabeza en polea ----------
_y9 = stand_y(25, -10)
OVERHEAD = {
    "keys": [
        dict(root=(125, _y9), torso=18, thigh=25, shin=-10, thigh_f=-15, shin_f=-15, uarm=172, farm=-28),
        dict(root=(125, _y9), torso=18, thigh=25, shin=-10, thigh_f=-15, shin_f=-15, uarm=172, farm=172),
    ],
    "props": [
        {"t": "rect", "x": 40, "y": 30, "w": 10, "h": 184, "c": "bench"},
        {"t": "circle", "at": (52, 50), "r": 6, "c": "plate", "fill": False},
        {"t": "line", "a": (52, 56), "b": "hand", "w": 2, "c": "prop"},
        {"t": "circle", "at": "hand", "r": 5, "c": "prop", "front": True},
    ],
}

# ---------- 10. Fondos asistidos en máquina ----------
_HX, _HY = 128, 118
_dp = dict(thigh=8, shin=-72)
_dip_top = anchor_hand(dict(_dp, torso=2, uarm=4, farm=4), (_HX, _HY))
_dip_bot = anchor_hand(dict(_dp, torso=26, uarm=-68, farm=10), (_HX, _HY))
DIP = {
    "keys": [_dip_top, _dip_bot],
    "props": [
        {"t": "rect", "x": 140, "y": 110, "w": 8, "h": 104, "c": "bench"},        # columna
        {"t": "rect", "x": _HX - 16, "y": _HY + 3, "w": 30, "h": 5, "c": "prop"},   # asa (barra)
        {"t": "rect", "x": 134, "y": _HY + 3, "w": 14, "h": 5, "c": "bench"},
        {"t": "poly", "pts": [("knee", -12, 4), ("knee", 12, 4), ("knee", 12, 11), ("knee", -12, 11)], "c": "prop"},
        {"t": "poly", "pts": [("knee", -5, 11), ("knee", 5, 11), (112, 214), (100, 214)], "c": "bench"},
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
