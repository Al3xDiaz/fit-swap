package com.example.fitswap.data.repository.fake

import com.example.fitswap.data.repository.RoutineResetRepository
import com.example.fitswap.data.repository.RoutineResetResult

/** Para tests JVM: cuenta las invocaciones y puede simular un fallo. */
class FakeRoutineResetRepository(
    private val failure: Exception? = null,
    private val result: RoutineResetResult = RoutineResetResult(removedSlots = 0, removedDays = 0),
) : RoutineResetRepository {
    var resetCount = 0
        private set

    override suspend fun resetCatalogRoutine(): RoutineResetResult {
        failure?.let { throw it }
        resetCount++
        return result
    }
}
