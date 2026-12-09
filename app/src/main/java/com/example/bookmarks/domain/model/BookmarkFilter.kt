package com.example.bookmarks.domain.model

/** 列表筛选条件。folderId/tagId 用于「按文件夹」「按标签」筛选。 */
sealed interface BookmarkFilter {
    data object All : BookmarkFilter
    data object Favorites : BookmarkFilter
    data object Unfiled : BookmarkFilter
    data class ByFolder(val folderId: String) : BookmarkFilter
    data class ByTag(val tagId: String) : BookmarkFilter
}

enum class SortOption {
    CREATED_DESC,
    UPDATED_DESC,
    TITLE_ASC,
}
