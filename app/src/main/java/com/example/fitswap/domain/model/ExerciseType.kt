package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

/** Distingue el flujo de registro durante el entrenamiento activo: [STRENGTH] usa series con
 * peso/reps (warmup/approach/effective, ver [SetType]); [CARDIO] es una sesión continua con
 * timer manual y datos de distancia/ritmo cardíaco/calorías (ver `CardioSession`); [MOBILITY] es
 * un ejercicio de movilidad dinámica del bloque previo a la fuerza: solo se muestra (GIF, notas y
 * dosis como texto) y se marca "Hecho" — sin series, pesos, historial, progresión ni descanso.
 * Room lo guarda como texto (`name`), así que añadir valores no cambia el esquema. */
@Serializable
enum class ExerciseType { STRENGTH, CARDIO, MOBILITY }
