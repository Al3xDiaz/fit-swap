# Catálogo de ejercicios y rutina PPL x2

Desde la versión de base de datos 6 el catálogo y la rutina por defecto **no están en código Kotlin**:
se leen de `app/src/main/assets/catalog/`.

| Archivo | Contenido |
|---|---|
| `exercises.json` | 63 ejercicios de fuerza + 7 de movilidad (los 3 de cardio —calentamiento general (máquina de cardio), intervalos tipo 4x4 y caminata en cinta— los genera el parser) (`"type": "mobility"`) (slug estable = id), músculos, rango de reps, `mechanics` (`compound`/`isolation`), alternativas, notas y, si existe, `media` con licencia abierta |
| `muscles.json` | Catálogo de músculos |
| `routine-ppl-x2.json` | 6 días (lun–sáb): cardio de inicio/fin, bloque de movilidad (v5), series, rango de reps, RIR, descanso y series de calentamiento por ejercicio |
| `catalog-version.json` | `{"version": N}`; al subirlo (hoy 6) la app actualiza ejercicios y alternativas en el próximo arranque |

Los JSON se generan desde el proyecto de diseño de la rutina con `tools/build_app_assets.py`; no se editan a mano.
**Aviso (v5):** los 7 ejercicios y los bloques de movilidad se añadieron directamente a los JSON; hasta que `build_app_assets.py` los genere también (campos `type`, `dose` y bloques `mobility`), volver a ejecutarlo los borraría.

## Siembra (`CatalogSeeder`)
- Misma versión instalada → no hace nada.
- Primera instalación → ejercicios, alternativas y la rutina (como rutina por defecto si no había otra).
- Versión nueva → actualiza ejercicios/alternativas **sin pisar** los marcados `userEdited` y **sin tocar rutinas**.
- No se siembra historial ni medidas de demostración.
- Consecuencia: los cambios de rutina del JSON (p. ej. v3: sentadilla búlgara con mancuernas en vez de Smith, el sábado) solo llegan a instalaciones nuevas; las existentes conservan su rutina y reciben ejercicios, nombres, equipo y alternativas. Para reaplicar la rutina en una instalación existente (solo builds debug) está **Herramientas > Depuración > Restablecer rutina PPL×2** (ver abajo).
- Los ejercicios se escriben con `@Upsert` (UPDATE en el lugar, sin `REPLACE`), así que actualizar nombre/equipo no dispara los `ON DELETE CASCADE` de historial, cardio, notas ni galería.

## Movilidad dinámica (v5)
Tras el calentamiento general (máquina de cardio), cada día tiene un bloque **opcional y saltable** de movilidad dinámica:

| Día | Ejercicios (en orden) |
|---|---|
| Piernas (miércoles, sábado) | `hip-circle-standing`, `leg-swing-side`, `half-kneeling-hip-rock`, `bodyweight-squat` |
| Empuje y tirón (lun, mar, jue, vie) | `arm-circles`, `thoracic-rotation`, `scapular-retraction` |

Modelo (sin tablas ni columnas nuevas):
- `ExerciseType.MOBILITY` (junto a `STRENGTH`/`CARDIO`). Room guarda `exercises.type` como texto (`ExerciseTypeConverter` usa `name`), así que **añadir el valor no requiere migración**.
- En `exercises.json`: `"type": "mobility"`, sin `primaryMuscles` (el grupo mostrado es `Movilidad`), sin `mechanics`, con `notes` (indicaciones, ≥ 80 caracteres) y un GIF propio `assets/exercises/<slug>.gif`.
- En `routine-ppl-x2.json`: bloques `{"type": "mobility", "order": n, "exerciseId": id, "dose": "6-8 por pierna"}` entre el calentamiento y el primer ejercicio de fuerza. La **dosis es texto libre** y se guarda en `routine_exercises.effectiveRepsLabel` (sin series, pesos, RIR ni descanso: `effectiveSets = 1`, `approachSets = 0`, `restLabel = "—"`).
- Agrupación (solo UI/ViewModel, sin cambios de modelo): los slots `MOBILITY` consecutivos de un día forman **un solo paso** de la sesión ("Movilidad"), tras el cardio de calentamiento y antes de la fuerza. `ActiveExerciseViewModel` expone `mobilityMovements` e índice actual (`mobilityIndex`, no persistido); "Anterior/Siguiente" tratan el bloque como una unidad.
- UI (`MobilityTab`): stepper de GIF (`ExerciseDemo`) con flechas anterior/siguiente superpuestas, indicador "n de N" y, debajo, nombre, `Dosis: …` e indicaciones del movimiento actual. Botón **Hecho** (siempre visible, avanza al primer ejercicio que no es de movilidad) y texto secundario **Saltar** (mismo efecto: nada de la movilidad se persiste). No pide peso ni registra series, historial ni progresión, y **no dispara el descanso entre ejercicios** (ese solo sale de completar un ejercicio de fuerza). El menú de la sesión muestra una única entrada "Movilidad · N movimientos". La pantalla Ejercicios tiene filtros por categoría: Todos, Fuerza, Cardio y Movilidad.
- `CatalogParser` rechaza bloques de movilidad sin dosis o que apunten a un ejercicio que no es de movilidad (y al revés).

