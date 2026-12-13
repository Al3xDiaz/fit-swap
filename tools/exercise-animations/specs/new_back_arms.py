# Espalda y brazos (nuevos). Vista lateral mirando a la derecha salvo smith-shrug (frontal).
FLOOR = 214
STAND = dict(ft=(118, FLOOR - 2), ft_f=(110, FLOOR - 2), kb=1, kb_f=1)  # de pie, pies fijos al suelo
_OKR = "barra del Smith: une ambas manos, riel fijo"

SPECS = {
    # Jalón agarre neutro: sentado, muslos bajo la rodillera, asa en V colgada del cable; baja hasta el
    # pecho con los codos hacia abajo y atrás.
    "neutral-grip-pulldown": {
        "supported": "sentado en la máquina con rodilleras",
        "keys": [
            dict(root=(104, 177), torso=-4, ft=(142, 212), ft_f=(148, 212), kb=1, kb_f=1,
                 hd=(120, 92), hd_f=(122, 92), eb=-1, eb_f=-1),
            dict(root=(104, 177), torso=-10, ft=(142, 212), ft_f=(148, 212), kb=1, kb_f=1,
                 hd=(118, 112), hd_f=(120, 112), eb=-1, eb_f=-1),
            dict(root=(104, 177), torso=-18, ft=(142, 212), ft_f=(148, 212), kb=1, kb_f=1,
                 hd=(108, 134), hd_f=(110, 134), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "rect", "x": 196, "y": 24, "w": 10, "h": 190, "c": "bench"},
            {"t": "rect", "x": 118, "y": 20, "w": 88, "h": 8, "c": "bench"},
            {"t": "circle", "at": (121, 33), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (121, 38), "b": ("hand", 0, -9), "w": 2, "c": "prop"},      # cable al asa
            {"t": "line", "a": ("hand", 0, -9), "b": ("hand", 0, 3), "w": 3, "c": "prop", "front": True},  # asa V (de canto)
            {"t": "line", "a": ("hand", -5, -9), "b": ("hand", 5, -9), "w": 3, "c": "prop", "front": True},
            {"t": "rect", "x": 82, "y": 185, "w": 50, "h": 8, "c": "bench"},
            {"t": "rect", "x": 104, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 116, "y": 160, "w": 38, "h": 7, "c": "bench", "r": 3},
            {"t": "rect", "x": 152, "y": 160, "w": 6, "h": 54, "c": "bench"},
        ],
    },

    # Dominada libre: colgado de la barra con rodillas flexionadas hacia atrás; el cuerpo sube hasta pasar la
    # barbilla por la barra y baja con los brazos casi extendidos.
    "pull-up": {
        "supported": "colgado de la barra, sin apoyo en el suelo",
        "keys": [
            dict(root=(116, 136), torso=-3, thigh=8, shin=-58, foot=-85, thigh_f=12, shin_f=-52, foot_f=-85,
                 hd=(120, 44), hd_f=(122, 44), eb=-1, eb_f=-1),
            dict(root=(115, 114), torso=-8, thigh=8, shin=-58, foot=-85, thigh_f=12, shin_f=-52, foot_f=-85,
                 hd=(120, 44), hd_f=(122, 44), eb=-1, eb_f=-1),
            dict(root=(115, 92), torso=-12, thigh=8, shin=-58, foot=-85, thigh_f=12, shin_f=-52, foot_f=-85,
                 hd=(120, 44), hd_f=(122, 44), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "rect", "x": 152, "y": 30, "w": 10, "h": 184, "c": "bench"},
            {"t": "rect", "x": 124, "y": 40, "w": 30, "h": 6, "c": "bench"},
            {"t": "line", "a": (106, 44), "b": (136, 44), "w": 4, "c": "prop", "front": True},
        ],
    },

    # Remo con barra: bisagra de cadera ~50 grados, rodillas apenas flexionadas, espalda recta, pies fijos; la barra
    # parte colgando a brazos casi estirados por DEBAJO de la rodilla (el disco cuelga hasta la mitad de la espinilla) y
    # sube ~37 px hasta el abdomen con los codos hacia atras.
    "barbell-row": {
        "keys": [
            dict(root=(85, 158), torso=54, head=-24, ft=(109, 212), ft_f=(115, 212), kb=1, kb_f=1,
                 hd=(121, 181), hd_f=(123, 181), eb=-1, eb_f=-1),
            dict(root=(85, 158), torso=54, head=-24, ft=(109, 212), ft_f=(115, 212), kb=1, kb_f=1,
                 hd=(116, 164), hd_f=(118, 164), eb=-1, eb_f=-1),
            dict(root=(85, 158), torso=54, head=-24, ft=(109, 212), ft_f=(115, 212), kb=1, kb_f=1,
                 hd=(109, 145), hd_f=(111, 145), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "circle", "at": ("hand", 0, 0), "r": 15, "c": "plate"},
            {"t": "circle", "at": ("hand", 0, 0), "r": 4, "c": "bench"},
            {"t": "line", "a": ("hand", -2, 0), "b": ("hand", 2, 0), "w": 5, "c": "prop", "front": True},
        ],
    },

    # Curl martillo en polea con cuerda: de pie, codos pegados, agarre neutro; el cable sale de la polea baja.
    "cable-rope-hammer-curl": {
        "keys": [
            dict(root=(116, 148), torso=0, uarm=4, farm=8, uarm_f=-2, farm_f=3, **STAND),
            dict(root=(116, 148), torso=0, uarm=9, farm=78, uarm_f=3, farm_f=80, **STAND),
            dict(root=(116, 148), torso=0, uarm=14, farm=152, uarm_f=8, farm_f=154, **STAND),
        ],
        "props": [
            {"t": "rect", "x": 186, "y": 190, "w": 10, "h": 24, "c": "bench"},
            {"t": "circle", "at": (191, 200), "r": 6, "c": "plate", "fill": False},
            # cable de la polea baja + cuerda COLINEAL (anillo, dos cabos que pasan por el puno y topes), sin nada perpendicular
            {"t": "cablerope", "src": (191, 200), "at": "hand", "ring": 14, "tail": 10, "front": True},
        ],
    },

    # Encogimientos en Smith (frontal): barra delante de los muslos sujeta con brazos estirados; los hombros
    # suben unidos al torso y la barra sube con ellos por los rieles.
    "smith-shrug": {
        "view": "front",
        "small_rom": "el encogimiento real mide pocos centímetros; no se puede exagerar sin romper la anatomía",
        "keys": [
            dict(hip_y=148, th=3, sn=3, ua=12, fa=12, shr=0),
            dict(hip_y=148, th=3, sn=3, ua=12, fa=12, shr=12),
        ],
        "props": [
            {"t": "rect", "x": 62, "y": 120, "w": 8, "h": 94, "c": "bench"},        # rieles del Smith
            {"t": "rect", "x": 186, "y": 120, "w": 8, "h": 94, "c": "bench"},
            {"t": "line", "a": ("hand_l", -28, 4), "b": ("hand_r", 28, 4), "w": 4, "c": "prop", "front": True, "ok": _OKR},
            {"t": "circle", "at": ("hand_l", -27, 4), "r": 7, "c": "plate", "front": True},
            {"t": "circle", "at": ("hand_r", 27, 4), "r": 7, "c": "plate", "front": True},
        ],
    },

    # Curl inverso en polea: agarre prono (dorso de la mano arriba), codos pegados, recorrido algo más corto.
    "cable-reverse-curl": {
        "keys": [
            dict(root=(116, 148), torso=0, uarm=5, farm=10, uarm_f=-2, farm_f=3, **STAND),
            dict(root=(116, 148), torso=0, uarm=8, farm=66, uarm_f=3, farm_f=70, **STAND),
            dict(root=(116, 148), torso=0, uarm=12, farm=118, uarm_f=8, farm_f=122, **STAND),
        ],
        "props": [
            {"t": "rect", "x": 186, "y": 190, "w": 10, "h": 24, "c": "bench"},
            {"t": "circle", "at": (191, 200), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (191, 200), "b": ("hand", 0, -6), "w": 2, "c": "prop"},
            # barra recta vista de punta (aro sobre el dorso de la mano), el cable engancha en su centro
            {"t": "circle", "at": ("hand", 0, -6), "r": 6, "c": "plate", "fill": False, "front": True},
            {"t": "circle", "at": ("hand", 0, -6), "r": 2, "c": "prop", "front": True},
        ],
    },

    # Curl de bíceps en máquina (posición neutra): sentado con la espalda en el respaldo, el brazo cuelga VERTICAL
    # junto al torso (codo pegado al costado, sin inclinación) y sólo el antebrazo sube en arco, con la mano en el
    # asa de la palanca que pivota a la altura del codo.
    "machine-bicep-curl": {
        "supported": "sentado en la máquina con la espalda en el respaldo",
        "keys": [
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=0, farm=72, uarm_f=0, farm_f=76),
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=0, farm=112, uarm_f=0, farm_f=116),
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=0, farm=152, uarm_f=0, farm_f=156),
        ],
        "props": [
            {"t": "rect", "x": 80, "y": 185, "w": 50, "h": 8, "c": "bench"},        # asiento
            {"t": "rect", "x": 100, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 88, "y": 104, "w": 6, "h": 82, "c": "bench", "r": 3},  # respaldo vertical
            {"t": "rect", "x": 136, "y": 150, "w": 8, "h": 64, "c": "bench"},       # columna con el pivote a la altura del codo
            {"t": "circle", "at": (100, 159), "r": 5, "c": "bench", "fill": False},  # eje de la palanca (junto al codo)
            {"t": "line", "a": (100, 159), "b": "hand", "w": 3, "c": "bench"},      # palanca que gira con el antebrazo
            {"t": "rect", "x": 120, "y": 208, "w": 40, "h": 6, "c": "bench"},       # base
            {"t": "circle", "at": "hand", "r": 3.5, "c": "prop", "front": True},    # asa vista de punta
        ],
    },
}
