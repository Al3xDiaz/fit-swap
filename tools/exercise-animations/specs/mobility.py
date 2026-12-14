# Movilidad / calentamiento: 4 de pierna (círculo de cadera, balanceo lateral, balanceo a media rodilla,
# sentadilla sin peso) y 3 de tren superior (círculos de brazos, rotación torácica, retracción escapular).
# Ver GUIDE.md y los docstrings de engine*.py. Los cíclicos usan "loop": True (ciclo cerrado, sin vaivén).
import math

# ------------------------------------------------------------------ helpers 3D -> pantalla (vista frontal)
CX = 128


def _v(e, az):
    """Vector unitario (x derecha, y abajo, z hacia la cámara). e = elevación desde la vertical (0 = abajo,
    90 = horizontal), az = 0 hacia la cámara, 90 hacia el lado (derecha de la pantalla)."""
    e, az = math.radians(e), math.radians(az)
    return (math.sin(e) * math.sin(az), math.cos(e), math.sin(e) * math.cos(az))


def _proj_leg(p, k=0.3):
    """Cámara algo elevada: lo que se acerca a la cámara baja un poco en la pantalla."""
    return (p[0], p[1] + k * p[2])


def leg_pose(e, az, hip_y=146, lean=0.0):
    """Pierna derecha (de pantalla) levantada: muslo (e, az) y rodilla flexionada hasta 90°; la pierna izquierda
    es el apoyo. Devuelve la pose frontal con kp_r / fp_r absolutos (escorzo)."""
    hip = (CX + 9, hip_y)
    t = _v(e, az)
    f = math.radians(95 * min(1.0, e / 70.0))
    g = (0.0, 1.0, 0.0)
    gt = sum(a * b for a, b in zip(g, t))
    perp = [g[i] - gt * t[i] for i in range(3)]
    n = math.sqrt(sum(a * a for a in perp))
    if n < 1e-3:
        sh = t
    else:
        perp = [a / n for a in perp]
        sh = [t[i] * math.cos(f) + perp[i] * math.sin(f) for i in range(3)]
    k3 = [hip[0] + 34 * t[0], hip_y + 34 * t[1], 34 * t[2]]
    f3 = [k3[0] + 32 * sh[0], k3[1] + 32 * sh[1], k3[2] + 32 * sh[2]]
    kn, ft = _proj_leg(k3), _proj_leg(f3)
    return dict(hip_y=hip_y, lean=lean, ua=28, fa=28, th_l=0, sn_l=0, kp_r=(kn[0], kn[1]), fp_r=(ft[0], ft[1]))


def _ease(u):
    return u * u * (3 - 2 * u)


# ------------------------------------------------------------------ (a) círculo de cadera de pie
# Ciclo cerrado: rodilla al frente (hacia la cámara) -> se abre hacia el lado (fire hydrant, "abrir la puerta") ->
# el muslo baja abierto y el pie vuelve al suelo. Sobre una sola pierna de apoyo (la izquierda de la pantalla).
_PATH = [(0, 0), (45, 0), (85, 0), (86, 35), (84, 70), (78, 90), (55, 88), (30, 70), (10, 40), (0, 0)]   # (e, az)
_circ = []
_N = 56
_ph = [i / (len(_PATH) - 1) for i in range(len(_PATH))]
for i in range(_N):
    u = _ease(i / _N)
    x = u * (len(_PATH) - 1)
    a = min(int(x), len(_PATH) - 2); fr = x - a
    e = _PATH[a][0] + (_PATH[a + 1][0] - _PATH[a][0]) * fr
    az = _PATH[a][1] + (_PATH[a + 1][1] - _PATH[a][1]) * fr
    _circ.append(leg_pose(e, az, lean=-3.5 * math.sin(math.radians(min(e, 90) * 2)) if e < 45 else -3.5))
HIP_CIRCLE = {"view": "front", "keys": _circ, "props": [], "loop": True, "steps": 1, "frame_ms": 60, "hold_ms": 60}

# ------------------------------------------------------------------ (b) balanceo lateral de pierna
# De pie de lado a la pared (mano izquierda apoyada), la pierna derecha casi recta oscila de fuera (+40°) a cruzando
# por delante del cuerpo (-38°) con el pie unos cm sobre el suelo.
WALL_X = 56
LEG_SWING = {
    "view": "front", "steps": 12, "hold_ms": 120,
    "keys": [
        dict(hip_y=146, ua_l=75, fa_l=75, ua_r=22, fa_r=22, th_l=0, sn_l=0, th_r=40, sn_r=40, ls_r=0.93, lean=0),
        dict(hip_y=146, ua_l=75, fa_l=75, ua_r=22, fa_r=22, th_l=0, sn_l=0, th_r=-38, sn_r=-38, ls_r=0.93, lean=0),
    ],
    "props": [{"t": "rect", "x": WALL_X, "y": 34, "w": 6, "h": 180, "c": "bench", "r": 2}],     # pared
}

