package com.example.bookmarks.data.local

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/**
 * Room 关系模型：一条书签 + 通过交叉表关联的多个标签。
 */
data class BookmarkWithTagsRelation(
    @Embedded val bookmark: BookmarkEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = BookmarkTagCrossRef::class,
            parentColumn = "bookmarkId",
            entityColumn = "tagId",
        ),
    )
    val tags: List<TagEntity>,
)
