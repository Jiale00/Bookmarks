package com.example.bookmarks.domain.repository

import com.example.bookmarks.domain.model.Tag
import kotlinx.coroutines.flow.Flow

interface TagRepository {

    fun observeTags(): Flow<List<Tag>>

    suspend fun getById(id: String): Tag?

    suspend fun findByName(name: String): Tag?

    suspend fun save(tag: Tag)

    /** 软删除标签并解除所有书签关联，不删除书签本身 */
    suspend fun softDeleteWithUnlink(id: String)
}
