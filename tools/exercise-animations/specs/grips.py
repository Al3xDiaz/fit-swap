"""Agarre por ejercicio para el recuadro de la esquina superior derecha (ver inset.py).
tool: bar | latbar | vbar | parallel | dipbars | pullup | ez_inner | ez_outer | rope | dumbbell | barbell | smith | dhandle
grip: pronated | supinated | neutral.  w = semi-separacion de manos (fraccion del ancho, opcional).  n=1 una mancuerna."""
def G(tool, grip, label, **k): return {"tool": tool, "grip": grip, "label": label, **k}

GRIPS = {
    # jalones
    "wide-lat-pulldown": G("latbar", "pronated", "Ancho", w=.38),
    "neutral-grip-pulldown": G("vbar", "neutral", "Neutro"),
    "straight-arm-pulldown": G("bar", "pronated", "Pronado", w=.22),
    # remos
    "seated-cable-row": G("vbar", "neutral", "Neutro"),
    "chest-supported-machine-row": G("parallel", "neutral", "Neutro", w=.28),
    "one-arm-dumbbell-row": G("dumbbell", "neutral", "Neutro", n=1),
    "barbell-row": G("barbell", "pronated", "Pronado", w=.26),
    # dominadas
    "pull-up": G("pullup", "pronated", "Pronado", w=.34),
    "assisted-pull-up-machine": G("pullup", "pronated", "Pronado", w=.30),
    # curls
    "ez-bar-curl": G("ez_inner", "supinated", "Supino", w=.14),
    "reverse-ez-curl": G("ez_outer", "pronated", "Pronado", w=.29),
    "hammer-curl": G("dumbbell", "neutral", "Martillo"),
    "cable-rope-hammer-curl": G("rope", "neutral", "Cuerda", w=.13),
    "cable-reverse-curl": G("bar", "pronated", "Pronado", w=.20),
    "bayesian-cable-curl": G("dhandle", "supinated", "Supino"),
    "incline-dumbbell-curl": G("dumbbell", "supinated", "Supino"),
    "machine-bicep-curl": G("parallel", "supinated", "Supino", w=.28),
    # triceps
    "cable-triceps-pushdown": G("bar", "pronated", "Pronado", w=.16),
    "overhead-cable-triceps-extension": G("rope", "neutral", "Cuerda", w=.13),
    "ez-bar-skull-crusher": G("ez_inner", "pronated", "Pronado", w=.14),
    # press
    "barbell-bench-press": G("barbell", "pronated", "Pronado", w=.30),
    "flat-dumbbell-press": G("dumbbell", "neutral", "Neutro"),
    "incline-dumbbell-press": G("dumbbell", "pronated", "Pronado"),
    "incline-smith-press": G("smith", "pronated", "Pronado", w=.26),
    "machine-chest-press": G("parallel", "neutral", "Neutro", w=.30),
    "dumbbell-shoulder-press": G("dumbbell", "neutral", "Neutro"),
    "machine-shoulder-press": G("parallel", "neutral", "Neutro", w=.30),
    # fondos
    "assisted-dip-machine": G("dipbars", "neutral", "Neutro", w=.27),
    "parallel-bar-dips": G("dipbars", "neutral", "Neutro", w=.27),
    # otros
    "face-pull": G("rope", "neutral", "Cuerda", w=.13),
    # recuadro picture-in-picture: el spec frontal FLY_FRONT (new_chest_shoulders.py) en miniatura sincronizada
    "incline-dumbbell-fly": {"tool": "pip", "spec": ("new_chest_shoulders", "FLY_FRONT"), "label": "De frente"},
    "dumbbell-shrug": G("dumbbell", "neutral", "Neutro"),
    "smith-shrug": G("smith", "pronated", "Pronado", w=.20),
    "romanian-deadlift": G("barbell", "pronated", "Pronado", w=.26),
    "dumbbell-romanian-deadlift": G("dumbbell", "neutral", "Neutro"),
    "barbell-hip-thrust": G("barbell", "pronated", "Pronado", w=.30),
}
