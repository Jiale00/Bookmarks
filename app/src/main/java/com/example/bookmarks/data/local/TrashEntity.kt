package com.example.bookmarks.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 回收站条目：保存被删除书签的完整快照。
 * 与原 bookmarks 表的墓碑相互独立，恢复时重新写回 bookmarks 并标记脏数据同步。
 */
@Entity(
    tableName = "trash",
    indices = [Index("deletedAt")],
)
data class TrashEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val note: String = "",
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val deletedAt: Long,
    val deviceId: String,
    val tagIds: List<String> = emptyList(),
)
