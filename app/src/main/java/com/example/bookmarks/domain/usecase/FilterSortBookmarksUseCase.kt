package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.BookmarkFilter
import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.model.SortOption
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/**
 * 书签搜索 / 筛选 / 排序引擎。纯 Kotlin + JDK Collator，无 Android 依赖，可 JVM 单测。
 */
class FilterSortBookmarksUseCase @Inject constructor() {

    operator fun invoke(
        sources: List<BookmarkWithTags>,
        query: String,
        filter: BookmarkFilter,
        sort: SortOption,
    ): List<BookmarkWithTags> {
        val q = query.trim()
        val filtered = sources.filter { item ->
            matchesFilter(item, filter) && matchesQuery(item, q)
        }
        return when (sort) {
            SortOption.CREATED_DESC -> filtered.sortedByDescending { it.bookmark.createdAt }
            SortOption.UPDATED_DESC -> filtered.sortedByDescending { it.bookmark.updatedAt }
            SortOption.TITLE_ASC -> {
                val collator = Collator.getInstance(Locale.CHINA)
                collator.strength = Collator.SECONDARY
                filtered.sortedWith { a, b -> collator.compare(a.bookmark.title, b.bookmark.title) }
            }
        }
    }

    private fun matchesFilter(item: BookmarkWithTags, filter: BookmarkFilter): Boolean =
        when (filter) {
            BookmarkFilter.All -> true
            BookmarkFilter.Favorites -> item.bookmark.isFavorite
            BookmarkFilter.Unfiled -> item.bookmark.folderId == null
            is BookmarkFilter.ByFolder -> item.bookmark.folderId == filter.folderId
            is BookmarkFilter.ByTag -> item.tags.any { it.id == filter.tagId }
        }

    private fun matchesQuery(item: BookmarkWithTags, query: String): Boolean {
        if (query.isEmpty()) return true
        val q = query.lowercase(Locale.ROOT)
        val b = item.bookmark
        return b.title.lowercase(Locale.ROOT).contains(q) ||
            b.url.lowercase(Locale.ROOT).contains(q) ||
            b.note.lowercase(Locale.ROOT).contains(q) ||
            item.tags.any { it.name.lowercase(Locale.ROOT).contains(q) }
    }
}
