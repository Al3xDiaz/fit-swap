# Piernas / core (lote 2): 11 ejercicios con IK del motor (ft/hd/kb/eb). Vista lateral mirando a la derecha.
import math
import engine as E

TORSO = 44


def tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def sh_of(hip, t):
    d = tdir(t)
    return (hip[0] + TORSO * d[0], hip[1] + TORSO * d[1])


def on_torso(hip, t, along, out):
    d = tdir(t)
    n = (math.cos(math.radians(t)), math.sin(math.radians(t)))
    return (hip[0] + along * d[0] + out * n[0], hip[1] + along * d[1] + out * n[1])


# ---------------------------------------------------------------- DUMBBELL BULGARIAN SPLIT SQUAT
# Misma lógica que la búlgara en Smith (validada), sin barra: pie trasero de empeine en el banco, pie delantero fijo,
# la cadera baja casi en vertical (rodilla delantera ~90°), torso ligeramente inclinado y una mancuerna colgando
# a cada lado (agarre neutro: el mango queda de punta, se ve la cabeza hexagonal).
DB_FRONT, DB_REAR = (152, 212), (82, 178)
DB_X, DB_T = 124, 10


def dbg_pose(hy):
    hip = (DB_X, hy)
    sh = sh_of(hip, DB_T)
    hand = (sh[0] + 9, sh[1] + 46)          # brazo colgando casi vertical
    return dict(root=hip, torso=DB_T, head=-4, ft=DB_FRONT, kb=1, ft_f=DB_REAR, kb_f=1, foot=90, foot_f=-90,
                hd=hand, hd_f=(hand[0] - 3, hand[1] + 1), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- LEG PRESS 45
# Asiento reclinado fijo; la plataforma (con los pies) se desliza por el raíl a 45°. La cadera no se mueve.
LP_HIP, LP_T = (84, 176), -40


def lp(ft):
    hand = (LP_HIP[0] + 12, LP_HIP[1] - 10)
    return dict(root=LP_HIP, torso=LP_T, head=6, ft=ft, ft_f=(ft[0] - 3, ft[1] - 2), kb=1, kb_f=1,
                foot=-130, foot_f=-130, hd=hand, hd_f=(hand[0] - 2, hand[1] + 1), eb=-1, eb_f=-1)


def lp_props():
    P = lambda a, o: on_torso(LP_HIP, LP_T, a, o)
    back = [P(-8, -8), P(58, -8), P(58, -17), P(-8, -17)]
    plate = [("foot", -15, -19), ("foot", 21, 12), ("foot", 25, 7), ("foot", -11, -24)]
    return [
        {"t": "poly", "pts": back, "c": "bench"},
        {"t": "rect", "x": 64, "y": 184, "w": 46, "h": 7, "c": "bench", "r": 3},          # asiento
        {"t": "rect", "x": 84, "y": 191, "w": 8, "h": 23, "c": "bench"},
        {"t": "line", "a": (92, 199), "b": (153, 128), "w": 5, "c": "bench"},              # raíl a 45°
        {"t": "line", "a": (153, 128), "b": (153, 214), "w": 5, "c": "bench"},             # soporte del raíl
        {"t": "poly", "pts": plate, "c": "prop"},                                          # plataforma deslizante
    ]


# ---------------------------------------------------------------- LYING LEG CURL (boca abajo, cabeza a la derecha)
LC_HIP = (120, 166)


def llc(shin):
    sh = sh_of(LC_HIP, 90)
    hand = (sh[0] + 20, sh[1] + 24)
    return dict(root=LC_HIP, torso=90, head=-22, thigh=-90, shin=shin, foot=shin + 90, thigh_f=-92, shin_f=shin + 3,
                foot_f=shin + 93, hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- BARBELL HIP THRUST (lógica de hip-thrust-machine)
HT_S = (66, 170)
HT_ANK = (136, 212)


def ht_pose(t):
    d = tdir(t)
    hip = (HT_S[0] - TORSO * d[0], HT_S[1] - TORSO * d[1])
    bar = (hip[0] + 1, hip[1] - 13)
    return dict(root=hip, torso=t, head=-20, ft=HT_ANK, ft_f=(HT_ANK[0] - 4, 212), kb=1, kb_f=1, foot=90, foot_f=90,
                hd=(bar[0] + 2, bar[1] + 1), hd_f=(bar[0] - 1, bar[1] + 2), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- CABLE CRUNCH (arrodillado)
CC_ANK, CC_ANK_F = (86, 207), (82, 207)


def cc(hipx, t, head):
    hip = (hipx, 172)
    hand = on_torso(hip, t, 62, -3)
    return dict(root=hip, torso=t, head=head, ft=CC_ANK, ft_f=CC_ANK_F, foot=-90, foot_f=-90, kb=1, kb_f=1,
                hd=hand, hd_f=(hand[0] - 1, hand[1] + 1), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- HANGING LEG RAISE
BAR = (120, 44)


HL_HIP = (118, 130)


def hl(thigh, shin, foot):
    """Silla de capitán: espalda contra el respaldo vertical, antebrazos sobre almohadillas; cadera fija."""
    return dict(root=HL_HIP, torso=0, head=0, thigh=thigh, shin=shin, foot=foot, thigh_f=thigh - 3, shin_f=shin - 3,
                foot_f=foot - 3, hd=(147, 112), hd_f=(149, 112), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- DUMBBELL ROMANIAN DEADLIFT
RD_A, RD_AF = (114, 212), (108, 212)


def drd(hip, torso, hand):
    return dict(root=hip, torso=torso, head=-10 if torso > 30 else 0, ft=RD_A, ft_f=RD_AF, kb=1, kb_f=1,
                hd=hand, hd_f=(hand[0] - 3, hand[1] + 1), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- DUMBBELL LUNGE
LG_FRONT, LG_REAR = (150, 212), (82, 204)


def lg(hip):
    sh = sh_of(hip, 4)
    hand = (sh[0] + 3, sh[1] + 45)
    return dict(root=hip, torso=4, head=-3, ft=LG_FRONT, kb=1, ft_f=LG_REAR, kb_f=1, foot=90, foot_f=30,
                hd=hand, hd_f=(hand[0] - 3, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- SMITH GLUTE BRIDGE
GB_X, GB_Y = 110, 204
GB_FT, GB_FTF = (146, 212), (140, 212)


def gb(rise):
    hip = (GB_X, GB_Y - rise)
    ang = math.degrees(math.asin(rise / TORSO)) if rise else 0
    t = -90 - ang
    return dict(root=hip, torso=t, head=ang, ft=GB_FT, ft_f=GB_FTF, kb=1, kb_f=1, foot=90, foot_f=90,
                hd=(122, 209), hd_f=(121, 209), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- CALF RAISES (la puntera fija es el pivote)
STEP_TOE = (150, 197)


def ankle_for(foot, toe=STEP_TOE):
    r = math.radians(foot)
    return (toe[0] - 9 * math.sin(r), toe[1] - 9 * math.cos(r))


def smith_calf(foot):
    ank = ankle_for(foot)
    hip = (ank[0] - 1, ank[1] - 65.3)
    sh = sh_of(hip, 0)
    hand = (sh[0] + 10, sh[1] + 2)
    return dict(root=hip, torso=0, head=0, ft=ank, ft_f=(ank[0] - 3, ank[1]), foot=foot, foot_f=foot,
                kb=1, kb_f=1, hd=hand, hd_f=(sh[0] + 7, sh[1] + 4), eb=-1, eb_f=-1)


SC_HIP = (110, 166)


def seated_calf(foot):
    ank = ankle_for(foot)
    base = dict(root=SC_HIP, torso=3, head=0, ft=ank, ft_f=(ank[0] - 3, ank[1]), foot=foot, foot_f=foot, kb=1, kb_f=1)
    J = E.joints(base)
    kn = J["knee"]
    hand = (kn[0] - 8, kn[1] - 9)
    base.update(hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)
    return base


# ---------------------------------------------------------------- PLANK (balanceo mínimo sobre los antebrazos)
PK_E = (150, 210.6)             # codo apoyado en el suelo
PK_H = (PK_E[0] + 24, 210.4)    # mano, antebrazo en el suelo
PK_TOE = (42, 212)
PK_CHORD = 109.9


def plank(s, head):
    sx = PK_E[0] + s
    S = (sx, PK_E[1] - math.sqrt(26 ** 2 - s * s))
    lo, hi = -40.0, 80.0                      # ángulo del pie: se busca el tobillo para que el cuerpo quede recto
    for _ in range(60):
        a = (lo + hi) / 2
        ank = (PK_TOE[0] - 9 * math.sin(math.radians(a)), PK_TOE[1] - 9 * math.cos(math.radians(a)))
        d = math.hypot(S[0] - ank[0], S[1] - ank[1])
        if d > PK_CHORD:
            hi = a
        else:
            lo = a
    ux, uy = (S[0] - ank[0]) / d, (S[1] - ank[1]) / d
    hip = (S[0] - TORSO * ux, S[1] - TORSO * uy)
    t = math.degrees(math.atan2(ux, -uy))
    return dict(root=hip, torso=t, head=head, ft=ank, ft_f=(ank[0] - 2, ank[1]), foot=a, foot_f=a, kb=1, kb_f=1,
                hd=PK_H, hd_f=(PK_H[0] - 2, PK_H[1]), eb=-1, eb_f=-1)


def post(x, y, h):
    return {"t": "rect", "x": x, "y": y, "w": 8, "h": h, "c": "bench"}


SPECS = {
    "dumbbell-bulgarian-split-squat": {
        "keys": [dbg_pose(153), dbg_pose(180)],
        "props": [
            {"t": "rect", "x": 44, "y": 185, "w": 50, "h": 8, "c": "bench", "r": 3},      # banco (empeine trasero)
            {"t": "rect", "x": 50, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 82, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "dumbbell", "at": "hand_f", "c": "plate"},
            {"t": "dumbbell", "at": "hand", "c": "plate", "front": True},
            {"t": "circle", "at": "hand", "r": 2.5, "c": "bench", "front": True},
        ],
    },
    "leg-press-45": {
        "supported": "reclinado en el respaldo, pies en la plataforma que se desliza",
        "keys": [lp((112, 152)), lp((130, 131))],
        "props": lp_props(),
    },
    "lying-leg-curl": {
        "supported": "tumbado boca abajo en el banco, solo se mueve la pierna",
        "keys": [llc(-90), llc(-188)],
        "props": [
            {"t": "rect", "x": 84, "y": 174, "w": 104, "h": 8, "c": "bench", "r": 3},          # banco acolchado
            post(112, 182, 32), post(166, 182, 32),
            {"t": "circle", "at": (184, 190), "r": 3, "c": "bench", "front": True},            # asa
            {"t": "circle", "at": ("foot", 3, -4), "r": 5, "c": "prop", "front": True},        # rodillo tras el tobillo
        ],
    },
    "barbell-hip-thrust": {
        "supported": "espalda alta apoyada en el banco",
        "keys": [ht_pose(-60), ht_pose(-92)],
        "props": [
            {"t": "rect", "x": 40, "y": 178, "w": 46, "h": 36, "c": "bench", "r": 4},
            {"t": "circle", "at": ("hip", 1, -13), "r": 12, "c": "plate", "front": True},
            {"t": "circle", "at": ("hip", 1, -13), "r": 4, "c": "bench", "front": True},
        ],
    },
    "cable-crunch": {
        "supported": "arrodillado sobre la colchoneta",
        "keys": [cc(114, 4, 0), cc(114, 62, 16)],
        "props": [
            {"t": "rect", "x": 62, "y": 211, "w": 62, "h": 3, "c": "bench"},                  # colchoneta
            {"t": "rect", "x": 200, "y": 66, "w": 12, "h": 148, "c": "bench"},                 # torre de la polea
            {"t": "rect", "x": 176, "y": 66, "w": 30, "h": 8, "c": "bench"},                   # brazo superior
            {"t": "circle", "at": (178, 76), "r": 5, "c": "bench"},                            # polea
            {"t": "line", "a": (178, 81), "b": "hand", "w": 3, "c": "prop", "front": True},   # cable a la cuerda
            {"t": "circle", "at": ("hand", 0, 0), "r": 3, "c": "prop", "front": True},
        ],
    },
    "hanging-leg-raise": {
        "supported": "silla de capitán: espalda en el respaldo y antebrazos en las almohadillas, piernas sin apoyo",
        "keys": [hl(3, 0, 90), hl(50, 28, 100), hl(92, 12, 100)],
        "props": [
            {"t": "rect", "x": 94, "y": 60, "w": 8, "h": 154, "c": "bench"},                  # columna trasera
            {"t": "rect", "x": 84, "y": 208, "w": 40, "h": 6, "c": "bench", "r": 2},          # base
            {"t": "rect", "x": 102, "y": 78, "w": 8, "h": 62, "c": "bench", "r": 4},          # respaldo vertical
            {"t": "rect", "x": 102, "y": 116, "w": 50, "h": 7, "c": "bench", "r": 3},         # almohadilla de antebrazo
            {"t": "rect", "x": 146, "y": 120, "w": 6, "h": 94, "c": "bench"},                 # soporte delantero
            {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},                # empuñadura
        ],
    },
    "dumbbell-romanian-deadlift": {
        "keys": [drd((113, 147), 0, (116, 152)), drd((90, 155), 66, (128, 181))],
        "props": [
            {"t": "dumbbell", "at": "hand_f", "c": "plate"},
            {"t": "dumbbell", "at": "hand", "c": "plate", "front": True},
        ],
    },
    "dumbbell-walking-lunge": {
        "keys": [lg((122, 155)), lg((116, 177))],
        "props": [
            {"t": "dumbbell", "at": "hand_f", "c": "plate"},
            {"t": "dumbbell", "at": "hand", "c": "plate", "front": True},
        ],
    },
    "smith-glute-bridge": {
        "supported": "tumbado con la espalda alta en el suelo",
        "keys": [gb(0), gb(22)],
        "props": [
            {"t": "rect", "x": 127, "y": 60, "w": 4, "h": 154, "c": "bench"},                  # guía de la Smith
            {"t": "line", "a": ("hip", -1, -15), "b": ("hip", 17, -15), "w": 3, "c": "bench",
             "ok": "carro de la barra Smith, que desliza por la guía"},
            {"t": "circle", "at": ("hip", -1, -15), "r": 9, "c": "plate", "front": True},
            {"t": "circle", "at": ("hip", -1, -15), "r": 3, "c": "bench", "front": True},
        ],
    },
    "smith-standing-calf-raise": {
        "supported": "de puntillas sobre el escalón, barra Smith en los hombros",
        "small_rom": "elevación de talones: recorrido corto por naturaleza",
        "keys": [smith_calf(110), smith_calf(38)],
        "props": [
            {"t": "rect", "x": 116, "y": 200, "w": 44, "h": 14, "c": "bench", "r": 2},        # escalón
            {"t": "rect", "x": 172, "y": 30, "w": 4, "h": 184, "c": "bench"},                   # guía de la Smith
            {"t": "line", "a": ("shoulder", 8, -4), "b": ("shoulder", 30, -4), "w": 3, "c": "bench",
             "ok": "carro de la barra Smith, que desliza por la guía"},
            {"t": "circle", "at": ("shoulder", 8, -4), "r": 8, "c": "plate", "front": True},
            {"t": "circle", "at": ("shoulder", 8, -4), "r": 3, "c": "bench", "front": True},
        ],
    },
    "dumbbell-seated-calf-raise": {
        "supported": "sentado en el banco, puntera sobre el escalón",
        "small_rom": "elevación de talones: recorrido corto por naturaleza",
        "keys": [seated_calf(118), seated_calf(42)],
        "props": [
            {"t": "rect", "x": 116, "y": 200, "w": 44, "h": 14, "c": "bench", "r": 2},
            {"t": "rect", "x": 80, "y": 173, "w": 54, "h": 8, "c": "bench", "r": 3},            # banco
            post(86, 181, 33), post(124, 181, 33),
            {"t": "dumbbell", "at": "hand_f", "c": "plate"},
            {"t": "dumbbell", "at": "hand", "c": "plate", "front": True},
        ],
    },
    "plank": {
        "supported": "apoyado en los antebrazos y la punta de los pies",
        "small_rom": "isométrico: balanceo mínimo",
        "keys": [plank(2, 8), plank(-5, -10)],
        "props": [
            {"t": "rect", "x": 26, "y": 212, "w": 168, "h": 2, "c": "bench"},                  # colchoneta
        ],
    },
}
