# Vista CENITAL (cámara desde arriba, engine_top.py): aperturas en el plano horizontal. La figura mira hacia
# arriba de la pantalla. Ver el docstring de engine_top.py para los parámetros de pose.
CX, CY = 128, 130
SHOK = "palanca de la máquina: va del eje del hombro al codo/mano"


def _arm(sa, fa, **kw):
    return dict(cx=CX, cy=CY, sa=sa, fa=fa, **kw)


# Pec deck (mariposa) con pads de antebrazo: sentado con la espalda en el respaldo, codos a la altura del hombro
# y flexión de codo fija ~90° (antebrazo VERTICAL apoyado en el pad, se ve como un punto). Los codos barren el
# arco horizontal: abiertos (brazos en el plano de los hombros, sin ir más atrás) -> juntos delante del pecho.
_PD = dict(legs="sit", fe=82, head_dy=0)
PECDECK = {
    "keys": [
        _arm(88, 88, **_PD),
        _arm(35, 35, **_PD),
        _arm(-18, -18, **_PD),
    ],
    "props": [
        {"t": "rect", "x": CX - 28, "y": CY + 12, "w": 56, "h": 12, "c": "bench", "r": 5},     # respaldo
        {"t": "rect", "x": CX - 7, "y": CY + 24, "w": 14, "h": 24, "c": "bench"},             # columna central
        {"t": "circle", "at": (CX + 17, CY), "r": 8, "c": "bench"},                           # ejes de giro (a la
        {"t": "circle", "at": (CX - 17, CY), "r": 8, "c": "bench"},                           # altura de los hombros)
        {"t": "line", "a": "shoulder_r", "b": "elbow_r", "w": 13, "c": "bench", "round": True, "ok": SHOK},
        {"t": "line", "a": "shoulder_l", "b": "elbow_l", "w": 13, "c": "bench", "round": True, "ok": SHOK},
        {"t": "line", "a": "elbow_r", "b": "hand_r", "w": 10, "c": "prop", "round": True, "front": True, "ok": "pad"},
        {"t": "line", "a": "elbow_l", "b": "hand_l", "w": 10, "c": "prop", "round": True, "front": True, "ok": "pad"},
    ],
}

# Pájaros en máquina (reverse pec deck): de frente a la máquina, pecho contra el cojín. Brazos casi rectos
# (codo con ~15° de flexión FIJA) a la altura de los hombros: de delante del cuerpo hacia los lados, hasta
# quedar en línea con el torso (sin pasar mucho hacia atrás).
_RV = dict(legs="sit", head_dy=-3)
REVERSE = {
    "keys": [
        _arm(0, -15, **_RV),
        _arm(34, 19, **_RV),
        _arm(66, 51, **_RV),
        _arm(95, 80, **_RV),
    ],
    "props": [
        {"t": "rect", "x": CX - 26, "y": CY - 24, "w": 52, "h": 14, "c": "bench", "r": 6, "mid": True},   # cojín de pecho
        {"t": "rect", "x": CX - 8, "y": CY - 46, "w": 16, "h": 24, "c": "bench"},                          # columna
        {"t": "line", "a": "shoulder_r", "b": "hand_r", "w": 12, "c": "bench", "round": True, "ok": SHOK},
        {"t": "line", "a": "shoulder_l", "b": "hand_l", "w": 12, "c": "bench", "round": True, "ok": SHOK},
        {"t": "circle", "at": "hand_r", "r": 5, "c": "prop", "front": True},
        {"t": "circle", "at": "hand_l", "r": 5, "c": "prop", "front": True},
    ],
}

# Cruce de poleas a media altura: de pie en zancada, torso algo inclinado, brazos casi rectos (~12° de flexión
# fija). Las manos barren un arco horizontal desde los lados (a la altura de los hombros) hasta juntarse delante
# del pecho; cada cable va de su polea a su mano y se mantiene tenso.
_PX, _PY = 84, 8
_CR = dict(legs="stand", fl=(-10, 21), fr=(10, -14), head_dy=-4)
CROSS = {
    "keys": [
        _arm(88, 76, **_CR),
        _arm(40, 28, **_CR),
        _arm(-12, -24, **_CR),
    ],
    "props": [
        {"t": "rect", "x": CX - _PX - 12, "y": CY + _PY - 16, "w": 14, "h": 32, "c": "bench", "r": 4},   # torres
        {"t": "rect", "x": CX + _PX - 2, "y": CY + _PY - 16, "w": 14, "h": 32, "c": "bench", "r": 4},
        {"t": "circle", "at": (CX - _PX, CY + _PY), "r": 5, "c": "plate"},                                 # poleas
        {"t": "circle", "at": (CX + _PX, CY + _PY), "r": 5, "c": "plate"},
        {"t": "line", "a": (CX + _PX, CY + _PY), "b": "hand_r", "w": 1.6, "c": "prop"},
        {"t": "line", "a": (CX - _PX, CY + _PY), "b": "hand_l", "w": 1.6, "c": "prop"},
        {"t": "circle", "at": "hand_r", "r": 4, "c": "prop", "front": True},
        {"t": "circle", "at": "hand_l", "r": 4, "c": "prop", "front": True},
    ],
}

SPECS = {
    "pec-deck-fly": {**PECDECK, "view": "top", "supported": "sentado en la máquina"},
    "reverse-pec-deck": {**REVERSE, "view": "top", "supported": "sentado, pecho contra el cojín"},
    "mid-cable-crossover": {**CROSS, "view": "top"},
}
