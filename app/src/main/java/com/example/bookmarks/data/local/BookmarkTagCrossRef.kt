package com.example.bookmarks.data.local

import androidx.room.Entity

@Entity(
    tableName = "bookmark_tag_cross_ref",
    primaryKeys = ["bookmarkId", "tagId"],
)
data class BookmarkTagCrossRef(
    val bookmarkId: String,
    val tagId: String,
)
