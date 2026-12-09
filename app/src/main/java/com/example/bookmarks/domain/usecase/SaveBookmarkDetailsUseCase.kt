package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.BookmarkRepository
import javax.inject.Inject

/** 保存书签的标签与文件夹归属（编辑页使用）。 */
class SaveBookmarkDetailsUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(bookmarkId: String, tagIds: List<String>, folderId: String?) {
        repository.replaceTags(bookmarkId, tagIds)
        repository.moveToFolder(bookmarkId, folderId)
    }
}
