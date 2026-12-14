# Espalda y bíceps (vista lateral, mirando a la derecha).
FLOOR = 214


def _tower(x, top=24):
    return [
        {"t": "rect", "x": x, "y": top, "w": 10, "h": FLOOR - top, "c": "bench"},
    ]


def _bar(at="hand", w=10):
    return {"t": "line", "a": (at, -w, 0) if isinstance(at, str) else at, "b": (at, w, 0), "w": 4, "c": "prop", "front": True}


SPECS = {
    "wide-lat-pulldown": {
        "keys": [
            dict(root=(110, 178), torso=-6, thigh=86, shin=-3, uarm=172, farm=176),
            dict(root=(110, 178), torso=-14, thigh=86, shin=-3, uarm=-12, farm=162),
        ],
        "props": [
            {"t": "rect", "x": 170, "y": 24, "w": 10, "h": 190, "c": "bench"},
            {"t": "rect", "x": 112, "y": 20, "w": 68, "h": 8, "c": "bench"},
            {"t": "circle", "at": (122, 34), "r": 6, "c": "plate", "fill": False},
            {"t": "rect", "x": 86, "y": 186, "w": 56, "h": 8, "c": "bench"},
            {"t": "rect", "x": 112, "y": 186, "w": 6, "h": 28, "c": "bench"},
            {"t": "rect", "x": 124, "y": 164, "w": 26, "h": 7, "c": "bench"},
            {"t": "line", "a": (122, 34), "b": "hand", "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", -12, 0), "b": ("hand", 12, 0), "w": 4, "c": "prop", "front": True},
        ],
    },
    "chest-supported-machine-row": {
        "keys": [
            dict(root=(96, 178), torso=10, thigh=86, shin=-3, uarm=100, farm=98),
            dict(root=(96, 178), torso=10, thigh=86, shin=-3, uarm=-50, farm=85),
        ],
        "props": [
            {"t": "rect", "x": 80, "y": 186, "w": 40, "h": 8, "c": "bench"},
            {"t": "rect", "x": 98, "y": 194, "w": 6, "h": 20, "c": "bench"},
            {"t": "rect", "x": 196, "y": 70, "w": 10, "h": 144, "c": "bench"},
            {"t": "rect", "x": 118, "y": 98, "w": 12, "h": 60, "c": "bench", "r": 5},
            {"t": "rect", "x": 122, "y": 156, "w": 8, "h": 58, "c": "bench"},
            {"t": "line", "a": "hand", "b": (200, 140), "w": 4, "c": "prop"},
            {"t": "line", "a": ("hand", 0, -9), "b": ("hand", 0, 9), "w": 4, "c": "prop", "front": True},
        ],
    },
    "seated-cable-row": {
        "keys": [
            dict(root=(106, 172), torso=10, thigh=68, shin=32, uarm=72, farm=82),
            dict(root=(106, 172), torso=-8, thigh=68, shin=32, uarm=-28, farm=85),
        ],
        "props": [
            {"t": "rect", "x": 66, "y": 180, "w": 62, "h": 8, "c": "bench"},
            {"t": "rect", "x": 90, "y": 188, "w": 6, "h": 26, "c": "bench"},
            {"t": "rect", "x": 164, "y": 186, "w": 7, "h": 28, "c": "bench"},
            {"t": "rect", "x": 150, "y": 205, "w": 40, "h": 9, "c": "bench"},
            {"t": "rect", "x": 208, "y": 150, "w": 10, "h": 64, "c": "bench"},
            {"t": "circle", "at": (212, 166), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (212, 166), "b": "hand", "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", 0, -10), "b": ("hand", 0, 10), "w": 5, "c": "prop", "front": True},
        ],
    },
    "one-arm-dumbbell-row": {
        "keys": [
            dict(root=(85, 150), torso=75, head=-25, thigh=0, shin=-85, uarm=0, farm=0,
                 uarm_f=25, farm_f=15, thigh_f=35, shin_f=0),
            dict(root=(85, 150), torso=75, head=-25, thigh=0, shin=-85, uarm=-65, farm=-5,
                 uarm_f=25, farm_f=15, thigh_f=35, shin_f=0),
        ],
        "props": [
            {"t": "rect", "x": 50, "y": 184, "w": 115, "h": 9, "c": "bench"},
            {"t": "rect", "x": 58, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "rect", "x": 150, "y": 193, "w": 6, "h": 21, "c": "bench"},
            {"t": "dumbbell", "at": "hand", "front": True},
        ],
    },
    "straight-arm-pulldown": {
        "keys": [
            dict(root=(100, 148), torso=25, head=-10, thigh=6, shin=-6, uarm=138, farm=138),
            dict(root=(100, 148), torso=25, head=-10, thigh=6, shin=-6, uarm=15, farm=15),
        ],
        "props": [
            {"t": "rect", "x": 190, "y": 24, "w": 10, "h": 190, "c": "bench"},
            {"t": "rect", "x": 170, "y": 20, "w": 30, "h": 8, "c": "bench"},
            {"t": "circle", "at": (176, 34), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (176, 34), "b": "hand", "w": 2, "c": "prop"},
            {"t": "line", "a": ("hand", -9, 0), "b": ("hand", 9, 0), "w": 4, "c": "prop", "front": True},
        ],
    },
    "face-pull": {
        "keys": [
            dict(root=(106, 148), torso=-4, thigh=4, shin=-2, uarm=88, farm=90),
            dict(root=(106, 148), torso=-6, thigh=4, shin=-2, uarm=-72, farm=135),
        ],
        "props": [
            {"t": "rect", "x": 200, "y": 50, "w": 10, "h": 164, "c": "bench"},
            {"t": "circle", "at": (203, 104), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (203, 104), "b": "hand", "w": 2, "c": "prop"},
            {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},
        ],
    },
    "reverse-pec-deck": {
        "keys": [
            dict(root=(96, 176), torso=2, thigh=86, shin=-3, uarm=88, farm=92),
            dict(root=(96, 176), torso=2, thigh=86, shin=-3, uarm=-78, farm=-98),
        ],
        "props": [
            {"t": "rect", "x": 76, "y": 184, "w": 40, "h": 8, "c": "bench"},
            {"t": "rect", "x": 92, "y": 192, "w": 6, "h": 22, "c": "bench"},
            {"t": "rect", "x": 112, "y": 100, "w": 12, "h": 62, "c": "bench", "r": 5},
            {"t": "rect", "x": 120, "y": 100, "w": 10, "h": 114, "c": "bench"},
            {"t": "rect", "x": 100, "y": 205, "w": 80, "h": 9, "c": "bench"},
            {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},
        ],
    },
    "ez-bar-curl": {
        "keys": [
            dict(root=(118, 148), torso=0, uarm=4, farm=6, thigh=4, shin=-2),
            dict(root=(118, 148), torso=0, uarm=14, farm=152, thigh=4, shin=-2),
        ],
        "props": [
            {"t": "circle", "at": "hand", "r": 11, "c": "plate", "fill": False, "front": True},
            {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
        ],
    },
    "incline-dumbbell-curl": {
        "keys": [
            dict(root=(104, 176), torso=-30, head=8, thigh=82, shin=-3, uarm=-8, farm=-8),
            dict(root=(104, 176), torso=-30, head=8, thigh=82, shin=-3, uarm=-12, farm=165),
        ],
        "props": [
            {"t": "poly", "pts": [(100, 182), (92, 178), (56, 116), (66, 110), (96, 160), (112, 184)], "c": "bench"},
            {"t": "rect", "x": 92, "y": 184, "w": 52, "h": 8, "c": "bench"},
            {"t": "rect", "x": 100, "y": 192, "w": 6, "h": 22, "c": "bench"},
            {"t": "rect", "x": 60, "y": 150, "w": 6, "h": 64, "c": "bench"},
            {"t": "dumbbell", "at": "hand", "front": True},
            {"t": "dumbbell", "at": "hand_f"},
        ],
    },
    "hammer-curl": {
        "keys": [
            dict(root=(118, 148), torso=0, uarm=5, farm=5, thigh=4, shin=-2),
            dict(root=(118, 148), torso=0, uarm=10, farm=145, thigh=4, shin=-2),
        ],
        "props": [{"t": "dumbbell", "at": "hand", "front": True}, {"t": "dumbbell", "at": "hand_f"}],
    },
    "bayesian-cable-curl": {
        "keys": [
            dict(root=(122, 148), torso=4, thigh=14, shin=-2, thigh_f=-14, shin_f=2, uarm=-38, farm=-40),
            dict(root=(122, 148), torso=4, thigh=14, shin=-2, thigh_f=-14, shin_f=2, uarm=-12, farm=150),
        ],
        "props": [
            {"t": "rect", "x": 14, "y": 150, "w": 12, "h": 64, "c": "bench"},
            {"t": "circle", "at": (30, 196), "r": 6, "c": "plate", "fill": False},
            {"t": "line", "a": (30, 196), "b": "hand", "w": 2, "c": "prop"},
            {"t": "circle", "at": "hand", "r": 4, "c": "prop", "front": True},
        ],
    },
    "dumbbell-shrug": {
        "keys": [
            dict(root=(120, 151), torso=0, thigh=25, shin=-8, uarm=2, farm=2),
            dict(root=(120, 146), torso=0, thigh=2, shin=0, uarm=2, farm=2),
        ],
        "props": [{"t": "dumbbell", "at": "hand", "front": True}, {"t": "dumbbell", "at": "hand_f"}],
    },
    "reverse-ez-curl": {
        "keys": [
            dict(root=(118, 148), torso=0, uarm=4, farm=6, thigh=4, shin=-2),
            dict(root=(118, 148), torso=0, uarm=14, farm=148, thigh=4, shin=-2),
        ],
        "props": [
            {"t": "circle", "at": "hand", "r": 11, "c": "plate", "fill": False, "front": True},
            {"t": "circle", "at": "hand", "r": 3, "c": "prop", "front": True},
        ],
    },
    "assisted-pull-up-machine": {
        "keys": [
            dict(root=(100, 124), torso=0, thigh=0, shin=-85, foot=-90, uarm=180, farm=180),
            dict(root=(93, 74), torso=-8, thigh=0, shin=-85, foot=-90, uarm=25, farm=175),
        ],
        "props": [
            {"t": "rect", "x": 140, "y": 12, "w": 10, "h": 202, "c": "bench"},
            {"t": "rect", "x": 100, "y": 12, "w": 46, "h": 8, "c": "bench"},
            {"t": "line", "a": (100, 20), "b": (100, 30), "w": 3, "c": "prop"},
            {"t": "line", "a": (92, 30), "b": (108, 30), "w": 4, "c": "prop", "front": True},
            {"t": "poly", "pts": [("knee", 10, 12), ("knee", 22, 12), (126, 214), (114, 214)], "c": "bench"},
            {"t": "poly", "pts": [("knee", -34, 4), ("knee", 24, 4), ("knee", 24, 12), ("knee", -34, 12)], "c": "bench"},
        ],
    },
}
