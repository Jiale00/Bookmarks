package com.example.bookmarks.domain.model

/** 回收站中的书签快照（删除时间来自移入回收站的时间） */
data class TrashedBookmark(
    val id: String,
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
