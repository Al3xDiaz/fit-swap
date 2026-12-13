package com.example.fitswap.data.repository

/**
 * Borra los datos de usuario (historial de series, cardio, progresión, mediciones, notas, galería
 * propia, perfil corporal) dejando intactos el catálogo de ejercicios, las alternativas y las
 * rutinas (PPL x2 incluida). Solo se expone en builds debug (apartado "Depuración" de Herramientas).
 */
interface UserDataResetRepository {
    suspend fun clearUserData()
}
