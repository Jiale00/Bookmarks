package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.TrashRepository
import javax.inject.Inject

class DeleteBookmarkUseCase @Inject constructor(
    private val trashRepository: TrashRepository,
) {
    /** 删除即移入回收站，可在回收站恢复或彻底删除 */
    suspend operator fun invoke(id: String) = trashRepository.moveToTrash(id)
}