### Instalaciones existentes
El catálogo v5 (ejercicios, `mechanics`, movilidad) llega solo por el sembrador, pero **las rutinas no se tocan**: la rutina nueva con movilidad solo llega con **Herramientas > Depuración > Restablecer rutina PPL×2** (build debug). Ese botón (`RoomRoutineResetRepository` + `RoutineSync`) hace upsert en el lugar de los slots del catálogo, incluidos los de movilidad (ids `ppl-x2-<día>-<slug>`, con su `orderIndex` nuevo), y no borra nada de lo que ya existía (`CatalogRoutineSyncTest`, `RoomRoutineResetRepositoryTest`). Una instalación nueva ya recibe la rutina con movilidad.

## Mecánica (`mechanics`) y descanso entre ejercicios (v5, BD v8)
- `exercises.json` trae `mechanics` (`compound`/`isolation`); `CatalogParser` lo lleva a `Exercise.mechanics` (`ExerciseMechanics`, nulo si falta) y `exercises.mechanics` (TEXT nullable) lo persiste.
- **Migración explícita `MIGRATION_7_8`**: `ALTER TABLE exercises ADD COLUMN mechanics TEXT`. Coincide con `app/schemas/.../8.json` (la columna se añade al final del `CREATE TABLE`, nullable y sin valor por defecto); `MigrationSchemaTest` compara el SQL con la diferencia 7.json → 8.json. Es la única migración de v8 (la movilidad no necesita esquema).
- Instalaciones existentes: la subida a catálogo v5 hace que `CatalogSeeder` reescriba los ejercicios con `@Upsert` (rellena `mechanics`) salvo los `userEdited`; sin mecánica conocida el descanso es el de siempre.
- Descanso entre ejercicios (`BetweenExercisesRest`): compuesto 180 s, aislamiento 120 s, desconocido 180 s, según el ejercicio de fuerza que se acaba de terminar (o su sustituto).


`protocol.machine` de cada bloque de cardio de `routine-ppl-x2.json` decide el nombre visible y el equipo
(`CatalogParser`, tabla `cardioMachines`):

| `machine` | Nombre | Equipo |
|---|---|---|
| `treadmill` | `Calentamiento general` / `Intervalos en cinta (tipo 4x4)` | `Cinta` |
| `rowing-machine` | `Calentamiento general` / `Intervalos en máquina (tipo 4x4)` | `Máquina de cardio` |

- v4: el calentamiento general (5 min, duración por confirmar) pasa a `rowing-machine` (ergómetro de remo/kayak); los intervalos finales 5-4-3-4-3 siguen en `treadmill`.
- Una `machine` desconocida, o un mismo tipo de cardio con máquinas distintas en días distintos, hace fallar el parser (`CatalogContractTest`).
- **Los ids internos no cambian** (`treadmill-warmup`, `treadmill-intervals`): `cardio_sessions.exerciseId` los referencia con `ON DELETE CASCADE` y los respaldos exportados también; renombrarlos huérfanaría o borraría el historial de cardio. Solo cambian nombre y equipo, que llegan a instalaciones existentes por el upsert del sembrador (salvo ejercicios con `userEdited`).

## Cardio v6: intervalos tipo 4x4 y caminata en cinta
- `treadmill-intervals` (id **conservado**) pasa a llamarse **Intervalos en cinta (tipo 4x4)**: variante propia con las fases de siempre (suave 5, exigente 4, recuperación 3, exigente 4, recuperación 3 = 19 min). Se conserva el id porque `cardio_sessions.exerciseId` lo referencia con `ON DELETE CASCADE` y los respaldos también: un id nuevo huérfanaría o borraría el historial.
- Nuevo `treadmill-walk` **Caminata en cinta** (cardio lineal sin fases, inclinación alta, velocidad ~3, bloques de 10 min). Siempre está en el catálogo (selectores y pantalla Ejercicios) pero **ningún slot de la rutina PPL x2 lo usa**; se elige como sustituto.
- Avisos: con fases (calentamiento e intervalos) el timer avisa con sonido y vibración solo en cada cambio de fase; sin fases (caminata, o un cardio sustituido: las fases son del ejercicio planificado) avisa cada 10 min (`CardioPhasePlanner.milestoneReached`, `CardioPhasePlannerTest`).
- Instalaciones existentes: al subir a catálogo v6 el sembrador hace `@Upsert` de los ejercicios (renombra los intervalos e inserta la caminata) salvo los `userEdited`; no hace falta restablecer la rutina porque el slot de la rutina ya apunta a `treadmill-intervals`. El botón de restablecer solo es necesario para otros cambios de rutina.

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