# ------------------------------------------------------------------ (c) balanceo de cadera a media rodilla
BKNEE = (98, 210)                           # rodilla trasera en el suelo (fija)


def hk_pose(hx, torso):
    dx = hx - BKNEE[0]
    hy = BKNEE[1] - math.sqrt(34 ** 2 - dx ** 2)
    th = -math.degrees(math.asin(dx / 34))  # muslo trasero hacia atrás-abajo
    return dict(root=(hx, hy), torso=torso, head=-4, thigh_f=th, shin_f=-90, foot_f=-90,
                ft=(150, 212), kb=1, foot=90, hd=(hx + 17, hy + 8), eb=-1)


HALF_KNEEL = {
    "keys": [hk_pose(104, 2), hk_pose(122, 16)],
    "props": [{"t": "rect", "x": 60, "y": 209, "w": 70, "h": 5, "c": "bench", "r": 2}],     # esterilla bajo la rodilla
}

# ------------------------------------------------------------------ (d) sentadilla sin peso
SQ_FT, SQ_FTF = (120, 212), (127, 212)


def sq(root, torso):
    return dict(root=root, torso=torso, head=-8, ft=SQ_FT, ft_f=SQ_FTF, kb=1, kb_f=1, uarm=88, farm=88, uarm_f=92, farm_f=92)


SQUAT = {"keys": [sq((114, 146), 0), sq((100, 168), 22), sq((88, 183), 34)], "props": []}

# ------------------------------------------------------------------ (e) círculos de brazos (frente)
D_PERSP = 130.0


def arm_pt(sh, side, rho, psi, length):
    r, p = math.radians(rho), math.radians(psi)
    d = (side * math.cos(r), -math.sin(r) * math.cos(p), math.sin(r) * math.sin(p))
    x, y, z = d[0] * length, d[1] * length, d[2] * length
    s = 1.0 / (1.0 - z / D_PERSP)
    return (sh[0] + x * s, sh[1] + y * s)


_arm = []
_SH_Y = 146 - 44 - 0
for i in range(96):
    psi = 360.0 * 6 * i / 96
    rho = 8 + 26 * math.sin(math.pi * i / 96) ** 2
    p = dict(hip_y=146, th=3, sn=3)
    for name, side in (("r", 1), ("l", -1)):
        sh = (CX + side * 17, _SH_Y)
        p["ep_" + name] = arm_pt(sh, side, rho, psi, 26)
        p["hp_" + name] = arm_pt(sh, side, rho, psi, 50)
    _arm.append(p)
ARM_CIRCLES = {"view": "front", "keys": _arm, "props": [], "loop": True, "steps": 1, "frame_ms": 50, "hold_ms": 50}

# ------------------------------------------------------------------ (f) rotación torácica (cenital)
_TR = dict(cx=128, cy=130, legs="stand", fl=(-14, 6), fr=(14, 6), sa=20, fa=-95)
THORACIC = {
    "view": "top", "steps": 14, "hold_ms": 150,
    "keys": [dict(_TR, rot=-52), dict(_TR, rot=52)],
    "props": [{"t": "line", "a": (119, 137), "b": (137, 137), "w": 9, "c": "bench", "round": True}],   # pelvis fija
}

# ------------------------------------------------------------------ (g) retracción escapular (cenital)
_SR = dict(cx=128, cy=130, legs="stand", fl=(-9, 8), fr=(9, 8), head_dy=-1)
SCAP = {
    "view": "top",
    "keys": [dict(_SR, sa=8, fa=8, shw=19, shy=-2), dict(_SR, sa=100, fa=12, shw=13, shy=5)],
    "props": [],
}

SPECS = {
    "hip-circle-standing": HIP_CIRCLE,
    "leg-swing-side": LEG_SWING,
    "half-kneeling-hip-rock": HALF_KNEEL,
    "bodyweight-squat": SQUAT,
    "arm-circles": ARM_CIRCLES,
    "thoracic-rotation": THORACIC,
    "scapular-retraction": SCAP,
}
