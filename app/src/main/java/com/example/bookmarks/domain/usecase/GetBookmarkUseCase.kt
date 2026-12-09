package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.repository.BookmarkRepository
import javax.inject.Inject

class GetBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(id: String): Bookmark? = repository.getById(id)
}
