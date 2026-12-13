package com.example.fitswap.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.fitswap.data.local.dao.BodyMeasurementDao
import com.example.fitswap.data.local.dao.BodyProfileDao
import com.example.fitswap.data.local.dao.CatalogMetaDao
import com.example.fitswap.data.local.dao.ExerciseProgressionDao
import com.example.fitswap.data.local.dao.CardioSessionDao
import com.example.fitswap.data.local.dao.ExerciseDao
import com.example.fitswap.data.local.dao.GalleryDao
import com.example.fitswap.data.local.dao.HistoryDao
import com.example.fitswap.data.local.dao.NoteDao
import com.example.fitswap.data.local.dao.RoutineDao
import com.example.fitswap.data.local.dao.SetDao
import com.example.fitswap.data.local.dao.SubstituteDao
import com.example.fitswap.data.local.entity.BodyMeasurementEntity
import com.example.fitswap.data.local.entity.BodyProfileEntity
import com.example.fitswap.data.local.entity.CardioSessionEntity
import com.example.fitswap.data.local.entity.CatalogMetaEntity
import com.example.fitswap.data.local.entity.ExerciseAlternativeEntity
import com.example.fitswap.data.local.entity.ExerciseEntity
import com.example.fitswap.data.local.entity.ExerciseProgressionEntity
import com.example.fitswap.data.local.entity.ExerciseTypeConverter
import com.example.fitswap.data.local.entity.GalleryItemEntity
import com.example.fitswap.data.local.entity.HistoryPointEntity
import com.example.fitswap.data.local.entity.LocalDateConverter
import com.example.fitswap.data.local.entity.LoggedSetEntity
import com.example.fitswap.data.local.entity.NoteEntity
import com.example.fitswap.data.local.entity.RoutineDayEntity
import com.example.fitswap.data.local.entity.RoutineEntity
import com.example.fitswap.data.local.entity.RoutineExerciseEntity
import com.example.fitswap.data.local.entity.SetTypeConverter
import com.example.fitswap.data.local.entity.StringListConverter
import com.example.fitswap.data.local.entity.SubstituteLinkEntity

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineDayEntity::class,
        RoutineExerciseEntity::class,
        SubstituteLinkEntity::class,
        LoggedSetEntity::class,
        HistoryPointEntity::class,
        NoteEntity::class,
        GalleryItemEntity::class,
        BodyMeasurementEntity::class,
        BodyProfileEntity::class,
        CardioSessionEntity::class,
        ExerciseAlternativeEntity::class,
        CatalogMetaEntity::class,
        ExerciseProgressionEntity::class,
    ],
    // v3: agrega Exercise.type (STRENGTH/CARDIO) y cardio_sessions.
    // v4: agrega glúteo/antebrazo/hombro/muñeca a body_measurements.
    // v5: agrega fecha a logged_sets (antes se acumulaban sin límite por routineExerciseId, así
    // que un ejercicio completado un día quedaba "completado" para siempre). Sin migración porque
    // todavía no hay usuarios reales — ver `fallbackToDestructiveMigration()` en DatabaseModule.
    // v6: catálogo nuevo (rutina PPL x2): exercises gana slug/notes/primaryMuscles/mediaJson/source/
    // userEdited; routine_exercises gana rango de reps, RIR, descanso, calentamiento y fases de
    // cardio; tablas nuevas exercise_alternatives (aristas simétricas) y catalog_meta; índices
    // compuestos en history_points. Migración 5→6 destructiva a propósito (el dueño de la app
    // confirmó que podía empezar de cero) — desde la v6 toda migración debe ser explícita.
    // Desde el cambio a exportSchema=true, el esquema de cada versión queda en `app/schemas/`
    // (versionado en git) para poder escribir migraciones y probarlas con MigrationTestHelper.
    // v7: tabla exercise_progression (decisión de progresión de carga); migración 6→7 explícita
    // y aditiva (ver Migrations.kt).
    // v8: exercises.mechanics (compound/isolation, nullable); migración 7→8 explícita (ver Migrations.kt).
    // Añadir ExerciseType.MOBILITY no cambia el esquema (el tipo se guarda como texto).
    version = 8,
    exportSchema = true,
)
@TypeConverters(
    StringListConverter::class,
    SetTypeConverter::class,
    LocalDateConverter::class,
    ExerciseTypeConverter::class,
)
abstract class FitSwapDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun substituteDao(): SubstituteDao
    abstract fun setDao(): SetDao
    abstract fun historyDao(): HistoryDao
    abstract fun noteDao(): NoteDao
    abstract fun galleryDao(): GalleryDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun bodyProfileDao(): BodyProfileDao
    abstract fun cardioSessionDao(): CardioSessionDao
    abstract fun catalogMetaDao(): CatalogMetaDao
    abstract fun exerciseProgressionDao(): ExerciseProgressionDao
}
