package com.example.fitswap.domain.logic

/** Recorrido circular Anterior/Siguiente por una lista ordenada de ids de ejercicio. */
object ExerciseCarousel {

    /** Id anterior a [currentId] (circular), o null si la lista está vacía o no contiene el id. */
    fun previous(ids: List<String>, currentId: String): String? = neighbor(ids, currentId, -1)

    /** Id siguiente a [currentId] (circular), o null si la lista está vacía o no contiene el id. */
    fun next(ids: List<String>, currentId: String): String? = neighbor(ids, currentId, 1)

    /** Posición 1-based de [currentId] y total, o null si no está en la lista. */
    fun position(ids: List<String>, currentId: String): Pair<Int, Int>? {
        val index = ids.indexOf(currentId)
        return if (index < 0) null else (index + 1) to ids.size
    }

    private fun neighbor(ids: List<String>, currentId: String, step: Int): String? {
        val index = ids.indexOf(currentId)
        if (index < 0) return null
        return ids[(index + step + ids.size) % ids.size]
    }
}
