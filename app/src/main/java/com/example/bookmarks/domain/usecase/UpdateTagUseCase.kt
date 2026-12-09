package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.repository.TagRepository
import javax.inject.Inject

class UpdateTagUseCase @Inject constructor(
    private val repository: TagRepository,
) {
    suspend operator fun invoke(tag: Tag, name: String) {
        repository.save(tag.copy(name = name.trim()))
    }
}
