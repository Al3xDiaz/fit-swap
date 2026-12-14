package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

/** Qué hacer con el peso de un ejercicio la próxima vez, decidido al terminarlo. */
@Serializable
enum class ProgressionDecision { UP, SAME, DOWN }
