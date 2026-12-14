# Piernas / core: 11 ejercicios, todos con IK del motor (ft/hd/kb/eb): pies y manos fijos a su apoyo/equipo,
# el movimiento sale de root/torso. Vista lateral mirando a la derecha; abductores/aductores en vista frontal.
import math

TORSO = 44


def tdir(t):
    r = math.radians(t)
    return (math.sin(r), -math.cos(r))


def sh_of(hip, t):
    d = tdir(t)
    return (hip[0] + TORSO * d[0], hip[1] + TORSO * d[1])


def on_torso(hip, t, along, out):
    """Punto en el cuerpo: `along` px desde la cadera hacia el hombro y `out` px hacia el frente del tronco."""
    d = tdir(t)
    n = (math.cos(math.radians(t)), math.sin(math.radians(t)))
    return (hip[0] + along * d[0] + out * n[0], hip[1] + along * d[1] + out * n[1])


# ---------------------------------------------------------------- HACK SQUAT
# Respaldo inclinado 40° (cuerpo reclinado), plataforma de pies inclinada 40°. Cadera y espalda se deslizan
# juntas por el respaldo; los pies quedan fijos en la plataforma y las rodillas se doblan solas.
HK_T = -40
HK_U = (math.sin(math.radians(HK_T)), -math.cos(math.radians(HK_T)))      # sube por el respaldo (izq-arriba)
# Pies un poco adelante y ALTOS en la plataforma (más glúteo/isquios, sentadilla más profunda), a ancho de hombros.
# Pies ~10 px más adelante y arriba que antes (la pelvis sigue pegada al respaldo: la cadera solo desliza por el raíl).
# Arriba rodilla ~28° (casi extendida); abajo ~100° (>=90°), espinilla casi vertical (tobillo apenas por delante de la rodilla).
HK_ANK = (172, 194)
HK_TOP = (119, 158)
HK_BOT = (HK_TOP[0] - 24 * HK_U[0], HK_TOP[1] - 24 * HK_U[1])


def hk_pose(hip):
    hand = (hip[0] + 13, hip[1] - 2)
    return dict(root=hip, torso=HK_T, head=6, ft=HK_ANK, ft_f=(HK_ANK[0] - 3, HK_ANK[1] + 2), foot=130, foot_f=130,
                kb=1, kb_f=1, hd=hand, hd_f=(hand[0] - 3, hand[1] + 1), eb=-1, eb_f=-1)


def hk_props():
    n = (-HK_U[1], HK_U[0])            # normal hacia el pecho (arriba-derecha)
    nn = (-n[0], -n[1])                # normal hacia DETRÁS de la espalda (abajo-izquierda)
    base = (HK_TOP[0] + 0 * HK_U[0], HK_TOP[1])
    def pt(k, o): return (base[0] + k * HK_U[0] + o * nn[0], base[1] + k * HK_U[1] + o * nn[1])
    # respaldo: de y=0 (cadera arriba) hasta bastante por encima del hombro
    back = [pt(-44, 8), pt(70, 8), pt(70, 18), pt(-44, 18)]
    rail = [pt(-44, 18), pt(70, 18), pt(70, 22), pt(-44, 22)]
    foot_base = (back[0][0] + 0, 0)
    d = (math.cos(math.radians(40)), -math.sin(math.radians(40)))
    nrm = (-math.sin(math.radians(40)), -math.cos(math.radians(40)))
    s0 = (HK_ANK[0] - 3.5 * nrm[0], HK_ANK[1] - 3.5 * nrm[1])   # la planta toca la plataforma
    pl = [(s0[0] - 28 * d[0], s0[1] - 28 * d[1]), (s0[0] + 26 * d[0], s0[1] + 26 * d[1])]
    plate = [pl[0], pl[1], (pl[1][0] - 8 * nrm[0], pl[1][1] - 8 * nrm[1]), (pl[0][0] - 8 * nrm[0], pl[0][1] - 8 * nrm[1])]
    leg_a = (pl[0][0] - 4 * nrm[0], pl[0][1] - 4 * nrm[1])
    return [
        {"t": "poly", "pts": rail, "c": "bench"},
        {"t": "poly", "pts": back, "c": "bench"},
        {"t": "poly", "pts": plate, "c": "bench"},
        {"t": "line", "a": (pl[1][0] - 4 * nrm[0], pl[1][1] - 4 * nrm[1]), "b": (pl[1][0] + 2, 214), "w": 5, "c": "bench"},
        {"t": "line", "a": (rail[0][0] + 6, rail[0][1] + 8), "b": (rail[0][0] - 10, 214), "w": 5, "c": "bench"},
        {"t": "line", "a": (rail[1][0] - 6, rail[1][1] - 6), "b": (rail[1][0] - 22, 214), "w": 5, "c": "bench"},
        {"t": "circle", "at": ("shoulder", -6, 5), "r": 6, "c": "plate", "front": False},   # hombrera (detrás del hombro, sobre el respaldo)
    ]


