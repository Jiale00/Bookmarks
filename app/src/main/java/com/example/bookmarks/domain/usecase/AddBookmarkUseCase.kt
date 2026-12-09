package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.repository.BookmarkRepository
import java.util.UUID
import javax.inject.Inject

class AddBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(
        title: String,
        url: String,
        note: String = "",
        isFavorite: Boolean = false,
    ): Bookmark {
        val now = System.currentTimeMillis()
        val bookmark = Bookmark(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            url = url.trim(),
            note = note.trim(),
            folderId = null,
            isFavorite = isFavorite,
            createdAt = now,
            updatedAt = now,
            deviceId = "",
        )
        repository.save(bookmark)
        return bookmark
    }
}
