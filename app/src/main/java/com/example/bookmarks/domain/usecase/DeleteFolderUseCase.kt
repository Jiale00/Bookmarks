package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.FolderRepository
import javax.inject.Inject

class DeleteFolderUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(id: String) = repository.softDeleteWithBookmarks(id)
}
