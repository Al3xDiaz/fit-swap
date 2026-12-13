package com.example.fitswap.domain.model

import kotlinx.serialization.Serializable

/** Foto o video agregado desde el picker del sistema, asociado a un [Exercise]. */
@Serializable
data class GalleryItem(
    val id: String,
    val exerciseId: String,
    val uri: String,
    val isVideo: Boolean,
)
