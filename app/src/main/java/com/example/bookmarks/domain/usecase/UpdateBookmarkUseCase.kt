package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.repository.BookmarkRepository
import javax.inject.Inject

class UpdateBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(
        original: Bookmark,
        title: String,
        url: String,
        note: String,
        isFavorite: Boolean,
    ) {
        repository.save(
            original.copy(
                title = title.trim(),
                url = url.trim(),
                note = note.trim(),
                isFavorite = isFavorite,
            ),
        )
    }
}
