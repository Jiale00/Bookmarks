package com.example.bookmarks.domain.model

/**
 * 书签及其关联标签，供列表展示与搜索/筛选使用。
 */
data class BookmarkWithTags(
    val bookmark: Bookmark,
    val tags: List<Tag> = emptyList(),
)
