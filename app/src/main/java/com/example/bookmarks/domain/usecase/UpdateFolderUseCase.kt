package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.repository.FolderRepository
import javax.inject.Inject

class UpdateFolderUseCase @Inject constructor(
    private val repository: FolderRepository,
) {
    /** 重命名与移动统一走整条保存，parentId = null 表示移到根级 */
    suspend operator fun invoke(folder: Folder, name: String, parentId: String?) {
        repository.save(
            folder.copy(
                name = name.trim(),
                parentId = parentId,
            ),
        )
    }
}
