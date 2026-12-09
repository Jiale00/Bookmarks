package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.repository.BookmarkRepository
import javax.inject.Inject

/** 编辑页加载：书签本体 + 已选标签 ID。 */
class LoadBookmarkDetailsUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(id: String): Pair<Bookmark, List<String>>? {
        val bookmark = repository.getById(id) ?: return null
        // 通过 observeBookmarksWithTags 拿到关联；这里用一次性查询替代，见 repository.getTagIdsOf
        return bookmark to repository.getTagIdsOf(id)
    }
}
