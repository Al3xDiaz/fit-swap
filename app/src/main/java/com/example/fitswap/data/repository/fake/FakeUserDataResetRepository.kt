package com.example.fitswap.data.repository.fake

import com.example.fitswap.data.repository.UserDataResetRepository

/** Para tests JVM: cuenta las invocaciones y puede simular un fallo. */
class FakeUserDataResetRepository(private val failure: Exception? = null) : UserDataResetRepository {
    var clearCount = 0
        private set

    override suspend fun clearUserData() {
        failure?.let { throw it }
        clearCount++
    }
}
