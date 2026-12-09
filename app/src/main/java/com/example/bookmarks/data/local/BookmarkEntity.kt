package com.example.bookmarks.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [
        Index("folderId"),
        Index("deletedAt"),
        Index("updatedAt"),
    ],
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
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
