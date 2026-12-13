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

    # Remo con barra: bisagra de cadera ~45 grados, espalda recta, pies fijos; la barra va de las rodillas
    # hacia el abdomen con los codos hacia atrás.
    "barbell-row": {
        "keys": [
            dict(root=(92, 150), torso=45, head=-22, ft=(114, 212), ft_f=(120, 212), kb=1, kb_f=1,
                 hd=(124, 164), hd_f=(126, 164), eb=-1, eb_f=-1),
            dict(root=(92, 150), torso=45, head=-22, ft=(114, 212), ft_f=(120, 212), kb=1, kb_f=1,
                 hd=(118, 154), hd_f=(120, 154), eb=-1, eb_f=-1),
            dict(root=(92, 150), torso=45, head=-22, ft=(114, 212), ft_f=(120, 212), kb=1, kb_f=1,
                 hd=(112, 145), hd_f=(114, 145), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "circle", "at": ("hand", 0, 0), "r": 13, "c": "plate"},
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
            {"t": "line", "a": (191, 200), "b": ("hand", 0, 0), "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", 0, -7), "b": ("hand", 0, 6), "w": 4, "c": "prop", "front": True},   # cuerda, extremo vertical
            {"t": "circle", "at": ("hand", 0, 7), "r": 3, "c": "plate", "front": True},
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
            {"t": "rect", "x": 62, "y": 40, "w": 8, "h": 174, "c": "bench"},        # rieles del Smith
            {"t": "rect", "x": 186, "y": 40, "w": 8, "h": 174, "c": "bench"},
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
            {"t": "line", "a": ("hand", -13, -6), "b": ("hand", 13, -6), "w": 4, "c": "prop", "front": True},
            {"t": "circle", "at": ("hand", 0, -1), "r": 5, "c": "body", "front": True},
        ],
    },

    # Curl de bíceps en máquina (predicador): sentado, brazos sobre el cojín inclinado, codos fijos;
    # sólo los antebrazos suben hacia los hombros.
    "machine-bicep-curl": {
        "supported": "sentado en la máquina con los brazos sobre el cojín",
        "keys": [
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=50, farm=62, uarm_f=52, farm_f=64),
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=50, farm=112, uarm_f=52, farm_f=114),
            dict(root=(100, 177), torso=0, ft=(140, 212), ft_f=(146, 212), kb=1, kb_f=1,
                 uarm=50, farm=166, uarm_f=52, farm_f=168),
        ],
        "props": [
            {"t": "rect", "x": 80, "y": 185, "w": 50, "h": 8, "c": "bench"},        # asiento
            {"t": "rect", "x": 100, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 90, "y": 104, "w": 6, "h": 82, "c": "bench", "r": 3},  # respaldo
            {"t": "poly", "pts": [(107, 136), (110, 133), (136, 156), (131, 163)], "c": "bench"},   # cojín predicador
            {"t": "rect", "x": 130, "y": 160, "w": 6, "h": 54, "c": "bench"},       # columna
            {"t": "rect", "x": 120, "y": 208, "w": 40, "h": 6, "c": "bench"},       # base
            {"t": "line", "a": ("hand", 0, -8), "b": ("hand", 0, 8), "w": 4, "c": "prop", "front": True},  # asa
        ],
    },
}
