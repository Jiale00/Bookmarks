package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.BookmarkRepository
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(id: String) {
        val bookmark = repository.getById(id) ?: return
        repository.save(bookmark.copy(isFavorite = !bookmark.isFavorite))
    }
}
