package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.TagRepository
import javax.inject.Inject

class DeleteTagUseCase @Inject constructor(
    private val repository: TagRepository,
) {
    suspend operator fun invoke(id: String) = repository.softDeleteWithUnlink(id)
}
