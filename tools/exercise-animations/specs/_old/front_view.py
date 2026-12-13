"""Ejercicios laterales/frontales (vista de frente). La figura está centrada; "izq/der" = pantalla."""
SPECS = {
    # Elevaciones laterales: brazos cuelgan -> suben hacia los lados hasta la horizontal (codo apenas flexionado).
    "dumbbell-lateral-raise": {
        "view": "front",
        "keys": [dict(ua=8, fa=8), dict(ua=88, fa=80)],
        "props": [{"t": "dumbbell", "at": "hand_r"}, {"t": "dumbbell", "at": "hand_l"}],
    },
    # Elevación lateral en polea: una mano (derecha), el cable viene de la polea baja del lado opuesto.
    "cable-lateral-raise": {
        "view": "front",
        "keys": [dict(ua_r=10, fa_r=10, ua_l=6, fa_l=6), dict(ua_r=88, fa_r=82, ua_l=6, fa_l=6)],
        "props": [
            {"t": "rect", "x": 40, "y": 70, "w": 8, "h": 144, "c": "bench"},
            {"t": "line", "a": (44, 200), "b": "hand_r", "w": 3, "c": "prop"},
            {"t": "circle", "at": (44, 200), "r": 5, "c": "prop"},
            {"t": "dumbbell", "at": "hand_r"},
        ],
    },
    # Pec deck (aperturas): sentado de frente; brazos abiertos a los lados con codos a 90 -> se juntan al frente.
    "pec-deck-fly": {
        "view": "front",
        "keys": [dict(hip_y=170, legs=0.5, ua=88, fa=15), dict(hip_y=170, legs=0.5, ua=40, fa=-20)],
        "props": [
            {"t": "rect", "x": 100, "y": 176, "w": 56, "h": 8, "c": "bench"},
            {"t": "rect", "x": 112, "y": 118, "w": 32, "h": 58, "c": "bench", "r": 4},
            {"t": "rect", "x": 60, "y": 100, "w": 6, "h": 114, "c": "bench"},
            {"t": "rect", "x": 190, "y": 100, "w": 6, "h": 114, "c": "bench"},
            {"t": "circle", "at": "elbow_r", "r": 6, "c": "prop"},
            {"t": "circle", "at": "elbow_l", "r": 6, "c": "prop"},
        ],
    },
    # Pec deck inverso: sentado mirando el respaldo (de frente a la cámara): brazos al frente -> abiertos atrás.
    "reverse-pec-deck": {
        "view": "front",
        "keys": [dict(hip_y=170, legs=0.5, ua=40, fa=10, ua_r=40, ua_l=40), dict(hip_y=170, legs=0.5, ua=92, fa=92)],
        "props": [
            {"t": "rect", "x": 100, "y": 176, "w": 56, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 124, "w": 40, "h": 14, "c": "bench", "r": 4},
            {"t": "circle", "at": "hand_r", "r": 6, "c": "prop"},
            {"t": "circle", "at": "hand_l", "r": 6, "c": "prop"},
        ],
    },
    # Face pull: de frente, manos al frente -> codos abiertos a los lados a la altura de los hombros, manos junto a las orejas.
    "face-pull": {
        "view": "front",
        "keys": [dict(ua=35, fa=35, ua_r=35, ua_l=35), dict(ua=88, fa=160, fa_r=165, fa_l=165)],
        "props": [
            {"t": "line", "a": (128, 70), "b": "hand_r", "w": 3, "c": "prop"},
            {"t": "line", "a": (128, 70), "b": "hand_l", "w": 3, "c": "prop"},
            {"t": "circle", "at": (128, 66), "r": 5, "c": "prop"},
        ],
    },
    # Encogimientos: de pie, mancuernas colgando; los hombros suben hacia las orejas.
    "dumbbell-shrug": {
        "view": "front",
        "keys": [dict(ua=6, fa=6), dict(ua=6, fa=6, shr=14)],
        "props": [{"t": "dumbbell", "at": "hand_r"}, {"t": "dumbbell", "at": "hand_l"}],
    },
    # Abductores: sentado de frente, rodillas juntas -> se abren contra las almohadillas.
    "hip-abductor-machine": {
        "view": "front",
        "keys": [dict(hip_y=168, legs=0.55, th=0, sn=0, ua=20, fa=20), dict(hip_y=168, legs=0.55, th=38, sn=18, ua=20, fa=20)],
        "props": [
            {"t": "rect", "x": 98, "y": 176, "w": 60, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 118, "w": 40, "h": 58, "c": "bench", "r": 4},
            {"t": "circle", "at": "knee_r", "r": 7, "c": "prop"},
            {"t": "circle", "at": "knee_l", "r": 7, "c": "prop"},
        ],
    },
    # Aductores: rodillas abiertas -> se juntan.
    "hip-adductor-machine": {
        "view": "front",
        "keys": [dict(hip_y=168, legs=0.55, th=38, sn=18, ua=20, fa=20), dict(hip_y=168, legs=0.55, th=0, sn=0, ua=20, fa=20)],
        "props": [
            {"t": "rect", "x": 98, "y": 176, "w": 60, "h": 8, "c": "bench"},
            {"t": "rect", "x": 108, "y": 118, "w": 40, "h": 58, "c": "bench", "r": 4},
            {"t": "circle", "at": "knee_r", "r": 7, "c": "prop"},
            {"t": "circle", "at": "knee_l", "r": 7, "c": "prop"},
        ],
    },
}
