"""Genera todos los GIF de la app: python3 -I build_all.py <carpeta de salida> [--routine routine-ppl-x2.json exercises.json]
Orden de specs (los últimos pisan a los primeros): chest_shoulders_triceps, back_biceps, legs_core, front_view."""
import importlib.util, json, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import engine, engine_front, engine_top, inset

here = pathlib.Path(__file__).parent
out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
specs = {}
mods = {}
for name in ["chest_shoulders_triceps", "back_biceps", "legs_core", "new_chest_shoulders", "new_back_arms", "new_legs_core", "top_view", "mobility"]:
    spec = importlib.util.spec_from_file_location(name, here / "specs" / f"{name}.py")
    mod = importlib.util.module_from_spec(spec); spec.loader.exec_module(mod)
    specs.update(mod.SPECS); mods[name] = mod
_g = importlib.util.spec_from_file_location("grips", here / "specs" / "grips.py")
_gm = importlib.util.module_from_spec(_g); _g.loader.exec_module(_gm)
GRIPS = _gm.GRIPS
import os
_only = set(filter(None, os.environ.get("ONLY", "").split(",")))
for slug, s in specs.items():
    if _only and slug not in _only:
        continue
    eng = {"front": engine_front, "top": engine_top}.get(s.get("view"), engine)
    frames, dur = eng.render(s)
    if slug in GRIPS and GRIPS[slug]["tool"] == "pip":   # picture-in-picture: otro spec (vista frontal) en miniatura
        ref = GRIPS[slug]["spec"]; ps = getattr(mods[ref[0]], ref[1])
        pf, _ = {"front": engine_front, "top": engine_top}.get(ps.get("view"), engine).render(ps)
        frames, info = inset.apply_pip(frames, pf, GRIPS[slug]["label"])
        if info["moved"]:
            print("pip movido/reducido:", slug, info)
        inset.save_gif(frames, dur, out / f"{slug}.gif"); continue
    if slug in GRIPS:
        frames, info = inset.apply_inset(frames, GRIPS[slug])
        if info["moved"]:
            print("inset movido/reducido:", slug, info)
        inset.save_gif(frames, dur, out / f"{slug}.gif"); continue
    eng.save_gif(frames, dur, out / f"{slug}.gif")
print(len(specs), "animaciones,", sum(p.stat().st_size for p in out.glob("*.gif")) // 1024, "KB en total")
if "--routine" in sys.argv:
    i = sys.argv.index("--routine"); r = json.load(open(sys.argv[i + 1], encoding="utf-8")); ex = json.load(open(sys.argv[i + 2], encoding="utf-8"))
    slug = {e["id"]: e["slug"] for e in ex}
    used = {slug[b["exerciseId"]] for d in r["days"] for b in d["blocks"] if b["type"] == "exercise"}
    print("faltan para la rutina:", sorted(used - set(specs)) or "ninguno", "| sobran:", sorted(set(specs) - used) or "ninguno")
