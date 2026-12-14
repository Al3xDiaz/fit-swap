"""Validador biomecánico/visual de las animaciones. Uso:
  python3 -I validate.py                       # todas las specs (como build_all.py)
  python3 -I validate.py specs/archivo.py [slug ...]
Sale con código 1 si alguna animación tiene ERRORES. Los AVISOS no bloquean pero hay que justificarlos.

Reglas (vista lateral):
  E1 todos los puntos dentro del lienzo; ninguna articulación/cabeza/cadera/mano por debajo del suelo (y>216)
  E2 rodilla: flexión entre -6° y 152° y SOLO hacia atrás (la pierna no se dobla al revés)
  E3 codo: flexión entre -6° y 165° y solo en el sentido natural
  E4 suavidad: ningún punto se desplaza más de 14 px entre fotogramas consecutivos
  E5 movimiento explícito: algún punto clave (mano, rodilla, pie, cadera, hombro, cabeza) se desplaza >= 22 px
      entre las poses extremas (7 px si el spec declara "small_rom": "motivo", p. ej. encogimientos)
  E6 apoyo: salvo que el spec declare "supported": "<motivo>" (sentado, acostado, colgado, en máquina),
      en cada fotograma al menos un pie toca el suelo (tobillo o punta a y>=207)
  E7 sin pies atravesando el suelo (y>216) ni flotando >6 px sobre un apoyo declarado con "floor_y"
Vista frontal: E1, E4, E5 y E6 (con "supported").
  E9 (frontal) hombros nunca por encima del centro de la cabeza
Vista cenital ("view": "top", engine_top.py): E1 (lienzo), E4 (suavidad), E5 (recorrido de manos/codos),
  E3 (codo: flexión 3D -6..165° y, con el antebrazo casi horizontal, solo hacia adelante/adentro),
  E10 brazos unidos al cuerpo (hombros a ±17 px del centro, tronco/cabeza dentro del óvalo, huesos de longitud
  constante), E11 manos/codos no atraviesan la cabeza, E8 (líneas). No exige apoyo en el suelo.
Avisos: W1 un hueso cambia de longitud (nunca debería), W2 la cabeza queda por debajo del hombro (>6 px).
"""
from __future__ import annotations
import importlib.util, math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import engine as E
import engine_front as F
import engine_top as T

FLOOR = 214


def _norm(a):
    a = (a + 180) % 360 - 180
    return a


def _ang(v):  # dirección de miembros: 0 = abajo, + = adelante
    return math.degrees(math.atan2(v[0], v[1]))


def pose_seq(spec, steps=10):
    steps = spec.get("steps", steps)
    seq = E.key_seq(spec)
    lerp = {"top": T.lerp_pose, "front": F.lerp_pose}.get(spec.get("view"), E.lerp_pose)
    poses = []
    for i in range(len(seq) - 1):
        for s in range(steps):
            t = s / steps
            if not spec.get("loop"):
                t = t * t * (3 - 2 * t)
            poses.append(lerp(seq[i], seq[i + 1], t))
    return poses


def _check_lines(spec, errs):
    # E8 líneas (cables/palancas): un extremo fijo y el otro en la mano (cable a un asa), o ambos fijos
    # (estructura). Una línea desde cadera/rodilla/hombro/pie a un punto fijo suele ser una "polea de más".
    for pr in spec.get("props", []):
        if pr.get("t") != "line" or pr.get("ok"):
            continue
        ends = [pr["a"], pr["b"]]
        anch = [e if isinstance(e, str) else (e[0] if len(e) == 3 and isinstance(e[0], str) else None) for e in ends]
        body = [a for a in anch if a is not None and not a.startswith("hand")]
        if body:
            errs.append(f"E8 línea anclada a {body[0]}: solo se permiten cables a la mano o estructuras fijas; "
                        f"si es intencional añade \"ok\": \"motivo\" al prop")


