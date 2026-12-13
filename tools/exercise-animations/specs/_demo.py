# Ejemplos de referencia del estilo (no se usan en la app).
FLOOR = 214
SPECS = {
    # De pie, curl martillo: brazos cuelgan -> antebrazo sube.
    "hammer-curl": {
        "keys": [
            dict(root=(118, 148), torso=0, uarm=5, farm=5, thigh=4, shin=-2),
            dict(root=(118, 148), torso=0, uarm=5, farm=140, thigh=4, shin=-2),
        ],
        "props": [{"t": "dumbbell", "at": "hand", "front": True}, {"t": "dumbbell", "at": "hand_f"}],
    },
    # Press banca: acostado boca arriba (cabeza a la izquierda), barra (disco) sube/baja sobre el pecho.
    "barbell-bench-press": {
        "keys": [
            dict(root=(150, 168), torso=-90, thigh=60, shin=-5, uarm=95, farm=95),
            dict(root=(150, 168), torso=-90, thigh=60, shin=-5, uarm=180, farm=180),
        ],
        "props": [
            {"t": "rect", "x": 70, "y": 176, "w": 120, "h": 10, "c": "bench"},
            {"t": "rect", "x": 80, "y": 186, "w": 6, "h": 28, "c": "bench"},
            {"t": "rect", "x": 175, "y": 186, "w": 6, "h": 28, "c": "bench"},
            {"t": "circle", "at": "hand", "r": 14, "c": "plate", "front": True},
        ],
    },
    # Remo sentado en polea: tronco erguido, brazos extendidos -> codos atrás.
    "seated-cable-row": {
        "keys": [
            dict(root=(110, 170), torso=8, thigh=88, shin=15, uarm=80, farm=88),
            dict(root=(110, 170), torso=-2, thigh=88, shin=15, uarm=-20, farm=70),
        ],
        "props": [
            {"t": "rect", "x": 60, "y": 178, "w": 60, "h": 8, "c": "bench"},
            {"t": "rect", "x": 205, "y": 130, "w": 8, "h": 84, "c": "bench"},
            {"t": "line", "a": (209, 150), "b": "hand", "w": 3, "c": "prop"},
            {"t": "line", "a": "hand", "b": ("hand", 0, 12), "w": 6, "c": "prop", "front": True},
        ],
    },
}
