# Catálogo de ejercicios y rutina PPL x2

Desde la versión de base de datos 6 el catálogo y la rutina por defecto **no están en código Kotlin**:
se leen de `app/src/main/assets/catalog/`.

| Archivo | Contenido |
|---|---|
| `exercises.json` | 63 ejercicios (slug estable = id), músculos, rango de reps, alternativas, notas y, si existe, `media` con licencia abierta |
| `muscles.json` | Catálogo de músculos |
| `routine-ppl-x2.json` | 6 días (lun–sáb): cardio de inicio/fin, series, rango de reps, RIR, descanso y series de calentamiento por ejercicio |
| `catalog-version.json` | `{"version": N}`; al subirlo (hoy 4) la app actualiza ejercicios y alternativas en el próximo arranque |

Los JSON se generan desde el proyecto de diseño de la rutina con `tools/build_app_assets.py`; no se editan a mano.

## Siembra (`CatalogSeeder`)
- Misma versión instalada → no hace nada.
- Primera instalación → ejercicios, alternativas y la rutina (como rutina por defecto si no había otra).
- Versión nueva → actualiza ejercicios/alternativas **sin pisar** los marcados `userEdited` y **sin tocar rutinas**.
- No se siembra historial ni medidas de demostración.
- Consecuencia: los cambios de rutina del JSON (p. ej. v3: sentadilla búlgara con mancuernas en vez de Smith, el sábado) solo llegan a instalaciones nuevas; las existentes conservan su rutina y reciben ejercicios, nombres, equipo y alternativas. Para reaplicar la rutina en una instalación existente (solo builds debug) está **Herramientas > Depuración > Restablecer rutina PPL×2** (ver abajo).
- Los ejercicios se escriben con `@Upsert` (UPDATE en el lugar, sin `REPLACE`), así que actualizar nombre/equipo no dispara los `ON DELETE CASCADE` de historial, cardio, notas ni galería.

## Cardio por máquina (v4)
`protocol.machine` de cada bloque de cardio de `routine-ppl-x2.json` decide el nombre visible y el equipo
(`CatalogParser`, tabla `cardioMachines`):

| `machine` | Nombre | Equipo |
|---|---|---|
| `treadmill` | `Calentamiento en cinta` / `Intervalos en cinta` | `Cinta` |
| `rowing-machine` | `Calentamiento en remo` / `Intervalos en remo` | `Máquina de remo` |

- v4: el calentamiento general (5 min, duración por confirmar) pasa a `rowing-machine` (ergómetro de remo/kayak); los intervalos finales 5-4-3-4-3 siguen en `treadmill`.
- Una `machine` desconocida, o un mismo tipo de cardio con máquinas distintas en días distintos, hace fallar el parser (`CatalogContractTest`).
- **Los ids internos no cambian** (`treadmill-warmup`, `treadmill-intervals`): `cardio_sessions.exerciseId` los referencia con `ON DELETE CASCADE` y los respaldos exportados también; renombrarlos huérfanaría o borraría el historial de cardio. Solo cambian nombre y equipo, que llegan a instalaciones existentes por el upsert del sembrador (salvo ejercicios con `userEdited`).

## Restablecer rutina PPL×2 (debug)
`RoomRoutineResetRepository` reaplica la rutina del catálogo sobre una instalación existente, en una transacción (`withTransaction`).
- `logged_sets -> routine_exercises` y `routine_days/routine_exercises -> routines` son `CASCADE`, y `OnConflictStrategy.REPLACE` hace DELETE+INSERT; por eso **no** se usa `replaceAll`/`clearRoutines`/`REPLACE`.
- Se hace upsert en el lugar de rutina, días y slots (ids estables `ppl-x2-<día>-<slug>`); solo se borran los slots/días que ya no están en el catálogo (lógica pura en `RoutineSync`). Ej.: la sentadilla Smith del sábado se retira y entra la búlgara con mancuernas.
- Se pierden únicamente las series del día (`logged_sets`) de los slots retirados. Historial por ejercicio, cardio, notas, progresión y mediciones cuelgan de `exercises` y no se tocan. Ejercicios que agregaste a esa rutina también se retiran; la marca de rutina por defecto se conserva.

## Imágenes (licencia)
Solo se enlazan (no se copian al APK) imágenes de **Everkinetic** y **wger.de** (CC BY-SA 3.0), con su autoría
visible en el diálogo "Técnica". 18 de 63 ejercicios tienen imagen; el resto muestra un enlace de búsqueda web.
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
