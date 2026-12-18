package com.example.fitswap.domain.logic

import com.example.fitswap.domain.model.LoggedSet
import com.example.fitswap.domain.model.SetType

/** Una serie registrada hoy tal como se lista en el modal "Editar series registradas". */
data class EditableSet(
    val id: String,
    val type: SetType,
    /** Número dentro de su tipo (Calentamiento 1, Efectiva 2...). */
    val number: Int,
    val reps: Int,
    val weightKg: Double,
)

/** Cambio pedido sobre una serie registrada. */
data class SetEdit(val id: String, val reps: Int, val weightKg: Double)

/** Reglas puras para corregir series ya registradas. */
object LoggedSetEditing {
    const val MIN_REPS = 1
    const val MAX_REPS = 99
    const val MAX_WEIGHT_KG = 999.9

    fun isValid(reps: Int?, weightKg: Double?): Boolean =
        reps != null && reps in MIN_REPS..MAX_REPS && weightKg != null && weightKg >= 0.0 && weightKg <= MAX_WEIGHT_KG

    /** Orden de registro: el sufijo numérico del id (`<slot>-<seq>`). */
    fun sequenceOf(id: String): Int = id.substringAfterLast('-').toIntOrNull() ?: Int.MAX_VALUE

    fun toEditable(sets: List<LoggedSet>): List<EditableSet> {
        val counters = mutableMapOf<SetType, Int>()
        return sets.sortedBy { sequenceOf(it.id) }.map { set ->
            val number = (counters[set.type] ?: 0) + 1
            counters[set.type] = number
            EditableSet(set.id, set.type, number, set.reps, set.weightKg)
        }
    }
}
