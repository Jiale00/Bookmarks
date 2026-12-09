package com.example.bookmarks.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [Index("deletedAt")],
)
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val localDirty: Boolean = true,
)
