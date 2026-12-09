package com.example.bookmarks.domain.model

/**
 * 领域层书签模型。与数据层 Entity 解耦，UI 只依赖该模型。
 */
data class Bookmark(
    val id: String,
    val title: String,
    val url: String,
    val note: String = "",
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val deviceId: String,
    val localDirty: Boolean = true,
)
