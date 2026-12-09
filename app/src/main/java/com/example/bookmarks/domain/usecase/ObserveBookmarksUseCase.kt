package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBookmarksUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    operator fun invoke(): Flow<List<Bookmark>> = repository.observeBookmarks()
}