def check_top(slug, spec):
    errs, warns = [], []
    poses = pose_seq(spec)
    Js = [T.joints(p) for p in poses]
    pts = ("hand_l", "hand_r", "elbow_l", "elbow_r", "shoulder_l", "shoulder_r", "head")
    for i, (p, J) in enumerate(zip(poses, Js)):
        for n in pts:
            x, y = J[n]
            if not (6 <= x <= 250 and 6 <= y <= 250):
                errs.append(f"E1 fuera del lienzo: {n}=({x:.0f},{y:.0f}) en fotograma {i}"); break
        for n in ("l", "r"):
            fl, turn, fe = T.arm_vectors(p, n)
            if not (-6 <= fl <= 165):
                errs.append(f"E3 codo_{n} flexión {fl:.0f}° (rango -6..165) en fotograma {i}"); break
            if fe < 30 and turn < -6:
                errs.append(f"E3 codo_{n} hiperextendido en el plano ({turn:.0f}°: el antebrazo gira hacia afuera) en fotograma {i}"); break
        # E10 brazos unidos al cuerpo: hombros pegados al tronco, huesos de longitud constante, cabeza sobre el tronco
        for n, sgn in (("l", -1), ("r", 1)):
            sx, sy = J["shoulder_" + n]
            q_ = {**T.DEFAULTS, **p}; rr = math.radians(q_["rot"]); pv = (q_["cx"], q_["cy"] + 6)
            ex, ey = sgn * q_["shw"], q_["cy"] + q_["shy"] - pv[1]
            exp = (pv[0] + ex * math.cos(rr) - ey * math.sin(rr), pv[1] + ex * math.sin(rr) + ey * math.cos(rr))
            if abs(sx - exp[0]) > 0.5 or abs(sy - exp[1]) > 0.5:
                errs.append(f"E10 hombro_{n} separado del tronco en fotograma {i}"); break
            ue = math.radians(p.get("ue_" + n, p.get("ue", 0))); fe_ = math.radians(p.get("fe_" + n, p.get("fe", 0)))
            lu = math.dist(J["shoulder_" + n], J["elbow_" + n]) / max(math.cos(ue), 1e-3)
            lf = math.dist(J["elbow_" + n], J["hand_" + n]) / max(math.cos(fe_), 1e-3)
            if abs(lu - E.L["uarm"]) > 0.5 or abs(lf - E.L["farm"]) > 0.5:
                warns.append(f"W1 hueso del brazo {n} cambia de longitud en fotograma {i}")
        if math.dist(J["head"], (J["shoulder"][0], J["shoulder"][1])) > 22:
            errs.append(f"E10 cabeza separada del tronco en fotograma {i}")
        for n in ("hand_l", "hand_r", "elbow_l", "elbow_r"):
            if math.dist(J[n], J["head"]) < T.HEAD_R - 2:
                errs.append(f"E11 {n} atraviesa la cabeza en fotograma {i}"); break
    worst = 0
    for a, b in zip(Js, Js[1:] + Js[:1]):
        for n in pts:
            worst = max(worst, math.dist(a[n], b[n]))
    if worst > 14:
        errs.append(f"E4 salto de {worst:.0f}px entre fotogramas (máx 14): reduce el recorrido o añade una pose intermedia")
    movers = ("hand_l", "hand_r", "elbow_l", "elbow_r")
    rom = max(max(math.dist(Js[0][n], J[n]) for J in Js) for n in movers)
    min_rom = 7 if spec.get("small_rom") else 22
    if rom < min_rom:
        errs.append(f"E5 recorrido insuficiente ({rom:.0f}px < {min_rom}): el movimiento no se ve")
    _check_lines(spec, errs)
    return _compact(errs), warns


def _compact(errs):
    seen, out = set(), []
    for e in errs:
        key = e.split(" ")[0] + e.split(" ")[1] if e.startswith("E") else e
        if key in seen:
            continue
        seen.add(key); out.append(e)
    return out


