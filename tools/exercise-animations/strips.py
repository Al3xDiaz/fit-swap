"""Tira de revisión: 6 fotogramas equiespaciados por animación (recorrido completo, no solo las poses extremas).
Uso: python3 -I strips.py <spec.py> <salida.png> [slug ...]  (cada fila = un ejercicio, rotulado)"""
import sys, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import engine as E, engine_front as F, engine_top as T, validate as V
from PIL import Image, ImageDraw
specs = V.load_specs([sys.argv[1]]); only = set(sys.argv[3:])
items = [(k, v) for k, v in specs.items() if not only or k in only]
cell, n = 200, 6
img = Image.new("RGB", (n * cell, len(items) * cell), (0, 0, 0))
d = ImageDraw.Draw(img)
for r, (slug, s) in enumerate(items):
    mod = {"front": F, "top": T}.get(s.get("view"), E)
    poses = V.pose_seq(s)
    half = len(poses) // 2 + 1                     # ida completa (pose A -> pose B -> A)
    idx = [round(i * (len(poses) - 1) / (n - 1)) for i in range(n)]
    for c, i in enumerate(idx):
        fr = mod.draw_frame(poses[i], s.get("props", [])).resize((cell, cell))
        img.paste(fr, (c * cell, r * cell))
    d.text((6, r * cell + 4), slug, fill=(255, 255, 0))
img.save(sys.argv[2])
