"""Uso: python3 -I render.py <spec.py> [slug ...] [--out DIR]
Cada spec.py define SPECS = {"slug": {"keys": [...], "props": [...]}}.
Genera DIR/<slug>.gif y una hoja de contacto DIR/_contact_<spec>.png (primer y último fotograma clave)."""
import importlib.util, sys, pathlib
from PIL import Image
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import engine, engine_front, engine_top

args = [a for a in sys.argv[1:]]
out = pathlib.Path("out")
if "--out" in args:
    i = args.index("--out"); out = pathlib.Path(args[i + 1]); del args[i:i + 2]
spec_path = pathlib.Path(args[0]); only = set(args[1:])
spec = importlib.util.spec_from_file_location("spec", spec_path)
mod = importlib.util.module_from_spec(spec); spec.loader.exec_module(mod)
out.mkdir(parents=True, exist_ok=True)
sheet = []
for slug, s in mod.SPECS.items():
    if only and slug not in only:
        continue
    eng = {"front": engine_front, "top": engine_top}.get(s.get("view"), engine)
    frames, dur = eng.render(s)
    engine.save_gif(frames, dur, out / f"{slug}.gif")
    keys = s["keys"]
    sheet.append((slug, [eng.draw_frame(k, s.get("props", [])) for k in keys]))
    print(slug, len(frames), "frames", (out / f"{slug}.gif").stat().st_size // 1024, "KB")
if sheet:
    cols = max(len(k) for _, k in sheet)
    cell = 256
    img = Image.new("RGB", (cols * cell, len(sheet) * cell), (0, 0, 0))
    for r, (_, ks) in enumerate(sheet):
        for c, f in enumerate(ks):
            img.paste(f, (c * cell, r * cell))
    img.save(out / f"_contact_{spec_path.stem}.png")
