package com.example.bookmarks.data.repository

import com.example.bookmarks.data.local.BookmarkDao
import com.example.bookmarks.data.local.BookmarkEntity
import com.example.bookmarks.data.local.BookmarkWithTagsRelation
import com.example.bookmarks.data.local.TagEntity
import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.repository.BookmarkRepository
import com.example.bookmarks.domain.repository.SyncTrigger
import com.example.bookmarks.util.DeviceIdProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val dao: BookmarkDao,
    private val deviceIdProvider: DeviceIdProvider,
    private val syncTrigger: SyncTrigger,
) : BookmarkRepository {

    override fun observeBookmarks(): Flow<List<Bookmark>> =
        dao.observeActiveBookmarks().map { list -> list.map { it.toDomain() } }

    override fun observeBookmarksWithTags(): Flow<List<BookmarkWithTags>> =
        dao.observeBookmarksWithTags().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Bookmark? = dao.getById(id)?.toDomain()

    override suspend fun existsByUrl(url: String): Boolean = dao.findActiveByUrl(url) != null

    override suspend fun existsByUrlExcluding(url: String, excludingId: String?): Boolean =
        dao.countByUrlExcluding(url, excludingId) > 0

    override suspend fun save(bookmark: Bookmark) {
        val now = System.currentTimeMillis()
        val entity = bookmark.toEntity(
            updatedAt = now,
            deviceId = deviceIdProvider.deviceId,
            localDirty = true,
        )
        dao.insert(entity)
        syncTrigger.onDataChanged()
    }

    override suspend fun softDelete(id: String) {
        val now = System.currentTimeMillis()
        dao.softDelete(id, deletedAt = now, updatedAt = now)
        syncTrigger.onDataChanged()
    }

    override suspend fun clearDirtyFlag(id: String) = dao.clearDirtyFlag(id)

    override suspend fun getTagIdsOf(bookmarkId: String): List<String> = dao.getTagIdsOf(bookmarkId)

    override suspend fun replaceTags(bookmarkId: String, tagIds: List<String>) =
        dao.replaceTags(bookmarkId, tagIds)

    override suspend fun moveToFolder(bookmarkId: String, folderId: String?) {
        dao.setFolder(bookmarkId, folderId, System.currentTimeMillis())
    }

    private fun BookmarkWithTagsRelation.toDomain() = BookmarkWithTags(
        bookmark = bookmark.toDomain(),
        // 过滤掉已软删除的标签，避免 UI 展示墓碑标签
        tags = tags.filter { it.deletedAt == null }.map { it.toDomain() },
    )

    private fun BookmarkEntity.toDomain() = Bookmark(
        id = id,
        title = title,
        url = url,
        note = note,
        folderId = folderId,
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        deviceId = deviceId,
        localDirty = localDirty,
    )

    private fun TagEntity.toDomain() = Tag(
        id = id,
        name = name,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        localDirty = localDirty,
    )

    private fun Bookmark.toEntity(
        updatedAt: Long,
        deviceId: String,
        localDirty: Boolean,
    ) = BookmarkEntity(
        id = id,
        title = title,
        url = url,
        note = note,
        folderId = folderId,
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        deviceId = deviceId,
        localDirty = localDirty,
    )
}
