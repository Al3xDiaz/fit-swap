# Piernas / core: 11 ejercicios. Las poses se calculan con una IK de 2 huesos local (solo para acertar ángulos).
import math

T, S_, U, F_ = 34, 32, 26, 24          # muslo, pierna, brazo, antebrazo (igual que engine.L)
TORSO = 44


def _ang(dx, dy):
    return math.degrees(math.atan2(dx, dy))


def ik(p0, p1, l1, l2, pick):
    """Devuelve (a1, a2) absolutos (convención del motor). pick(knee)->valor: se elige el mayor."""
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    d = min(math.hypot(dx, dy), l1 + l2 - 0.05)
    base = math.atan2(dx, dy)
    al = math.acos((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d))
    best = None
    for s in (1, -1):
        a1 = base + s * al
        k = (p0[0] + l1 * math.sin(a1), p0[1] + l1 * math.cos(a1))
        if best is None or pick(k) > pick(best[1]):
            best = (a1, k)
    a1, k = best
    return math.degrees(a1), _ang(p1[0] - k[0], p1[1] - k[1])


fwd = lambda k: k[0]        # rodilla hacia delante (derecha)
down = lambda k: k[1]       # codo/rodilla hacia abajo
up = lambda k: -k[1]


def leg(hip, ankle, pick=fwd, far=False):
    a, b = ik(hip, ankle, T, S_, pick)
    return {"thigh_f": a, "shin_f": b} if far else {"thigh": a, "shin": b}


def arm(sh, hand, pick=down):
    a, b = ik(sh, hand, U, F_, pick)
    return {"uarm": a, "farm": b}


def tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def torso_angle(hip, sh):
    return math.degrees(math.atan2(sh[0] - hip[0], -(sh[1] - hip[1])))


def arrow(x, y, dirn, n=14, c="prop"):
    """Flecha vertical simple (dirn = 'up'|'down') con su punta."""
    s = -1 if dirn == "up" else 1
    tip = y + s * n
    return [
        {"t": "line", "a": (x, y), "b": (x, tip - s * 3), "w": 3, "c": c},
        {"t": "poly", "pts": [(x - 5, tip - s * 6), (x + 5, tip - s * 6), (x, tip + s * 1)], "c": c},
    ]


# ---------------------------------------------------------------- HACK SQUAT
# Respaldo inclinado 30° (cuerpo reclinado), plataforma de pies inclinada 40°.
inc = math.radians(30)
u_up = (-math.sin(inc), -math.cos(inc))           # sube por el respaldo (izq-arriba)
hk_ankle = (150, 206)
hk_top = (120, 152)
hk_bot = (hk_top[0] - 27 * u_up[0], hk_top[1] - 27 * u_up[1])   # baja por el respaldo
hk_foot = 130


def hk_pose(hip, hand_off=(8, 6)):
    sh = (hip[0] + TORSO * u_up[0], hip[1] + TORSO * u_up[1])
    p = dict(root=hip, torso=-30, head=8, foot=hk_foot, **leg(hip, hk_ankle))
    p.update(arm(sh, (hip[0] + 14, hip[1] - 4), pick=down))
    return p


