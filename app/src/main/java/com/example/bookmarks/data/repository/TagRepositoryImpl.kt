package com.example.bookmarks.data.repository

import com.example.bookmarks.data.local.TagDao
import com.example.bookmarks.data.local.TagEntity
import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.repository.TagRepository
import com.example.bookmarks.domain.repository.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepositoryImpl @Inject constructor(
    private val tagDao: TagDao,
    private val syncTrigger: SyncTrigger,
) : TagRepository {

    override fun observeTags(): Flow<List<Tag>> =
        tagDao.observeTags().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Tag? = tagDao.getById(id)?.toDomain()

    override suspend fun findByName(name: String): Tag? = tagDao.findByName(name)?.toDomain()

    override suspend fun save(tag: Tag) {
        val now = System.currentTimeMillis()
        tagDao.insert(
            TagEntity(
                id = tag.id,
                name = tag.name,
                updatedAt = now,
                deletedAt = tag.deletedAt,
                localDirty = true,
            ),
        )
        syncTrigger.onDataChanged()
    }

    override suspend fun softDeleteWithUnlink(id: String) {
        val now = System.currentTimeMillis()
        tagDao.softDeleteWithUnlink(id, deletedAt = now, updatedAt = now)
        syncTrigger.onDataChanged()
    }

    private fun TagEntity.toDomain() = Tag(
        id = id,
        name = name,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        localDirty = localDirty,
    )
}
