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
