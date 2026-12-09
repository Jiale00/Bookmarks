package com.example.bookmarks.domain.model

data class Tag(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val localDirty: Boolean = true,
)
