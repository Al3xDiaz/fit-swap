package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Última decisión de progresión (UP/SAME/DOWN) de un ejercicio. Sin FK a propósito: es una
 * preferencia derivada, no debe borrarse en cascada ni bloquear reinicios del catálogo. */
@Entity(tableName = "exercise_progression")
data class ExerciseProgressionEntity(
    @PrimaryKey val exerciseId: String,
    val decision: String,
    val date: LocalDate,
)
