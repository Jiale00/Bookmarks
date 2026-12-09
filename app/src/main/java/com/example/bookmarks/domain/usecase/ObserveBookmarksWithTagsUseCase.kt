package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBookmarksWithTagsUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    operator fun invoke(): Flow<List<BookmarkWithTags>> = repository.observeBookmarksWithTags()
}
