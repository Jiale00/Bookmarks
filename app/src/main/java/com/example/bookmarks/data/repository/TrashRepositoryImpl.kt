package com.example.bookmarks.data.repository

import com.example.bookmarks.data.local.BookmarkDao
import com.example.bookmarks.data.local.BookmarkEntity
import com.example.bookmarks.data.local.TrashDao
import com.example.bookmarks.data.local.TrashEntity
import com.example.bookmarks.domain.model.TrashedBookmark
import com.example.bookmarks.domain.repository.SyncTrigger
import com.example.bookmarks.domain.repository.TrashRepository
import com.example.bookmarks.util.DeviceIdProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrashRepositoryImpl @Inject constructor(
    private val bookmarkDao: BookmarkDao,
    private val trashDao: TrashDao,
    private val deviceIdProvider: DeviceIdProvider,
    private val syncTrigger: SyncTrigger,
) : TrashRepository {

    override fun observeTrash(): Flow<List<TrashedBookmark>> =
        trashDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun moveToTrash(id: String) {
        val bookmark = bookmarkDao.getById(id) ?: return
        if (bookmark.deletedAt != null) return // 已在回收站

        val now = System.currentTimeMillis()
        trashDao.insert(
            TrashEntity(
                id = bookmark.id,
                title = bookmark.title,
                url = bookmark.url,
                note = bookmark.note,
                folderId = bookmark.folderId,
                isFavorite = bookmark.isFavorite,
                createdAt = bookmark.createdAt,
                deletedAt = now,
                deviceId = bookmark.deviceId,
                tagIds = bookmarkDao.getTagIdsOf(bookmark.id),
            ),
        )
        bookmarkDao.softDelete(bookmark.id, deletedAt = now, updatedAt = now)
        syncTrigger.onDataChanged()
    }

    override suspend fun restore(id: String) {
        val item = trashDao.getById(id) ?: return
        val now = System.currentTimeMillis()
        bookmarkDao.insert(
            BookmarkEntity(
                id = item.id,
                title = item.title,
                url = item.url,
                note = item.note,
                folderId = item.folderId,
                isFavorite = item.isFavorite,
                createdAt = item.createdAt,
                updatedAt = now,
                deletedAt = null,
                deviceId = deviceIdProvider.deviceId,
                localDirty = true,
            ),
        )
        bookmarkDao.replaceTags(item.id, item.tagIds)
        trashDao.delete(item.id)
        syncTrigger.onDataChanged()
    }

    override suspend fun permanentlyDelete(id: String) = trashDao.delete(id)

    override suspend fun clear() = trashDao.clear()

    private fun TrashEntity.toDomain() = TrashedBookmark(
        id = id,
        title = title,
        url = url,
        note = note,
        folderId = folderId,
        isFavorite = isFavorite,
        createdAt = createdAt,
        deletedAt = deletedAt,
        deviceId = deviceId,
        tagIds = tagIds,
    )
}