def hk_props():
    perp = (-math.cos(inc), math.sin(inc))        # detrás/abajo del respaldo
    def pt(base, k, o): return (base[0] + k * u_up[0] + o * perp[0], base[1] + k * u_up[1] + o * perp[1])
    a_top, a_bot = 64, -34
    back = [pt(hk_top, a_top, 6), pt(hk_top, a_bot, 6), pt(hk_top, a_bot, 15), pt(hk_top, a_top, 15)]
    inc2 = math.radians(40)
    d = (math.cos(inc2), -math.sin(inc2))
    n = (-math.sin(inc2), -math.cos(inc2))
    s0 = (hk_ankle[0] - 5 * n[0], hk_ankle[1] - 5 * n[1])
    pl = [(s0[0] - 22 * d[0], s0[1] - 22 * d[1]), (s0[0] + 40 * d[0], s0[1] + 40 * d[1])]
    plate = [pl[0], pl[1], (pl[1][0] - 7 * n[0], pl[1][1] - 7 * n[1]), (pl[0][0] - 7 * n[0], pl[0][1] - 7 * n[1])]
    plate_pt = (108, 200)
    return [
        {"t": "poly", "pts": plate, "c": "bench"},
        {"t": "poly", "pts": back, "c": "bench"},
        {"t": "line", "a": pt(hk_top, a_bot + 6, 18), "b": (pt(hk_top, a_bot + 6, 18)[0] - 25, 214), "w": 4, "c": "bench"},
        {"t": "circle", "at": plate_pt, "r": 13, "c": "plate", "front": False},
        {"t": "circle", "at": plate_pt, "r": 4, "c": "bench"},
    ]


# ---------------------------------------------------------------- LEG EXTENSION
def le(shin):
    return dict(root=(96, 168), torso=-6, head=0, thigh=90, shin=shin, uarm=20, farm=95)


# ---------------------------------------------------------------- ROMANIAN DEADLIFT
rd_ank = (114, 208)
rd_top_hip = (114, 142)
rd_bot_hip = (92, 150)


def rd_pose(hip, torso, ua):
    return dict(root=hip, torso=torso, head=-8 if torso > 30 else 0, uarm=ua, farm=ua, foot=90, **leg(hip, rd_ank, fwd))


# ---------------------------------------------------------------- SEATED LEG CURL
def lc(shin):
    return dict(root=(92, 166), torso=-8, thigh=88, shin=shin, uarm=10, farm=75)


# ---------------------------------------------------------------- SMITH BULGARIAN SPLIT SQUAT
bg_front, bg_rear = (150, 208), (62, 160)


def bg_pose(hy):
    hip = (116, hy)
    p = dict(root=hip, torso=4, head=0, uarm=-30, farm=170, foot=90)
    p.update(leg(hip, bg_front, fwd))
    p.update(leg(hip, bg_rear, down, far=True))
    return p


# ---------------------------------------------------------------- CALF RAISES
toe_st = (150, 197)           # punta del pie fija sobre el bloque
def ankle_for(foot):
    r = math.radians(foot)
    return (toe_st[0] - 9 * math.sin(r), toe_st[1] - 9 * math.cos(r))


def sc_pose(foot):
    ank = ankle_for(foot)
    hip = (ank[0], ank[1] - (T + S_))
    sh = (hip[0], hip[1] - TORSO)
    p = dict(root=hip, torso=0, foot=foot, thigh=0, shin=0, thigh_f=0, shin_f=0)
    p.update(arm(sh, (sh[0] + 6, sh[1] - 4), pick=down))
    return p


def sit_pose(foot):
    ank = ankle_for(foot)
    knee = (ank[0], ank[1] - S_)
    hip = (knee[0] - T, knee[1])
    return dict(root=hip, torso=0, foot=foot, thigh=90, shin=0, thigh_f=90, shin_f=0, uarm=25, farm=95)


# ---------------------------------------------------------------- HIP THRUST
ht_S = (68, 172)
ht_ank = (146, 208)


def ht_pose(t):
    d = tdir(t)
    hip = (ht_S[0] - TORSO * d[0], ht_S[1] - TORSO * d[1])
    p = dict(root=hip, torso=t, head=-5, foot=90, **leg(hip, ht_ank, up if False else fwd))
    p.update(arm(ht_S, (hip[0] - 2, hip[1] - 9), pick=down))
    return p


# ---------------------------------------------------------------- MACHINE CRUNCH
def cr(t, head):
    hip = (100, 170)
    d = tdir(t)
    sh = (hip[0] + TORSO * d[0], hip[1] + TORSO * d[1])
    p = dict(root=hip, torso=t, head=head, thigh=82, shin=2, thigh_f=82, shin_f=2)
    p.update(arm(sh, (sh[0] + 9, sh[1] + 12), pick=down))
    return p