def check(slug, spec):
    if spec.get("view") == "top":
        return check_top(slug, spec)
    errs, warns = [], []
    front = spec.get("view") == "front"
    mod = F if front else E
    poses = pose_seq(spec)
    Js = [mod.joints(p) for p in poses]
    pts = ("hip", "shoulder", "head") + (("hand_l", "hand_r", "knee_l", "knee_r", "foot_l", "foot_r") if front
                                         else ("hand", "elbow", "knee", "foot", "toe", "hand_f", "knee_f", "foot_f", "toe_f"))
    for i, J in enumerate(Js):
        for n in pts:
            x, y = J[n]
            if not (6 <= x <= 250 and 6 <= y <= 250):
                errs.append(f"E1 fuera del lienzo: {n}=({x:.0f},{y:.0f}) en fotograma {i}"); break
            if n not in ("foot", "toe", "foot_f", "toe_f", "foot_l", "foot_r") and y > FLOOR + 2 and n != "hand" or \
               (n in ("hand", "hand_l", "hand_r") and y > FLOOR + 2):
                errs.append(f"E1 {n} bajo el suelo (y={y:.0f}) en fotograma {i}"); break
            if n in ("foot", "toe", "foot_f", "toe_f", "foot_l", "foot_r") and y > FLOOR + 3:
                errs.append(f"E7 {n} atraviesa el suelo (y={y:.0f}) en fotograma {i}"); break
        if not front:
            for suf in ("", "_f"):
                th = _ang((J["knee" + suf][0] - J["hip"][0], J["knee" + suf][1] - J["hip"][1]))
                sn = _ang((J["foot" + suf][0] - J["knee" + suf][0], J["foot" + suf][1] - J["knee" + suf][1]))
                kf = _norm(th - sn)
                if not (-6 <= kf <= 152):
                    errs.append(f"E2 rodilla{suf} flexión {kf:.0f}° (rango -6..152) en fotograma {i}"); break
                ua = _ang((J["elbow" + suf][0] - J["shoulder"][0], J["elbow" + suf][1] - J["shoulder"][1]))
                fa = _ang((J["hand" + suf][0] - J["elbow" + suf][0], J["hand" + suf][1] - J["elbow" + suf][1]))
                ef = _norm(fa - ua)
                if not (-6 <= ef <= 165):
                    errs.append(f"E3 codo{suf} flexión {ef:.0f}° (rango -6..165) en fotograma {i}"); break
            if J["head"][1] > J["shoulder"][1] + 6 and abs(poses[i].get("torso", 0)) < 60:
                warns.append(f"W2 cabeza por debajo del hombro en fotograma {i}")
    # E9 (frontal) los hombros no pueden quedar por encima del centro de la cabeza (se saldrían del cuerpo)
    if front:
        for i, J in enumerate(Js):
            if min(J["shoulder_l"][1], J["shoulder_r"][1]) < J["head"][1] + 4:
                errs.append(f"E9 hombros demasiado altos respecto de la cabeza en fotograma {i}: no se ven humanos"); break
    # E4 suavidad
    worst = 0
    for a, b in zip(Js, Js[1:] + Js[:1]):
        for n in pts:
            worst = max(worst, math.dist(a[n], b[n]))
    if worst > 14:
        errs.append(f"E4 salto de {worst:.0f}px entre fotogramas (máx 14): reduce el recorrido o añade una pose intermedia")
    # E5 recorrido
    movers = ("hand", "knee", "hip", "shoulder", "head", "foot") if not front else ("hand_l", "hand_r", "knee_l", "knee_r", "foot_l", "foot_r", "hip", "shoulder", "head")
    rom = max(max(math.dist(Js[0][n], J[n]) for J in Js) for n in movers)
    min_rom = 7 if spec.get("small_rom") else 22      # "small_rom": "motivo" para movimientos intrínsecamente pequeños
    if rom < min_rom:
        errs.append(f"E5 recorrido insuficiente ({rom:.0f}px < {min_rom}): el movimiento no se ve")
    # E6 apoyo
    if not spec.get("supported"):
        feet = ("foot", "toe", "foot_f", "toe_f") if not front else ("foot_l", "foot_r")
        for i, J in enumerate(Js):
            if max(J[n][1] for n in feet) < 207:
                errs.append(f"E6 ningún pie toca el suelo en fotograma {i}: apoya los pies con ft=(x,{E.FOOT_Y}) o declara \"supported\": \"motivo\""); break
    _check_lines(spec, errs)
    # compactar mensajes repetidos por regla
    seen, out = set(), []
    for e in errs:
        key = e.split(" ")[0] + e.split(" ")[1] if e.startswith("E") else e
        if key in seen:
            continue
        seen.add(key); out.append(e)
    return out, warns


def load_specs(paths):
    specs = {}
    for p in paths:
        sp = importlib.util.spec_from_file_location(pathlib.Path(p).stem, p)
        m = importlib.util.module_from_spec(sp); sp.loader.exec_module(m); specs.update(m.SPECS)
    return specs


if __name__ == "__main__":
    args = sys.argv[1:]
    here = pathlib.Path(__file__).parent / "specs"
    order = ["chest_shoulders_triceps", "back_biceps", "legs_core", "new_chest_shoulders", "new_back_arms", "new_legs_core", "top_view", "mobility"]
    if args and args[0].endswith(".py"):
        specs = load_specs([args[0]]); only = set(args[1:])
    else:
        specs = load_specs([str(here / f"{n}.py") for n in order if (here / f"{n}.py").exists()]); only = set()
    bad = 0
    for slug, spec in specs.items():
        if only and slug not in only:
            continue
        errs, warns = check(slug, spec)
        status = "OK " if not errs else "ERR"
        print(f"{status} {slug}" + ("" if not errs and not warns else ""))
        for e in errs: print("    ✗", e)
        for w in warns[:2]: print("    ·", w)
        bad += bool(errs)
    print(f"\n{bad} con errores de {len([s for s in specs if not only or s in only])}")
    sys.exit(1 if bad else 0)
