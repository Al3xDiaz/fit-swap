package com.example.fitswap.data.repository

import com.example.fitswap.domain.model.ExportedData

/**
 * Lee y reemplaza **todos** los datos durables del usuario como una unidad.
 *
 * [importData] es atómico: o se aplica completo o no cambia nada. Lanza
 * [com.example.fitswap.domain.logic.BackupException] (mensaje en español) si el contenido no es
 * aplicable (por ejemplo, referencias a ejercicios que no existen); cualquier otra excepción
 * también deja los datos intactos.
 */
interface BackupRepository {
    suspend fun exportData(): ExportedData
    suspend fun importData(data: ExportedData)
}
