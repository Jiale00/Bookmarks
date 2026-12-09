package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveFoldersUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    operator fun invoke(): Flow<List<Folder>> = repository.observeFolders()
}