# ---------------------------------------------------------------- ABDUCTOR / ADDUCTOR (aprox., vista lateral)
def ab(far_thigh, far_shin):
    return dict(root=(100, 168), torso=-6, thigh=88, shin=4, thigh_f=far_thigh, shin_f=far_shin, uarm=15, farm=90)


machine_sit = [
    {"t": "rect", "x": 72, "y": 176, "w": 62, "h": 9, "c": "bench"},
    {"t": "rect", "x": 100, "y": 185, "w": 8, "h": 29, "c": "bench"},
    {"t": "rect", "x": 74, "y": 112, "w": 10, "h": 66, "c": "bench", "r": 4},
]

SPECS = {
    "hack-squat": {
        "keys": [hk_pose(hk_top), hk_pose(hk_bot)],
        "props": hk_props(),
    },
    "leg-extension": {
        "keys": [le(5), le(88)],
        "props": [
            {"t": "rect", "x": 66, "y": 176, "w": 78, "h": 9, "c": "bench"},
            {"t": "rect", "x": 100, "y": 185, "w": 8, "h": 29, "c": "bench"},
            {"t": "rect", "x": 74, "y": 108, "w": 11, "h": 70, "c": "bench", "r": 4},
            {"t": "line", "a": (140, 188), "b": ("foot", -4, -2), "w": 4, "c": "prop"},
            {"t": "circle", "at": ("foot", -4, -2), "r": 6, "c": "prop", "front": True},
            {"t": "circle", "at": (140, 188), "r": 5, "c": "bench"},
            {"t": "rect", "x": 130, "y": 190, "w": 22, "h": 24, "c": "bench"},
        ],
    },
    "romanian-deadlift": {
        "keys": [rd_pose(rd_top_hip, 0, 4), rd_pose(rd_bot_hip, 62, -8)],
        "props": [{"t": "circle", "at": "hand", "r": 16, "c": "plate", "front": True},
                  {"t": "circle", "at": "hand", "r": 4, "c": "bench", "front": True}],
    },
    "seated-leg-curl": {
        "keys": [lc(86), lc(-2)],
        "props": [
            {"t": "rect", "x": 56, "y": 176, "w": 76, "h": 9, "c": "bench"},
            {"t": "rect", "x": 96, "y": 185, "w": 8, "h": 29, "c": "bench"},
            {"t": "rect", "x": 66, "y": 108, "w": 11, "h": 70, "c": "bench", "r": 4},
            {"t": "rect", "x": 108, "y": 146, "w": 34, "h": 8, "c": "prop", "front": True},
            {"t": "line", "a": ("knee", 0, -12), "b": (154, 150), "w": 3, "c": "bench"},
            {"t": "circle", "at": ("foot", 2, -8), "r": 6, "c": "prop", "front": True},
            {"t": "line", "a": ("foot", 2, -8), "b": (150, 190), "w": 3, "c": "bench"},
            {"t": "circle", "at": (150, 190), "r": 5, "c": "bench"},
        ],
    },
    "smith-bulgarian-split-squat": {
        "keys": [bg_pose(152), bg_pose(178)],
        "props": [
            {"t": "rect", "x": 40, "y": 168, "w": 36, "h": 9, "c": "bench"},
            {"t": "rect", "x": 46, "y": 177, "w": 6, "h": 37, "c": "bench"},
            {"t": "rect", "x": 66, "y": 177, "w": 6, "h": 37, "c": "bench"},
            {"t": "rect", "x": 119, "y": 30, "w": 5, "h": 184, "c": "bench"},
            {"t": "circle", "at": ("shoulder", 0, -3), "r": 8, "c": "plate", "front": True},
            {"t": "circle", "at": ("shoulder", 0, -3), "r": 3, "c": "bench", "front": True},
        ],
    },
    "standing-calf-raise": {
        "keys": [sc_pose(135), sc_pose(22)],
        "props": [
            {"t": "rect", "x": 108, "y": 197, "w": 52, "h": 17, "c": "bench"},
            {"t": "rect", "x": 62, "y": 28, "w": 9, "h": 186, "c": "bench"},
            {"t": "line", "a": (66, 56), "b": ("shoulder", -3, -3), "w": 5, "c": "bench"},
            {"t": "circle", "at": ("shoulder", -3, -3), "r": 8, "c": "prop", "front": True},
        ],
    },
    "seated-calf-raise": {
        "keys": [sit_pose(135), sit_pose(22)],
        "props": [
            {"t": "rect", "x": 108, "y": 197, "w": 52, "h": 17, "c": "bench"},
            {"t": "rect", "x": 66, "y": 164, "w": 62, "h": 9, "c": "bench"},
            {"t": "rect", "x": 92, "y": 173, "w": 8, "h": 41, "c": "bench"},
            {"t": "rect", "x": 66, "y": 90, "w": 10, "h": 76, "c": "bench", "r": 4},
            {"t": "line", "a": (190, 130), "b": ("knee", -2, -12), "w": 4, "c": "bench"},
            {"t": "circle", "at": ("knee", -2, -12), "r": 8, "c": "prop", "front": True},
            {"t": "rect", "x": 184, "y": 120, "w": 12, "h": 94, "c": "bench"},
        ],
    },
    "hip-thrust-machine": {
        "keys": [ht_pose(-52), ht_pose(-86)],
        "props": [
            {"t": "rect", "x": 44, "y": 180, "w": 44, "h": 34, "c": "bench", "r": 4},
            {"t": "line", "a": ("hip", 0, -7), "b": (200, 120), "w": 4, "c": "bench"},
            {"t": "circle", "at": (200, 120), "r": 5, "c": "bench"},
            {"t": "rect", "x": 194, "y": 128, "w": 12, "h": 86, "c": "bench"},
            {"t": "circle", "at": ("hip", 0, -7), "r": 8, "c": "prop", "front": True},
        ],
    },
    "machine-crunch": {
        "keys": [cr(-4, 0), cr(52, 20)],
        "props": [
            {"t": "rect", "x": 66, "y": 178, "w": 70, "h": 9, "c": "bench"},
            {"t": "rect", "x": 96, "y": 187, "w": 8, "h": 27, "c": "bench"},
            {"t": "rect", "x": 66, "y": 116, "w": 10, "h": 64, "c": "bench", "r": 4},
            {"t": "line", "a": ("shoulder", 9, 12), "b": (150, 140), "w": 4, "c": "bench"},
            {"t": "circle", "at": (150, 140), "r": 5, "c": "bench"},
            {"t": "circle", "at": ("shoulder", 9, 12), "r": 9, "c": "prop", "front": True},
            {"t": "circle", "at": ("foot", 4, -6), "r": 6, "c": "prop", "front": True},
            {"t": "rect", "x": 134, "y": 186, "w": 22, "h": 28, "c": "bench"},
        ],
    },
    # APROXIMADO: movimiento frontal. Se muestra la pierna lejana separándose (sube) de la cercana + flecha.
    "hip-abductor-machine": {
        "keys": [ab(88, 4), ab(116, 50)],
        "props": machine_sit + [
            {"t": "circle", "at": ("knee", 2, -5), "r": 6, "c": "prop", "front": True},
            {"t": "circle", "at": ("knee_f", 2, -5), "r": 6, "c": "prop"},
        ] + arrow(160, 138, "up"),
    },
    # APROXIMADO: inverso (juntar). Empieza abierto, termina cerrado, flecha hacia abajo.
    "hip-adductor-machine": {
        "keys": [ab(116, 50), ab(88, 4)],
        "props": machine_sit + [
            {"t": "circle", "at": ("knee", 2, -5), "r": 6, "c": "prop", "front": True},
            {"t": "circle", "at": ("knee_f", 2, -5), "r": 6, "c": "prop"},
        ] + arrow(160, 128, "down"),
    },
}
