package com.example.bookmarks.domain.usecase

import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.repository.TagRepository
import java.util.UUID
import javax.inject.Inject

class AddTagUseCase @Inject constructor(
    private val repository: TagRepository,
) {
    /**
     * 新建标签；同名（未删除）标签已存在时直接复用，避免重复。
     * @return 标签及是否为新建
     */
    suspend operator fun invoke(name: String): Pair<Tag, Boolean> {
        val trimmed = name.trim()
        repository.findByName(trimmed)?.let { return it to false }
        val now = System.currentTimeMillis()
        val tag = Tag(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            updatedAt = now,
        )
        repository.save(tag)
        return tag to true
    }
}
