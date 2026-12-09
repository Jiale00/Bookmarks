package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.repository.FolderRepository
import java.util.UUID
import javax.inject.Inject

class AddFolderUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    suspend operator fun invoke(name: String, parentId: String? = null): Folder {
        val now = System.currentTimeMillis()
        val folder = Folder(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            parentId = parentId,
            createdAt = now,
            updatedAt = now,
            deviceId = "",
        )
        repository.save(folder)
        return folder
    }
}