# ---------------------------------------------------------------- LEG EXTENSION (solo se mueve la pierna)
LE_HIP = (96, 168)


def le(shin):
    hand = (112, 168)
    return dict(root=LE_HIP, torso=-6, head=0, thigh=88, shin=shin, thigh_f=88, shin_f=shin,
                hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- ROMANIAN DEADLIFT (bisagra de cadera)
RD_A, RD_AF = (114, 212), (108, 212)


def rd_pose(hip, torso, hand):
    return dict(root=hip, torso=torso, head=-10 if torso > 30 else 0, ft=RD_A, ft_f=RD_AF, kb=1, kb_f=1,
                hd=hand, hd_f=(hand[0] - 3, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- SEATED LEG CURL
LC_HIP = (92, 166)


def lc(shin):
    hand = (106, 168)
    return dict(root=LC_HIP, torso=-8, thigh=88, shin=shin, thigh_f=88, shin_f=shin,
                hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- SMITH BULGARIAN SPLIT SQUAT
BG_FRONT, BG_REAR = (152, 212), (82, 178)
BG_X, BG_T = 124, 10


def bg_pose(hy):
    hip = (BG_X, hy)
    sh = sh_of(hip, BG_T)
    hand = (sh[0] + 8, sh[1] - 4)
    return dict(root=hip, torso=BG_T, head=-4, ft=BG_FRONT, kb=1, ft_f=BG_REAR, kb_f=1, foot=90, foot_f=-90,
                hd=hand, hd_f=(hand[0] - 1, hand[1] + 3), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- CALF RAISES
# La punta del pie (apoyo sobre el escalón) rueda ligeramente hacia delante/arriba al ponerse de puntillas.
TOE_DOWN, TOE_UP = (150, 199), (154, 194)
A_DOWN, A_UP = 155, 2


def ankle_for(foot, toe):
    r = math.radians(foot)
    return (toe[0] - 9 * math.sin(r), toe[1] - 9 * math.cos(r))


def sc_pose(foot, toe):
    ank = ankle_for(foot, toe)
    hip = (149, ank[1] - 66)          # cadera en x fija: el cuerpo sube en vertical por las guías
    sh = sh_of(hip, 0)
    hand = (sh[0] + 8, sh[1] + 14)
    return dict(root=hip, torso=0, head=0, ft=ank, ft_f=(ank[0] - 3, ank[1]), foot=foot, foot_f=foot,
                kb=1, kb_f=1, hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)


def sit_pose(foot, toe):
    ank = ankle_for(foot, toe)
    hip = (114, 170)                  # la cadera queda en el asiento; solo la rodilla sube con el talón
    hand = (hip[0] + 20, hip[1] - 4)
    return dict(root=hip, torso=0, head=0, ft=ank, ft_f=(ank[0] - 3, ank[1]), foot=foot, foot_f=foot,
                kb=1, kb_f=1, hd=hand, hd_f=(hand[0] - 2, hand[1]), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- HIP THRUST (máquina/barra sobre la cadera)
HT_S = (66, 170)          # omóplatos sobre el borde del banco
HT_ANK = (136, 212)


def ht_pose(t):
    d = tdir(t)
    hip = (HT_S[0] - TORSO * d[0], HT_S[1] - TORSO * d[1])
    bar = (hip[0] + 1, hip[1] - 13)
    return dict(root=hip, torso=t, head=-20, ft=HT_ANK, ft_f=(HT_ANK[0] - 4, 212), kb=1, kb_f=1, foot=90, foot_f=90,
                hd=(bar[0] + 2, bar[1] + 1), hd_f=(bar[0] - 1, bar[1] + 2), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- MACHINE CRUNCH
CR_HIP = (98, 170)


def cr(t, head):
    hand = on_torso(CR_HIP, t, 34, 13)
    return dict(root=CR_HIP, torso=t, head=head, ft=(134, 210), ft_f=(130, 210), kb=1, kb_f=1, foot=90, foot_f=90,
                hd=hand, hd_f=(hand[0] - 2, hand[1] + 2), eb=-1, eb_f=-1)


# ---------------------------------------------------------------- ABDUCTOR / ADDUCTOR (vista frontal)
# Sentado de frente: muslos hacia la cámara (legs<1 = escorzo), rodillas que se separan ~20 px en total; las
# manos agarran las asas laterales del asiento (brazos fuera del respaldo).
AB_Y = 168
AB_CLOSED = dict(hip_y=AB_Y, legs=0.6, th=4, sn=0, ua=5, fa=65)
AB_OPEN = dict(hip_y=AB_Y, legs=0.6, th=40, sn=10, ua=5, fa=65)


def ab_props(sign):
    """sign=+1: almohadillas por FUERA de las rodillas (abductores); -1: por DENTRO (aductores)."""
    y = AB_Y
    out = [
        {"t": "rect", "x": 108, "y": y - 56, "w": 40, "h": 56, "c": "bench", "r": 5},     # respaldo
        {"t": "rect", "x": 102, "y": y + 7, "w": 52, "h": 8, "c": "bench", "r": 3},       # asiento
        {"t": "rect", "x": 124, "y": y + 15, "w": 8, "h": 31, "c": "bench"},              # columna
        {"t": "rect", "x": 98, "y": 205, "w": 60, "h": 8, "c": "bench", "r": 3},          # base
    ]
    for k, h, side in (("knee_r", "hand_r", 1), ("knee_l", "hand_l", -1)):
        out.append({"t": "line", "a": (128 + side * 26, y + 8), "b": h, "w": 4, "c": "bench"})   # asa lateral
        out.append({"t": "circle", "at": h, "r": 3.5, "c": "prop", "front": True})
        out.append({"t": "line", "a": (128 + side * 34, 205), "b": (k, sign * side * 7, 4), "w": 4, "c": "bench",
                    "ok": "brazo de palanca de la máquina entre la almohadilla y su eje"})
        out.append({"t": "line", "a": (k, sign * side * 7, -6), "b": (k, sign * side * 7, 10), "w": 6, "c": "prop",
                    "front": True, "ok": "almohadilla vertical de la rodilla sobre su palanca"})
    return out


SPECS = {
    "hack-squat": {
        "supported": "reclinado en el respaldo del carro, pies en la plataforma",
        "keys": [hk_pose(HK_TOP), hk_pose(HK_BOT)],
        "props": hk_props(),
    },
    "leg-extension": {
        "supported": "sentado en la máquina, solo se mueve la pierna",
        "keys": [le(3), le(88)],
        "props": [
            {"t": "rect", "x": 66, "y": 176, "w": 68, "h": 9, "c": "bench", "r": 3},
            {"t": "rect", "x": 96, "y": 185, "w": 8, "h": 29, "c": "bench"},
            {"t": "rect", "x": 72, "y": 108, "w": 11, "h": 70, "c": "bench", "r": 4},
            {"t": "rect", "x": 126, "y": 182, "w": 9, "h": 32, "c": "bench"},                 # soporte del eje (a la altura de la rodilla)
            {"t": "line", "a": (130, 182), "b": ("foot", 1, -5), "w": 4, "c": "bench",
             "ok": "palanca que gira en el eje junto a la rodilla hasta el rodillo del tobillo"},
            {"t": "circle", "at": (130, 182), "r": 5, "c": "bench"},                         # eje de giro
            {"t": "circle", "at": ("foot", 1, -5), "r": 6, "c": "prop", "front": True},
        ],
    },
    "romanian-deadlift": {
        "keys": [rd_pose((113, 147), 0, (122, 152)), rd_pose((90, 155), 66, (130, 182))],
        "props": [{"t": "circle", "at": "hand", "r": 10, "c": "plate", "front": True},
                  {"t": "circle", "at": "hand", "r": 3, "c": "bench", "front": True}],
    },
    "seated-leg-curl": {
        "supported": "sentado en la máquina, solo se mueve la pierna",
        "keys": [lc(86), lc(-4)],
        "props": [
            {"t": "rect", "x": 56, "y": 174, "w": 76, "h": 9, "c": "bench", "r": 3},
            {"t": "rect", "x": 90, "y": 183, "w": 8, "h": 31, "c": "bench"},
            {"t": "rect", "x": 62, "y": 106, "w": 11, "h": 70, "c": "bench", "r": 4},
            {"t": "rect", "x": 96, "y": 150, "w": 34, "h": 8, "c": "prop", "r": 4, "front": True},     # almohadilla del muslo
            {"t": "rect", "x": 124, "y": 181, "w": 9, "h": 33, "c": "bench"},                           # soporte del eje
            {"t": "line", "a": (128, 181), "b": ("foot", -5, 5), "w": 4, "c": "bench",
             "ok": "palanca que gira en el eje junto a la rodilla hasta el rodillo del tobillo"},
            {"t": "circle", "at": (128, 181), "r": 5, "c": "bench"},                                 # eje de giro
            {"t": "circle", "at": ("foot", -5, 5), "r": 6, "c": "prop", "front": True},                 # rodillo tras el tobillo
        ],
    },
    "smith-bulgarian-split-squat": {
        "keys": [bg_pose(153), bg_pose(180)],
        "props": [
            {"t": "rect", "x": 44, "y": 185, "w": 50, "h": 8, "c": "bench", "r": 3},
            {"t": "rect", "x": 50, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 82, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 137, "y": 20, "w": 4, "h": 194, "c": "bench"},       # guía de la Smith
            {"t": "circle", "at": ("shoulder", 8, -4), "r": 8, "c": "plate", "front": True},
            {"t": "circle", "at": ("shoulder", 8, -4), "r": 3, "c": "bench", "front": True},
        ],
    },
    "standing-calf-raise": {
        "supported": "de pie sobre el escalón de la máquina",
        "keys": [sc_pose(A_DOWN, TOE_DOWN), sc_pose(A_UP, TOE_UP)],
        "props": [
            {"t": "poly", "pts": [(116, 214), (116, 200), (150, 200), (160, 193), (160, 214)], "c": "bench"},
            {"t": "rect", "x": 122, "y": 28, "w": 9, "h": 186, "c": "bench"},                 # columna-guía vertical
            {"t": "poly", "pts": [("shoulder", -31, -10), ("shoulder", -20, -10), ("shoulder", -20, 6), ("shoulder", -31, 6)],
             "c": "bench"},                                                                     # carro que desliza por la columna
            {"t": "line", "a": ("shoulder", -22, -3), "b": ("shoulder", -8, -3), "w": 5, "c": "bench",
             "ok": "brazo horizontal del carro hasta el yugo (sube con el cuerpo)"},
            {"t": "line", "a": ("shoulder", -9, -3), "b": ("shoulder", 8, -3), "w": 7, "c": "prop", "front": True,
             "ok": "almohadilla horizontal sobre los hombros"},
        ],
    },
    "seated-calf-raise": {
        "supported": "sentado en la máquina, apoyado en los metatarsos",
        "small_rom": "en la pantorrilla sentada solo sube el talón y la rodilla unos pocos cm",
        "keys": [sit_pose(120, (150, 199)), sit_pose(30, (151, 198))],
        "props": [
            {"t": "poly", "pts": [(124, 214), (124, 200), (150, 200), (160, 193), (160, 214)], "c": "bench"},
            {"t": "rect", "x": 96, "y": 172, "w": 52, "h": 9, "c": "bench", "r": 3},
            {"t": "rect", "x": 118, "y": 181, "w": 8, "h": 33, "c": "bench"},
            {"t": "rect", "x": 98, "y": 104, "w": 9, "h": 70, "c": "bench", "r": 4},
            {"t": "rect", "x": 168, "y": 128, "w": 8, "h": 86, "c": "bench"},                     # columna de la palanca
            {"t": "line", "a": ("knee", 8, -10), "b": (172, 134), "w": 4, "c": "bench",
             "ok": "palanca de la almohadilla de rodillas hasta su eje fijo"},
            {"t": "circle", "at": (172, 134), "r": 5, "c": "bench"},
            {"t": "line", "a": ("knee", -7, -9), "b": ("knee", 9, -9), "w": 7, "c": "prop", "front": True,
             "ok": "almohadilla de rodillas apoyada sobre el muslo"},
        ],
    },
    "hip-thrust-machine": {
        "supported": "espalda alta apoyada en el banco",
        "keys": [ht_pose(-60), ht_pose(-92)],
        "props": [
            {"t": "rect", "x": 40, "y": 178, "w": 46, "h": 36, "c": "bench", "r": 4},
            {"t": "circle", "at": ("hip", 1, -13), "r": 11, "c": "plate", "front": True},
            {"t": "circle", "at": ("hip", 1, -13), "r": 4, "c": "bench", "front": True},
        ],
    },
    "machine-crunch": {
        "supported": "sentado en la máquina",
        "keys": [cr(-4, 0), cr(23, 7), cr(50, 14)],
        "props": [
            {"t": "rect", "x": 66, "y": 178, "w": 70, "h": 9, "c": "bench", "r": 3},          # asiento fijo (pivote en la cadera)
            {"t": "rect", "x": 94, "y": 187, "w": 8, "h": 27, "c": "bench"},
            {"t": "rect", "x": 138, "y": 200, "w": 30, "h": 14, "c": "bench"},                  # base / apoyapiés
            # conjunto respaldo + soporte de agarre: rota SOLIDARIO con el torso alrededor de la cadera
            {"t": "poly", "pts": [("hip", -10, -6), ("shoulder", -10, -6), ("shoulder", -16, -10), ("hip", -16, -10)], "c": "bench"},
            {"t": "line", "a": ("shoulder", -13, -8), "b": "hand", "w": 5, "c": "bench",
             "ok": "soporte de agarre rígido unido al respaldo que gira con el torso"},
            {"t": "line", "a": ("hip", -13, -8), "b": ("hip", 0, 8), "w": 5, "c": "bench",
             "ok": "brazo del pivote del respaldo, fijo en la cadera/asiento"},
            {"t": "circle", "at": ("hip", 0, 8), "r": 5, "c": "bench"},                          # pivote fijo en el asiento
            {"t": "circle", "at": "hand", "r": 4.5, "c": "prop", "front": True},             # asa agarrada
        ],
    },
    "hip-abductor-machine": {
        "view": "front", "supported": "sentado en la máquina",
        "small_rom": "con el muslo en escorzo las rodillas solo se separan ~15 px",
        "keys": [dict(AB_CLOSED), dict(AB_OPEN)],
        "props": ab_props(1),
    },
    "hip-adductor-machine": {
        "view": "front", "supported": "sentado en la máquina",
        "small_rom": "con el muslo en escorzo las rodillas solo se separan ~15 px",
        "keys": [dict(AB_OPEN), dict(AB_CLOSED)],
        "props": ab_props(-1),
    },
}
