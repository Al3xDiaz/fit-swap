# Espalda y bíceps. Vista lateral (mirando a la derecha) salvo reverse-pec-deck, face-pull y dumbbell-shrug (frontal).
# Convenciones: pies/manos fijos con IK (ft/hd); en los curls la mano NO está fija a nada (el peso viaja con ella),
# así que el brazo usa ángulos absolutos con el codo pegado al costado: el antebrazo describe un arco real.
FLOOR = 214


def _hbar(w=12, th=4):
    """Barra vista de lado: trazo horizontal centrado en la mano."""
    return {"t": "line", "a": ("hand", -w, 0), "b": ("hand", w, 0), "w": th, "c": "prop", "front": True}


STAND = dict(ft=(118, FLOOR - 2), ft_f=(110, FLOOR - 2), kb=1, kb_f=1)  # de pie, pies fijos al suelo


SPECS = {
    # Jalón al pecho agarre ancho: sentado, muslos bajo el rodillo, barra baja desde arriba hasta la clavícula,
    # codos hacia abajo/atrás, pecho sacado (leve inclinación atrás).
    "wide-lat-pulldown": {
        "supported": "sentado en la máquina con rodilleras",
        "keys": [
            dict(root=(104, 177), torso=-4, ft=(142, 212), ft_f=(148, 212), kb=1, kb_f=1,
                 hd=(118, 92), hd_f=(120, 92), eb=-1, eb_f=-1),
            dict(root=(104, 177), torso=-18, ft=(142, 212), ft_f=(148, 212), kb=1, kb_f=1,
                 hd=(106, 133), hd_f=(108, 133), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "rect", "x": 196, "y": 57, "w": 10, "h": 157, "c": "bench"},       # torre (alta lo justo para quedar en cuadro)
            {"t": "rect", "x": 118, "y": 57, "w": 88, "h": 8, "c": "bench"},        # viga superior
            {"t": "circle", "at": (121, 70), "r": 5, "c": "plate", "fill": False},   # polea
            {"t": "line", "a": (121, 75), "b": "hand", "w": 2, "c": "prop"},        # cable a la barra
            {"t": "rect", "x": 82, "y": 185, "w": 50, "h": 8, "c": "bench"},        # asiento
            {"t": "rect", "x": 104, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 124, "y": 163, "w": 24, "h": 7, "c": "bench", "r": 3},  # rodillera sobre muslos
            {"t": "line", "a": (146, 166), "b": (198, 142), "w": 5, "c": "bench"},     # brazo de la rodillera hasta la torre
            _hbar(15, 4),
            {"t": "line", "a": ("hand", -15, 0), "b": ("hand", -15, 5), "w": 3, "c": "prop", "front": True},
            {"t": "line", "a": ("hand", 15, 0), "b": ("hand", 15, 5), "w": 3, "c": "prop", "front": True},
        ],
    },

    # Remo en máquina con apoyo de pecho: pecho contra el cojín, manos en las asas al frente, codos atrás.
    "chest-supported-machine-row": {
        "supported": "sentado con el pecho apoyado en la máquina",
        "keys": [
            dict(root=(96, 177), torso=14, ft=(132, 212), ft_f=(138, 212), kb=1, kb_f=1,
                 uarm=65, farm=85, uarm_f=69, farm_f=88),
            dict(root=(96, 177), torso=14, ft=(132, 212), ft_f=(138, 212), kb=1, kb_f=1,
                 uarm=22, farm=84, uarm_f=26, farm_f=86),
            dict(root=(96, 177), torso=14, ft=(132, 212), ft_f=(138, 212), kb=1, kb_f=1,
                 uarm=-20, farm=80, uarm_f=-16, farm_f=82),
        ],
        "props": [
            {"t": "rect", "x": 72, "y": 185, "w": 46, "h": 8, "c": "bench"},           # asiento
            {"t": "rect", "x": 94, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 118, "y": 100, "w": 10, "h": 48, "c": "bench", "r": 5}, # cojín de pecho (separado del torso)
            {"t": "rect", "x": 134, "y": 140, "w": 8, "h": 74, "c": "bench"},          # columna
            {"t": "rect", "x": 150, "y": 205, "w": 40, "h": 9, "c": "bench"},          # base
            {"t": "line", "a": ("hand", 0, -9), "b": ("hand", 0, 9), "w": 4, "c": "prop", "front": True},  # asa vista de lado
        ],
    },

    # Remo sentado en polea baja: pies en la plataforma, rodillas ligeramente flexionadas, espalda recta;
    # el asa viaja horizontal hacia el abdomen con los codos pegados.
    "seated-cable-row": {
        "supported": "sentado en el suelo/banco con los pies en la plataforma",
        "keys": [
            dict(root=(90, 178), torso=12, ft=(142, 198), ft_f=(146, 198), foot=70, kb=1, kb_f=1,
                 hd=(138, 154), hd_f=(140, 154), eb=-1, eb_f=-1),
            dict(root=(90, 178), torso=-4, ft=(142, 198), ft_f=(146, 198), foot=70, kb=1, kb_f=1,
                 hd=(112, 154), hd_f=(114, 154), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "rect", "x": 60, "y": 185, "w": 60, "h": 8, "c": "bench"},           # asiento / banco
            {"t": "rect", "x": 80, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 150, "y": 200, "w": 30, "h": 14, "c": "bench"},         # plataforma de pies
            {"t": "rect", "x": 206, "y": 140, "w": 10, "h": 74, "c": "bench"},         # torre de polea
            {"t": "circle", "at": (208, 154), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (203, 154), "b": "hand", "w": 2, "c": "prop"},           # cable horizontal
            {"t": "line", "a": ("hand", 0, -10), "b": ("hand", 0, 10), "w": 5, "c": "prop", "front": True},
        ],
    },

    # Remo a una mano: mano contraria apoyada en el banco, rodilla contraria sobre el banco, espalda casi
    # horizontal; la mancuerna sube hacia la cadera con el codo pegado, no se gira el tronco.
    "one-arm-dumbbell-row": {
        "supported": "mano y rodilla apoyadas en el banco",
        "keys": [
            dict(root=(84, 147), torso=72, head=-22, ft=(76, 212), kb=1,
                 hd=(125, 177), eb=-1, hd_f=(128, 183), eb_f=-1,
                 thigh_f=22, shin_f=-92, foot_f=-90),
            dict(root=(84, 147), torso=72, head=-22, ft=(76, 212), kb=1,
                 hd=(98, 150), eb=-1, hd_f=(128, 183), eb_f=-1,
                 thigh_f=22, shin_f=-92, foot_f=-90),
        ],
        "props": [
            {"t": "rect", "x": 56, "y": 184, "w": 90, "h": 9, "c": "bench"},
            {"t": "rect", "x": 62, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 134, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "line", "a": ("hand", -9, 0), "b": ("hand", 9, 0), "w": 4, "c": "prop", "front": True},
            {"t": "dumbbell", "at": ("hand", 9, 0), "front": True},
            {"t": "dumbbell", "at": ("hand", -9, 0), "front": True},
        ],
    },

    # Jalón con brazos rectos: de pie frente a la polea alta, ligera inclinación, brazos casi rectos
    # bajan en arco desde arriba-adelante hasta los muslos.
    "straight-arm-pulldown": {
        "keys": [
            dict(root=(96, 147), torso=26, head=-10, ft=(98, 212), ft_f=(114, 212), kb=1, kb_f=1,
                 uarm=120, farm=116, uarm_f=124, farm_f=120),
            dict(root=(96, 147), torso=30, head=-10, ft=(98, 212), ft_f=(114, 212), kb=1, kb_f=1,
                 uarm=14, farm=8, uarm_f=18, farm_f=12),
        ],
        "props": [
            {"t": "rect", "x": 192, "y": 24, "w": 10, "h": 190, "c": "bench"},
            {"t": "rect", "x": 160, "y": 20, "w": 42, "h": 8, "c": "bench"},
            {"t": "circle", "at": (166, 34), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (166, 40), "b": "hand", "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", -10, 0), "b": ("hand", 10, 0), "w": 4, "c": "prop", "front": True},
        ],
    },

    # Face pull (frontal): polea a la altura de la cara; arranca con brazos al frente y tira la cuerda hacia la
    # cara abriendo los codos altos (a la altura de los hombros) y dejando las manos junto a las orejas.
    "face-pull": {
        "view": "front",
        "keys": [
            dict(hip_y=148, th=3, sn=3, ua=70, fa=80),
            dict(hip_y=148, th=3, sn=3, ua=105, fa=245),
        ],
        "props": [
            # extremos de la cuerda en las manos (la polea queda delante de la cámara: no se dibuja)
            {"t": "circle", "at": "hand_r", "r": 4, "c": "prop", "front": True},
            {"t": "circle", "at": "hand_l", "r": 4, "c": "prop", "front": True},
        ],
    },

    # Pájaros en máquina (reverse pec deck, frontal): sentado frente al cojín; brazos delante -> se abren
    # hacia los lados a la altura de los hombros.
    "reverse-pec-deck": {
        "view": "front",
        "supported": "sentado en la máquina, pecho contra el cojín",
        "keys": [
            dict(hip_y=170, legs=0.5, th=6, sn=2, ua=75, fa=-100),
            dict(hip_y=170, legs=0.5, th=6, sn=2, ua=84, fa=-60),
            dict(hip_y=170, legs=0.5, th=6, sn=2, ua=90, fa=90),
        ],
        "props": [
            {"t": "rect", "x": 98, "y": 177, "w": 60, "h": 8, "c": "bench"},        # asiento
            {"t": "rect", "x": 118, "y": 185, "w": 20, "h": 29, "c": "bench"},      # pedestal
            {"t": "rect", "x": 108, "y": 100, "w": 40, "h": 54, "c": "bench", "r": 6},  # cojín de pecho
            {"t": "line", "a": (128, 118), "b": "hand_r", "w": 6, "c": "bench", "ok": "brazo de la máquina con pivote fijo"},
            {"t": "line", "a": (128, 118), "b": "hand_l", "w": 6, "c": "bench", "ok": "brazo de la máquina con pivote fijo"},
            {"t": "circle", "at": "hand_r", "r": 5, "c": "prop", "front": True},
            {"t": "circle", "at": "hand_l", "r": 5, "c": "prop", "front": True},
        ],
    },

    # Curl con barra EZ (agarre supino): de pie, codos pegados a las costillas, sólo gira el antebrazo.
    "ez-bar-curl": {
        "keys": [
            dict(root=(116, 148), torso=0, uarm=5, farm=10, uarm_f=-2, farm_f=3, **STAND),
            dict(root=(116, 148), torso=0, uarm=9, farm=156, uarm_f=5, farm_f=158, **STAND),
        ],
        "props": [
            # barra EZ vista de lado (de punta): disco macizo en la palma (agarre supino, barra bajo los dedos)
            {"t": "circle", "at": ("hand", 0, 2), "r": 5, "c": "plate", "front": True},
        ],
    },

    # Curl inclinado con mancuernas: banco a ~60°, brazos cuelgan por detrás del tronco (máximo estiramiento)
    # y los antebrazos suben en arco con el codo fijo bajo el hombro.
    "incline-dumbbell-curl": {
        "supported": "sentado en banco inclinado",
        "keys": [
            dict(root=(106, 176), torso=-36, head=12, ft=(138, 212), ft_f=(144, 212), kb=1, kb_f=1,
                 uarm=2, farm=2, uarm_f=7, farm_f=7),
            dict(root=(106, 176), torso=-36, head=12, ft=(138, 212), ft_f=(144, 212), kb=1, kb_f=1,
                 uarm=14, farm=150, uarm_f=18, farm_f=136),
        ],
        "props": [
            {"t": "poly", "pts": [(99, 182), (63, 131), (57, 135), (93, 186)], "c": "bench"},  # respaldo
            {"t": "rect", "x": 98, "y": 183, "w": 52, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 191, "w": 6, "h": 23, "c": "bench"},
            {"t": "rect", "x": 58, "y": 160, "w": 6, "h": 54, "c": "bench"},
            {"t": "dumbbell", "at": "hand", "front": True},
            {"t": "dumbbell", "at": "hand_f"},
        ],
    },

    # Curl martillo (agarre neutro): se alterna brazo a brazo. La mancuerna se ve con el mango hacia
    # adelante/atrás (palma hacia el cuerpo), con discos en los extremos.
    "hammer-curl": {
        "keys": [
            dict(root=(116, 148), torso=0, uarm=16, farm=152, uarm_f=4, farm_f=8, **STAND),
            dict(root=(116, 148), torso=0, uarm=4, farm=8, uarm_f=16, farm_f=152, **STAND),
        ],
        "props": [
            {"t": "line", "a": ("hand", -9, 0), "b": ("hand", 9, 0), "w": 4, "c": "prop", "front": True},
            {"t": "circle", "at": ("hand", -9, 0), "r": 5, "c": "plate", "front": True},
            {"t": "circle", "at": ("hand", 9, 0), "r": 5, "c": "plate", "front": True},
            {"t": "line", "a": ("hand_f", -9, 0), "b": ("hand_f", 9, 0), "w": 4, "c": "prop"},
            {"t": "circle", "at": ("hand_f", -9, 0), "r": 5, "c": "plate"},
            {"t": "circle", "at": ("hand_f", 9, 0), "r": 5, "c": "plate"},
        ],
    },

    # Curl bayesiano en polea: de espaldas a la polea baja, el brazo parte por detrás del cuerpo (bíceps
    # estirado) y el antebrazo sube hasta el hombro con el codo atrasado; zancada ligera.
    "bayesian-cable-curl": {
        "keys": [
            dict(root=(124, 149), torso=6, ft=(140, 212), ft_f=(104, 212), kb=1, kb_f=1,
                 uarm=-40, farm=-44, uarm_f=-6, farm_f=-4),
            dict(root=(124, 149), torso=6, ft=(140, 212), ft_f=(104, 212), kb=1, kb_f=1,
                 uarm=-18, farm=146, uarm_f=-6, farm_f=-4),
        ],
        "props": [
            {"t": "rect", "x": 10, "y": 150, "w": 12, "h": 64, "c": "bench"},       # torre
            {"t": "circle", "at": (26, 200), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (26, 200), "b": "hand", "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", 0, -8), "b": ("hand", 0, 8), "w": 4, "c": "prop", "front": True},
        ],
    },

    # Encogimientos con mancuernas (frontal): de pie, brazos estirados con mancuernas a los lados; los
    # hombros suben hacia las orejas y bajan. (Amplificado: ver notas sobre el torso.)
    "dumbbell-shrug": {
        "view": "front",
        "small_rom": "el encogimiento real mide pocos centímetros; no se puede exagerar sin romper la anatomía",
        "keys": [
            dict(hip_y=148, th=3, sn=3, ua=5, fa=5, shr=0),
            dict(hip_y=148, th=3, sn=3, ua=5, fa=5, shr=8),
        ],
        "props": [
            {"t": "dumbbell", "at": ("hand_r", 0, 6), "front": True},
            {"t": "dumbbell", "at": ("hand_l", 0, 6), "front": True},
            {"t": "circle", "at": ("hand_r", 0, 6), "r": 2.5, "c": "bench", "front": True},   # extremo del mango visto de frente
            {"t": "circle", "at": ("hand_l", 0, 6), "r": 2.5, "c": "bench", "front": True},
        ],
    },

    # Curl inverso con barra EZ: agarre prono (dorso de la mano hacia arriba), muñeca recta, la barra queda
    # SOBRE la mano, recorrido más corto y sin pasar de ~110° de flexión (trabaja braquiorradial/antebrazo).
    "reverse-ez-curl": {
        "keys": [
            dict(root=(116, 148), torso=0, uarm=5, farm=10, uarm_f=-2, farm_f=3, **STAND),
            dict(root=(116, 148), torso=0, uarm=8, farm=118, uarm_f=5, farm_f=122, **STAND),
        ],
        "props": [
            # barra vista de lado (de punta), agarre prono: aro de contorno SOBRE el dorso de la mano
            {"t": "circle", "at": ("hand", 0, -5), "r": 7, "c": "plate", "fill": False, "front": True},
        ],
    },

    # Dominadas asistidas: manos fijas en la barra, rodillas sobre la plataforma que sube con el cuerpo;
    # el cuerpo sube verticalmente hasta pasar la barbilla por la barra.
    "assisted-pull-up-machine": {
        "supported": "colgado de la barra con las rodillas sobre la plataforma asistida",
        "keys": [
            dict(root=(116, 136), torso=-5, thigh=14, shin=-72, foot=-90, thigh_f=18, shin_f=-68, foot_f=-90,
                 hd=(120, 44), hd_f=(122, 44), eb=-1, eb_f=-1),
            dict(root=(115, 93), torso=-12, thigh=14, shin=-72, foot=-90, thigh_f=18, shin_f=-68, foot_f=-90,
                 hd=(120, 44), hd_f=(122, 44), eb=-1, eb_f=-1),
        ],
        "props": [
            {"t": "rect", "x": 152, "y": 30, "w": 10, "h": 184, "c": "bench"},      # columna
            {"t": "rect", "x": 124, "y": 40, "w": 30, "h": 6, "c": "bench"},        # soporte de la barra
            {"t": "line", "a": (106, 44), "b": (136, 44), "w": 4, "c": "prop", "front": True},   # barra (trazo horizontal)
            # plataforma de rodillas, unida a la columna, sube con el cuerpo
            {"t": "poly", "pts": [("knee", -12, 6), ("knee", 36, 6), ("knee", 36, 13), ("knee", -12, 13)], "c": "bench"},
        ],
    },
}
