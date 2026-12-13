# Catálogo de ejercicios y rutina PPL x2

Desde la versión de base de datos 6 el catálogo y la rutina por defecto **no están en código Kotlin**:
se leen de `app/src/main/assets/catalog/`.

| Archivo | Contenido |
|---|---|
| `exercises.json` | 62 ejercicios (slug estable = id), músculos, rango de reps, alternativas, notas y, si existe, `media` con licencia abierta |
| `muscles.json` | Catálogo de músculos |
| `routine-ppl-x2.json` | 6 días (lun–sáb): cardio de inicio/fin, series, rango de reps, RIR, descanso y series de calentamiento por ejercicio |
| `catalog-version.json` | `{"version": N}`; al subirlo la app actualiza ejercicios y alternativas en el próximo arranque |

Los JSON se generan desde el proyecto de diseño de la rutina con `tools/build_app_assets.py`; no se editan a mano.

## Siembra (`CatalogSeeder`)
- Misma versión instalada → no hace nada.
- Primera instalación → ejercicios, alternativas y la rutina (como rutina por defecto si no había otra).
- Versión nueva → actualiza ejercicios/alternativas **sin pisar** los marcados `userEdited` y **sin tocar rutinas**.
- No se siembra historial ni medidas de demostración.

## Imágenes (licencia)
Solo se enlazan (no se copian al APK) imágenes de **Everkinetic** y **wger.de** (CC BY-SA 3.0), con su autoría
visible en el diálogo "Técnica". 18 de 62 ejercicios tienen imagen; el resto muestra un enlace de búsqueda web.
Antes de publicar la app conviene que una persona confirme los términos de CC BY-SA (atribución y compartir igual).
Los GIFs de terceros (Gym visual, Jefit, StrengthLog) **no** deben incluirse.

## Migración 5 → 6
Destructiva a propósito (la app no tenía datos reales). Cualquier cambio de esquema posterior requiere una
`Migration` explícita; el esquema de cada versión se exporta a `app/schemas/`.

## Animaciones propias (`app/src/main/assets/exercises/<slug>.gif`)
Cada ejercicio de la rutina tiene un GIF **original del proyecto** (figura de palitos, sin material de
terceros, por lo que no depende de ninguna licencia externa). Se generan con `tools/exercise-animations/`:

```
python3 -I tools/exercise-animations/build_all.py app/src/main/assets/exercises \
  --routine app/src/main/assets/catalog/routine-ppl-x2.json app/src/main/assets/catalog/exercises.json
```
- `engine.py` (vista lateral) y `engine_front.py` (vista frontal, para movimientos laterales).
- `specs/*.py`: poses clave por ejercicio; `specs/fixes.py` se carga al final y pisa a los anteriores.
- Un test (`CatalogContractTest`) exige un GIF para cada ejercicio de fuerza de la rutina.
- La pestaña Galería y el diálogo Técnica muestran primero esta animación; si no existe, caen a las
  imágenes de wger.de/Everkinetic (CC BY-SA, con atribución) y, si tampoco, a un aviso.
Limitación: son pictogramas esquemáticos (un entrenador debería revisarlos); algunos ejercicios, como los
fondos asistidos o el pec deck inverso, son aproximaciones.
