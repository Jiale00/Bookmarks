package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveTagsUseCase @Inject constructor(
    private val repository: TagRepository,
) {
    operator fun invoke(): Flow<List<Tag>> = repository.observeTags()
}
