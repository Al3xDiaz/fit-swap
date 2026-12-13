"""Correcciones tras la auditoría visual (se cargan al final y pisan a las anteriores)."""
import math


def _two_bone(S, H, l1=26, l2=24, bend=-1):
    """Codo para que el brazo (l1, l2) vaya del hombro S a la mano fija H; bend=-1 dobla hacia atrás."""
    dx, dy = H[0] - S[0], H[1] - S[1]
    d = math.hypot(dx, dy)
    a = (l1 * l1 - l2 * l2 + d * d) / (2 * d)
    h = math.sqrt(max(l1 * l1 - a * a, 0))
    ux, uy = dx / d, dy / d
    E = (S[0] + a * ux + bend * h * (-uy), S[1] + a * uy + bend * h * ux)
    ang = lambda v: math.degrees(math.atan2(v[0], v[1]))
    return ang((E[0] - S[0], E[1] - S[1])), ang((H[0] - E[0], H[1] - E[1]))


def _dip_pose(shoulder_y, torso):
    H = (150, 140)
    S = (146 - (140 - shoulder_y) * 0.0 + (-3 if shoulder_y > 95 else 0), shoulder_y)
    t = math.radians(torso)
    root = (S[0] - math.sin(t) * 44, S[1] + math.cos(t) * 44)
    ua, fa = _two_bone(S, H)
    return dict(root=root, torso=torso, uarm=ua, farm=fa, thigh=8, shin=-72, thigh_f=8, shin_f=-72)


SPECS = {
    # Fondos asistidos: manos fijas en las barras; sube y baja el cuerpo flexionando los codos; rodillas en la almohadilla.
    "assisted-dip-machine": {
        "keys": [_dip_pose(92, 4), _dip_pose(116, 22)],
        "props": [
            {"t": "rect", "x": 138, "y": 138, "w": 40, "h": 6, "c": "prop"},
            {"t": "rect", "x": 176, "y": 138, "w": 8, "h": 76, "c": "bench"},
            {"t": "poly", "pts": [("knee", -6, 2), ("knee", 14, 2), ("knee", 14, 10), ("knee", -6, 10)], "c": "prop", "front": True},
            {"t": "line", "a": ("knee", 4, 10), "b": ("knee", 4, 214 - 0), "w": 5, "c": "bench"},
        ],
    },
    "hip-abductor-machine": {
        "view": "front",
        "keys": [dict(hip_y=168, legs=0.6, th=2, sn=2, ua=20, fa=20), dict(hip_y=168, legs=0.6, th=58, sn=38, ua=20, fa=20)],
        "props": [
            {"t": "rect", "x": 98, "y": 176, "w": 60, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 118, "w": 40, "h": 58, "c": "bench", "r": 4},
            {"t": "circle", "at": "knee_r", "r": 8, "c": "prop"},
            {"t": "circle", "at": "knee_l", "r": 8, "c": "prop"},
        ],
    },
    "hip-adductor-machine": {
        "view": "front",
        "keys": [dict(hip_y=168, legs=0.6, th=58, sn=38, ua=20, fa=20), dict(hip_y=168, legs=0.6, th=2, sn=2, ua=20, fa=20)],
        "props": [
            {"t": "rect", "x": 98, "y": 176, "w": 60, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 118, "w": 40, "h": 58, "c": "bench", "r": 4},
            {"t": "circle", "at": "knee_r", "r": 8, "c": "prop"},
            {"t": "circle", "at": "knee_l", "r": 8, "c": "prop"},
        ],
    },
}
