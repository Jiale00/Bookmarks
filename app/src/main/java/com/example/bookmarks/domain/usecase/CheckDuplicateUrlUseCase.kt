package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.repository.BookmarkRepository
import com.example.bookmarks.util.UrlValidator
import javax.inject.Inject

/**
 * 校验并规范化 URL；规范化成功后检测是否与已有书签重复（排除正在编辑的条目）。
 */
class CheckDuplicateUrlUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(rawUrl: String, editingId: String? = null): UrlCheckResult {
        val normalized = UrlValidator.normalize(rawUrl)
            ?: return UrlCheckResult.Invalid
        val duplicate = repository.existsByUrlExcluding(normalized, editingId)
        return if (duplicate) UrlCheckResult.Duplicate(normalized) else UrlCheckResult.Valid(normalized)
    }

    sealed interface UrlCheckResult {
        data class Valid(val url: String) : UrlCheckResult
        data class Duplicate(val url: String) : UrlCheckResult
        data object Invalid : UrlCheckResult
    }
}
